package com.rizora.core.modules.abdm.m1.profilemanagement.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.AbhaNumberFormat;
import com.rizora.core.modules.abdm.m1.dto.request.VerifyOtpRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.ProfileOtpPurpose;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmLoginVerifyRequest;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmSendOtpRequest;
import com.rizora.core.modules.abdm.shared.encryption.AbdmEncryptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * The OTP dance on {@code /profile/account/...} — the one ABDM uses to change an email, change a mobile,
 * or re-run a citizen's KYC. Responses go back to the caller untouched.
 * <p>
 * <strong>These calls are shaped exactly like a login and are not one.</strong> Same body, same two steps,
 * endpoints one word apart — {@code /profile/account/...} rather than {@code /profile/login/...}. Two
 * things separate them, and both are easy to lose:
 * <ul>
 *   <li>the scope is {@code abha-profile}, not {@code abha-login};</li>
 *   <li>the citizen's {@code X-token} is <strong>required</strong>, where a login carries none — a citizen
 *       logging in has no token yet, and one editing their own record must already have proved who they
 *       are.</li>
 * </ul>
 * Get either wrong and ABDM reports no routing error and no scope error. It tries to log somebody in.
 * <p>
 * Three flows, one gateway, because they differ only in the three values {@link ProfileOtpPurpose} holds.
 * Adding re-KYC to it cost one enum constant and one line here.
 */
@Component
@RequiredArgsConstructor
public class AbdmProfileAccountOtpGateway {

    /** This call opens ABDM's transaction, so there is none to send and the field is omitted. */
    private static final String NO_TRANSACTION = null;

    private final AbdmClient abdmClient;
    private final AbdmEncryptionService abdmEncryptionService;

    /**
     * Opens the challenge.
     * <p>
     * <strong>Which phone rings is decided by the purpose, not by us.</strong> For a contact update the
     * OTP goes to the contact being added, from ABDM's own sender — that is the whole mechanism, since a
     * citizen cannot attach something they cannot receive a code at. For a re-KYC it goes to UIDAI, and so
     * lands on the phone registered against the citizen's <em>Aadhaar</em>, which may not be a phone they
     * still hold.
     *
     * @param loginId the plaintext value ABDM's {@code loginHint} names — an email, a mobile, or an ABHA
     *                number. Encrypted here; never sent as it arrived.
     */
    public JsonNode sendOtp(
            String sessionToken,
            String abhaToken,
            ProfileOtpPurpose purpose,
            String loginId
    ) {

        // ABDM wants an ABHA number as 14 digits. Hyphens are how it is printed on the card, and how a
        // hospital will have read it — so they come off here rather than being demanded of the caller.
        String forAbdm = purpose.identifiesByAbhaNumber()
                ? AbhaNumberFormat.forAbdm(loginId)
                : loginId;

        AbdmSendOtpRequest abdmRequest = new AbdmSendOtpRequest(
                NO_TRANSACTION,
                purpose.scope(),
                purpose.getLoginHint(),
                abdmEncryptionService.encrypt(forAbdm, sessionToken),
                purpose.getOtpSystem()
        );

        return abdmClient.post(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.PROFILE_ACCOUNT_REQUEST_OTP,
                abdmRequest,
                AbdmTokens.sessionAndAbha(sessionToken, abhaToken),
                JsonNode.class
        );
    }

    /**
     * Answers the challenge.
     * <p>
     * The scope comes from the same {@link ProfileOtpPurpose} that opened it, so the two halves cannot
     * disagree — ABDM matches them on it, and a mismatch surfaces as a rejected code rather than as the
     * scope problem it is.
     */
    public JsonNode verifyOtp(
            String sessionToken,
            String abhaToken,
            ProfileOtpPurpose purpose,
            VerifyOtpRequest request
    ) {

        AbdmLoginVerifyRequest abdmRequest = AbdmLoginVerifyRequest.byOtp(
                purpose.scope(),
                new AbdmLoginVerifyRequest.Otp(
                        request.getTxnId(),
                        abdmEncryptionService.encrypt(request.getOtp(), sessionToken)
                )
        );

        return abdmClient.post(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.PROFILE_ACCOUNT_VERIFY,
                abdmRequest,
                AbdmTokens.sessionAndAbha(sessionToken, abhaToken),
                JsonNode.class
        );
    }
}
