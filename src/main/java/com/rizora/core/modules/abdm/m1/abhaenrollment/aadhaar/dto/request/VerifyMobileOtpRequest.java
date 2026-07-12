package com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to prove the citizen owns the mobile number an OTP was just sent to.
 * <p>
 * ABDM also wants a timestamp in this body — we stamp it ourselves, since getting its format or
 * timezone wrong is a rejection and there is no reason to make 143 callers get it right.
 */
@Getter
@Setter
public class VerifyMobileOtpRequest {

    /** The enrolment in progress — the same txnId the mobile OTP was requested against. */
    @NotBlank(message = "txnId is required — use the one from the enrolment already in progress")
    private String txnId;

    /** Plaintext. We encrypt it with ABDM's public key before it leaves us — never send ciphertext. */
    @NotBlank(message = "otp is required")
    @Pattern(regexp = "^\\d{6}$", message = "otp must be the 6-digit code sent to the mobile number")
    private String otp;
}
