package com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.AbhaNumberLoginMethod;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.biometrics.face.dto.request.FaceLoginRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.biometrics.fingerprint.dto.request.FingerprintLoginRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.biometrics.iris.dto.request.IrisLoginRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.dto.request.AbhaNumberRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.dto.request.VerifyOtpRequest;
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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * One gateway serves every way of proving an ABHA number, so what is asserted here is mostly that the
 * methods stay <em>different where they should be and identical where they must be</em>. Both send the
 * same login hint; only the scope and the OTP system separate them; and each method's verify half runs
 * under precisely the scope its own send half used.
 */
@ExtendWith(MockitoExtension.class)
class AbdmAbhaNumberLoginGatewayTest {

    private static final String ABHA_NUMBER_HYPHENATED = "91-1234-1234-1234";
    private static final String ABHA_NUMBER_PLAIN = "91123412341234";
    private static final String TXN_ID = "9e0f4a1c-txn";
    private static final String FACE_PID = "<PidData><Data type=\"X\">ZmFjZS1kZXZpY2Utc2lnbmVk</Data></PidData>";
    private static final String FINGERPRINT_PID = "<PidData><Data type=\"X\">ZnAtZGV2aWNlLXNpZ25lZA==</Data></PidData>";
    private static final String IRIS_PID = "<PidData><Data type=\"X\">aXJpcy1kZXZpY2Utc2lnbmVk</Data></PidData>";
    private static final String OTP = "123456";
    private static final String CIPHERTEXT = "TgAbYm9ndXMtY2lwaGVydGV4dA==";
    private static final String TOKEN = "session-token";

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private AbdmClient abdmClient;

    @Mock
    private AbdmEncryptionService abdmEncryptionService;

    @InjectMocks
    private AbdmAbhaNumberLoginGateway abdmAbhaNumberLoginGateway;

    @Captor
    private ArgumentCaptor<Object> abdmRequestCaptor;

    @Captor
    private ArgumentCaptor<String> plaintextCaptor;

    @BeforeEach
    void encryptionYieldsCiphertext() {
        // Lenient: the face flow's closing call encrypts nothing at all, by design.
        lenient().when(abdmEncryptionService.encrypt(any(), any())).thenReturn(CIPHERTEXT);
    }

    /**
     * The trap this whole package is shaped around. Both methods identify the citizen the same way —
     * {@code loginHint: "abha-number"} — and differ only in who sends the OTP. Deriving one from the
     * other, as the enrolment flows can, would send the wrong OTP system on one of the two.
     */
    @Test
    void shouldSendTheSameLoginHintButADifferentOtpSystemPerMethod() {

        abdmAbhaNumberLoginGateway.requestLogin(TOKEN, AbhaNumberLoginMethod.AADHAAR_OTP, sendRequest(ABHA_NUMBER_PLAIN));
        abdmAbhaNumberLoginGateway.requestLogin(TOKEN, AbhaNumberLoginMethod.MOBILE_OTP, sendRequest(ABHA_NUMBER_PLAIN));

        verify(abdmClient, times(2)).post(any(), any(), abdmRequestCaptor.capture(), any(), any());

        AbdmSendOtpRequest viaAadhaar = (AbdmSendOtpRequest) abdmRequestCaptor.getAllValues().get(0);
        AbdmSendOtpRequest viaMobile = (AbdmSendOtpRequest) abdmRequestCaptor.getAllValues().get(1);

        assertEquals("abha-number", viaAadhaar.loginHint());
        assertEquals("abha-number", viaMobile.loginHint(), "both methods identify by the ABHA number");

        assertEquals("aadhaar", viaAadhaar.otpSystem(), "UIDAI sends this one");
        assertEquals("abdm", viaMobile.otpSystem(), "ABDM sends this one");

        assertEquals(List.of("abha-login", "aadhaar-verify"), viaAadhaar.scope());
        assertEquals(List.of("abha-login", "mobile-verify"), viaMobile.scope());
    }

