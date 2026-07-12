package com.rizora.core.modules.abdm.m1.abhaverification.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to close a verification by ABHA number.
 * <p>
 * The scope is not asked for: it has to match the one the OTP was requested under, and there is
 * exactly one right answer, so the endpoint supplies it rather than letting a caller get it wrong.
 */
@Getter
@Setter
public class VerifyOtpRequest {

    /** The transaction ABDM opened when the OTP was sent. We store nothing, so it comes back from you. */
    @NotBlank(message = "txnId is required — use the one returned when the OTP was sent")
    private String txnId;

    /** Plaintext. We encrypt it with ABDM's public key before it leaves us — never send ciphertext. */
    @NotBlank(message = "otp is required")
    @Pattern(regexp = "^\\d{6}$", message = "otp must be the 6-digit code sent to the citizen's mobile")
    private String otp;
}
