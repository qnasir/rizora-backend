package com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to finish an ABHA enrolment. ABDM's nested {@code authData} / {@code otp} /
 * {@code consent} structure, the auth method and the consent version are all filled in by us.
 */
@Getter
@Setter
public class CreateAbhaRequest {

    /** The txnId from the send-OTP response. */
    @NotBlank(message = "txnId is required — use the one returned when the OTP was sent")
    private String txnId;

    /** Plaintext. We encrypt it with ABDM's public key before it leaves us — never send ciphertext. */
    @NotBlank(message = "otp is required")
    @Pattern(regexp = "^\\d{6}$", message = "otp must be the 6-digit code sent to the citizen")
    private String otp;

    /**
     * Optional. The mobile number the citizen wants ABHA communication on — sent in plaintext, as
     * ABDM expects. Leave it out and ABDM uses the number already linked to the Aadhaar.
     */
    @Pattern(regexp = "^[6-9]\\d{9}$", message = "mobile must be a 10-digit Indian mobile number")
    private String mobile;
}
