package com.rizora.core.modules.abdm.shared.constants;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.regex.Pattern;

/**
 * What the hospital is identifying the citizen by.
 * <p>
 * ABDM splits this across two fields that must agree — {@code loginHint} and {@code otpSystem}
 * (an Aadhaar OTP goes through UIDAI, a mobile OTP through ABDM's own sender). Pairing them wrong
 * is a rejection, so callers pick one value and this enum keeps the pair correct.
 */
@Getter
@RequiredArgsConstructor
public enum IdentifierType {

    AADHAAR("aadhaar", "aadhaar", Pattern.compile("^\\d{12}$"), "a 12-digit Aadhaar number"),

    MOBILE("mobile", "abdm", Pattern.compile("^[6-9]\\d{9}$"), "a 10-digit Indian mobile number"),

    EMAIL("email", "abdm", Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}$"), "a valid email address");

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
