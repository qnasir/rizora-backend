package com.rizora.core.modules.abdm.m1.benefit.childabha.dto.abdm;

/**
 * ABDM's body for the child-ABHA update — {@code PATCH /profile/account}.
 * <p>
 * The same ABDM endpoint the profile-management module patches to change a photo, with an entirely
 * different body and an entirely different way of saying <em>whose</em> profile is meant: that call names
 * the citizen by their {@code X-token}, and this one names the child by an ABHA number in the body while
 * sending no citizen token at all.
 * <p>
 * A separate record rather than a shared one, because the two have no field in common and nothing but the
 * URL connects them.
 *
 * @param abhaNumber the child's ABHA number, 14 digits, <strong>plaintext</strong>
 * @param dob        the date of birth as one string — where creating the child took three fields
 */
public record AbdmChildProfileUpdateRequest(String abhaNumber, String dob, String name, String gender) {
}
