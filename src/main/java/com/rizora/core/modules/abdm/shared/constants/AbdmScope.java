package com.rizora.core.modules.abdm.shared.constants;

/**
 * ABDM's {@code scope} values. A scope says what the OTP is <em>for</em>; the same
 * {@code /enrollment/request/otp} endpoint serves several flows and only the scope tells them apart.
 */
public final class AbdmScope {

    private AbdmScope() {}

    /** Enrolling a new ABHA. */
    public static final String ABHA_ENROL = "abha-enrol";

    /**
     * Verifying an existing ABHA — logging the citizen in, rather than creating them. Names the flow;
     * the scope alongside it says which credential is being checked ({@link #AADHAAR_VERIFY},
     * {@link #MOBILE_VERIFY}, and so on).
     */
    public static final String ABHA_LOGIN = "abha-login";

    /**
     * Proving the citizen owns the Aadhaar behind the ABHA, via a UIDAI OTP. Never sent alone — it
     * narrows {@link #ABHA_LOGIN}.
     */
    public static final String AADHAAR_VERIFY = "aadhaar-verify";

    /**
     * Proving the citizen knows the password on their ABHA. Narrows {@link #ABHA_LOGIN}, like the two
     * above — but unlike them there is no OTP and so no transaction behind it.
     */
    public static final String PASSWORD_VERIFY = "password-verify";

    /**
     * Proving the citizen is who the Aadhaar says, by a face capture checked against UIDAI. Narrows
     * {@link #ABHA_LOGIN}.
     * <p>
     * Note it names <em>Aadhaar</em>, not the ABHA: the face is matched against UIDAI's record, which is
     * why this flow still asks for {@code otpSystem: "aadhaar"} even though no OTP is sent anywhere.
     */
    public static final String AADHAAR_FACE_VERIFY = "aadhaar-face-verify";

    /**
     * Proving the citizen is who the Aadhaar says, by a fingerprint checked against UIDAI. Narrows
     * {@link #ABHA_LOGIN}.
     * <p>
     * Note the inconsistency, which is ABDM's and not ours: the scope says {@code bio} where the face's
     * says {@code face}. Their auth method for a fingerprint is {@code bio} too — they name this one
     * after the mechanism and the other biometrics after the trait.
     */
    public static final String AADHAAR_BIO_VERIFY = "aadhaar-bio-verify";

    /**
     * Proving the citizen is who the Aadhaar says, by an iris scan checked against UIDAI. Narrows
     * {@link #ABHA_LOGIN}.
     */
    public static final String AADHAAR_IRIS_VERIFY = "aadhaar-iris-verify";

    /**
     * Logging in by ABHA <em>address</em> — the citizen's {@code someone@sbx} handle.
     * <p>
     * A different scope from {@link #ABHA_LOGIN}, and not interchangeable with it: this one belongs to
     * ABDM's PHR endpoints ({@code /phr/web/login/...}), where an ABHA address rather than an ABHA
     * number identifies the citizen. Sending {@code abha-login} there, or this on the profile endpoints,
     * is rejected.
     */
    public static final String ABHA_ADDRESS_LOGIN = "abha-address-login";

    /**
     * Looking an ABHA up from a mobile number, when the caller does not know the ABHA number.
     * <p>
     * <strong>Sent on the way in and dropped on the way out.</strong> The Find-ABHA flow carries this
     * alongside {@code abha-login} when it requests the OTP, and then <em>omits</em> it when it verifies
     * the OTP — the two halves of that transaction deliberately do not agree on the scope. That is
     * unique to this flow, contradicts the rule every other login here follows, and it is ABDM's, not
     * ours: all six of their sample bodies do it.
     */
    public static final String SEARCH_ABHA = "search-abha";

    /** Acting on an existing ABHA's profile, rather than creating one. */
    public static final String ABHA_PROFILE = "abha-profile";

    /**
     * Proving the citizen owns a mobile number. Never sent alone — it narrows a broader scope, so ABDM
     * expects it alongside the one naming the flow: with {@link #ABHA_ENROL} when a mobile is being
     * added to an enrolment, and with {@link #ABHA_LOGIN} when an ABHA-registered mobile is being used
     * to verify an existing ABHA. Same scope, two different flows — the scope beside it decides which.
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
