package com.rizora.core.modules.abdm.m1.benefit.profileupdate.dto.abdm;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * ABDM's body for the benefit profile update — {@code PATCH /profile/account}.
 * <p>
 * The <strong>third</strong> distinct body Rizora sends to that one path. The profile-management module
 * patches a photo there, the child module patches a child's name and date of birth there, and this
 * patches a citizen's mobile and account status. They share the URL, the verb, and nothing else — not one
 * field name in common beyond the ABHA number, and not even the header that names the scheme.
 * <p>
 * Separate records for each, therefore. A shared "profile patch" type would have to hold the union of
 * three unrelated field sets and could not stop any of them being sent to the wrong flow.
 *
 * @param abhaNumber    the citizen's ABHA number, 14 digits, <strong>plaintext</strong>
 * @param accountStatus what the account becomes. Relayed verbatim — see the note on the inbound request.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AbdmBenefitProfileUpdateRequest(
        String abhaNumber,
        String mobile,
        String accountStatus,
        String profilePhoto
) {
}
