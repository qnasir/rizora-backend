package com.rizora.core.modules.abdm.m1.profilemanagement.contact.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to start attaching an email address to a citizen's ABHA.
 * <p>
 * The email is the <em>new</em> one being added — not one the citizen already has on file. ABDM sends the
 * OTP to it, which is how ownership is proved.
 */
@Getter
@Setter
public class UpdateEmailRequest {

    /** The email address to add. Plaintext; we RSA-encrypt it before it leaves us. */
    @NotBlank(message = "email is required — the address to add to the citizen's ABHA")
    @Email(message = "email must be a valid email address")
    private String email;
}
