package com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to have an OTP delivered to a mobile number during an ABHA enrolment,
 * so the citizen can prove they own it.
 * <p>
 * Unlike the Aadhaar OTP, this one is sent by ABDM's own sender rather than UIDAI — but that,
 * along with the scope and login hint, is our problem, not the caller's.
 */
@Getter
@Setter
public class SendMobileOtpRequest {

    /** The enrolment already in progress — from the Aadhaar send-OTP response. */
    @NotBlank(message = "txnId is required — use the one from the Aadhaar enrolment already in progress")
    private String txnId;

    /** Plaintext. We encrypt it with ABDM's public key before it leaves us — never send ciphertext. */
    @NotBlank(message = "mobile is required")
    @Pattern(regexp = "^[6-9]\\d{9}$", message = "mobile must be a 10-digit Indian mobile number")
    private String mobile;
}
