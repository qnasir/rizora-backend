package com.rizora.core.modules.abdm.shared.constants;

/**
 * ABDM's {@code scope} values. A scope says what the OTP is <em>for</em>; the same
 * {@code /enrollment/request/otp} endpoint serves several flows and only the scope tells them apart.
 */
public final class AbdmScope {

    private AbdmScope() {}

    /** Enrolling a new ABHA. */
    public static final String ABHA_ENROL = "abha-enrol";

    /** Acting on an existing ABHA's profile, rather than creating one. */
    public static final String ABHA_PROFILE = "abha-profile";

    /**
     * Proving the citizen owns a mobile number. Never sent alone — it narrows a broader scope,
     * so ABDM expects it alongside the one naming the flow (here, {@link #ABHA_ENROL}).
     */
    public static final String MOBILE_VERIFY = "mobile-verify";

    /** Proving the citizen owns an email address. Narrows {@link #ABHA_PROFILE}, as above. */
    public static final String EMAIL_LINK_VERIFY = "email-link-verify";

    /**
     * Marks an enrolment as going through the driving-licence route. The DL flow shares ABDM's
     * enrolment endpoints with the Aadhaar one, and this is the only thing in the request that tells
     * them apart — leave it off and the same call is read as an Aadhaar enrolment.
     */
    public static final String DL_FLOW = "dl-flow";
}
