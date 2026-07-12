package com.rizora.core.modules.abdm.m1.findabha;

import com.rizora.core.modules.abdm.shared.constants.AbdmAuthMethod;
import com.rizora.core.modules.abdm.shared.constants.AbdmOtpSystem;
import com.rizora.core.modules.abdm.shared.constants.AbdmScope;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.List;

/**
 * How the citizen proves the ABHA a search found is theirs.
 * <p>
 * <strong>Two scopes, not one — and this is the whole reason the type exists.</strong> Everywhere else
 * in Rizora, the call that requests a challenge and the call that answers it must send the
 * <em>identical</em> scope: ABDM matches the two halves of the transaction on it, and a mismatch fails
 * as a bad OTP rather than as a scope error. That rule is enforced by
 * {@link com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.AbhaNumberLoginMethod}, which
 * carries one scope and hands it to both halves.
 * <p>
 * Find-ABHA breaks it. The request carries {@code search-abha}; the verify <em>drops</em> it:
 * <pre>
 *   request: ["abha-login", "search-abha", "mobile-verify"]
 *   verify:  ["abha-login",                "mobile-verify"]
 * </pre>
 * That is ABDM's, not ours — all six of their sample bodies do it, consistently, across every auth
 * method. Reusing the ABHA-number enum here would have sent {@code search-abha} on the verify too, and
 * the failure would have looked like a rejected OTP.
 * <p>
 * So both scopes are named here, side by side, where the difference between them can be seen rather
 * than inferred.
 */
@Getter
@RequiredArgsConstructor
public enum FindAbhaAuthMethod {

    /** An OTP from ABDM's own sender, to the mobile that was searched. */
    MOBILE_OTP(AbdmScope.MOBILE_VERIFY, AbdmOtpSystem.ABDM, AbdmAuthMethod.OTP),

    /** An OTP from UIDAI, to the mobile linked to the Aadhaar behind the ABHA. */
    AADHAAR_OTP(AbdmScope.AADHAAR_VERIFY, AbdmOtpSystem.AADHAAR, AbdmAuthMethod.OTP),

    /** A fingerprint, matched against UIDAI. ABDM's word for it is {@code bio}. */
    FINGERPRINT(AbdmScope.AADHAAR_BIO_VERIFY, AbdmOtpSystem.AADHAAR, AbdmAuthMethod.BIO),

    /** A face capture, matched against UIDAI. */
    FACE(AbdmScope.AADHAAR_FACE_VERIFY, AbdmOtpSystem.AADHAAR, AbdmAuthMethod.FACE),

    /** An iris scan, matched against UIDAI. */
    IRIS(AbdmScope.AADHAAR_IRIS_VERIFY, AbdmOtpSystem.AADHAAR, AbdmAuthMethod.IRIS);

    /** The scope that says which credential is being checked — the only part that varies by method. */
    private final String verifyingScope;

    /** ABDM's {@code otpSystem}: who checks the proof, and for an OTP, which mobile it lands on. */
    private final String otpSystem;

    /** ABDM's {@code authMethods} value on the verify, and therefore which auth block it carries. */
    private final String authMethod;

    /** Requesting the challenge: {@code search-abha} is present. */
    public List<String> requestScope() {
        return List.of(AbdmScope.ABHA_LOGIN, AbdmScope.SEARCH_ABHA, verifyingScope);
    }

    /** Answering it: {@code search-abha} is gone. Not a mistake — see the note on this class. */
    public List<String> verifyScope() {
        return List.of(AbdmScope.ABHA_LOGIN, verifyingScope);
    }

    /** Whether the citizen answers with a code they were sent, or with a capture from a device. */
    public boolean isOtp() {
        return AbdmAuthMethod.OTP.equals(authMethod);
    }
}
