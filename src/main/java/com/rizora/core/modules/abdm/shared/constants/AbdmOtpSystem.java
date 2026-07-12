package com.rizora.core.modules.abdm.shared.constants;

/**
 * ABDM's {@code otpSystem} — which system actually sends the OTP, and therefore which mobile number
 * it lands on: {@link #AADHAAR} means UIDAI sends it to the Aadhaar-linked mobile, {@link #ABDM} means
 * ABDM sends it to the number held against the ABHA.
 * <p>
 * Separate from {@link AbdmLoginHint} on purpose — see the note there.
 */
public final class AbdmOtpSystem {

    private AbdmOtpSystem() {}

    /** UIDAI sends the OTP, to the Aadhaar-linked mobile. */
    public static final String AADHAAR = "aadhaar";

    /** ABDM sends the OTP itself, to the mobile registered against the ABHA. */
    public static final String ABDM = "abdm";
}
