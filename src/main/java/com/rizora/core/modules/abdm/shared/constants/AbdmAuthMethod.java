package com.rizora.core.modules.abdm.shared.constants;

/**
 * ABDM's {@code authMethods} values — how the citizen proves who they are.
 */
public final class AbdmAuthMethod {

    private AbdmAuthMethod() {}

    /** A one-time password, sent to the Aadhaar-linked mobile or to ABDM's own sender. */
    public static final String OTP = "otp";

    /**
     * A fingerprint read from a device. The device signs the capture itself, so unlike an OTP there
     * is no challenge to open first and no transaction to refer back to.
     * <p>
     * Note ABDM calls this one "bio" while naming the other biometrics after the trait itself —
     * {@link #FACE} — so these are not interchangeable, even though all three are biometrics to us.
     */
    public static final String BIO = "bio";

    /** A face capture from an RD-compliant device. */
    public static final String FACE = "face";

    /** An iris scan from a device. */
    public static final String IRIS = "iris";

    /**
     * The password the citizen set on their ABHA. The odd one out: every other method here is a
     * challenge ABDM issues and the citizen answers, so it opens a transaction. A password does not —
     * the citizen already holds the secret, so there is no {@code txnId} in that flow at all.
     */
    public static final String PASSWORD = "password";
}
