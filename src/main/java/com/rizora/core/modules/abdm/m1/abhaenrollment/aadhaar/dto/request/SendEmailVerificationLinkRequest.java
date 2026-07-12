package com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to have ABDM email the citizen a verification link.
 * <p>
 * No txnId: this acts on an ABHA that already exists, so the citizen is identified by their ABHA
 * token in the {@code X-ABHA-Token} header rather than by an enrolment in progress.
 */
@Getter
@Setter
public class SendEmailVerificationLinkRequest {

    /** Plaintext. We encrypt it with ABDM's public key before it leaves us — never send ciphertext. */
    @NotBlank(message = "email is required")
    @Email(message = "email must be a valid email address")
    private String email;
}
