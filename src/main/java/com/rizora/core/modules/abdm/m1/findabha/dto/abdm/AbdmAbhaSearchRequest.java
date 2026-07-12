package com.rizora.core.modules.abdm.m1.findabha.dto.abdm;

import java.util.List;

/**
 * ABDM's body for {@code POST /profile/account/abha/search}, exactly as they define it.
 *
 * @param scope  always just {@code search-abha} — nothing narrows it, because nothing is being proved
 *               yet. This call only asks what exists.
 * @param mobile the mobile number, RSA-encrypted and Base64-encoded
 */
public record AbdmAbhaSearchRequest(List<String> scope, String mobile) {
}
