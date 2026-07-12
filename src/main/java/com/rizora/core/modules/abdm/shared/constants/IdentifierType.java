package com.rizora.core.modules.abdm.shared.constants;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.regex.Pattern;

/**
 * What the hospital is identifying the citizen by, in the flows where ABDM's {@code loginHint} and
 * {@code otpSystem} are a fixed pair — that is, the enrolment flows.
 * <p>
 * ABDM splits the identifier across those two fields and they must agree: an Aadhaar OTP goes through
 * UIDAI, a mobile OTP through ABDM's own sender. Pairing them wrong is a rejection, so an enrolment
 * caller picks one value here and the pair comes out right.
 * <p>
 * <strong>The pairing does not hold everywhere.</strong> In the verification flows an ABHA number can
 * be verified by a UIDAI OTP or an ABDM one, so the hint and the system are chosen independently — see
 * {@link AbdmLoginHint} and {@link AbdmOtpSystem}, which those flows use directly. Adding a case here
 * for an identifier whose OTP system varies would encode a pairing that is false.
 */
@Getter
@RequiredArgsConstructor
public enum IdentifierType {

    AADHAAR(AbdmLoginHint.AADHAAR, AbdmOtpSystem.AADHAAR,
            Pattern.compile("^\\d{12}$"), "a 12-digit Aadhaar number"),

    MOBILE(AbdmLoginHint.MOBILE, AbdmOtpSystem.ABDM,
            Pattern.compile("^[6-9]\\d{9}$"), "a 10-digit Indian mobile number"),

    EMAIL(AbdmLoginHint.EMAIL, AbdmOtpSystem.ABDM,
            Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}$"), "a valid email address");

    /** ABDM's {@code loginHint}. */
    private final String loginHint;

    /** ABDM's {@code otpSystem} — which system actually sends the OTP. */
    private final String otpSystem;

    /** Checked before we call ABDM, so an obvious typo is not a round trip. */
    private final Pattern format;

    /** Used in the validation message; phrased for a human reading an API error. */
    private final String expected;

    public boolean matches(String identifierValue) {
        return identifierValue != null && format.matcher(identifierValue).matches();
    }
}
