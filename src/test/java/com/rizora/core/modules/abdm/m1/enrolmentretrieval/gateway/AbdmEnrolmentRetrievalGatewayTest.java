package com.rizora.core.modules.abdm.m1.enrolmentretrieval.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.dto.request.VerifyOtpRequest;
import com.rizora.core.modules.abdm.m1.enrolmentretrieval.dto.request.RetrieveEnrolmentOtpRequest;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmLoginVerifyRequest;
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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * This flow and the mobile login are the same two ABDM calls, and one word apart. The word is the whole
 * feature, and leaving it out does not fail — it quietly logs the citizen in instead. So that is what
 * these tests are about, and very little else.
 */
@ExtendWith(MockitoExtension.class)
class AbdmEnrolmentRetrievalGatewayTest {

    private static final String SESSION_TOKEN = "session-token";
    private static final String MOBILE = "9876543210";
    private static final String TXN_ID = "txn-1";
    private static final String OTP = "123456";
    private static final String CIPHERTEXT = "TgAbYm9ndXMtY2lwaGVydGV4dA==";

    @Mock
    private AbdmClient abdmClient;

    @Mock
    private AbdmEncryptionService abdmEncryptionService;

    @InjectMocks
    private AbdmEnrolmentRetrievalGateway abdmEnrolmentRetrievalGateway;

    @Captor
    private ArgumentCaptor<Object> abdmRequestCaptor;

    @BeforeEach
    void encryptionYieldsCiphertext() {
        when(abdmEncryptionService.encrypt(any(), any())).thenReturn(CIPHERTEXT);
    }

    /**
     * <strong>{@code retrieval} is kept on the verify, not dropped.</strong>
     * <p>
     * Find-ABHA is built the same way — a mobile-OTP login with a third scope — and it drops its third
     * scope on the verify. This one keeps it. Neither rule follows from the other, and getting either
     * wrong is reported by ABDM as a bad OTP, which sends you looking at the wrong thing entirely.
     */
    @Test
    void shouldSendTheRetrievalScopeOnBothHalvesAndNotDropItLikeFindAbhaDoes() {

        RetrieveEnrolmentOtpRequest otpRequest = new RetrieveEnrolmentOtpRequest();
        otpRequest.setMobile(MOBILE);

        abdmEnrolmentRetrievalGateway.sendOtp(SESSION_TOKEN, otpRequest);
        abdmEnrolmentRetrievalGateway.verifyOtp(SESSION_TOKEN, verifyRequest());

        verify(abdmClient, times(2)).post(any(), any(), abdmRequestCaptor.capture(), any(), any());

        List<String> requestScope =
                ((AbdmSendOtpRequest) abdmRequestCaptor.getAllValues().get(0)).scope();
        List<String> verifyScope =
                ((AbdmLoginVerifyRequest) abdmRequestCaptor.getAllValues().get(1)).scope();

        List<String> expected = List.of("abha-login", "mobile-verify", "retrieval");

        assertEquals(expected, requestScope, "and in ABDM's order — retrieval last");
        assertEquals(expected, verifyScope, "kept, where find-abha drops its third scope");
        assertEquals(requestScope, verifyScope, "ABDM matches the two halves on the scope");

        assertTrue(verifyScope.contains("retrieval"), "dropping it here would silently log the citizen in");
    }

    /**
     * Without {@code retrieval} this is byte-for-byte the mobile login. The test states that plainly, so
     * that a reader who "simplifies" this gateway into the mobile one knows exactly what they would lose.
     */
    @Test
    void shouldOtherwiseBeTheOrdinaryMobileOtpLogin() {

        RetrieveEnrolmentOtpRequest otpRequest = new RetrieveEnrolmentOtpRequest();
        otpRequest.setMobile(MOBILE);

        abdmEnrolmentRetrievalGateway.sendOtp(SESSION_TOKEN, otpRequest);

        verify(abdmClient).post(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.PROFILE_LOGIN_REQUEST_OTP),
                abdmRequestCaptor.capture(),
                any(),
                eq(JsonNode.class)
        );

        AbdmSendOtpRequest sent = (AbdmSendOtpRequest) abdmRequestCaptor.getValue();

        assertEquals("mobile", sent.loginHint());
        assertEquals("abdm", sent.otpSystem(), "ABDM's own sender, not UIDAI's");
        assertEquals(CIPHERTEXT, sent.loginId(), "the mobile never leaves us in plaintext");
    }

    /** The OTP is encrypted, and the transaction is quoted back from the send. */
    @Test
    void shouldEncryptTheOtpAndCarryTheTransactionToTheVerifyEndpoint() {

        abdmEnrolmentRetrievalGateway.verifyOtp(SESSION_TOKEN, verifyRequest());

        verify(abdmEncryptionService).encrypt(OTP, SESSION_TOKEN);

        verify(abdmClient).post(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.PROFILE_LOGIN_VERIFY),
                abdmRequestCaptor.capture(),
                any(),
                eq(JsonNode.class)
        );

        AbdmLoginVerifyRequest sent = (AbdmLoginVerifyRequest) abdmRequestCaptor.getValue();

        assertEquals(List.of("otp"), sent.authData().authMethods());
        assertEquals(TXN_ID, sent.authData().otp().txnId());
        assertEquals(CIPHERTEXT, sent.authData().otp().otpValue());
    }

    private VerifyOtpRequest verifyRequest() {

        VerifyOtpRequest request = new VerifyOtpRequest();
        request.setTxnId(TXN_ID);
        request.setOtp(OTP);

        return request;
    }
}
