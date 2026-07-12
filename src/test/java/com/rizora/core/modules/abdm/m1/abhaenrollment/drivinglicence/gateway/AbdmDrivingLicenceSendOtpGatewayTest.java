package com.rizora.core.modules.abdm.m1.abhaenrollment.drivinglicence.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.abhaenrollment.drivinglicence.dto.request.SendOtpRequest;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmSendOtpRequest;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * This lands on the very same ABDM endpoint as the Aadhaar flow's OTP, with a body that differs in
 * exactly two ways: {@code dl-flow} in the scope, and no {@code txnId} field at all. Both are
 * asserted, because getting either wrong produces a request ABDM accepts as a <em>different</em>
 * enrolment rather than one it rejects.
 */
@ExtendWith(MockitoExtension.class)
class AbdmDrivingLicenceSendOtpGatewayTest {

    private static final String MOBILE = "9876543210";
    private static final String CIPHERTEXT = "TgAbYm9ndXMtY2lwaGVydGV4dA==";
    private static final String TOKEN = "session-token";

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private AbdmClient abdmClient;

    @Mock
    private AbdmEncryptionService abdmEncryptionService;

    @InjectMocks
    private AbdmDrivingLicenceEnrollmentGateway abdmDrivingLicenceEnrollmentGateway;

    @Captor
    private ArgumentCaptor<AbdmSendOtpRequest> abdmRequestCaptor;

    @BeforeEach
    void encryptionYieldsCiphertext() {
        when(abdmEncryptionService.encrypt(any(), any())).thenReturn(CIPHERTEXT);
    }

    @Test
    void shouldSendTheMobileNumberEncryptedAndNeverInPlaintext() {

        abdmDrivingLicenceEnrollmentGateway.sendOtp(TOKEN, request());

        AbdmSendOtpRequest sent = captureAbdmRequest();

        assertEquals(CIPHERTEXT, sent.loginId());
        assertNotEquals(MOBILE, sent.loginId());
    }

    /** Without dl-flow, ABDM reads the identical request as an Aadhaar enrolment. */
    @Test
    void shouldMarkTheEnrolmentAsDrivingLicenceWithTheDlFlowScope() {

        abdmDrivingLicenceEnrollmentGateway.sendOtp(TOKEN, request());

        AbdmSendOtpRequest sent = captureAbdmRequest();

        assertEquals(List.of("abha-enrol", "mobile-verify", "dl-flow"), sent.scope());
        assertEquals("mobile", sent.loginHint());
        assertEquals("abdm", sent.otpSystem());
    }

    /**
     * The Aadhaar flow's first OTP sends {@code "txnId": ""}; this one omits the key entirely, as
     * ABDM's own collection does. A stray empty string here is not the same request.
     */
    @Test
    void shouldOmitTheTxnIdKeyRatherThanSendItEmpty() throws Exception {

        abdmDrivingLicenceEnrollmentGateway.sendOtp(TOKEN, request());

        AbdmSendOtpRequest sent = captureAbdmRequest();
        assertNull(sent.txnId());

        String json = objectMapper.writeValueAsString(sent);
        assertFalse(json.contains("txnId"), "txnId should be absent from the JSON, but was: " + json);
    }

    @Test
    void shouldCallTheSameRequestOtpEndpointTheAadhaarFlowUses() {

        abdmDrivingLicenceEnrollmentGateway.sendOtp(TOKEN, request());

        verify(abdmClient).post(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.ENROLLMENT_REQUEST_OTP),
                any(),
                eq(AbdmTokens.session(TOKEN)),
                eq(JsonNode.class)
        );
    }

    private AbdmSendOtpRequest captureAbdmRequest() {

        verify(abdmClient).post(any(), any(), abdmRequestCaptor.capture(), any(), any());

        return abdmRequestCaptor.getValue();
    }

    private SendOtpRequest request() {

        SendOtpRequest request = new SendOtpRequest();
        request.setMobile(MOBILE);

        return request;
    }
}
