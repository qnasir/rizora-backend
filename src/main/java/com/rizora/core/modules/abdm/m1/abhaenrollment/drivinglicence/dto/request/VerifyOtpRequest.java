package com.rizora.core.modules.abdm.m1.abhaenrollment.drivinglicence.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to answer the OTP that opened a driving-licence enrolment.
 * <p>
 * ABDM also wants a timestamp in this body — we stamp it ourselves, since its format and timezone
 * are both easy to get wrong and there is no reason to make callers get them right.
 */
@Getter
@Setter
public class VerifyOtpRequest {

    /** The enrolment in progress — from the send-OTP response. */
    @NotBlank(message = "txnId is required — use the one from the enrolment already in progress")
    private String txnId;

    /** Plaintext. We encrypt it with ABDM's public key before it leaves us — never send ciphertext. */
    @NotBlank(message = "otp is required")
    @Pattern(regexp = "^\\d{6}$", message = "otp must be the 6-digit code sent to the mobile number")
    private String otp;
}
