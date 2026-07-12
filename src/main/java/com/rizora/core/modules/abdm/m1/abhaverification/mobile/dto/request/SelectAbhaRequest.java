package com.rizora.core.modules.abdm.m1.abhaverification.mobile.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to say which ABHA a mobile login was for.
 * <p>
 * The mobile flow's third call, and it exists because a mobile number is not a unique identifier: it can
 * be registered against several ABHAs. Answering the OTP proves the citizen holds the phone; it does not
 * say which of the accounts on that phone they meant. This does.
 */
@Getter
@Setter
public class SelectAbhaRequest {

    /** The transaction the OTP was answered under. We store nothing, so it comes back from you. */
    @NotBlank(message = "txnId is required — use the one from the mobile login already in progress")
    private String txnId;

    /**
     * The ABHA the citizen chose, from the accounts the verify step listed. Hyphens optional.
     * <p>
     * Plaintext, and it reaches ABDM that way. This is a choice among accounts ABDM has already told us
     * about, not a secret being offered — there is nothing here to hide.
     */
    @NotBlank(message = "abhaNumber is required — choose one of the ABHAs the verify step returned")
    @Pattern(
            regexp = "^\\d{2}-?\\d{4}-?\\d{4}-?\\d{4}$",
            message = "abhaNumber must be a 14-digit ABHA number, with or without hyphens"
                    + " (e.g. 91-1234-1234-1234 or 91123412341234)"
    )
    private String abhaNumber;
}
