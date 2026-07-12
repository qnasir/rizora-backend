package com.rizora.core.modules.abdm.m1.profilemanagement.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to change the photo on a citizen's ABHA.
 */
@Getter
@Setter
public class UpdateProfilePhotoRequest {

    /**
     * The photo, Base64-encoded. <strong>Not encrypted</strong>, and it cannot be.
     * <p>
     * ABDM's own sample names this variable "encrypted profile photo", which is misleading: RSA-OAEP
     * with their 4096-bit key can carry at most 470 bytes of plaintext, and any real photo is orders of
     * magnitude larger. There is no chunking scheme in their spec. The value is Base64 and travels as
     * Base64 — the same way the driving-licence enrolment sends its photos, which works.
     * <p>
     * Nothing else about the profile can be changed here. ABDM will accept a PATCH carrying other
     * fields, so it is worth being clear: this endpoint sends exactly one, and nothing else is touched.
     */
    @NotBlank(message = "profilePhoto is required — the photo, Base64-encoded")
    private String profilePhoto;
}
