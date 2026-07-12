package com.rizora.core.modules.abdm.m1.abhaenrollment.drivinglicence.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to open an ABHA enrolment by driving licence.
 * <p>
 * The driving-licence route starts from the citizen's mobile number, not from the licence itself —
 * the licence details come later, once the mobile is proven.
 */
@Getter
@Setter
public class SendOtpRequest {

    /** Plaintext. We encrypt it with ABDM's public key before it leaves us — never send ciphertext. */
    @NotBlank(message = "mobile is required")
    @Pattern(regexp = "^[6-9]\\d{9}$", message = "mobile must be a 10-digit Indian mobile number")
    private String mobile;
}
