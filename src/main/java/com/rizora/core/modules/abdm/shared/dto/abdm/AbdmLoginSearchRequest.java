package com.rizora.core.modules.abdm.shared.dto.abdm;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * ABDM's body for {@code POST /profile/login/search}, exactly as they define it.
 * <p>
 * Two things about it are easy to get wrong, and both are silent failures.
 * <p>
 * <strong>The ABHA number is plaintext.</strong> Every other place we send an ABHA number to ABDM it is
 * RSA-encrypted; here it is not. This call finds the account, so ABDM has to be able to read the number.
 * <p>
 * <strong>The field is {@code "ABHANumber"}</strong> — their capitalisation. Jackson would name it
 * {@code "abhaNumber"} from the component, and ABDM would see the field as <em>missing</em> rather than
 * misspelled, so their error would say nothing about the case.
 *
 * @param abhaNumber the citizen's 14-digit ABHA number, plaintext
 */
public record AbdmLoginSearchRequest(@JsonProperty("ABHANumber") String abhaNumber) {
}
