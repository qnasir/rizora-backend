package com.rizora.core.modules.abdm.m1.abhaenrollment.biometrics.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.abhaenrollment.biometrics.dto.request.IrisEnrolRequest;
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
 * ABDM spells the iris PID field {@code "Pid"} — capital P. Jackson would emit {@code "pid"} from the
 * Java component name, and ABDM would see the field as <em>missing</em> rather than misspelled, so
 * the rejection would say nothing about a case difference. The serialised JSON is asserted for that
 * reason; checking the record alone would pass while the wire was wrong.
 */
@ExtendWith(MockitoExtension.class)
class AbdmIrisEnrolGatewayTest {

    private static final String AADHAAR = "999999999999";
    private static final String IRIS_PID = "<PidData><Data type=\"X\">aXJpcy1kZXZpY2Utc2lnbmVk</Data></PidData>";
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

    /** The whole point of the {@code @JsonProperty}: the wire must say "Pid", not "pid". */
    @Test
    void shouldSerialiseThePidFieldWithAbdmsCapitalP() throws Exception {

        abdmBiometricEnrollmentGateway.enrolByIris(TOKEN, request(MOBILE));

        String json = objectMapper.writeValueAsString(captureAbdmRequest());

        assertTrue(json.contains("\"Pid\":"), "expected ABDM's capital-P spelling in: " + json);
        assertFalse(json.contains("\"pid\":"), "lowercase pid would be invisible to ABDM: " + json);
    }

    @Test
    void shouldEncryptTheAadhaarNumberButNotTheDevicesPidBlock() {

        abdmBiometricEnrollmentGateway.enrolByIris(TOKEN, request(MOBILE));

        AbdmEnrolByAadhaarRequest.Iris iris = captureAbdmRequest().authData().iris();

        assertEquals(CIPHERTEXT, iris.aadhaar());
        assertNotEquals(AADHAAR, iris.aadhaar());

        assertEquals(IRIS_PID, iris.pid());
        assertNotEquals(CIPHERTEXT, iris.pid());

        // Exactly one value was encrypted: the Aadhaar number, and nothing else.
        verify(abdmEncryptionService, times(1)).encrypt(eq(AADHAAR), eq(TOKEN));
    }

    @Test
    void shouldDeclareTheAuthMethodAsIris() {

        abdmBiometricEnrollmentGateway.enrolByIris(TOKEN, request(MOBILE));

        AbdmEnrolByAadhaarRequest sent = captureAbdmRequest();

        assertEquals(List.of("iris"), sent.authData().authMethods());
        assertEquals(MOBILE, sent.authData().iris().mobile());
        assertEquals("abha-enrollment", sent.consent().code());
    }

    /** One record now serves four auth methods; the three unused blocks must not appear at all. */
    @Test
    void shouldSendTheIrisBlockAloneAndNoOtherAuthBlock() throws Exception {

        abdmBiometricEnrollmentGateway.enrolByIris(TOKEN, request(null));

        AbdmEnrolByAadhaarRequest sent = captureAbdmRequest();
        assertNull(sent.authData().otp());
        assertNull(sent.authData().bio());
        assertNull(sent.authData().face());

        String json = objectMapper.writeValueAsString(sent);

        assertFalse(json.contains("\"otp\""), "otp should be absent, but was: " + json);
        assertFalse(json.contains("\"bio\""), "bio should be absent, but was: " + json);
        assertFalse(json.contains("\"face\""), "face should be absent, but was: " + json);
        assertFalse(json.contains("rdPidData"), "wrong PID field name in: " + json);
        assertFalse(json.contains("fingerPrintAuthPid"), "wrong PID field name in: " + json);
        assertFalse(json.contains("mobile"), "an unset mobile should be absent, but was: " + json);
    }

    @Test
    void shouldPostToTheSameEnrolByAadhaarEndpointEveryEnrolmentUses() {

        abdmBiometricEnrollmentGateway.enrolByIris(TOKEN, request(MOBILE));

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

    private IrisEnrolRequest request(String mobile) {

        IrisEnrolRequest request = new IrisEnrolRequest();
        request.setAadhaarNumber(AADHAAR);
        request.setIrisPid(IRIS_PID);
        request.setMobile(mobile);

        return request;
    }
}
