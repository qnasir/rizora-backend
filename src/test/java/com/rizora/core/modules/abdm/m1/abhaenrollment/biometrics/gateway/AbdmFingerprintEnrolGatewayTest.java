package com.rizora.core.modules.abdm.m1.abhaenrollment.biometrics.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.abhaenrollment.biometrics.dto.request.FingerprintEnrolRequest;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmEnrolByAadhaarRequest;
import com.rizora.core.modules.abdm.shared.encryption.AbdmEncryptionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Two values go out here and only one of them is ours to encrypt. The Aadhaar number must be
 * encrypted; the PID block must not, because the device already encrypted and signed it — running it
 * through RSA again would produce something UIDAI cannot read, and ABDM's rejection would not say why.
 */
@ExtendWith(MockitoExtension.class)
class AbdmFingerprintEnrolGatewayTest {

    private static final String AADHAAR = "999999999999";
    private static final String PID = "<PidData><Data type=\"X\">ZGV2aWNlLXNpZ25lZC1ibG9i</Data></PidData>";
    private static final String CIPHERTEXT = "TgAbYm9ndXMtY2lwaGVydGV4dA==";
    private static final String TOKEN = "session-token";
    private static final String MOBILE = "9876543210";

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private AbdmClient abdmClient;

    @Mock
    private AbdmEncryptionService abdmEncryptionService;

    @InjectMocks
    private AbdmBiometricEnrollmentGateway abdmBiometricEnrollmentGateway;

    @Captor
    private ArgumentCaptor<AbdmEnrolByAadhaarRequest> abdmRequestCaptor;

    @BeforeEach
    void encryptionYieldsCiphertext() {
        when(abdmEncryptionService.encrypt(any(), any())).thenReturn(CIPHERTEXT);
    }

    @Test
    void shouldEncryptTheAadhaarNumber() {

        abdmBiometricEnrollmentGateway.enrolByFingerprint(TOKEN, request(MOBILE));

        AbdmEnrolByAadhaarRequest.Bio bio = captureAbdmRequest().authData().bio();

        assertEquals(CIPHERTEXT, bio.aadhaar());
        assertNotEquals(AADHAAR, bio.aadhaar());
    }

    /**
     * The device already signed this. Encrypting it again is the mistake this guards — and it is a
     * tempting one, since every other sensitive value in the codebase goes through the encryptor.
     */
    @Test
    void shouldRelayTheDevicesPidBlockUntouchedAndEncryptNothingElse() {

        abdmBiometricEnrollmentGateway.enrolByFingerprint(TOKEN, request(MOBILE));

        AbdmEnrolByAadhaarRequest.Bio bio = captureAbdmRequest().authData().bio();

        assertEquals(PID, bio.fingerPrintAuthPid());
        assertNotEquals(CIPHERTEXT, bio.fingerPrintAuthPid());

        // Exactly one value was encrypted: the Aadhaar number, and nothing else.
        verify(abdmEncryptionService, times(1)).encrypt(eq(AADHAAR), eq(TOKEN));
    }

    @Test
    void shouldDeclareTheAuthMethodAsBioAndCarryTheMobileInPlaintext() {

        abdmBiometricEnrollmentGateway.enrolByFingerprint(TOKEN, request(MOBILE));

        AbdmEnrolByAadhaarRequest sent = captureAbdmRequest();

        assertEquals(List.of("bio"), sent.authData().authMethods());
        assertEquals(MOBILE, sent.authData().bio().mobile());
        assertEquals("abha-enrollment", sent.consent().code());
        assertEquals("1.4", sent.consent().version());
    }

    /**
     * A biometric enrolment has no OTP. ABDM must not see an {@code otp} key at all — the same body
     * type serves both flows, so an empty block leaking in would look like a malformed OTP enrolment.
     */
    @Test
    void shouldNotSendAnOtpBlockOnABiometricEnrolment() throws Exception {

        abdmBiometricEnrollmentGateway.enrolByFingerprint(TOKEN, request(null));

        AbdmEnrolByAadhaarRequest sent = captureAbdmRequest();
        assertNull(sent.authData().otp());
        assertNull(sent.authData().bio().mobile());

        String json = objectMapper.writeValueAsString(sent);

        assertFalse(json.contains("\"otp\""), "otp should be absent, but was: " + json);
        assertFalse(json.contains("txnId"), "txnId should be absent, but was: " + json);
        assertFalse(json.contains("mobile"), "an unset mobile should be absent, but was: " + json);
    }

    @Test
    void shouldPostToTheSameEnrolByAadhaarEndpointTheOtpFlowUses() {

        abdmBiometricEnrollmentGateway.enrolByFingerprint(TOKEN, request(MOBILE));

        verify(abdmClient).post(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.ENROLLMENT_ENROL_BY_AADHAAR),
                any(),
                eq(AbdmTokens.session(TOKEN)),
                eq(JsonNode.class)
        );
    }

    private AbdmEnrolByAadhaarRequest captureAbdmRequest() {

        verify(abdmClient).post(any(), any(), abdmRequestCaptor.capture(), any(), any());

        return abdmRequestCaptor.getValue();
    }

    private FingerprintEnrolRequest request(String mobile) {

        FingerprintEnrolRequest request = new FingerprintEnrolRequest();
        request.setAadhaarNumber(AADHAAR);
        request.setFingerPrintAuthPid(PID);
        request.setMobile(mobile);

        return request;
    }
}
