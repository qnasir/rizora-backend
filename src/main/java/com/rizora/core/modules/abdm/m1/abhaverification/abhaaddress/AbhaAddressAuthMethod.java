package com.rizora.core.modules.abdm.m1.abhaverification.abhaaddress;

import com.rizora.core.modules.abdm.shared.constants.AbdmAuthMethod;
import com.rizora.core.modules.abdm.shared.constants.AbdmOtpSystem;
import com.rizora.core.modules.abdm.shared.constants.AbdmScope;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.List;

/**
 * How the citizen proves an ABHA address is theirs.
 * <p>
 * Every method here reaches the same PHR endpoints with the same {@code loginHint: "abha-address"}, and
 * differs only in the scope and the OTP system. All five ABDM offers are here, and each was one constant
 * rather than another gateway — which is what the type was built for.
 * <p>
 * <strong>The flow scope is not constant, and that is the surprise.</strong> The OTP methods run under
 * {@code abha-address-login}; the biometrics run under {@code abha-login} — the ABHA-number flow's scope
 * — while still sending the ABHA-address login hint, to the same endpoint.
 * <p>
 * On first sight that reads like a copy-paste from the ABHA-number login, and ABDM's fingerprint sample
 * carries other marks of exactly that (its own cURL says {@code aadhaar-face-verify} on a fingerprint
 * call, and points at {@code /profile/login/verify} rather than the PHR path). But the face and iris
 * bodies do the same thing independently, and cleanly. <strong>All three biometrics agree, so it is the
 * rule and not a slip</strong> — the flow scope is a field here, chosen per method, rather than a constant
 * we assume.
 * <p>
 * A wrong flow scope does not fail at request time. It fails at verify, reported as a rejected capture —
 * so this is worth stating rather than tidying. If ABDM ever aligns the two, it is one word per constant.
 */
@Getter
@RequiredArgsConstructor
public enum AbhaAddressAuthMethod {

    /** An OTP from ABDM's own sender, to the mobile registered against the ABHA address. */
    MOBILE_OTP(
            AbdmScope.ABHA_ADDRESS_LOGIN,
            AbdmScope.MOBILE_VERIFY,
            AbdmOtpSystem.ABDM,
            AbdmAuthMethod.OTP
    ),

    /**
     * An OTP from UIDAI, to the mobile linked to the Aadhaar behind the address — which the citizen may
     * no longer have. Against {@link #MOBILE_OTP}, the only real difference is which phone rings.
     */
    AADHAAR_OTP(
            AbdmScope.ABHA_ADDRESS_LOGIN,
            AbdmScope.AADHAAR_VERIFY,
            AbdmOtpSystem.AADHAAR,
            AbdmAuthMethod.OTP
    ),

    /**
     * A fingerprint, matched against UIDAI. ABDM's word for it is {@code bio}.
     * <p>
     * Note the flow scope: {@code abha-login}, not the {@code abha-address-login} the OTP methods above
     * send to the very same endpoint. That is ABDM's, exactly as their runnable body has it — see the
     * note on this class before changing it.
     */
    FINGERPRINT(
            AbdmScope.ABHA_LOGIN,
            AbdmScope.AADHAAR_BIO_VERIFY,
            AbdmOtpSystem.AADHAAR,
            AbdmAuthMethod.BIO
    ),

    /**
     * A face capture, matched against UIDAI.
     * <p>
     * Runs under {@code abha-login} like the fingerprint does — and that second, independent sample is
     * what turns the oddity into a rule rather than a typo. See the note on this class.
     */
    FACE(
            AbdmScope.ABHA_LOGIN,
            AbdmScope.AADHAAR_FACE_VERIFY,
            AbdmOtpSystem.AADHAAR,
            AbdmAuthMethod.FACE
    ),

    /**
     * An iris scan, matched against UIDAI. The third biometric to run under {@code abha-login}, and with
     * it the pattern is no longer in doubt.
     */
    IRIS(
            AbdmScope.ABHA_LOGIN,
            AbdmScope.AADHAAR_IRIS_VERIFY,
            AbdmOtpSystem.AADHAAR,
            AbdmAuthMethod.IRIS
    );

    /** Which login this is — and it is <em>not</em> the same for every method. See the class note. */
    private final String flowScope;

    /** The scope that says which credential is being checked. */
    private final String verifyingScope;

    /** ABDM's {@code otpSystem}: who checks the proof, and for an OTP, which mobile it lands on. */
    private final String otpSystem;

    /** ABDM's {@code authMethods} value on the verify, and therefore which auth block it carries. */
    private final String authMethod;

    /**
     * Sent on <em>both</em> halves of the login, identically.
     * <p>
     * Unlike the find-ABHA flow, whose two halves deliberately disagree, these must match — ABDM pairs
     * the request and the verify on the scope, and a mismatch fails as a bad OTP or a bad capture rather
     * than as a scope error. One method, one list, handed to both calls.
     */
    public List<String> scope() {
        return List.of(flowScope, verifyingScope);
    }

    /** Whether the citizen answers with a code they were sent, or with a capture from a device. */
    public boolean isOtp() {
        return AbdmAuthMethod.OTP.equals(authMethod);
    }
}
