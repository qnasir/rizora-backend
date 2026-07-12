package com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmEnrolByAadhaarRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.request.CreateAbhaRequest;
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
 * ABDM's enrol body is deeply nested and every level of it has to be exactly right — a wrong
 * consent version or a plaintext OTP is a rejection. So the translation is asserted field by field,
 * and the serialised JSON is checked too, since a null mobile must vanish rather than be sent as null.
 */
@ExtendWith(MockitoExtension.class)
class AbdmAadhaarCreateAbhaGatewayTest {

    private static final String OTP = "123456";
    private static final String CIPHERTEXT = "TgAbYm9ndXMtY2lwaGVydGV4dA==";
    private static final String TOKEN = "session-token";
    private static final String TXN_ID = "txn-123";
    private static final String MOBILE = "9876543210";

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private AbdmClient abdmClient;

    @Mock
    private AbdmEncryptionService abdmEncryptionService;

    @InjectMocks
    private AbdmAadhaarEnrollmentGateway abdmAadhaarEnrollmentGateway;

    @Captor
    private ArgumentCaptor<AbdmEnrolByAadhaarRequest> abdmRequestCaptor;

    @BeforeEach
    void encryptionYieldsCiphertext() {
        when(abdmEncryptionService.encrypt(any(), any())).thenReturn(CIPHERTEXT);
    }

    @Test
    void shouldSendTheOtpEncryptedAndNeverInPlaintext() {

        abdmAadhaarEnrollmentGateway.createAbha(TOKEN, request(MOBILE));

        AbdmEnrolByAadhaarRequest.Otp otp = captureAbdmRequest().authData().otp();

        assertEquals(CIPHERTEXT, otp.otpValue());
        assertNotEquals(OTP, otp.otpValue());
    }

    @Test
    void shouldCarryTheTransactionAndMobileThrough() {

        abdmAadhaarEnrollmentGateway.createAbha(TOKEN, request(MOBILE));

        AbdmEnrolByAadhaarRequest.Otp otp = captureAbdmRequest().authData().otp();

        assertEquals(TXN_ID, otp.txnId());
        assertEquals(MOBILE, otp.mobile());
    }

    @Test
    void shouldFillInTheAuthMethodAndConsentAbdmExpects() {

        abdmAadhaarEnrollmentGateway.createAbha(TOKEN, request(MOBILE));

        AbdmEnrolByAadhaarRequest sent = captureAbdmRequest();

        assertEquals(List.of("otp"), sent.authData().authMethods());
        assertEquals("abha-enrollment", sent.consent().code());
        assertEquals("1.4", sent.consent().version());
    }

    /** ABDM must not see {@code "mobile": null} — the field has to be absent for the fallback to work. */
    @Test
    void shouldOmitTheMobileEntirelyWhenTheCallerDidNotGiveOne() throws Exception {

        abdmAadhaarEnrollmentGateway.createAbha(TOKEN, request(null));

        AbdmEnrolByAadhaarRequest sent = captureAbdmRequest();
        assertNull(sent.authData().otp().mobile());

        String json = objectMapper.writeValueAsString(sent);
        assertFalse(json.contains("mobile"), "mobile should be absent from the JSON, but was: " + json);
    }

    @Test
    void shouldCallTheEnrolByAadhaarEndpointOnTheAbhaHostWithTheCallersToken() {

        abdmAadhaarEnrollmentGateway.createAbha(TOKEN, request(MOBILE));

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

    private CreateAbhaRequest request(String mobile) {

        CreateAbhaRequest request = new CreateAbhaRequest();
        request.setTxnId(TXN_ID);
        request.setOtp(OTP);
        request.setMobile(mobile);

        return request;
    }
}
