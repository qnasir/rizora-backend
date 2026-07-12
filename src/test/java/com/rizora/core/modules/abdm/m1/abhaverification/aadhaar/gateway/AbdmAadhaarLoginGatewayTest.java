package com.rizora.core.modules.abdm.m1.abhaverification.aadhaar.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.abhaverification.aadhaar.dto.request.AadhaarSendOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.AbhaNumberLoginMethod;
import com.rizora.core.modules.abdm.m1.abhaverification.dto.request.VerifyOtpRequest;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * This flow and the ABHA-number flow's Aadhaar-OTP method differ, on the wire, by exactly one field.
 * Same scope, same OTP system, same endpoints — only the {@code loginHint} says which citizen is meant.
 * The tests below pin that one field, because nothing else would catch the two flows collapsing into one.
 */
@ExtendWith(MockitoExtension.class)
class AbdmAadhaarLoginGatewayTest {

    private static final String AADHAAR = "999999999999";
    private static final String TXN_ID = "9e0f4a1c-txn";
    private static final String OTP = "123456";
    private static final String CIPHERTEXT = "TgAbYm9ndXMtY2lwaGVydGV4dA==";
    private static final String TOKEN = "session-token";

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private AbdmClient abdmClient;

    @Mock
    private AbdmEncryptionService abdmEncryptionService;

    @InjectMocks
    private AbdmAadhaarLoginGateway abdmAadhaarLoginGateway;

    @Captor
    private ArgumentCaptor<Object> abdmRequestCaptor;

    @BeforeEach
    void encryptionYieldsCiphertext() {
        lenient().when(abdmEncryptionService.encrypt(any(), any())).thenReturn(CIPHERTEXT);
    }

    /**
     * The whole difference between this flow and its ABHA-number twin. Both send
     * {@code scope: [abha-login, aadhaar-verify]} with {@code otpSystem: aadhaar}; only the hint says
     * whether the encrypted loginId is an Aadhaar or an ABHA number.
     */
    @Test
    void shouldIdentifyByAadhaarUnderTheSameScopeAndOtpSystemTheAbhaNumberFlowUses() {

        abdmAadhaarLoginGateway.sendOtp(TOKEN, sendOtpRequest());

        AbdmSendOtpRequest sent = (AbdmSendOtpRequest) captureAbdmRequest();

        assertEquals("aadhaar", sent.loginHint(), "the hint is the only thing separating the two flows");

        // Identical to the ABHA-number Aadhaar-OTP method's, deliberately — read from its enum to prove it.
        assertEquals(AbhaNumberLoginMethod.AADHAAR_OTP.getScope(), sent.scope());
        assertEquals(AbhaNumberLoginMethod.AADHAAR_OTP.getOtpSystem(), sent.otpSystem());

        assertNotEquals(
                "abha-number",
                sent.loginHint(),
                "sending the abha-number hint here would ask ABDM to read an Aadhaar as an ABHA number"
        );
    }

    @Test
    void shouldEncryptTheAadhaarAndOmitTheTxnIdWhenOpeningTheTransaction() throws Exception {

        abdmAadhaarLoginGateway.sendOtp(TOKEN, sendOtpRequest());

        AbdmSendOtpRequest sent = (AbdmSendOtpRequest) captureAbdmRequest();

        assertEquals(CIPHERTEXT, sent.loginId());
        assertNotEquals(AADHAAR, sent.loginId(), "the Aadhaar must never go out in the clear");
        verify(abdmEncryptionService, times(1)).encrypt(eq(AADHAAR), eq(TOKEN));

        String json = objectMapper.writeValueAsString(sent);
        assertFalse(json.contains("txnId"), "txnId should be absent, but was: " + json);
    }

    @Test
    void shouldPostToTheLoginEndpointAndNotTheEnrolmentOne() {

        abdmAadhaarLoginGateway.sendOtp(TOKEN, sendOtpRequest());

        verify(abdmClient).post(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.PROFILE_LOGIN_REQUEST_OTP),
                any(),
                eq(AbdmTokens.session(TOKEN)),
                eq(JsonNode.class)
        );

