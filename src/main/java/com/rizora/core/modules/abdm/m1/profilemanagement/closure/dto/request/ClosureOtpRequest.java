package com.rizora.core.modules.abdm.m1.profilemanagement.closure.dto.request;

import com.rizora.core.common.validation.AbhaNumber;
import com.rizora.core.modules.abdm.m1.profilemanagement.OtpChannel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to open a deactivation or a deletion by OTP.
 * <p>
 * <strong>This call neither deactivates nor deletes anything.</strong> It sends the citizen a code. The
 * verify step is what acts.
 * <p>
 * Note there is no field here saying <em>which</em> of the two is meant — that is decided by the URL. See
 * {@code AccountClosureAction}.
 */
@Getter
@Setter
public class ClosureOtpRequest {

    /**
     * The citizen's 14-digit ABHA number. Plaintext; we encrypt it before it leaves us, and hyphens are
     * accepted.
     */
    @NotBlank(message = "abhaNumber is required — the ABHA this concerns")
    @AbhaNumber
    private String abhaNumber;

    /**
     * Who should send the OTP: {@code AADHAAR} or {@code ABDM} — and therefore which phone rings.
     * <p>
     * {@code AADHAAR} reaches the mobile behind the citizen's Aadhaar, which they may no longer hold;
     * {@code ABDM} reaches the one registered against their ABHA. A citizen who has changed numbers and
     * never told UIDAI can complete one route and not the other.
     */
    @NotNull(message = "otpChannel is required — AADHAAR (to the Aadhaar-linked phone) or ABDM"
            + " (to the ABHA-registered phone)")
    private OtpChannel otpChannel;
}
