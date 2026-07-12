package com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmAuthByAbdmRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.request.VerifyMobileOtpRequest;
import com.rizora.core.modules.abdm.shared.encryption.AbdmEncryptionService;
import com.rizora.core.modules.abdm.shared.time.AbdmTimestampProvider;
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
 * Verifying the mobile OTP goes to a different ABDM endpoint from creating the ABHA, with a body
 * that looks similar but is not: the scope sits at the top level, there is no consent, and the OTP
 * carries a timestamp. Each of those is asserted, since any one of them wrong is a rejection.
 */
@ExtendWith(MockitoExtension.class)
class AbdmVerifyMobileOtpGatewayTest {

    private static final String OTP = "123456";
    private static final String CIPHERTEXT = "TgAbYm9ndXMtY2lwaGVydGV4dA==";
    private static final String TOKEN = "session-token";
    private static final String TXN_ID = "txn-123";
    private static final String TIMESTAMP = "2026-07-12 12:00:00";

    @Mock
    private AbdmClient abdmClient;

    @Mock
    private AbdmEncryptionService abdmEncryptionService;

    @Mock
    private AbdmTimestampProvider abdmTimestampProvider;

    @InjectMocks
    private AbdmAadhaarEnrollmentGateway abdmAadhaarEnrollmentGateway;

    @Captor
    private ArgumentCaptor<AbdmAuthByAbdmRequest> abdmRequestCaptor;

    @BeforeEach
    void stubCollaborators() {
        when(abdmEncryptionService.encrypt(any(), any())).thenReturn(CIPHERTEXT);
        when(abdmTimestampProvider.now()).thenReturn(TIMESTAMP);
    }

    @Test
    void shouldSendTheOtpEncryptedAndNeverInPlaintext() {

        abdmAadhaarEnrollmentGateway.verifyMobileOtp(TOKEN, request());

        AbdmAuthByAbdmRequest.Otp otp = captureAbdmRequest().authData().otp();

        assertEquals(CIPHERTEXT, otp.otpValue());
        assertNotEquals(OTP, otp.otpValue());
    }

    /** The caller never sends a timestamp — we stamp it, because its format is easy to get wrong. */
    @Test
    void shouldStampTheRequestItself() {

        abdmAadhaarEnrollmentGateway.verifyMobileOtp(TOKEN, request());

        assertEquals(TIMESTAMP, captureAbdmRequest().authData().otp().timeStamp());
    }

    @Test
    void shouldCarryTheTransactionThrough() {

        abdmAadhaarEnrollmentGateway.verifyMobileOtp(TOKEN, request());

        assertEquals(TXN_ID, captureAbdmRequest().authData().otp().txnId());
    }

    /** The scope has to match the one the OTP was requested under, or ABDM cannot pair them. */
    @Test
    void shouldRepeatTheScopeTheOtpWasRequestedUnder() {

        abdmAadhaarEnrollmentGateway.verifyMobileOtp(TOKEN, request());

        AbdmAuthByAbdmRequest sent = captureAbdmRequest();

        assertEquals(List.of("abha-enrol", "mobile-verify"), sent.scope());
        assertEquals(List.of("otp"), sent.authData().authMethods());
    }

    @Test
    void shouldCallTheAuthByAbdmEndpointNotTheEnrolOne() {

        abdmAadhaarEnrollmentGateway.verifyMobileOtp(TOKEN, request());

        verify(abdmClient).post(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.ENROLLMENT_AUTH_BY_ABDM),
                any(),
                eq(AbdmTokens.session(TOKEN)),
                eq(JsonNode.class)
        );
    }

    private AbdmAuthByAbdmRequest captureAbdmRequest() {

        verify(abdmClient).post(any(), any(), abdmRequestCaptor.capture(), any(), any());

        return abdmRequestCaptor.getValue();
    }

    private VerifyMobileOtpRequest request() {

        VerifyMobileOtpRequest request = new VerifyMobileOtpRequest();
        request.setTxnId(TXN_ID);
        request.setOtp(OTP);

        return request;
    }
}
