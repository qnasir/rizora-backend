package com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmSendOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.request.SendMobileOtpRequest;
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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The mobile OTP reuses ABDM's request/otp endpoint, so the only thing separating it from the
 * Aadhaar OTP is the scope and the loginHint/otpSystem pair. Every one of those is asserted:
 * a mobile hint under an aadhaar otpSystem, or a scope missing mobile-verify, is a rejection.
 */
@ExtendWith(MockitoExtension.class)
class AbdmMobileOtpGatewayTest {

    private static final String MOBILE = "9876543210";
    private static final String CIPHERTEXT = "TgAbYm9ndXMtY2lwaGVydGV4dA==";
    private static final String TOKEN = "session-token";
    private static final String TXN_ID = "txn-123";

    @Mock
    private AbdmClient abdmClient;

    @Mock
    private AbdmEncryptionService abdmEncryptionService;

    @InjectMocks
    private AbdmAadhaarEnrollmentGateway abdmAadhaarEnrollmentGateway;

    @Captor
    private ArgumentCaptor<AbdmSendOtpRequest> abdmRequestCaptor;

    @BeforeEach
    void encryptionYieldsCiphertext() {
        when(abdmEncryptionService.encrypt(any(), any())).thenReturn(CIPHERTEXT);
    }

    @Test
    void shouldSendTheMobileNumberEncryptedAndNeverInPlaintext() {

        abdmAadhaarEnrollmentGateway.sendMobileOtp(TOKEN, request());

        AbdmSendOtpRequest sent = captureAbdmRequest();

        assertEquals(CIPHERTEXT, sent.loginId());
        assertNotEquals(MOBILE, sent.loginId());
    }

    /** A mobile OTP comes from ABDM's own sender, not UIDAI — pairing it with "aadhaar" fails. */
    @Test
    void shouldPairAMobileLoginHintWithAbdmsOwnOtpSystem() {

        abdmAadhaarEnrollmentGateway.sendMobileOtp(TOKEN, request());

        AbdmSendOtpRequest sent = captureAbdmRequest();

        assertEquals("mobile", sent.loginHint());
        assertEquals("abdm", sent.otpSystem());
    }

    /** mobile-verify narrows the enrolment scope; ABDM expects both, in this order. */
    @Test
    void shouldNarrowTheEnrolmentScopeWithMobileVerify() {

        abdmAadhaarEnrollmentGateway.sendMobileOtp(TOKEN, request());

        assertEquals(List.of("abha-enrol", "mobile-verify"), captureAbdmRequest().scope());
    }

    @Test
    void shouldCarryTheEnrolmentTransactionThrough() {

        abdmAadhaarEnrollmentGateway.sendMobileOtp(TOKEN, request());

        assertEquals(TXN_ID, captureAbdmRequest().txnId());
    }

    @Test
    void shouldCallTheSameRequestOtpEndpointOnTheAbhaHost() {

        abdmAadhaarEnrollmentGateway.sendMobileOtp(TOKEN, request());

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

    private SendMobileOtpRequest request() {

        SendMobileOtpRequest request = new SendMobileOtpRequest();
        request.setTxnId(TXN_ID);
        request.setMobile(MOBILE);

        return request;
    }
}
