package com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.password.dto.request;

import com.rizora.core.common.validation.AbhaNumber;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to verify a citizen by the password on their ABHA.
 * <p>
 * No {@code txnId}: nothing was sent to the citizen, so there is no transaction to refer back to. The
 * search step before this one does not open one either — it only tells you the ABHA exists.
 */
@Getter
@Setter
public class VerifyPasswordRequest {

    /**
     * The citizen's 14-digit ABHA number. Hyphens optional.
     * <p>
     * Unlike the OTP flows, this one reaches ABDM in <strong>plaintext</strong> — they identify the
     * account from it, so it cannot be encrypted. It is the password beside it that we encrypt.
     */
    @NotBlank(message = "abhaNumber is required")
    @AbhaNumber
    private String abhaNumber;

    /** Plaintext. We encrypt it with ABDM's public key before it leaves us — never send ciphertext. */
    @NotBlank(message = "password is required")
    private String password;
}
