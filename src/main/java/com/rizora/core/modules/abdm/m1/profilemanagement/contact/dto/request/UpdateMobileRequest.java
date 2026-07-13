package com.rizora.core.modules.abdm.m1.profilemanagement.contact.dto.request;

import com.rizora.core.common.validation.Mobile;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to start attaching a mobile number to a citizen's ABHA.
 * <p>
 * The number is the <em>new</em> one being added. ABDM's own sender delivers the OTP to it, which is how
 * ownership is proved — so a number the citizen does not actually hold cannot be attached.
 */
@Getter
@Setter
public class UpdateMobileRequest {

    /** The mobile number to add. Plaintext; we RSA-encrypt it before it leaves us. */
    @NotBlank(message = "mobile is required — the number to add to the citizen's ABHA")
    @Mobile
    private String mobile;
}
