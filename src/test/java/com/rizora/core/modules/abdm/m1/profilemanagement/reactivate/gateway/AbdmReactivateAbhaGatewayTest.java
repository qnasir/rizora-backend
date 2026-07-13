package com.rizora.core.modules.abdm.m1.profilemanagement.reactivate.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.profilemanagement.reactivate.ReactivationOtpMethod;
import com.rizora.core.modules.abdm.m1.profilemanagement.reactivate.dto.request.ReactivateByPasswordRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.reactivate.dto.request.ReactivateOtpRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.reactivate.dto.request.ReactivateVerifyRequest;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmLoginVerifyRequest;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmSendOtpRequest;
import com.rizora.core.modules.abdm.shared.encryption.AbdmEncryptionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * A reactivation looks like the deactivation it undoes and is nothing like it. These tests pin the four
 * places that differ, because every one of them would be "corrected" into a bug by somebody making this
 * module consistent with its neighbours.
 */
@ExtendWith(MockitoExtension.class)
class AbdmReactivateAbhaGatewayTest {

    private static final String SESSION_TOKEN = "session-token";
    private static final String TXN_ID = "txn-1";
    private static final String OTP = "123456";
    private static final String PASSWORD = "citizen-password";
    private static final String ABHA_HYPHENATED = "91-1234-1234-1234";
    private static final String ABHA_PLAIN = "91123412341234";

    @Mock
    private AbdmClient abdmClient;

    @Mock
    private AbdmEncryptionService abdmEncryptionService;

    @InjectMocks
    private AbdmReactivateAbhaGateway abdmReactivateAbhaGateway;

    @Captor
    private ArgumentCaptor<Object> abdmRequestCaptor;

    @Captor
    private ArgumentCaptor<AbdmTokens> tokensCaptor;

    @BeforeEach
    void encryptionEchoesEachValue() {
        when(abdmEncryptionService.encrypt(any(), any()))
                .thenAnswer(call -> "encrypted(" + call.getArgument(0) + ")");
    }

    /**
     * <strong>No citizen token, on any route.</strong> There cannot be one — a citizen whose ABHA is
     * switched off holds no valid token for it, which is exactly why reactivating is a login.
     * <p>
     * Adding an {@code X-token} here "for consistency" with the deactivation next door would demand a
     * credential the citizen cannot possess.
     */
    @ParameterizedTest
    @EnumSource(ReactivationOtpMethod.class)
    void shouldSendNoCitizenTokenBecauseTheCitizenCannotHaveOne(ReactivationOtpMethod method) {

        abdmReactivateAbhaGateway.sendOtp(SESSION_TOKEN, method, otpRequest());
        abdmReactivateAbhaGateway.verifyOtp(SESSION_TOKEN, method, verifyRequest());
        abdmReactivateAbhaGateway.reactivateWithPassword(SESSION_TOKEN, passwordRequest());

        verify(abdmClient, times(3)).post(any(), any(), any(), tokensCaptor.capture(), any());

        tokensCaptor.getAllValues().forEach(tokens -> {
            assertEquals(SESSION_TOKEN, tokens.sessionToken(), "ours, always");
            assertFalse(tokens.hasAbhaToken(), "the citizen has none — this call is what gives them one");
            assertFalse(tokens.hasTransactionToken());
        });
    }

    /**
     * <strong>The login endpoints, not the account ones.</strong> Deactivating runs on
     * {@code /profile/account/...}; this runs on {@code /profile/login/...}, because it <em>is</em> a login.
     */
    @ParameterizedTest
    @EnumSource(ReactivationOtpMethod.class)
    void shouldUseTheLoginEndpointsAndNotTheAccountOnesItsMirrorUses(ReactivationOtpMethod method) {

        abdmReactivateAbhaGateway.sendOtp(SESSION_TOKEN, method, otpRequest());
        abdmReactivateAbhaGateway.verifyOtp(SESSION_TOKEN, method, verifyRequest());

        verify(abdmClient).post(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.PROFILE_LOGIN_REQUEST_OTP),
                any(), any(), eq(JsonNode.class));

