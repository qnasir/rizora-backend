package com.rizora.core.modules.abdm.m1.findabha.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.findabha.FindAbhaAuthMethod;
import com.rizora.core.modules.abdm.m1.findabha.dto.abdm.AbdmAbhaSearchRequest;
import com.rizora.core.modules.abdm.m1.findabha.dto.request.FindAbhaChallengeRequest;
import com.rizora.core.modules.abdm.m1.findabha.dto.request.FindAbhaSearchRequest;
import com.rizora.core.modules.abdm.m1.findabha.dto.request.FindAbhaVerifyRequest;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * Find-ABHA breaks three conventions the rest of this codebase depends on, and every one of them fails
 * quietly if got wrong. The tests exist for those three, in order of how expensive they would be:
 * the scope asymmetry, the index-as-loginId, and the txnId on a request-OTP call.
 */
@ExtendWith(MockitoExtension.class)
class AbdmFindAbhaGatewayTest {

    private static final String MOBILE = "9876543210";
    private static final String SEARCH_TXN_ID = "search-txn";
    private static final String CHALLENGE_TXN_ID = "challenge-txn";
    private static final String INDEX = "0";
    private static final String OTP = "123456";
    private static final String PID = "<PidData>device-signed</PidData>";
    private static final String CIPHERTEXT = "TgAbYm9ndXMtY2lwaGVydGV4dA==";
    private static final String TOKEN = "session-token";

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private AbdmClient abdmClient;

    @Mock
    private AbdmEncryptionService abdmEncryptionService;

    @InjectMocks
    private AbdmFindAbhaGateway abdmFindAbhaGateway;

    @Captor
    private ArgumentCaptor<Object> abdmRequestCaptor;

    @BeforeEach
    void encryptionYieldsCiphertext() {
        // Lenient: the biometric verifies encrypt nothing at all, by design.
        lenient().when(abdmEncryptionService.encrypt(any(), any())).thenReturn(CIPHERTEXT);
    }

    /**
     * <strong>The one that would cost a day.</strong> ABDM's request carries {@code search-abha} and its
     * verify drops it — the two halves deliberately disagree, which is true nowhere else in Rizora. Get
     * it wrong and the OTP simply fails to verify, and the bug reads as a bad code.
     * <p>
     * Run for every method, so a new one cannot be added without this holding.
     */
    @ParameterizedTest
    @EnumSource(FindAbhaAuthMethod.class)
    void shouldSendSearchAbhaOnTheRequestAndDropItOnTheVerify(FindAbhaAuthMethod method) {

        abdmFindAbhaGateway.requestChallenge(TOKEN, challengeRequest(method));
        abdmFindAbhaGateway.verify(TOKEN, verifyRequest(method));

        verify(abdmClient, times(2)).post(any(), any(), abdmRequestCaptor.capture(), any(), any());

        List<String> requestScope = ((AbdmSendOtpRequest) abdmRequestCaptor.getAllValues().get(0)).scope();
        List<String> verifyScope =
                ((AbdmLoginVerifyRequest) abdmRequestCaptor.getAllValues().get(1)).scope();

        assertTrue(requestScope.contains("search-abha"), "the request must carry search-abha: " + requestScope);
        assertFalse(verifyScope.contains("search-abha"), "the verify must NOT carry it: " + verifyScope);

        assertNotEquals(
                requestScope,
                verifyScope,
                "unlike every other login flow, these two scopes are deliberately different"
        );

        assertEquals(List.of("abha-login", "search-abha", method.getVerifyingScope()), requestScope);
        assertEquals(List.of("abha-login", method.getVerifyingScope()), verifyScope);
    }

    /** The loginId is a position in the search results, not an identifier — and it is still encrypted. */
    @Test
    void shouldSendTheChosenIndexAsAnEncryptedLoginIdUnderTheIndexHint() {

        abdmFindAbhaGateway.requestChallenge(TOKEN, challengeRequest(FindAbhaAuthMethod.MOBILE_OTP));

        AbdmSendOtpRequest sent = (AbdmSendOtpRequest) captureAbdmRequest();

        assertEquals("index", sent.loginHint());
        assertEquals(CIPHERTEXT, sent.loginId());
        assertNotEquals(INDEX, sent.loginId(), "ABDM rejects a plaintext index, odd as that is");

        verify(abdmEncryptionService, times(1)).encrypt(eq(INDEX), eq(TOKEN));
    }

