package com.rizora.core.modules.abdm.m1.abhaverification.abhaaddress.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

/**
 * An ABHA address, on its own. Used by the search, which asks how the address could be proved.
 */
@Getter
@Setter
public class AbhaAddressRequest {

    /**
     * The citizen's ABHA address — their {@code someone@sbx} handle. Plaintext.
     * <p>
     * Not the same thing as an ABHA <em>number</em>. The number is 14 digits and identifies the account;
     * the address is what the citizen actually types to reach their own health record.
     * <p>
     * Deliberately validated loosely: ABDM has changed which suffixes it issues ({@code @sbx},
     * {@code @abdm}) and a strict list here would reject a citizen for a reason that has nothing to do
     * with them. We check the shape and let ABDM judge the rest.
     */
    @NotBlank(message = "abhaAddress is required")
    @Pattern(
            regexp = "^[^@\\s]+@[^@\\s]+$",
            message = "abhaAddress must look like someone@sbx — a handle, an @, and a suffix"
    )
    private String abhaAddress;
}
