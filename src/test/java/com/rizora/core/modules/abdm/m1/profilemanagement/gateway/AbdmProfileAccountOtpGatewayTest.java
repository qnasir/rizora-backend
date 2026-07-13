package com.rizora.core.modules.abdm.m1.profilemanagement.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.dto.request.VerifyOtpRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.ProfileOtpPurpose;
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
 * Three flows share these two endpoints, and every one of their differences fails silently.
 * <p>
 * The tests run over all three purposes, so a fourth cannot be added without each rule holding for it —
 * and one of these rules exists specifically because this codebase got it wrong: {@code otpSystem} was
 * once a constant here, on the evidence of two flows that happened to agree.
 */
@ExtendWith(MockitoExtension.class)
class AbdmProfileAccountOtpGatewayTest {

    private static final String SESSION_TOKEN = "session-token";
    private static final String ABHA_TOKEN = "citizen-token";
    private static final String TXN_ID = "txn-1";
    private static final String OTP = "123456";
    private static final String CIPHERTEXT = "TgAbYm9ndXMtY2lwaGVydGV4dA==";

    private static final String ABHA_NUMBER_HYPHENATED = "91-1234-1234-1234";
    private static final String ABHA_NUMBER_PLAIN = "91123412341234";

    @Mock
    private AbdmClient abdmClient;

    @Mock
    private AbdmEncryptionService abdmEncryptionService;

    @InjectMocks
    private AbdmProfileAccountOtpGateway abdmProfileAccountOtpGateway;

    @Captor
    private ArgumentCaptor<Object> abdmRequestCaptor;

    @Captor
    private ArgumentCaptor<AbdmTokens> tokensCaptor;

    @BeforeEach
    void encryptionYieldsCiphertext() {
        when(abdmEncryptionService.encrypt(any(), any())).thenReturn(CIPHERTEXT);
    }

    /**
     * <strong>The one that was got wrong.</strong> {@code otpSystem} decides who checks the proof, and so
     * which phone rings — ABDM's own sender for a contact update, UIDAI for a re-KYC.
     * <p>
     * It used to be a constant on this gateway, because the only two flows that existed both said
     * {@code abdm} and a comment explained why they always would. Re-KYC says {@code aadhaar}. Asserting it
     * per purpose is what stops the next agreeing pair from becoming another rule.
     */
    @ParameterizedTest
    @EnumSource(ProfileOtpPurpose.class)
    void shouldSendEachPurposesOwnOtpSystemBecauseItIsNotDerivableFromTheEndpoint(
            ProfileOtpPurpose purpose
    ) {

        abdmProfileAccountOtpGateway.sendOtp(SESSION_TOKEN, ABHA_TOKEN, purpose, loginIdFor(purpose));

        String expected = switch (purpose) {
            case EMAIL, MOBILE, PASSWORD_CHANGE_ABDM_OTP, DELETE_ABDM_OTP, DEACTIVATE_ABDM_OTP -> "abdm";
            case RE_KYC, PASSWORD_CHANGE_AADHAAR_OTP, DELETE_AADHAAR_OTP, DEACTIVATE_AADHAAR_OTP -> "aadhaar";
        };

        assertEquals(
                expected,
                capturedSendOtp().otpSystem(),
                purpose + " — a wrong otpSystem sends the code to the wrong phone, and fails as a bad OTP"
        );
    }

