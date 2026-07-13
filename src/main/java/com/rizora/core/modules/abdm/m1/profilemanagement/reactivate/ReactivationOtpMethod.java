package com.rizora.core.modules.abdm.m1.profilemanagement.reactivate;

import com.rizora.core.modules.abdm.shared.constants.AbdmOtpSystem;
import com.rizora.core.modules.abdm.shared.constants.AbdmScope;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.List;

/**
 * How the citizen proves themselves when switching a deactivated ABHA back on by OTP.
 * <p>
 * The two routes differ in <em>two</em> values, not one — and that is worth pausing on, because the closure
 * flows next door differ in only the OTP system:
 * <pre>
 *   Aadhaar OTP → ["abha-login", "aadhaar-verify", "re-activate"]   otpSystem: aadhaar
 *   ABHA OTP    → ["abha-login", "mobile-verify",  "re-activate"]   otpSystem: abdm
 * </pre>
 * The verifying scope moves with the OTP system. Carrying only one of the two across would send ABDM a
 * request that names UIDAI as the checker while claiming the mobile was verified, and the failure would
 * arrive as a rejected code.
 * <p>
 * Both are held here and handed to <em>both</em> halves of the flow, so the request and the verify cannot
 * disagree — ABDM matches them on the scope, and a mismatch reads as a bad OTP rather than as the scope
 * error it is.
 */
@Getter
@RequiredArgsConstructor
public enum ReactivationOtpMethod {

    /** UIDAI checks it, and the code lands on the mobile behind the citizen's Aadhaar. */
    AADHAAR_OTP(AbdmScope.AADHAAR_VERIFY, AbdmOtpSystem.AADHAAR),

    /**
     * ABDM checks it, and the code lands on the mobile registered against the ABHA.
     * <p>
     * ABDM's own name for this route is "ABHA OTP", but the scope they give it is {@code mobile-verify} —
     * because what is being proved is the mobile, not the ABHA. Their word, kept as they wrote it.
     */
    MOBILE_OTP(AbdmScope.MOBILE_VERIFY, AbdmOtpSystem.ABDM);

    /** Which credential is being checked — and it moves with the OTP system. See the note on this class. */
    private final String verifyingScope;

    /** ABDM's {@code otpSystem}: who checks the proof, and therefore which phone rings. */
    private final String otpSystem;

    /**
     * Sent identically on both halves.
     * <p>
     * <strong>{@code abha-login}, not {@code abha-profile}.</strong> A reactivation is a login — the
     * citizen has no token to act with, because their ABHA is switched off — and the scope says so. Compare
     * a deactivation, which narrows {@code abha-profile} and needs the very token this flow exists to hand
     * back.
     */
    public List<String> scope() {
        return List.of(AbdmScope.ABHA_LOGIN, verifyingScope, AbdmScope.RE_ACTIVATE);
    }
}
