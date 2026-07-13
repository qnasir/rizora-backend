package com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.dto.request;

import com.rizora.core.common.validation.AbhaNumber;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to open a verification by ABHA number, with a UIDAI OTP.
 * <p>
 * One field. Everything else ABDM needs — the scope, the login hint, the OTP system — is decided by
 * which endpoint was called, so there is nothing for the caller to get wrong.
 */
@Getter
@Setter
public class AbhaNumberRequest {

    /**
     * The citizen's 14-digit ABHA number, plaintext. We encrypt it before it leaves us.
     * <p>
     * Both the forms a citizen sees on their card are accepted — {@code 91-1234-1234-1234} and
     * {@code 91123412341234} — because hospitals will be reading these off a card or a screen and it
     * would be a poor API that rejected the hyphens people are shown. The gateway settles on the one
     * form ABDM wants before encrypting.
     */
    @NotBlank(message = "abhaNumber is required")
    @AbhaNumber
    private String abhaNumber;
}
