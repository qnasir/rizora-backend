package com.rizora.core.modules.abdm.m1.abhaverification.mobile.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.abhaverification.dto.request.VerifyOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.mobile.dto.request.MobileSendOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.mobile.dto.request.SelectAbhaRequest;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmLoginVerifyRequest;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmLoginVerifyUserRequest;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmSendOtpRequest;
import com.rizora.core.modules.abdm.shared.encryption.AbdmEncryptionService;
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
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * The mobile flow's hazard is not a field name — it is a <em>token</em>. ABDM's verify step answers with
 * a transaction token in a field called {@code token}, which is the same field, and the same JWT shape,
 * that carries the real citizen's token in every ABHA-number flow. Put it in the wrong header and ABDM
 * rejects the call without mentioning either header. So what is asserted here is mostly which token ends
 * up where.
 */
@ExtendWith(MockitoExtension.class)
class AbdmMobileLoginGatewayTest {

    private static final String MOBILE = "9876543210";
    private static final String TXN_ID = "9e0f4a1c-txn";
    private static final String OTP = "123456";
    private static final String ABHA_NUMBER_HYPHENATED = "91-1234-1234-1234";
    private static final String ABHA_NUMBER_PLAIN = "91123412341234";
    private static final String CIPHERTEXT = "TgAbYm9ndXMtY2lwaGVydGV4dA==";
    private static final String SESSION_TOKEN = "session-token";
    private static final String TRANSACTION_TOKEN = "transaction-token-jwt";

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private AbdmClient abdmClient;

    @Mock
    private AbdmEncryptionService abdmEncryptionService;

    @InjectMocks
    private AbdmMobileLoginGateway abdmMobileLoginGateway;

    @Captor
    private ArgumentCaptor<Object> abdmRequestCaptor;

    @Captor
    private ArgumentCaptor<AbdmTokens> tokensCaptor;

    // ---------- send otp ----------

    /**
     * The scope alone does not identify this flow — the ABHA-number mobile-OTP method sends exactly the
     * same one. Only the login hint separates them, which is why neither is derived from the other.
     */
    @Test
    void shouldIdentifyByMobileUnderTheSameScopeTheAbhaNumberFlowUses() {

        when(abdmEncryptionService.encrypt(any(), any())).thenReturn(CIPHERTEXT);

        abdmMobileLoginGateway.sendOtp(SESSION_TOKEN, sendOtpRequest());

        AbdmSendOtpRequest sent = (AbdmSendOtpRequest) captureAbdmRequest();

        assertEquals("mobile", sent.loginHint(), "the hint is what separates this from the abha-number flow");
        assertEquals("abdm", sent.otpSystem());
        assertEquals(List.of("abha-login", "mobile-verify"), sent.scope());

        assertEquals(CIPHERTEXT, sent.loginId());
        assertNotEquals(MOBILE, sent.loginId(), "the mobile number must not go out in the clear");
    }

    @Test
    void shouldOpenTheTransactionWithNoTxnId() throws Exception {

        when(abdmEncryptionService.encrypt(any(), any())).thenReturn(CIPHERTEXT);

        abdmMobileLoginGateway.sendOtp(SESSION_TOKEN, sendOtpRequest());

        String json = objectMapper.writeValueAsString(captureAbdmRequest());

        assertFalse(json.contains("txnId"), "txnId should be absent, but was: " + json);
    }

    // ---------- verify otp ----------