    /**
     * Every other request-OTP in this codebase opens the transaction and omits the field. This one quotes
     * back the transaction the search opened — without it, ABDM has no list to index into.
     */
    @Test
    void shouldCarryTheSearchesTransactionOnTheRequestUnlikeEveryOtherRequestOtp() throws Exception {

        abdmFindAbhaGateway.requestChallenge(TOKEN, challengeRequest(FindAbhaAuthMethod.MOBILE_OTP));

        AbdmSendOtpRequest sent = (AbdmSendOtpRequest) captureAbdmRequest();

        assertEquals(SEARCH_TXN_ID, sent.txnId());

        String json = objectMapper.writeValueAsString(sent);
        assertTrue(json.contains("\"txnId\":"), "the txnId must be present, but was: " + json);
    }

    @Test
    void shouldSearchWithAnEncryptedMobileUnderTheSearchAbhaScopeAlone() {

        FindAbhaSearchRequest request = new FindAbhaSearchRequest();
        request.setMobile(MOBILE);

        abdmFindAbhaGateway.search(TOKEN, request);

        AbdmAbhaSearchRequest sent = (AbdmAbhaSearchRequest) captureAbdmRequest();

        assertEquals(List.of("search-abha"), sent.scope(), "nothing is being proved yet, so nothing narrows it");
        assertEquals(CIPHERTEXT, sent.mobile());
        assertNotEquals(MOBILE, sent.mobile());

        verify(abdmClient).post(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.PROFILE_ABHA_SEARCH),
                any(),
                eq(AbdmTokens.session(TOKEN)),
                eq(JsonNode.class)
        );
    }

    /** The method decides the auth block, so a face capture cannot go out under a fingerprint's key. */
    @ParameterizedTest
    @EnumSource(FindAbhaAuthMethod.class)
    void shouldVerifyWithTheAuthBlockTheMethodDeclares(FindAbhaAuthMethod method) throws Exception {

        abdmFindAbhaGateway.verify(TOKEN, verifyRequest(method));

        AbdmLoginVerifyRequest sent = (AbdmLoginVerifyRequest) captureAbdmRequest();

        assertEquals(List.of(method.getAuthMethod()), sent.authData().authMethods());

        String json = objectMapper.writeValueAsString(sent);

        switch (method) {
            case MOBILE_OTP, AADHAAR_OTP -> {
                assertEquals(CIPHERTEXT, sent.authData().otp().otpValue());
                assertTrue(json.contains("\"otp\":"), json);
            }
            case FINGERPRINT -> {
                assertEquals(PID, sent.authData().bio().fingerPrintAuthPid());
                assertTrue(json.contains("\"fingerPrintAuthPid\":"), json);
                assertFalse(json.contains("faceAuthPid"), json);
                assertFalse(json.contains("irisAuthPid"), json);
            }
            case FACE -> {
                assertEquals(PID, sent.authData().face().faceAuthPid());
                assertTrue(json.contains("\"faceAuthPid\":"), json);
                assertFalse(json.contains("fingerPrintAuthPid"), json);
            }
            case IRIS -> {
                assertEquals(PID, sent.authData().iris().irisAuthPid());
                assertTrue(json.contains("\"irisAuthPid\":"), json);
                assertFalse(json.contains("\"Pid\""), "that is the enrolment iris's field name: " + json);
            }
        }
    }

    /** A device's PID is already encrypted and signed. Encrypting it again destroys it. */
    @ParameterizedTest
    @EnumSource(value = FindAbhaAuthMethod.class, names = {"FINGERPRINT", "FACE", "IRIS"})
    void shouldRelayBiometricPidsUntouched(FindAbhaAuthMethod method) {

        abdmFindAbhaGateway.verify(TOKEN, verifyRequest(method));

        verify(abdmEncryptionService, never()).encrypt(eq(PID), any());
    }

    private Object captureAbdmRequest() {

        verify(abdmClient).post(any(), any(), abdmRequestCaptor.capture(), any(), any());

        return abdmRequestCaptor.getValue();
    }

    private FindAbhaChallengeRequest challengeRequest(FindAbhaAuthMethod method) {

        FindAbhaChallengeRequest request = new FindAbhaChallengeRequest();
        request.setTxnId(SEARCH_TXN_ID);
        request.setIndex(INDEX);
        request.setAuthMethod(method);

        return request;
    }

    private FindAbhaVerifyRequest verifyRequest(FindAbhaAuthMethod method) {

        FindAbhaVerifyRequest request = new FindAbhaVerifyRequest();
        request.setTxnId(CHALLENGE_TXN_ID);
        request.setAuthMethod(method);

        if (method.isOtp()) {
            request.setOtp(OTP);
        } else {
            request.setPid(PID);
        }

        return request;
    }
}