    /**
     * The two password purposes are the plainest proof that {@code otpSystem} was never derivable: they are
     * the <strong>same flow</strong> — same scope, same hint, same endpoint, same body — and differ in
     * nothing but who sends the code. The citizen chooses.
     */
    @Test
    void shouldOfferBothOtpSystemsForOneAndTheSamePasswordChange() {

        abdmProfileAccountOtpGateway.sendOtp(
                SESSION_TOKEN, ABHA_TOKEN, ProfileOtpPurpose.PASSWORD_CHANGE_AADHAAR_OTP, "new-pw");
        abdmProfileAccountOtpGateway.sendOtp(
                SESSION_TOKEN, ABHA_TOKEN, ProfileOtpPurpose.PASSWORD_CHANGE_ABDM_OTP, "new-pw");

        verify(abdmClient, times(2)).post(
                any(),
                eq(AbdmEndpoints.Abha.PROFILE_ACCOUNT_REQUEST_OTP),
                abdmRequestCaptor.capture(),
                any(),
                any());

        AbdmSendOtpRequest viaUidai = (AbdmSendOtpRequest) abdmRequestCaptor.getAllValues().get(0);
        AbdmSendOtpRequest viaAbdm = (AbdmSendOtpRequest) abdmRequestCaptor.getAllValues().get(1);

        assertEquals("aadhaar", viaUidai.otpSystem());
        assertEquals("abdm", viaAbdm.otpSystem());

        // ...and everything else about the two requests is identical.
        assertEquals(viaUidai.scope(), viaAbdm.scope());
        assertEquals(viaUidai.loginHint(), viaAbdm.loginHint());
    }

    /**
     * <strong>On the password-OTP route the {@code loginId} is the new password</strong> — a secret being
     * set, in the field that everywhere else names the citizen. It is encrypted like any other loginId, and
     * it must not be run through ABHA-number formatting.
     */
    @Test
    void shouldCarryTheNewPasswordAsAnEncryptedLoginIdUnderThePasswordHint() {

        abdmProfileAccountOtpGateway.sendOtp(
                SESSION_TOKEN, ABHA_TOKEN, ProfileOtpPurpose.PASSWORD_CHANGE_ABDM_OTP, "s3cret-pass");

        AbdmSendOtpRequest sent = capturedSendOtp();

        assertEquals("password", sent.loginHint(), "ABDM's hint — and it identifies nobody");
        assertEquals(List.of("abha-profile", "change-password"), sent.scope());
        assertEquals(CIPHERTEXT, sent.loginId(), "the new password never leaves us in the clear");

        // The hyphen in "s3cret-pass" must survive: it is a password, not an ABHA number.
        verify(abdmEncryptionService).encrypt("s3cret-pass", SESSION_TOKEN);
    }

    /**
     * <strong>{@code abha-profile}, never {@code abha-login}.</strong> The body is a login's, byte for
     * byte, so this one word is what says the citizen already exists and is editing their own record.
     */
    @ParameterizedTest
    @EnumSource(ProfileOtpPurpose.class)
    void shouldSendTheProfileScopeOnBothHalvesAndNeverTheLoginOne(ProfileOtpPurpose purpose) {

        abdmProfileAccountOtpGateway.sendOtp(SESSION_TOKEN, ABHA_TOKEN, purpose, loginIdFor(purpose));
        abdmProfileAccountOtpGateway.verifyOtp(SESSION_TOKEN, ABHA_TOKEN, purpose, verifyRequest());

        verify(abdmClient, times(2)).post(any(), any(), abdmRequestCaptor.capture(), any(), any());

        List<String> requestScope =
                ((AbdmSendOtpRequest) abdmRequestCaptor.getAllValues().get(0)).scope();
        List<String> verifyScope =
                ((AbdmLoginVerifyRequest) abdmRequestCaptor.getAllValues().get(1)).scope();

        assertEquals(List.of("abha-profile", purpose.getVerifyingScope()), requestScope);
        assertEquals(requestScope, verifyScope, "ABDM matches the two halves on the scope");

        assertFalse(requestScope.contains("abha-login"), "that would be a login, not a profile edit");
        assertFalse(verifyScope.contains("abha-login"));
    }

