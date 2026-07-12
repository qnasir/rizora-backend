package com.rizora.core.modules.abdm.m1.abhaverification.aadhaar.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to open a verification by Aadhaar number.
 */
@Getter
@Setter
public class AadhaarSendOtpRequest {

    /**
     * The citizen's 12-digit Aadhaar number, plaintext. We encrypt it before it leaves us.
     * <p>
     * The OTP goes to the mobile UIDAI has on file against this Aadhaar — not to any number the citizen
     * gave their ABHA, and not to one you hold. If they no longer have that phone, this flow cannot
     * complete and one of the ABHA-number methods is the way in.
     */
    @NotBlank(message = "aadhaarNumber is required")
    @Pattern(regexp = "^\\d{12}$", message = "aadhaarNumber must be a 12-digit Aadhaar number")
    private String aadhaarNumber;
}
