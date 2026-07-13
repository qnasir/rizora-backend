package com.rizora.core.modules.abdm.m1.abhaverification.abhaaddress.dto.abdm;

/**
 * ABDM's body for {@code POST /phr/web/login/abha/search}, exactly as they define it.
 * <p>
 * <strong>The address is plaintext here.</strong> The very next call sends the same address
 * RSA-encrypted, as the {@code loginId}. Both are correct: this call only asks <em>how</em> the address
 * could be proved, which is not a secret; the next one begins proving it, which is.
 *
 * @param abhaAddress the citizen's ABHA address, e.g. {@code someone@sbx} — plaintext
 */
public record AbdmAbhaAddressSearchRequest(String abhaAddress) {
}