    /**
     * Enrolment and verification each have their own request-OTP path, and the bodies are similar
     * enough that posting to the wrong one is a plausible-looking call that verifies nobody.
     */
    @Test
    void shouldPostToTheLoginEndpointAndNotTheEnrolmentOne() {

        abdmAbhaNumberLoginGateway.requestLogin(TOKEN, AbhaNumberLoginMethod.MOBILE_OTP, sendRequest(ABHA_NUMBER_PLAIN));

        verify(abdmClient).post(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.PROFILE_LOGIN_REQUEST_OTP),
                any(),
                eq(AbdmTokens.session(TOKEN)),
                eq(JsonNode.class)
        );

        assertNotEquals(
                AbdmEndpoints.Abha.ENROLLMENT_REQUEST_OTP,
                AbdmEndpoints.Abha.PROFILE_LOGIN_REQUEST_OTP,
                "verification must not share enrolment's request-otp path"
        );
    }

    /**
     * The one that would bite in production. ABDM matches the two halves of a transaction on the scope,
     * and a mismatch is not reported as a scope problem — the OTP simply does not verify, and the bug
     * reads as a bad OTP. Run for every method, so a new one cannot be added without this holding.
     */
    @ParameterizedTest
    @EnumSource(AbhaNumberLoginMethod.class)
    void shouldVerifyUnderExactlyTheScopeItsOwnOtpWasSentUnder(AbhaNumberLoginMethod method) {

        abdmAbhaNumberLoginGateway.requestLogin(TOKEN, method, sendRequest(ABHA_NUMBER_PLAIN));
        closeLoginFor(method);

        verify(abdmClient, times(2)).post(any(), any(), abdmRequestCaptor.capture(), any(), any());

        List<String> scopeOnSend = ((AbdmSendOtpRequest) abdmRequestCaptor.getAllValues().get(0)).scope();
        List<String> scopeOnVerify = ((AbdmLoginVerifyRequest) abdmRequestCaptor.getAllValues().get(1)).scope();

        assertEquals(scopeOnSend, scopeOnVerify, "the two halves of " + method + " must agree on the scope");
        assertEquals(method.getScope(), scopeOnVerify);
    }

    /**
     * The auth block sent must be the one the method declares. A face login closed with an OTP block —
     * or the reverse — would be a body ABDM cannot read, and the enum is what keeps the two aligned.
     */
    @ParameterizedTest
    @EnumSource(AbhaNumberLoginMethod.class)
    void shouldCloseWithTheAuthMethodTheLoginMethodDeclares(AbhaNumberLoginMethod method) {

        closeLoginFor(method);

        AbdmLoginVerifyRequest sent = (AbdmLoginVerifyRequest) captureAbdmRequest();

        assertEquals(List.of(method.getAuthMethod()), sent.authData().authMethods());
    }

    @ParameterizedTest
    @EnumSource(AbhaNumberLoginMethod.class)
    void shouldPostTheVerifyToTheLoginVerifyEndpoint(AbhaNumberLoginMethod method) {

        closeLoginFor(method);

        verify(abdmClient).post(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.PROFILE_LOGIN_VERIFY),
                any(),
                eq(AbdmTokens.session(TOKEN)),
                eq(JsonNode.class)
        );

        assertNotEquals(
                AbdmEndpoints.Abha.ENROLLMENT_AUTH_BY_ABDM,
                AbdmEndpoints.Abha.PROFILE_LOGIN_VERIFY,
                "a verification must not be closed on the enrolment's auth endpoint"
        );
    }

    @Test
    void shouldEncryptTheOtpAndQuoteTheTransactionBack() {

        abdmAbhaNumberLoginGateway.verifyOtp(TOKEN, AbhaNumberLoginMethod.MOBILE_OTP, verifyRequest());

        AbdmLoginVerifyRequest sent = (AbdmLoginVerifyRequest) captureAbdmRequest();

        assertEquals(List.of("otp"), sent.authData().authMethods());
        assertEquals(TXN_ID, sent.authData().otp().txnId());
        assertEquals(CIPHERTEXT, sent.authData().otp().otpValue());
        assertNotEquals(OTP, sent.authData().otp().otpValue());

        verify(abdmEncryptionService, times(1)).encrypt(eq(OTP), eq(TOKEN));
    }

    /**
     * The enrolment's {@code auth/byAbdm} body puts a {@code timeStamp} inside the OTP block. This one
     * does not. Reusing that record here would have sent ABDM a field it never asked for.
     */
    @Test
    void shouldNotCarryTheTimestampTheEnrolmentVerifyBodyHas() throws Exception {

        abdmAbhaNumberLoginGateway.verifyOtp(TOKEN, AbhaNumberLoginMethod.AADHAAR_OTP, verifyRequest());

        String json = objectMapper.writeValueAsString(captureAbdmRequest());

        assertFalse(json.contains("timeStamp"), "login/verify takes no timeStamp, but sent: " + json);
    }

    /**
     * Hyphens are how a citizen sees the number on their card, so we accept them — but the value is
     * encrypted before ABDM sees it, so a stray hyphen inside the ciphertext is invisible to them and
     * comes back as "no such ABHA". Both forms must reach ABDM as the same 14 digits.
     */
    @Test
    void shouldStripTheHyphensBeforeEncrypting() {

        abdmAbhaNumberLoginGateway.requestLogin(TOKEN, AbhaNumberLoginMethod.AADHAAR_OTP, sendRequest(ABHA_NUMBER_HYPHENATED));
        abdmAbhaNumberLoginGateway.requestLogin(TOKEN, AbhaNumberLoginMethod.AADHAAR_OTP, sendRequest(ABHA_NUMBER_PLAIN));

        verify(abdmEncryptionService, times(2)).encrypt(plaintextCaptor.capture(), eq(TOKEN));

        assertEquals(
                List.of(ABHA_NUMBER_PLAIN, ABHA_NUMBER_PLAIN),
                plaintextCaptor.getAllValues(),
                "the hyphenated and plain forms must encrypt to the same plaintext"
        );
    }

    @Test
    void shouldEncryptTheAbhaNumberAndOmitTheTxnIdWhenOpeningTheTransaction() throws Exception {

        abdmAbhaNumberLoginGateway.requestLogin(TOKEN, AbhaNumberLoginMethod.MOBILE_OTP, sendRequest(ABHA_NUMBER_PLAIN));

        AbdmSendOtpRequest sent = (AbdmSendOtpRequest) captureAbdmRequest();

        assertEquals(CIPHERTEXT, sent.loginId());
        assertNotEquals(ABHA_NUMBER_PLAIN, sent.loginId());

        String json = objectMapper.writeValueAsString(sent);
        assertFalse(json.contains("txnId"), "txnId should be absent, but was: " + json);
    }

    /**
     * The face capture is the device's own signed block. Encrypting it again would destroy it, and
     * ABDM's rejection would not say so — so the closing call must encrypt nothing at all.
     */
    @Test
    void shouldRelayTheFacePidUntouchedAndEncryptNothing() {

        abdmAbhaNumberLoginGateway.verifyFace(TOKEN, AbhaNumberLoginMethod.FACE, faceRequest());

        AbdmLoginVerifyRequest.Face face =
                ((AbdmLoginVerifyRequest) captureAbdmRequest()).authData().face();

        assertEquals(FACE_PID, face.faceAuthPid());
        assertNotEquals(CIPHERTEXT, face.faceAuthPid());
        assertEquals(TXN_ID, face.txnId());

        verifyNoInteractions(abdmEncryptionService);
    }

    /**
     * The trap. The enrolment's face call names this same capture {@code rdPidData}; the login names it
     * {@code faceAuthPid}. Sending the enrolment's key here means ABDM sees no PID at all.
     */
    @Test
    void shouldSerialiseTheFacePidUnderTheLoginsFieldNameNotTheEnrolments() throws Exception {

        abdmAbhaNumberLoginGateway.verifyFace(TOKEN, AbhaNumberLoginMethod.FACE, faceRequest());

        String json = objectMapper.writeValueAsString(captureAbdmRequest());

        assertTrue(json.contains("\"faceAuthPid\":"), "expected the login's PID field in: " + json);
        assertFalse(json.contains("rdPidData"), "that is the enrolment's field name: " + json);
        assertFalse(json.contains("\"otp\""), "the otp block should be absent, but was: " + json);
        assertFalse(json.contains("\"password\""), "the password block should be absent, but was: " + json);
    }

    /**
     * The fingerprint's PID block, like the face's, is the device's own signed capture. Nothing about
     * the closing call may be encrypted.
     */
    @Test
    void shouldRelayTheFingerprintPidUntouchedAndEncryptNothing() {

        abdmAbhaNumberLoginGateway.verifyFingerprint(
                TOKEN, AbhaNumberLoginMethod.FINGERPRINT, fingerprintRequest());

        AbdmLoginVerifyRequest.Bio bio =
                ((AbdmLoginVerifyRequest) captureAbdmRequest()).authData().bio();

        assertEquals(FINGERPRINT_PID, bio.fingerPrintAuthPid());
        assertNotEquals(CIPHERTEXT, bio.fingerPrintAuthPid());
        assertEquals(TXN_ID, bio.txnId());

        verifyNoInteractions(abdmEncryptionService);
    }

    /**
     * Four PID field names now exist across these flows and none is derivable from another. This pins
     * the fingerprint login's, and proves the neighbouring blocks stay out of the body.
     */
    @Test
    void shouldSerialiseTheFingerprintPidUnderItsOwnFieldNameAndNoOther() throws Exception {

        abdmAbhaNumberLoginGateway.verifyFingerprint(
                TOKEN, AbhaNumberLoginMethod.FINGERPRINT, fingerprintRequest());

        String json = objectMapper.writeValueAsString(captureAbdmRequest());

        assertTrue(json.contains("\"fingerPrintAuthPid\":"), "expected the fingerprint PID field in: " + json);
        assertFalse(json.contains("faceAuthPid"), "that is the face login's field name: " + json);
        assertFalse(json.contains("rdPidData"), "that is the enrolment face's field name: " + json);
        assertFalse(json.contains("\"otp\""), "the otp block should be absent, but was: " + json);
        assertFalse(json.contains("\"face\""), "the face block should be absent, but was: " + json);
        assertFalse(json.contains("\"password\""), "the password block should be absent, but was: " + json);
    }

    /**
     * The iris PID, like the other two biometrics, is the device's own signed capture. Nothing about the
     * closing call may be encrypted.
     */
    @Test
    void shouldRelayTheIrisPidUntouchedAndEncryptNothing() {

        abdmAbhaNumberLoginGateway.verifyIris(TOKEN, AbhaNumberLoginMethod.IRIS, irisRequest());

        AbdmLoginVerifyRequest.Iris iris =
                ((AbdmLoginVerifyRequest) captureAbdmRequest()).authData().iris();

        assertEquals(IRIS_PID, iris.irisAuthPid());
        assertNotEquals(CIPHERTEXT, iris.irisAuthPid());
        assertEquals(TXN_ID, iris.txnId());

        verifyNoInteractions(abdmEncryptionService);
    }

    /**
     * Five PID field names now exist across the enrolment and login flows, and no two of them follow the
     * same rule. This pins the iris login's — and in particular that it is <em>not</em> the enrolment's
     * capital-P {@code "Pid"}, which a shared record would have emitted.
     */
    @Test
    void shouldSerialiseTheIrisPidUnderItsOwnFieldNameAndNotTheEnrolmentsCapitalP() throws Exception {

        abdmAbhaNumberLoginGateway.verifyIris(TOKEN, AbhaNumberLoginMethod.IRIS, irisRequest());

        String json = objectMapper.writeValueAsString(captureAbdmRequest());

        assertTrue(json.contains("\"irisAuthPid\":"), "expected the iris login's PID field in: " + json);
        assertFalse(json.contains("\"Pid\""), "that is the enrolment iris's field name: " + json);
        assertFalse(json.contains("faceAuthPid"), "that is the face login's field name: " + json);
        assertFalse(json.contains("fingerPrintAuthPid"), "that is the fingerprint's field name: " + json);
    }

    /**
     * ABDM's own published sample for this flow sends {@code authMethods: ["iris"]} wrapped around a
     * block named {@code "face"} — a body no server can read. A caller copying their documentation would
     * inherit it. Ours cannot express it: the factory pairs the method with its block.
     */
    @Test
    void shouldNotSendTheIrisPidInsideAFaceBlockAsAbdmsOwnSampleDoes() throws Exception {

        abdmAbhaNumberLoginGateway.verifyIris(TOKEN, AbhaNumberLoginMethod.IRIS, irisRequest());

        AbdmLoginVerifyRequest sent = (AbdmLoginVerifyRequest) captureAbdmRequest();

        assertEquals(List.of("iris"), sent.authData().authMethods());
        assertNull(sent.authData().face(), "the iris capture must not travel in a face block");

        String json = objectMapper.writeValueAsString(sent);
        assertTrue(json.contains("\"iris\":"), "expected an iris block in: " + json);
        assertFalse(json.contains("\"face\""), "the face block should be absent, but was: " + json);
    }

    /** Closes the login the way this particular method actually closes. */
    private void closeLoginFor(AbhaNumberLoginMethod method) {

        switch (method) {
            case FACE -> abdmAbhaNumberLoginGateway.verifyFace(TOKEN, method, faceRequest());
            case FINGERPRINT ->
                    abdmAbhaNumberLoginGateway.verifyFingerprint(TOKEN, method, fingerprintRequest());
            case IRIS -> abdmAbhaNumberLoginGateway.verifyIris(TOKEN, method, irisRequest());
            case AADHAAR_OTP, MOBILE_OTP ->
                    abdmAbhaNumberLoginGateway.verifyOtp(TOKEN, method, verifyRequest());
        }
    }

    private IrisLoginRequest irisRequest() {

        IrisLoginRequest request = new IrisLoginRequest();
        request.setTxnId(TXN_ID);
        request.setIrisAuthPid(IRIS_PID);

        return request;
    }

    private FingerprintLoginRequest fingerprintRequest() {

        FingerprintLoginRequest request = new FingerprintLoginRequest();
        request.setTxnId(TXN_ID);
        request.setFingerPrintAuthPid(FINGERPRINT_PID);

        return request;
    }

    private Object captureAbdmRequest() {

        verify(abdmClient).post(any(), any(), abdmRequestCaptor.capture(), any(), any());

        return abdmRequestCaptor.getValue();
    }

    private FaceLoginRequest faceRequest() {

        FaceLoginRequest request = new FaceLoginRequest();
        request.setTxnId(TXN_ID);
        request.setFaceAuthPid(FACE_PID);

        return request;
    }

    private AbhaNumberRequest sendRequest(String abhaNumber) {

        AbhaNumberRequest request = new AbhaNumberRequest();
        request.setAbhaNumber(abhaNumber);

        return request;
    }

    private VerifyOtpRequest verifyRequest() {

        VerifyOtpRequest request = new VerifyOtpRequest();
        request.setTxnId(TXN_ID);
        request.setOtp(OTP);

        return request;
    }
}