    @Test
    void shouldEncryptTheOtpAndVerifyOnTheSharedLoginVerifyEndpoint() {

        when(abdmEncryptionService.encrypt(any(), any())).thenReturn(CIPHERTEXT);

        abdmMobileLoginGateway.verifyOtp(SESSION_TOKEN, verifyOtpRequest());

        AbdmLoginVerifyRequest sent = (AbdmLoginVerifyRequest) captureAbdmRequest();

        assertEquals(List.of("abha-login", "mobile-verify"), sent.scope());
        assertEquals(List.of("otp"), sent.authData().authMethods());
        assertEquals(TXN_ID, sent.authData().otp().txnId());
        assertEquals(CIPHERTEXT, sent.authData().otp().otpValue());

        verify(abdmClient).post(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.PROFILE_LOGIN_VERIFY),
                any(),
                eq(AbdmTokens.session(SESSION_TOKEN)),
                eq(JsonNode.class)
        );
    }

    /** No citizen exists yet at this point, so no citizen's token may be sent. */
    @Test
    void shouldVerifyTheOtpWithTheSessionTokenAlone() {

        when(abdmEncryptionService.encrypt(any(), any())).thenReturn(CIPHERTEXT);

        abdmMobileLoginGateway.verifyOtp(SESSION_TOKEN, verifyOtpRequest());

        AbdmTokens tokens = captureTokens();

        assertEquals(SESSION_TOKEN, tokens.sessionToken());
        assertNull(tokens.abhaToken());
        assertNull(tokens.transactionToken());
    }

    // ---------- select abha ----------

    /**
     * The one that would cost a day. The transaction token must land in ABDM's {@code T-token} header,
     * which {@link AbdmTokens#sessionAndTransaction} is what selects. Passing it to
     * {@link AbdmTokens#sessionAndAbha} instead compiles, reads fine, and puts a login-in-progress token
     * in the header reserved for a citizen — a call ABDM rejects without naming either header.
     */
    @Test
    void shouldCarryTheTransactionTokenAsATransactionTokenAndNotAsTheCitizens() {

        abdmMobileLoginGateway.selectAbha(SESSION_TOKEN, TRANSACTION_TOKEN, selectAbhaRequest(ABHA_NUMBER_PLAIN));

        AbdmTokens tokens = captureTokens();

        assertEquals(TRANSACTION_TOKEN, tokens.transactionToken());
        assertTrue(tokens.hasTransactionToken());

        assertNull(tokens.abhaToken(), "a transaction token is not the citizen's — it must not go in X-token");
        assertFalse(tokens.hasAbhaToken());

        assertEquals(SESSION_TOKEN, tokens.sessionToken());
    }

    /** ABDM's capitalisation. Jackson would emit "abhaNumber", which ABDM reads as the field being absent. */
    @Test
    void shouldSerialiseTheChosenAbhaWithAbdmsCapitalisationAndInTheClear() throws Exception {

        abdmMobileLoginGateway.selectAbha(SESSION_TOKEN, TRANSACTION_TOKEN, selectAbhaRequest(ABHA_NUMBER_PLAIN));

        AbdmLoginVerifyUserRequest sent = (AbdmLoginVerifyUserRequest) captureAbdmRequest();

        assertEquals(ABHA_NUMBER_PLAIN, sent.abhaNumber());
        assertEquals(TXN_ID, sent.txnId());

        // A choice among accounts ABDM already listed, not a secret being offered.
        verifyNoInteractions(abdmEncryptionService);

        String json = objectMapper.writeValueAsString(sent);

        assertTrue(json.contains("\"ABHANumber\":"), "expected ABDM's spelling in: " + json);
        assertFalse(json.contains("\"abhaNumber\":"), "camelCase would be invisible to ABDM: " + json);
    }

    @Test
    void shouldStripHyphensFromTheChosenAbha() {

        abdmMobileLoginGateway.selectAbha(
                SESSION_TOKEN, TRANSACTION_TOKEN, selectAbhaRequest(ABHA_NUMBER_HYPHENATED));

        assertEquals(
                ABHA_NUMBER_PLAIN,
                ((AbdmLoginVerifyUserRequest) captureAbdmRequest()).abhaNumber()
        );
    }

    @Test
    void shouldSelectOnTheVerifyUserEndpointAndNotTheVerifyOne() {

        abdmMobileLoginGateway.selectAbha(SESSION_TOKEN, TRANSACTION_TOKEN, selectAbhaRequest(ABHA_NUMBER_PLAIN));

        verify(abdmClient).post(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.PROFILE_LOGIN_VERIFY_USER),
                any(),
                any(),
                eq(JsonNode.class)
        );

        assertNotEquals(
                AbdmEndpoints.Abha.PROFILE_LOGIN_VERIFY,
                AbdmEndpoints.Abha.PROFILE_LOGIN_VERIFY_USER,
                "naming the ABHA is a different endpoint from answering the OTP"
        );
    }

    /** The whole flow, to prove the three calls agree on the one transaction. */
    @Test
    void shouldCarryTheSameTransactionThroughAllThreeCalls() {

        when(abdmEncryptionService.encrypt(any(), any())).thenReturn(CIPHERTEXT);

        abdmMobileLoginGateway.sendOtp(SESSION_TOKEN, sendOtpRequest());
        abdmMobileLoginGateway.verifyOtp(SESSION_TOKEN, verifyOtpRequest());
        abdmMobileLoginGateway.selectAbha(SESSION_TOKEN, TRANSACTION_TOKEN, selectAbhaRequest(ABHA_NUMBER_PLAIN));

        verify(abdmClient, times(3)).post(any(), any(), abdmRequestCaptor.capture(), any(), any());

        List<Object> bodies = abdmRequestCaptor.getAllValues();

        // The first call opens the transaction, so it has no txnId to send.
        assertNull(((AbdmSendOtpRequest) bodies.get(0)).txnId());

        assertEquals(TXN_ID, ((AbdmLoginVerifyRequest) bodies.get(1)).authData().otp().txnId());
        assertEquals(TXN_ID, ((AbdmLoginVerifyUserRequest) bodies.get(2)).txnId());

        assertEquals(
                ((AbdmLoginVerifyRequest) bodies.get(1)).scope(),
                List.of("abha-login", "mobile-verify")
        );
    }

    private Object captureAbdmRequest() {

        verify(abdmClient).post(any(), any(), abdmRequestCaptor.capture(), any(), any());

        return abdmRequestCaptor.getValue();
    }

    private AbdmTokens captureTokens() {

        verify(abdmClient).post(any(), any(), any(), tokensCaptor.capture(), any());

        return tokensCaptor.getValue();
    }

    private MobileSendOtpRequest sendOtpRequest() {

        MobileSendOtpRequest request = new MobileSendOtpRequest();
        request.setMobile(MOBILE);

        return request;
    }

    private VerifyOtpRequest verifyOtpRequest() {

        VerifyOtpRequest request = new VerifyOtpRequest();
        request.setTxnId(TXN_ID);
        request.setOtp(OTP);

        return request;
    }

    private SelectAbhaRequest selectAbhaRequest(String abhaNumber) {

        SelectAbhaRequest request = new SelectAbhaRequest();
        request.setTxnId(TXN_ID);
        request.setAbhaNumber(abhaNumber);

        return request;
    }
}
