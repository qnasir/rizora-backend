package com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to claim an ABHA address for the citizen — normally one they picked from
 * {@code GET /address-suggestions}.
 */
@Getter
@Setter
public class SetAbhaAddressRequest {

    /** The enrolment in progress. */
    @NotBlank(message = "txnId is required — use the one from the enrolment already in progress")
    private String txnId;

    /**
     * The address the citizen chose. Not shape-checked here on purpose: ABDM owns the rules for what
     * makes a valid ABHA address and changes them, and rejecting one they would have accepted is
     * worse than passing it on and relaying their answer.
     */
    @NotBlank(message = "abhaAddress is required")
    private String abhaAddress;

    /**
     * Whether this becomes the citizen's primary address. Defaults to true, which is what an
     * enrolment wants — this is usually their first and only address.
     */
    private Boolean preferred;

    /** ABDM wants 1 or 0; callers deal in true/false, and omitting it means preferred. */
    public boolean isPreferred() {
        return preferred == null || preferred;
    }
}