    /**
     * <strong>The pair that has to be kept apart, and the reason deletion has its own gateway.</strong>
     * <p>
     * A re-KYC and a delete open with requests that agree on everything — the endpoint, the login hint, the
     * OTP system, the phone that rings, the six digits on it — and differ in one word of scope. One is
     * recoverable and one ends a citizen's health identity, and ABDM answers 200 to both.
     */
    @Test
    void shouldSeparateARekycFromADeletionByOneWordOfScopeAndNothingElse() {

        abdmProfileAccountOtpGateway.sendOtp(
                SESSION_TOKEN, ABHA_TOKEN, ProfileOtpPurpose.RE_KYC, ABHA_NUMBER_PLAIN);
        abdmProfileAccountOtpGateway.sendOtp(
                SESSION_TOKEN, ABHA_TOKEN, ProfileOtpPurpose.DELETE_AADHAAR_OTP, ABHA_NUMBER_PLAIN);

        verify(abdmClient, times(2)).post(
                any(),
                eq(AbdmEndpoints.Abha.PROFILE_ACCOUNT_REQUEST_OTP),
                abdmRequestCaptor.capture(),
                any(),
                any());

        AbdmSendOtpRequest rekyc = (AbdmSendOtpRequest) abdmRequestCaptor.getAllValues().get(0);
        AbdmSendOtpRequest delete = (AbdmSendOtpRequest) abdmRequestCaptor.getAllValues().get(1);

        assertEquals(List.of("abha-profile", "re-kyc"), rekyc.scope());
        assertEquals(List.of("abha-profile", "delete"), delete.scope());

        // Everything else is identical, which is precisely why this is dangerous.
        assertEquals(rekyc.loginHint(), delete.loginHint());
        assertEquals(rekyc.otpSystem(), delete.otpSystem());
    }

    /** Re-KYC's scope is {@code re-kyc}, and its loginId is an ABHA number rather than a contact. */
    @Test
    void shouldIdentifyTheCitizenByAbhaNumberForRekycRatherThanByAContactDetail() {

        abdmProfileAccountOtpGateway.sendOtp(
                SESSION_TOKEN, ABHA_TOKEN, ProfileOtpPurpose.RE_KYC, ABHA_NUMBER_HYPHENATED);

        AbdmSendOtpRequest sent = capturedSendOtp();

        assertEquals(List.of("abha-profile", "re-kyc"), sent.scope());
        assertEquals("abha-number", sent.loginHint(), "not email, not mobile — this names the citizen");
    }

    /** ABDM wants 14 digits. The hyphens a hospital reads off the card come off before encryption. */
    @Test
    void shouldStripHyphensFromTheAbhaNumberBeforeEncryptingItForRekyc() {

        abdmProfileAccountOtpGateway.sendOtp(
                SESSION_TOKEN, ABHA_TOKEN, ProfileOtpPurpose.RE_KYC, ABHA_NUMBER_HYPHENATED);

        verify(abdmEncryptionService).encrypt(ABHA_NUMBER_PLAIN, SESSION_TOKEN);
    }

    /** A contact detail is not an ABHA number, and must not be run through its formatting. */
    @Test
    void shouldLeaveAnEmailUntouchedRatherThanStrippingHyphensFromIt() {

        abdmProfileAccountOtpGateway.sendOtp(
                SESSION_TOKEN, ABHA_TOKEN, ProfileOtpPurpose.EMAIL, "asha-devi@example.com");

        verify(abdmEncryptionService).encrypt("asha-devi@example.com", SESSION_TOKEN);
    }

    /**
     * The email scope is {@code email-verify} — <strong>not</strong> {@code email-link-verify}, which is
     * ABDM's separate mail-a-link mechanism on a separate endpoint.
     */
    @Test
    void shouldUseTheOtpEmailScopeAndNotTheMailedLinkOne() {

        abdmProfileAccountOtpGateway.sendOtp(
                SESSION_TOKEN, ABHA_TOKEN, ProfileOtpPurpose.EMAIL, "a@b.com");

        AbdmSendOtpRequest sent = capturedSendOtp();

        assertEquals(List.of("abha-profile", "email-verify"), sent.scope());
        assertFalse(sent.scope().contains("email-link-verify"), "that mails a link, not a code");
    }

