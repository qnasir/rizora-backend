package com.rizora.core.modules.abdm.shared.dto.abdm;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * ABDM's body for {@code POST /profile/login/verify/user}, exactly as they define it — the step that
 * says which ABHA a login was actually for.
 * <p>
 * The ABHA number here is <strong>plaintext</strong>, like the password flow's and unlike every OTP
 * flow's. It is a choice among accounts ABDM has already told us about, not a secret being offered, so
 * there is nothing to hide and encrypting it would only make the choice unreadable.
 * <p>
 * The field is {@code "ABHANumber"} — ABDM's capitalisation, the same as the password flow's. Jackson
 * would emit {@code "abhaNumber"} and ABDM would read the field as <em>missing</em>.
 * <p>
 * The transaction token this call must carry does not appear here: it travels in the {@code T-token}
 * header, which {@link com.rizora.core.common.http.AbdmTokens} owns.
 *
 * @param abhaNumber the ABHA the citizen chose, plaintext
 * @param txnId      the transaction the OTP was answered under
 */
public record AbdmLoginVerifyUserRequest(
        @JsonProperty("ABHANumber") String abhaNumber,
        String txnId
) {
}
