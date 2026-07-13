package com.rizora.core.modules.abdm.m1.abhaverification.abhaaddress.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.abhaverification.abhaaddress.AbhaAddressAuthMethod;
import com.rizora.core.modules.abdm.m1.abhaverification.abhaaddress.dto.abdm.AbdmAbhaAddressSearchRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.abhaaddress.dto.request.AbhaAddressRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.abhaaddress.dto.request.AbhaAddressSendOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.abhaaddress.dto.request.AbhaAddressVerifyRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.AbhaNumberLoginMethod;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmLoginVerifyRequest;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmSendOtpRequest;
import com.rizora.core.modules.abdm.shared.encryption.AbdmEncryptionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * The PHR flow and the ABHA-number flow send request bodies of the same five fields, which is precisely
 * what makes them confusable. Everything asserted here is a way in which they must <em>not</em> be the
 * same: a different path, a different scope, a different hint. None of those failures would name itself.
 */
@ExtendWith(MockitoExtension.class)
class AbdmAbhaAddressLoginGatewayTest {

    private static final String ABHA_ADDRESS = "singh128@sbx";
    private static final String TXN_ID = "9e0f4a1c-txn";
    private static final String OTP = "123456";
    private static final String PID = "<PidData>fp-device-signed</PidData>";
    private static final String CIPHERTEXT = "TgAbYm9ndXMtY2lwaGVydGV4dA==";
    private static final String TOKEN = "session-token";

    @Mock
    private AbdmClient abdmClient;

    @Mock
    private AbdmEncryptionService abdmEncryptionService;

    @InjectMocks
    private AbdmAbhaAddressLoginGateway abdmAbhaAddressLoginGateway;

    @Captor
    private ArgumentCaptor<Object> abdmRequestCaptor;

    @BeforeEach
    void encryptionYieldsCiphertext() {
        // Lenient: the search encrypts nothing at all, by design.
        lenient().when(abdmEncryptionService.encrypt(any(), any())).thenReturn(CIPHERTEXT);
    }

