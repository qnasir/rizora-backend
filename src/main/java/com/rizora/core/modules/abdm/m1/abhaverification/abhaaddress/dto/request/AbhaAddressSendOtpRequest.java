package com.rizora.core.modules.abdm.m1.abhaverification.abhaaddress.dto.request;

import com.rizora.core.modules.abdm.m1.abhaverification.abhaaddress.AbhaAddressAuthMethod;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to open a verification by ABHA address.
 * <p>
 * The address goes out <strong>encrypted</strong> on this call, unlike the search before it, which sends
 * the same value in plaintext. Both are right: the search asks how the address could be proved; this
 * begins proving it.
 */
@Getter
@Setter
public class AbhaAddressSendOtpRequest {

    /** The citizen's ABHA address, plaintext. We encrypt it before it leaves us. */
    @NotBlank(message = "abhaAddress is required")
    @Pattern(
            regexp = "^[^@\\s]+@[^@\\s]+$",
            message = "abhaAddress must look like someone@sbx — a handle, an @, and a suffix"
    )
    private String abhaAddress;

    /**
     * How the citizen will prove the address is theirs.
     * <p>
     * Call the search first if you are not sure: it says which methods this particular address supports,
     * which depends on what the citizen has linked to it.
     */
    @NotNull(message = "authMethod is required — call /search first to see which ones this address supports")
    private AbhaAddressAuthMethod authMethod;
}