        verify(abdmClient).post(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.PROFILE_LOGIN_VERIFY),
                any(), any(), eq(JsonNode.class));

        assertFalse(
                AbdmEndpoints.Abha.PROFILE_LOGIN_VERIFY.contains("/account/"),
                "the account endpoints belong to the deactivation, which needs a token this flow cannot have"
        );
    }

    /**
     * <strong>{@code abha-login}, never {@code abha-profile}</strong> — and {@code re-activate} kept on
     * both halves, where find-ABHA drops its third scope.
     */
    @ParameterizedTest
    @EnumSource(ReactivationOtpMethod.class)
    void shouldRootTheScopeInLoginAndKeepReactivateOnBothHalves(ReactivationOtpMethod method) {

        abdmReactivateAbhaGateway.sendOtp(SESSION_TOKEN, method, otpRequest());
        abdmReactivateAbhaGateway.verifyOtp(SESSION_TOKEN, method, verifyRequest());

        verify(abdmClient, times(2)).post(any(), any(), abdmRequestCaptor.capture(), any(), any());

        List<String> requestScope =
                ((AbdmSendOtpRequest) abdmRequestCaptor.getAllValues().get(0)).scope();
        List<String> verifyScope =
                ((AbdmLoginVerifyRequest) abdmRequestCaptor.getAllValues().get(1)).scope();

        assertEquals(
                List.of("abha-login", method.getVerifyingScope(), "re-activate"),
                requestScope
        );
        assertEquals(requestScope, verifyScope, "ABDM matches the two halves on the scope");

        assertTrue(verifyScope.contains("re-activate"), "kept, unlike find-abha's search-abha");
        assertFalse(requestScope.contains("abha-profile"), "that is the deactivation's root, not this one's");
    }

    /**
     * <strong>The channel moves the scope as well as the sender.</strong> An Aadhaar code verifies under
     * {@code aadhaar-verify}, an ABDM one under {@code mobile-verify} — so these two routes differ in two
     * values, where the closure flows differ in one. Carrying only one across fails as a rejected code.
     */
    @Test
    void shouldMoveTheVerifyingScopeWithTheOtpSystemAndNotOnlyTheSender() {

        abdmReactivateAbhaGateway.sendOtp(
                SESSION_TOKEN, ReactivationOtpMethod.AADHAAR_OTP, otpRequest());
        abdmReactivateAbhaGateway.sendOtp(
                SESSION_TOKEN, ReactivationOtpMethod.MOBILE_OTP, otpRequest());

        verify(abdmClient, times(2)).post(any(), any(), abdmRequestCaptor.capture(), any(), any());

        AbdmSendOtpRequest viaUidai = (AbdmSendOtpRequest) abdmRequestCaptor.getAllValues().get(0);
        AbdmSendOtpRequest viaAbdm = (AbdmSendOtpRequest) abdmRequestCaptor.getAllValues().get(1);

        assertEquals(List.of("abha-login", "aadhaar-verify", "re-activate"), viaUidai.scope());
        assertEquals("aadhaar", viaUidai.otpSystem());

        assertEquals(List.of("abha-login", "mobile-verify", "re-activate"), viaAbdm.scope());
        assertEquals("abdm", viaAbdm.otpSystem());

        // The login hint is the one thing that does NOT move: both name the citizen by ABHA number.
        assertEquals("abha-number", viaUidai.loginHint());
        assertEquals(viaUidai.loginHint(), viaAbdm.loginHint());
    }

    /** On the OTP route the ABHA number is sealed — hyphens off first, since ABDM wants 14 digits. */
    @ParameterizedTest
    @EnumSource(ReactivationOtpMethod.class)
    void shouldEncryptTheAbhaNumberOnTheOtpRouteWithHyphensStripped(ReactivationOtpMethod method) {

        abdmReactivateAbhaGateway.sendOtp(SESSION_TOKEN, method, otpRequest());

        verify(abdmEncryptionService).encrypt(ABHA_PLAIN, SESSION_TOKEN);

        AbdmSendOtpRequest sent = (AbdmSendOtpRequest) capturedBody();

        assertEquals("encrypted(" + ABHA_PLAIN + ")", sent.loginId());
    }

    /**
     * <strong>...and on the password route it is plaintext.</strong> Same number, same module, two
     * treatments — ABDM's password block takes {@code ABHANumber} in the clear, exactly as the ordinary
     * password login does. Encrypting it "for consistency" would send ABDM ciphertext where they expect
     * digits.
     */
    @Test
    void shouldSendTheAbhaNumberInPlaintextOnThePasswordRouteAndEncryptOnlyThePassword() {

        abdmReactivateAbhaGateway.reactivateWithPassword(SESSION_TOKEN, passwordRequest());

        AbdmLoginVerifyRequest sent = (AbdmLoginVerifyRequest) capturedBody();

        assertEquals(
                ABHA_PLAIN,
                sent.authData().password().abhaNumber(),
                "in the clear, hyphens stripped — as ABDM's password block wants it"
        );
        assertEquals("encrypted(" + PASSWORD + ")", sent.authData().password().password());

        // Only the password was sealed. The number never went near the encryptor.
        verify(abdmEncryptionService).encrypt(PASSWORD, SESSION_TOKEN);
        verify(abdmEncryptionService, times(1)).encrypt(any(), any());
    }

    /** The password route narrows the login with {@code password-verify}, plus the reactivating word. */
    @Test
    void shouldSendThePasswordVerifyScopeOnThePasswordRoute() {

        abdmReactivateAbhaGateway.reactivateWithPassword(SESSION_TOKEN, passwordRequest());

        AbdmLoginVerifyRequest sent = (AbdmLoginVerifyRequest) capturedBody();

        assertEquals(List.of("abha-login", "password-verify", "re-activate"), sent.scope());
        assertEquals(List.of("password"), sent.authData().authMethods());
    }

    private Object capturedBody() {

        verify(abdmClient).post(any(), any(), abdmRequestCaptor.capture(), any(), any());

        return abdmRequestCaptor.getValue();
    }

    private ReactivateOtpRequest otpRequest() {

        ReactivateOtpRequest request = new ReactivateOtpRequest();
        request.setAbhaNumber(ABHA_HYPHENATED);

        return request;
    }

    private ReactivateVerifyRequest verifyRequest() {

        ReactivateVerifyRequest request = new ReactivateVerifyRequest();
        request.setTxnId(TXN_ID);
        request.setOtp(OTP);

        return request;
    }

    private ReactivateByPasswordRequest passwordRequest() {

        ReactivateByPasswordRequest request = new ReactivateByPasswordRequest();
        request.setAbhaNumber(ABHA_HYPHENATED);
        request.setPassword(PASSWORD);

        return request;
    }
}
