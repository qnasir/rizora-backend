package com.rizora.core.modules.abdm.m1.profilemanagement.dto.abdm;

/**
 * ABDM's body for {@code PATCH /profile/account}, exactly as they define it.
 * <p>
 * A record with one field rather than a bare string, because ABDM's PATCH takes whichever profile
 * fields it is given and leaves the rest alone. Modelling the body as a type means a future field is
 * added here, once, and cannot be smuggled into this call by accident today.
 *
 * @param profilePhoto the photo, Base64-encoded and <strong>not</strong> encrypted — see
 *                     {@link com.rizora.core.modules.abdm.m1.profilemanagement.dto.request.UpdateProfilePhotoRequest}
 */
public record AbdmUpdateProfilePhotoRequest(String profilePhoto) {
}
