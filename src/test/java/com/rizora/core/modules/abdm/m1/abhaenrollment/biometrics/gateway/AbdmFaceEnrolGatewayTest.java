package com.rizora.core.modules.abdm.m1.abhaenrollment.biometrics.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.abhaenrollment.biometrics.dto.request.FaceEnrolRequest;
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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * A face enrolment is not a fingerprint enrolment with a different payload: ABDM names the auth
 * method after the trait ({@code face}, where a fingerprint is {@code bio}) and names the PID field
 * {@code rdPidData}. Both are asserted, because either wrong would be read as a malformed request of
 * the <em>other</em> kind rather than rejected as a face one.
 */
@ExtendWith(MockitoExtension.class)
class AbdmFaceEnrolGatewayTest {

    private static final String AADHAAR = "999999999999";
    private static final String RD_PID = "<PidData><Data type=\"X\">ZmFjZS1kZXZpY2Utc2lnbmVk</Data></PidData>";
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
    void shouldEncryptTheAadhaarNumberButNotTheDevicesPidBlock() {

        abdmBiometricEnrollmentGateway.enrolByFace(TOKEN, request(MOBILE));

        AbdmEnrolByAadhaarRequest.Face face = captureAbdmRequest().authData().face();

        assertEquals(CIPHERTEXT, face.aadhaar());
        assertNotEquals(AADHAAR, face.aadhaar());

        assertEquals(RD_PID, face.rdPidData());
        assertNotEquals(CIPHERTEXT, face.rdPidData());

        // Exactly one value was encrypted: the Aadhaar number, and nothing else.
        verify(abdmEncryptionService, times(1)).encrypt(eq(AADHAAR), eq(TOKEN));
    }

    /** "face", not "bio" — ABDM does not treat the two as the same auth method. */
    @Test
    void shouldDeclareTheAuthMethodAsFaceNotBio() {

        abdmBiometricEnrollmentGateway.enrolByFace(TOKEN, request(MOBILE));

        AbdmEnrolByAadhaarRequest sent = captureAbdmRequest();

        assertEquals(List.of("face"), sent.authData().authMethods());
        assertEquals("abha-enrollment", sent.consent().code());
    }

    /**
     * One record now serves three auth methods. The blocks the caller did not use must not appear at
     * all — an empty {@code bio} or {@code otp} key on a face enrolment would be read as a malformed
     * request of that other kind.
     */
    @Test
    void shouldSendTheFaceBlockAloneAndNoOtherAuthBlock() throws Exception {

        abdmBiometricEnrollmentGateway.enrolByFace(TOKEN, request(null));

        AbdmEnrolByAadhaarRequest sent = captureAbdmRequest();
        assertNull(sent.authData().otp());
        assertNull(sent.authData().bio());
        assertNull(sent.authData().face().mobile());

        String json = objectMapper.writeValueAsString(sent);

        assertTrue(json.contains("\"rdPidData\""), json);
        assertFalse(json.contains("\"bio\""), "bio should be absent, but was: " + json);
        assertFalse(json.contains("\"otp\""), "otp should be absent, but was: " + json);
        assertFalse(json.contains("fingerPrintAuthPid"), "wrong PID field name in: " + json);
        assertFalse(json.contains("mobile"), "an unset mobile should be absent, but was: " + json);
    }

    @Test
    void shouldPostToTheSameEnrolByAadhaarEndpointEveryEnrolmentUses() {

        abdmBiometricEnrollmentGateway.enrolByFace(TOKEN, request(MOBILE));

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

    private FaceEnrolRequest request(String mobile) {

        FaceEnrolRequest request = new FaceEnrolRequest();
        request.setAadhaarNumber(AADHAAR);
        request.setRdPidData(RD_PID);
        request.setMobile(mobile);

        return request;
    }
}
