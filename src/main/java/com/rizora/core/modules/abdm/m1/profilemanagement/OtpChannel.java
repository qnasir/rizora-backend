package com.rizora.core.modules.abdm.m1.profilemanagement;

/**
 * Who sends the OTP — and therefore <strong>which phone rings</strong>.
 * <p>
 * ABDM offers the citizen this choice on more than one profile flow: changing a password, and deleting an
 * ABHA. In both cases the two requests are identical but for ABDM's {@code otpSystem}, so the choice is
 * the caller's to make and ours to carry.
 * <p>
 * It is not a formality. A citizen who has changed their mobile number and never told UIDAI can receive an
 * {@link #ABDM} code and cannot receive an {@link #AADHAAR} one — the flow is the same, and only one of
 * them can be completed.
 * <p>
 * Deliberately <em>not</em> carrying the {@code ProfileOtpPurpose} it maps to: the same channel means a
 * different purpose in each flow ({@code PASSWORD_CHANGE_ABDM_OTP} in one, {@code DELETE_ABDM_OTP} in the
 * other), and the two must not be reachable from one another. Each service does its own mapping, in one
 * short switch, where the reader can see which flow they are in.
 */
public enum OtpChannel {

    /**
     * UIDAI sends it — to the mobile registered against the citizen's <em>Aadhaar</em>. Not necessarily a
     * phone they still hold.
     */
    AADHAAR,

    /** ABDM sends it — to the mobile registered against their <em>ABHA</em>. */
    ABDM
}