    /**
     * <strong>The citizen's token is required on both halves.</strong> A login carries none — the citizen
     * has not proved anything yet — so its presence is half of what distinguishes these calls from one.
     */
    @ParameterizedTest
    @EnumSource(ProfileOtpPurpose.class)
    void shouldSendBothTokensBecauseTheCitizenIsActingOnTheirOwnRecord(ProfileOtpPurpose purpose) {

        abdmProfileAccountOtpGateway.sendOtp(SESSION_TOKEN, ABHA_TOKEN, purpose, loginIdFor(purpose));
        abdmProfileAccountOtpGateway.verifyOtp(SESSION_TOKEN, ABHA_TOKEN, purpose, verifyRequest());

        verify(abdmClient, times(2)).post(any(), any(), any(), tokensCaptor.capture(), any());

        tokensCaptor.getAllValues().forEach(tokens -> {
            assertEquals(SESSION_TOKEN, tokens.sessionToken(), "ours");
            assertEquals(ABHA_TOKEN, tokens.abhaToken(), "and the citizen's — a login would send none");
            assertFalse(tokens.hasTransactionToken());
        });
    }

    /**
     * The account endpoints, not the login ones — one word apart, and they take the identical body, so
     * posting to the wrong pair is not a routing error ABDM would report. It is a login attempt.
     */
    @ParameterizedTest
    @EnumSource(ProfileOtpPurpose.class)
    void shouldPostToTheAccountEndpointsAndNotTheLoginTwins(ProfileOtpPurpose purpose) {

        abdmProfileAccountOtpGateway.sendOtp(SESSION_TOKEN, ABHA_TOKEN, purpose, loginIdFor(purpose));
        abdmProfileAccountOtpGateway.verifyOtp(SESSION_TOKEN, ABHA_TOKEN, purpose, verifyRequest());

        verify(abdmClient).post(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.PROFILE_ACCOUNT_REQUEST_OTP),
                any(), any(), eq(JsonNode.class));

        verify(abdmClient).post(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.PROFILE_ACCOUNT_VERIFY),
                any(), any(), eq(JsonNode.class));

        assertTrue(
                AbdmEndpoints.Abha.PROFILE_ACCOUNT_REQUEST_OTP.contains("/profile/account/request/otp"),
                "and not /profile/login/request/otp, which takes the very same body"
        );
    }

    /** The loginId is encrypted whatever it is, and so is the OTP that answers it. */
    @ParameterizedTest
    @EnumSource(ProfileOtpPurpose.class)
    void shouldEncryptTheLoginIdAndTheOtp(ProfileOtpPurpose purpose) {

        abdmProfileAccountOtpGateway.sendOtp(SESSION_TOKEN, ABHA_TOKEN, purpose, loginIdFor(purpose));

        assertEquals(CIPHERTEXT, capturedSendOtp().loginId(), "never in plaintext");

        abdmProfileAccountOtpGateway.verifyOtp(SESSION_TOKEN, ABHA_TOKEN, purpose, verifyRequest());

        verify(abdmEncryptionService).encrypt(OTP, SESSION_TOKEN);
    }

    private AbdmSendOtpRequest capturedSendOtp() {

        verify(abdmClient).post(
                any(),
                eq(AbdmEndpoints.Abha.PROFILE_ACCOUNT_REQUEST_OTP),
                abdmRequestCaptor.capture(),
                any(),
                any());

        return (AbdmSendOtpRequest) abdmRequestCaptor.getValue();
    }

    private String loginIdFor(ProfileOtpPurpose purpose) {

        return switch (purpose) {
            case EMAIL -> "asha@example.com";
            case MOBILE -> "9876543210";
            case RE_KYC, DELETE_AADHAAR_OTP, DELETE_ABDM_OTP, DEACTIVATE_AADHAAR_OTP, DEACTIVATE_ABDM_OTP -> ABHA_NUMBER_PLAIN;
            // Not an identifier at all — the secret being set. See AbdmLoginHint.PASSWORD.
            case PASSWORD_CHANGE_AADHAAR_OTP, PASSWORD_CHANGE_ABDM_OTP -> "the-new-password";
        };
    }

    private VerifyOtpRequest verifyRequest() {

        VerifyOtpRequest request = new VerifyOtpRequest();
        request.setTxnId(TXN_ID);
        request.setOtp(OTP);

        return request;
    }
}