        assertNotEquals(
                AbdmEndpoints.Abha.ENROLLMENT_REQUEST_OTP,
                AbdmEndpoints.Abha.PROFILE_LOGIN_REQUEST_OTP,
                "verifying an ABHA is not enrolling one"
        );
    }

    @Test
    void shouldEncryptTheOtpAndVerifyOnTheSharedLoginVerifyEndpoint() {

        abdmAadhaarLoginGateway.verifyOtp(TOKEN, verifyOtpRequest());

        AbdmLoginVerifyRequest sent = (AbdmLoginVerifyRequest) captureAbdmRequest();

        assertEquals(List.of("otp"), sent.authData().authMethods());
        assertEquals(TXN_ID, sent.authData().otp().txnId());
        assertEquals(CIPHERTEXT, sent.authData().otp().otpValue());
        assertNotEquals(OTP, sent.authData().otp().otpValue());

        verify(abdmClient).post(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.PROFILE_LOGIN_VERIFY),
                any(),
                eq(AbdmTokens.session(TOKEN)),
                eq(JsonNode.class)
        );
    }

    /** ABDM matches the two halves on the scope; a mismatch reads as a bad OTP, not as a scope error. */
    @Test
    void shouldVerifyUnderExactlyTheScopeTheOtpWasSentUnder() {

        abdmAadhaarLoginGateway.sendOtp(TOKEN, sendOtpRequest());
        abdmAadhaarLoginGateway.verifyOtp(TOKEN, verifyOtpRequest());

        verify(abdmClient, times(2)).post(any(), any(), abdmRequestCaptor.capture(), any(), any());

        List<String> scopeOnSend = ((AbdmSendOtpRequest) abdmRequestCaptor.getAllValues().get(0)).scope();
        List<String> scopeOnVerify =
                ((AbdmLoginVerifyRequest) abdmRequestCaptor.getAllValues().get(1)).scope();

        assertEquals(scopeOnSend, scopeOnVerify, "the two halves must agree on the scope");
        assertEquals(List.of("abha-login", "aadhaar-verify"), scopeOnVerify);
    }

    /**
     * An Aadhaar identifies one ABHA, so unlike the mobile flow there is nothing to choose between and
     * no transaction token to carry. No call in this flow may send one.
     */
    @Test
    void shouldNeverCarryATransactionTokenTheWayTheMobileFlowMust() {

        ArgumentCaptor<AbdmTokens> tokensCaptor = ArgumentCaptor.forClass(AbdmTokens.class);

        abdmAadhaarLoginGateway.sendOtp(TOKEN, sendOtpRequest());
        abdmAadhaarLoginGateway.verifyOtp(TOKEN, verifyOtpRequest());

        verify(abdmClient, times(2)).post(any(), any(), any(), tokensCaptor.capture(), any());

        for (AbdmTokens tokens : tokensCaptor.getAllValues()) {
            assertEquals(TOKEN, tokens.sessionToken());
            assertNull(tokens.transactionToken(), "this flow has no transaction token");
            assertNull(tokens.abhaToken(), "the citizen's token is what the flow produces, not what it sends");
        }
    }

    private Object captureAbdmRequest() {

        verify(abdmClient).post(any(), any(), abdmRequestCaptor.capture(), any(), any());

        return abdmRequestCaptor.getValue();
    }

    private AadhaarSendOtpRequest sendOtpRequest() {

        AadhaarSendOtpRequest request = new AadhaarSendOtpRequest();
        request.setAadhaarNumber(AADHAAR);

        return request;
    }

    private VerifyOtpRequest verifyOtpRequest() {

        VerifyOtpRequest request = new VerifyOtpRequest();
        request.setTxnId(TXN_ID);
        request.setOtp(OTP);

        return request;
    }
}
