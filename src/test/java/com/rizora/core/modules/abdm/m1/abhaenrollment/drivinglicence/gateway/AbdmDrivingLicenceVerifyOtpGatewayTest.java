package com.rizora.core.modules.abdm.m1.abhaenrollment.drivinglicence.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.abhaenrollment.drivinglicence.dto.request.SendOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.drivinglicence.dto.request.VerifyOtpRequest;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmAuthByAbdmRequest;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmSendOtpRequest;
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
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * ABDM pairs the OTP answer with the OTP request by their scope, so the two must agree exactly —
 * {@code dl-flow} included. That is asserted here against the scope the send actually used, rather
 * than against a hardcoded list, so the two cannot drift apart unnoticed.
 */
@ExtendWith(MockitoExtension.class)
class AbdmDrivingLicenceVerifyOtpGatewayTest {

    private static final String OTP = "123456";
    private static final String MOBILE = "9876543210";
    private static final String CIPHERTEXT = "TgAbYm9ndXMtY2lwaGVydGV4dA==";
    private static final String TOKEN = "session-token";
    private static final String TXN_ID = "dl-txn-123";
    private static final String TIMESTAMP = "2026-07-12 12:00:00";

    @Mock
    private AbdmClient abdmClient;

    @Mock
    private AbdmEncryptionService abdmEncryptionService;

    @Mock
    private AbdmTimestampProvider abdmTimestampProvider;

    @InjectMocks
    private AbdmDrivingLicenceEnrollmentGateway abdmDrivingLicenceEnrollmentGateway;

    @Captor
    private ArgumentCaptor<Object> abdmRequestCaptor;

    @BeforeEach
    void stubCollaborators() {
        when(abdmEncryptionService.encrypt(any(), any())).thenReturn(CIPHERTEXT);
    }

    @Test
    void shouldSendTheOtpEncryptedAndStampTheRequestItself() {

        when(abdmTimestampProvider.now()).thenReturn(TIMESTAMP);

        abdmDrivingLicenceEnrollmentGateway.verifyOtp(TOKEN, verifyRequest());

        AbdmAuthByAbdmRequest.Otp otp = ((AbdmAuthByAbdmRequest) captureAbdmRequest()).authData().otp();

        assertEquals(CIPHERTEXT, otp.otpValue());
        assertNotEquals(OTP, otp.otpValue());
        assertEquals(TIMESTAMP, otp.timeStamp());
        assertEquals(TXN_ID, otp.txnId());
    }

    @Test
    void shouldCarryTheDlFlowScopeIntoTheAnswer() {

        when(abdmTimestampProvider.now()).thenReturn(TIMESTAMP);

        abdmDrivingLicenceEnrollmentGateway.verifyOtp(TOKEN, verifyRequest());

        AbdmAuthByAbdmRequest sent = (AbdmAuthByAbdmRequest) captureAbdmRequest();

        assertEquals(List.of("abha-enrol", "mobile-verify", "dl-flow"), sent.scope());
        assertEquals(List.of("otp"), sent.authData().authMethods());
    }

    /**
     * The scope on the answer must be the scope on the request. Asserted against each other rather
     * than against a hardcoded list, so changing one and forgetting the other fails here instead of
     * at ABDM, where it surfaces only as a transaction that cannot be found.
     */
    @Test
    void shouldAnswerUnderExactlyTheScopeTheOtpWasRequestedUnder() {

        when(abdmTimestampProvider.now()).thenReturn(TIMESTAMP);

        abdmDrivingLicenceEnrollmentGateway.sendOtp(TOKEN, sendRequest());
        abdmDrivingLicenceEnrollmentGateway.verifyOtp(TOKEN, verifyRequest());

        verify(abdmClient, times(2))
                .post(any(), any(), abdmRequestCaptor.capture(), any(), any());

        List<Object> bothCalls = abdmRequestCaptor.getAllValues();

        List<String> requestedUnder = ((AbdmSendOtpRequest) bothCalls.get(0)).scope();
        List<String> answeredUnder = ((AbdmAuthByAbdmRequest) bothCalls.get(1)).scope();

        assertEquals(requestedUnder, answeredUnder);
    }

    @Test
    void shouldCallTheAuthByAbdmEndpointNotTheRequestOtpOne() {

        when(abdmTimestampProvider.now()).thenReturn(TIMESTAMP);

        abdmDrivingLicenceEnrollmentGateway.verifyOtp(TOKEN, verifyRequest());

        verify(abdmClient).post(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.ENROLLMENT_AUTH_BY_ABDM),
                any(),
                eq(AbdmTokens.session(TOKEN)),
                eq(JsonNode.class)
        );
    }

    private Object captureAbdmRequest() {

        verify(abdmClient).post(any(), any(), abdmRequestCaptor.capture(), any(), any());

        return abdmRequestCaptor.getValue();
    }

    private VerifyOtpRequest verifyRequest() {

        VerifyOtpRequest request = new VerifyOtpRequest();
        request.setTxnId(TXN_ID);
        request.setOtp(OTP);

        return request;
    }

    private SendOtpRequest sendRequest() {

        SendOtpRequest request = new SendOtpRequest();
        request.setMobile(MOBILE);

        return request;
    }
}
