package com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.biometrics.iris.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to verify a citizen by an iris scan.
 * <p>
 * No ABHA number: it was sent when the login was opened, and the transaction stands in for it now.
 */
@Getter
@Setter
public class IrisLoginRequest {

    /** The transaction ABDM opened when the login was requested. We store nothing, so it comes back from you. */
    @NotBlank(message = "txnId is required — use the one returned when the iris login was requested")
    private String txnId;

    /**
     * The PID block your iris device produced, exactly as it produced it.
     * <p>
     * Send it untouched — it is already encrypted and signed by the device, and we relay it verbatim.
     * Encrypting it again destroys it, and ABDM's rejection will not say so.
     * <p>
     * Named for ABDM's field on this call. Note the <em>enrolment</em> iris endpoint takes the identical
     * capture under the name {@code "Pid"} — capital P, and nothing like this one. Same bytes, and the
     * only thing the two field names share is that a device produced them.
     */
    @NotBlank(message = "irisAuthPid is required — the PID block from the iris device")
    private String irisAuthPid;
}