    /**
     * The search asks how an address <em>could</em> be proved, which is not a secret — so the address
     * goes in plaintext. The very next call sends the same value encrypted, and both are correct.
     */
    @Test
    void shouldSearchWithAPlaintextAddressAndEncryptNothing() {

        abdmAbhaAddressLoginGateway.searchAuthMethods(TOKEN, addressRequest());

        AbdmAbhaAddressSearchRequest sent = (AbdmAbhaAddressSearchRequest) captureAbdmRequest();

        assertEquals(ABHA_ADDRESS, sent.abhaAddress());
        verifyNoInteractions(abdmEncryptionService);

        verify(abdmClient).post(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.PHR_SEARCH_AUTH_METHODS),
                any(),
                eq(AbdmTokens.session(TOKEN)),
                eq(JsonNode.class)
        );
    }

    /** ...and here the same value is encrypted, because proving the address begins with this call. */
    @Test
    void shouldEncryptTheSameAddressWhenItBecomesALoginId() {

        abdmAbhaAddressLoginGateway.sendOtp(TOKEN, sendOtpRequest());

        AbdmSendOtpRequest sent = (AbdmSendOtpRequest) captureAbdmRequest();

        assertEquals(CIPHERTEXT, sent.loginId());
        assertNotEquals(ABHA_ADDRESS, sent.loginId(), "the address must not go out in the clear here");

        verify(abdmEncryptionService, times(1)).encrypt(eq(ABHA_ADDRESS), eq(TOKEN));
    }

    /**
     * Whatever the method, the citizen is identified by their <em>address</em> — so the hint is constant
     * even where the scope is not. This is the one thing every method here agrees on.
     */
    @ParameterizedTest
    @EnumSource(AbhaAddressAuthMethod.class)
    void shouldAlwaysIdentifyByTheAbhaAddressHint(AbhaAddressAuthMethod method) {

        AbhaAddressSendOtpRequest request = sendOtpRequest();
        request.setAuthMethod(method);

        abdmAbhaAddressLoginGateway.sendOtp(TOKEN, request);

        AbdmSendOtpRequest sent = (AbdmSendOtpRequest) captureAbdmRequest();

        assertEquals("abha-address", sent.loginHint());
        assertEquals(CIPHERTEXT, sent.loginId(), "and the address is always encrypted on this call");
    }

    /**
     * <strong>The contradiction, pinned.</strong> ABDM's own bodies run the two OTP methods under
     * {@code abha-address-login} and the fingerprint under {@code abha-login} — on the same endpoint,
     * with the same {@code abha-address} hint. It reads like a copy-paste from the ABHA-number login, and
     * it may well be one, but their runnable body says it, so we send it.
     * <p>
     * Asserted rather than assumed because a wrong flow scope does not fail at request time. It fails at
     * verify, reported as a rejected fingerprint.
     */
    @Test
    void shouldSendAbdmsScopePerMethodEvenWhereTheTwoDisagree() {

        AbhaAddressSendOtpRequest viaMobile = sendOtpRequest();

        AbhaAddressSendOtpRequest viaFingerprint = sendOtpRequest();
        viaFingerprint.setAuthMethod(AbhaAddressAuthMethod.FINGERPRINT);

        abdmAbhaAddressLoginGateway.sendOtp(TOKEN, viaMobile);
        abdmAbhaAddressLoginGateway.sendOtp(TOKEN, viaFingerprint);

        verify(abdmClient, times(2)).post(any(), any(), abdmRequestCaptor.capture(), any(), any());

        AbdmSendOtpRequest otp = (AbdmSendOtpRequest) abdmRequestCaptor.getAllValues().get(0);
        AbdmSendOtpRequest bio = (AbdmSendOtpRequest) abdmRequestCaptor.getAllValues().get(1);

        assertEquals(List.of("abha-address-login", "mobile-verify"), otp.scope());

        // Not abha-address-login. ABDM's biometric body says abha-login, and this is deliberate.
        assertEquals(List.of("abha-login", "aadhaar-bio-verify"), bio.scope());

        assertNotEquals(
                otp.scope().get(0),
                bio.scope().get(0),
                "the flow scope genuinely differs between the OTP and biometric methods here"
        );

        // ...and yet both identify the citizen by their address, on the same PHR endpoint.
        assertEquals(otp.loginHint(), bio.loginHint());
    }

    /** The device's signed capture is relayed untouched, under the fingerprint's own key. */
    @Test
    void shouldRelayTheFingerprintPidUntouchedUnderItsOwnFieldName() throws Exception {

        abdmAbhaAddressLoginGateway.verify(TOKEN, fingerprintVerifyRequest());

        AbdmLoginVerifyRequest sent = (AbdmLoginVerifyRequest) captureAbdmRequest();

        assertEquals(List.of("bio"), sent.authData().authMethods());
        assertEquals(PID, sent.authData().bio().fingerPrintAuthPid());
        assertNotEquals(CIPHERTEXT, sent.authData().bio().fingerPrintAuthPid());
        assertEquals(List.of("abha-login", "aadhaar-bio-verify"), sent.scope());

        verify(abdmEncryptionService, never()).encrypt(eq(PID), any());

        String json = new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(sent);
        assertTrue(json.contains("\"fingerPrintAuthPid\":"), json);
        assertFalse(json.contains("faceAuthPid"), json);
    }

    /**
     * <strong>Every biometric runs under {@code abha-login}, and every one carries its own PID key.</strong>
     * <p>
     * All three agreeing on the flow scope is what makes it ABDM's rule rather than a typo in their
     * fingerprint sample — and none of the three PID names implies another, so the key is asserted from
     * the serialised JSON rather than trusted. Parameterised so a fourth biometric cannot be added
     * without both holding.
     */
    @ParameterizedTest
    @EnumSource(value = AbhaAddressAuthMethod.class, names = {"FINGERPRINT", "FACE", "IRIS"})
    void shouldRunEveryBiometricUnderAbhaLoginWithItsOwnPidKey(AbhaAddressAuthMethod method) throws Exception {

        AbhaAddressVerifyRequest request = fingerprintVerifyRequest();
        request.setAuthMethod(method);

        abdmAbhaAddressLoginGateway.verify(TOKEN, request);

        AbdmLoginVerifyRequest sent = (AbdmLoginVerifyRequest) captureAbdmRequest();

        // The flow scope is the ABHA-number flow's, not the address flow's — for all three.
        assertEquals("abha-login", sent.scope().get(0), "biometrics run under abha-login here");
        assertEquals(List.of("abha-login", method.getVerifyingScope()), sent.scope());
        assertEquals(List.of(method.getAuthMethod()), sent.authData().authMethods());

        String json = new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(sent);

        String expectedKey = switch (method) {
            case FINGERPRINT -> "fingerPrintAuthPid";
            case FACE -> "faceAuthPid";
            case IRIS -> "irisAuthPid";
            default -> throw new IllegalStateException("not a biometric: " + method);
        };

        assertTrue(json.contains("\"" + expectedKey + "\":"), "expected " + expectedKey + " in: " + json);

        for (String otherKey : List.of("fingerPrintAuthPid", "faceAuthPid", "irisAuthPid")) {
            if (!otherKey.equals(expectedKey)) {
                assertFalse(json.contains(otherKey), otherKey + " belongs to another biometric: " + json);
            }
        }

        // The enrolment iris uses a capital-P "Pid"; the login iris does not. Different key, same bytes.
        assertFalse(json.contains("\"Pid\""), "that is the enrolment iris's field name: " + json);

        // The device's capture is relayed exactly as received.
        verify(abdmEncryptionService, never()).encrypt(eq(PID), any());
    }

    /** The PHR QR code is not the ABHA account's QR code, and its endpoint is not that one's. */
    @Test
    void shouldFetchThePhrQrCodeFromItsOwnEndpoint() {

        abdmAbhaAddressLoginGateway.downloadQrCode(TOKEN, "abha-token");

        verify(abdmClient).getBinary(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.PHR_QR_CODE),
                eq(AbdmTokens.sessionAndAbha(TOKEN, "abha-token"))
        );

        assertNotEquals(
                AbdmEndpoints.Abha.PROFILE_QR_CODE,
                AbdmEndpoints.Abha.PHR_QR_CODE,
                "the PHR qr-code and the ABHA account's qr-code are different endpoints"
        );
    }

    /**
     * The two OTP methods differ in exactly two values, and in nothing else — same hint, same endpoint,
     * same {@code abha-address-login} scope. What a caller is really choosing between is which phone
     * rings: ABDM's sender to the address's mobile, or UIDAI's to the Aadhaar-linked one.
     */
    @Test
    void shouldSeparateTheTwoOtpMethodsByScopeAndOtpSystemAndNothingElse() {

        AbhaAddressSendOtpRequest viaMobile = sendOtpRequest();

        AbhaAddressSendOtpRequest viaAadhaar = sendOtpRequest();
        viaAadhaar.setAuthMethod(AbhaAddressAuthMethod.AADHAAR_OTP);

        abdmAbhaAddressLoginGateway.sendOtp(TOKEN, viaMobile);
        abdmAbhaAddressLoginGateway.sendOtp(TOKEN, viaAadhaar);

        verify(abdmClient, times(2)).post(any(), any(), abdmRequestCaptor.capture(), any(), any());

        AbdmSendOtpRequest mobile = (AbdmSendOtpRequest) abdmRequestCaptor.getAllValues().get(0);
        AbdmSendOtpRequest aadhaar = (AbdmSendOtpRequest) abdmRequestCaptor.getAllValues().get(1);

        assertEquals(List.of("abha-address-login", "mobile-verify"), mobile.scope());
        assertEquals("abdm", mobile.otpSystem(), "ABDM sends this one, to the address's mobile");

        assertEquals(List.of("abha-address-login", "aadhaar-verify"), aadhaar.scope());
        assertEquals("aadhaar", aadhaar.otpSystem(), "UIDAI sends this one, to the Aadhaar-linked mobile");

        // Everything else about the two calls is identical — which is the point.
        assertEquals(mobile.loginHint(), aadhaar.loginHint());
        assertEquals("abha-address", mobile.loginHint());
    }

    /** Same shape of body, different path. Posting one to the other's endpoint proves nothing about it. */
    @Test
    void shouldPostToThePhrEndpointsAndNotTheProfileOnes() {

        abdmAbhaAddressLoginGateway.sendOtp(TOKEN, sendOtpRequest());

        verify(abdmClient).post(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.PHR_REQUEST_OTP),
                any(),
                any(),
                eq(JsonNode.class)
        );

        assertNotEquals(
                AbdmEndpoints.Abha.PROFILE_LOGIN_REQUEST_OTP,
                AbdmEndpoints.Abha.PHR_REQUEST_OTP,
                "the PHR and profile request-otp paths are different endpoints"
        );
        assertNotEquals(
                AbdmEndpoints.Abha.PROFILE_LOGIN_VERIFY,
                AbdmEndpoints.Abha.PHR_VERIFY,
                "...and so are their verify paths"
        );
    }

    @Test
    void shouldEncryptTheOtpAndVerifyOnThePhrVerifyEndpoint() {

        abdmAbhaAddressLoginGateway.verify(TOKEN, verifyOtpRequest());

        AbdmLoginVerifyRequest sent = (AbdmLoginVerifyRequest) captureAbdmRequest();

        assertEquals(List.of("otp"), sent.authData().authMethods());
        assertEquals(TXN_ID, sent.authData().otp().txnId());
        assertEquals(CIPHERTEXT, sent.authData().otp().otpValue());
        assertNotEquals(OTP, sent.authData().otp().otpValue());

        verify(abdmClient).post(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.PHR_VERIFY),
                any(),
                eq(AbdmTokens.session(TOKEN)),
                eq(JsonNode.class)
        );
    }

    /**
     * Unlike the find-ABHA flow, whose halves deliberately disagree, these must match — ABDM pairs the
     * request and the verify on the scope, and a mismatch fails as a bad OTP.
     */
    @Test
    void shouldVerifyUnderExactlyTheScopeTheOtpWasSentUnder() {

        abdmAbhaAddressLoginGateway.sendOtp(TOKEN, sendOtpRequest());
        abdmAbhaAddressLoginGateway.verify(TOKEN, verifyOtpRequest());

        verify(abdmClient, times(2)).post(any(), any(), abdmRequestCaptor.capture(), any(), any());

        List<String> scopeOnSend = ((AbdmSendOtpRequest) abdmRequestCaptor.getAllValues().get(0)).scope();
        List<String> scopeOnVerify =
                ((AbdmLoginVerifyRequest) abdmRequestCaptor.getAllValues().get(1)).scope();

        assertEquals(scopeOnSend, scopeOnVerify, "the two halves must agree on the scope");
        assertEquals(List.of("abha-address-login", "mobile-verify"), scopeOnVerify);
    }

    /** The PHR card is not the ABHA card, and its endpoint is not the ABHA card's. */
    @Test
    void shouldFetchThePhrCardFromItsOwnEndpointAndNotTheAbhaCards() {

        abdmAbhaAddressLoginGateway.downloadCard(TOKEN, "abha-token");

        verify(abdmClient).getBinary(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.PHR_CARD),
                eq(AbdmTokens.sessionAndAbha(TOKEN, "abha-token"))
        );

        assertNotEquals(
                AbdmEndpoints.Abha.PROFILE_ABHA_CARD,
                AbdmEndpoints.Abha.PHR_CARD,
                "the phr-card and the abha-card are different images from different endpoints"
        );
    }

    private Object captureAbdmRequest() {

        verify(abdmClient).post(any(), any(), abdmRequestCaptor.capture(), any(), any());

        return abdmRequestCaptor.getValue();
    }

    private AbhaAddressRequest addressRequest() {

        AbhaAddressRequest request = new AbhaAddressRequest();
        request.setAbhaAddress(ABHA_ADDRESS);

        return request;
    }

    private AbhaAddressSendOtpRequest sendOtpRequest() {

        AbhaAddressSendOtpRequest request = new AbhaAddressSendOtpRequest();
        request.setAbhaAddress(ABHA_ADDRESS);
        request.setAuthMethod(AbhaAddressAuthMethod.MOBILE_OTP);

        return request;
    }

    private AbhaAddressVerifyRequest fingerprintVerifyRequest() {

        AbhaAddressVerifyRequest request = new AbhaAddressVerifyRequest();
        request.setTxnId(TXN_ID);
        request.setAuthMethod(AbhaAddressAuthMethod.FINGERPRINT);
        request.setPid(PID);

        return request;
    }

    private AbhaAddressVerifyRequest verifyOtpRequest() {

        AbhaAddressVerifyRequest request = new AbhaAddressVerifyRequest();
        request.setTxnId(TXN_ID);
        request.setAuthMethod(AbhaAddressAuthMethod.MOBILE_OTP);
        request.setOtp(OTP);

        return request;
    }
}
