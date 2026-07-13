package com.rizora.core.modules.abdm.m1.profilemanagement.rekyc.dto.request;

import com.rizora.core.common.validation.AbhaNumber;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to start a re-KYC.
 * <p>
 * The ABHA number names the citizen whose KYC is being refreshed. It is <em>not</em> where the OTP goes —
 * UIDAI sends that, to the mobile registered against the citizen's Aadhaar. Nothing in this request can
 * change that, and nothing about it is a contact detail.
 */
@Getter
@Setter
public class RekycOtpRequest {

    /**
     * The citizen's 14-digit ABHA number, plaintext. We encrypt it before it leaves us.
     * <p>
     * Both forms are accepted — {@code 91-1234-1234-1234} and {@code 91123412341234} — because that is how
     * it is printed on the card a hospital is reading it from. We settle on the one form ABDM wants.
     */
    @NotBlank(message = "abhaNumber is required — the citizen whose KYC is being refreshed")
    @AbhaNumber
    private String abhaNumber;
}
