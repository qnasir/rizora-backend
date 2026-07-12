package com.rizora.core.modules.abdm.m1.findabha.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to find the ABHAs registered against a mobile number.
 */
@Getter
@Setter
public class FindAbhaSearchRequest {

    /** The citizen's mobile number, plaintext. We encrypt it before it leaves us. */
    @NotBlank(message = "mobile is required")
    @Pattern(regexp = "^[6-9]\\d{9}$", message = "mobile must be a 10-digit Indian mobile number")
    private String mobile;
}
