package com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.request;

import com.rizora.core.modules.abdm.shared.constants.IdentifierType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to start an ABHA enrolment. Everything ABDM needs beyond this —
 * the scope, the login hint, the OTP system, the encryption — we fill in.
 * <p>
 * The session token is not here: it travels in the {@code X-ABDM-Session-Token} header, so the
 * body stays purely the citizen's details.
 */
@Getter
@Setter
public class SendOtpRequest {

    @NotNull(message = "identifierType is required, and must be one of: AADHAAR")
    private IdentifierType identifierType;

    /** Plaintext. We encrypt it with ABDM's public key before it leaves us — never send ciphertext. */
    @NotBlank(message = "identifierValue is required")
    private String identifierValue;

    /**
     * Leave unset when requesting the first OTP of an enrolment. ABDM issues a txnId in the
     * response; pass it back here only when re-requesting an OTP for a transaction already open.
     */
    private String txnId;
}
