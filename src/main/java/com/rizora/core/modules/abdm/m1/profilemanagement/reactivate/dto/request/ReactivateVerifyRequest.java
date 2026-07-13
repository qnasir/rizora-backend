package com.rizora.core.modules.abdm.m1.profilemanagement.reactivate.dto.request;

import com.rizora.core.common.validation.Otp;
import com.rizora.core.modules.abdm.m1.profilemanagement.OtpChannel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to finish switching a deactivated ABHA back on.
 * <p>
 * ABDM's response carries the citizen's token — the one they could not have held while their account was
 * off. This call is a login, and that is what a login answers with.
 */
@Getter
@Setter
public class ReactivateVerifyRequest {

    /** The transaction the OTP was sent against. We store nothing, so it comes back from you. */
    @NotBlank(message = "txnId is required — use the one returned when the OTP was sent")
    private String txnId;

    /** The 6-digit code the citizen received. Plaintext; we encrypt it before it leaves us. */
    @NotBlank(message = "otp is required")
    @Otp
    private String otp;

    /**
     * <strong>The same channel you opened the challenge with.</strong>
     * <p>
     * It is needed again because it decides the <em>scope</em>, not merely who sent the code — an Aadhaar
     * OTP is verified under {@code aadhaar-verify} and an ABDM one under {@code mobile-verify}. ABDM matches
     * the two halves of the transaction on the scope, so sending the wrong one here fails as a rejected
     * code, with nothing to say the scope was the problem.
     */
    @NotNull(message = "otpChannel is required — the same one the OTP was requested with. It decides the"
            + " scope, and ABDM matches the two halves of the transaction on it")
    private OtpChannel otpChannel;
}
