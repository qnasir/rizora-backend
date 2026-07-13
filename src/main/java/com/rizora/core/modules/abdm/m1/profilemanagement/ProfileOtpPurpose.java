package com.rizora.core.modules.abdm.m1.profilemanagement;

import com.rizora.core.modules.abdm.shared.constants.AbdmLoginHint;
import com.rizora.core.modules.abdm.shared.constants.AbdmOtpSystem;
import com.rizora.core.modules.abdm.shared.constants.AbdmScope;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.List;

/**
 * What an OTP on {@code /profile/account/...} is <em>for</em>.
 * <p>
 * ABDM runs three flows through those two endpoints — update an email, update a mobile, re-run the
 * citizen's KYC — with the same body, the same two steps and the same pair of tokens. They differ in three
 * values, all of them here: the scope, the login hint, and <strong>who sends the OTP</strong>.
 * <p>
 * <strong>That last one is the trap, and it caught this codebase once already.</strong> When only email
 * and mobile existed, both were checked by ABDM's own sender, and {@code otpSystem} was written as a
 * constant with a comment explaining why it could not vary — that an email OTP is not UIDAI's business,
 * and neither is a mobile the citizen is adding. Reasonable, and wrong: {@link #RE_KYC} is checked by
 * UIDAI. Two agreeing samples were mistaken for a rule.
 * <p>
 * So it is a field now, and each constant states its own. Which is what should have happened the first
 * time — the cost of holding a value per flow is one line, and the cost of inferring it is a class of bug
 * that fails as a rejected OTP.
 */
@Getter
@RequiredArgsConstructor
public enum ProfileOtpPurpose {

    /**
     * Attaching an email address. The OTP goes to the address being added, from ABDM's own sender.
     * <p>
     * Note the scope: {@code email-verify}, <strong>not</strong> {@code email-link-verify}. That other one
     * is ABDM's mail-a-link mechanism, on a different endpoint, and it puts a link in the citizen's inbox
     * rather than a code.
     */
    EMAIL(AbdmScope.EMAIL_VERIFY, AbdmLoginHint.EMAIL, AbdmOtpSystem.ABDM),

    /**
     * Attaching a mobile number. The OTP goes to the number being added, from ABDM's own sender — so the
     * number need not be the one on the citizen's Aadhaar. That is the point: it is how a citizen moves
     * their ABHA to a phone they still have.
     */
    MOBILE(AbdmScope.MOBILE_VERIFY, AbdmLoginHint.MOBILE, AbdmOtpSystem.ABDM),

    /**
     * Re-running the citizen's KYC against UIDAI.
     * <p>
     * <strong>The odd one of the three, in every field.</strong> Its {@code loginId} is the citizen's ABHA
     * number rather than a contact detail; and its OTP is sent by <strong>UIDAI</strong>, which means it
     * lands on the phone registered against their <em>Aadhaar</em> — not on anything the caller supplied.
     * A citizen who no longer holds that phone cannot complete this flow, and no amount of correct code
     * here will change that.
     */
    RE_KYC(AbdmScope.RE_KYC, AbdmLoginHint.ABHA_NUMBER, AbdmOtpSystem.AADHAAR),

    /**
     * Changing the password, with UIDAI sending the OTP — so it lands on the Aadhaar-linked phone.
     * <p>
     * <strong>Its {@code loginId} is the new password.</strong> Not an identifier: the secret being set,
     * carried in the field that normally says who you are. See {@link AbdmLoginHint#PASSWORD}.
     */
    PASSWORD_CHANGE_AADHAAR_OTP(
            AbdmScope.CHANGE_PASSWORD, AbdmLoginHint.PASSWORD, AbdmOtpSystem.AADHAAR),

    /**
     * The same call as {@link #PASSWORD_CHANGE_AADHAAR_OTP} — same scope, same hint, same endpoint, same
     * body — differing in one word: <strong>ABDM sends this OTP</strong>, so it lands on the mobile
     * registered against the <em>ABHA</em> rather than the one behind the Aadhaar.
     * <p>
     * These two constants are the plainest evidence that {@code otpSystem} could never have been derived.
     * They are the same flow, and the citizen chooses which phone rings.
     */
    PASSWORD_CHANGE_ABDM_OTP(
            AbdmScope.CHANGE_PASSWORD, AbdmLoginHint.PASSWORD, AbdmOtpSystem.ABDM),

    /**
     * <strong>Deleting the citizen's ABHA, with UIDAI sending the OTP. There is no undo.</strong>
     * <p>
     * Set this beside {@link #RE_KYC} and look at what separates them: nothing but the scope. Same login
     * hint, same OTP system, same endpoint, same six digits arriving on the same phone. One refreshes the
     * citizen's KYC; this one destroys their health identity.
     * <p>
     * That is why the delete flows have their own URLs in Rizora and their own gateway, rather than being
     * a value a caller could pass to the same one.
     */
    DELETE_AADHAAR_OTP(AbdmScope.DELETE, AbdmLoginHint.ABHA_NUMBER, AbdmOtpSystem.AADHAAR),

    /** Deleting the ABHA, with ABDM sending the OTP — to the ABHA-registered phone. No undo. */
    DELETE_ABDM_OTP(AbdmScope.DELETE, AbdmLoginHint.ABHA_NUMBER, AbdmOtpSystem.ABDM),

    /**
     * Deactivating the ABHA, with UIDAI sending the OTP. <strong>Reversible</strong> — which is the only
     * thing separating it from {@link #DELETE_AADHAAR_OTP}, and the separation is one word of scope.
     */
    DEACTIVATE_AADHAAR_OTP(AbdmScope.DEACTIVATE, AbdmLoginHint.ABHA_NUMBER, AbdmOtpSystem.AADHAAR),

    /** Deactivating the ABHA, with ABDM sending the OTP. Reversible. */
    DEACTIVATE_ABDM_OTP(AbdmScope.DEACTIVATE, AbdmLoginHint.ABHA_NUMBER, AbdmOtpSystem.ABDM);

    /** The scope that says what is being proved — the part that varies by purpose. */
    private final String verifyingScope;

    /** ABDM's {@code loginHint}: what the {@code loginId} beside it holds. */
    private final String loginHint;

    /**
     * ABDM's {@code otpSystem}: <strong>who checks the proof, and therefore which phone rings.</strong>
     * Not derivable from the endpoint, not derivable from the hint — see the note on this class.
     */
    private final String otpSystem;

    /**
     * Sent identically on both halves of the flow.
     * <p>
     * <strong>{@code abha-profile}, never {@code abha-login}.</strong> The body these calls send is a
     * login's, byte for byte, and the endpoints are one word from the login endpoints. This scope is what
     * says the citizen already exists and is editing themselves rather than trying to become someone.
     */
    public List<String> scope() {
        return List.of(AbdmScope.ABHA_PROFILE, verifyingScope);
    }

    /** Whether the {@code loginId} is an ABHA number, which ABDM wants as 14 digits with no hyphens. */
    public boolean identifiesByAbhaNumber() {
        return AbdmLoginHint.ABHA_NUMBER.equals(loginHint);
    }
}
