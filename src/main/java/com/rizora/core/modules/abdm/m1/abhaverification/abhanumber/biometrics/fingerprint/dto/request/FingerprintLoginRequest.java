package com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.biometrics.fingerprint.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to verify a citizen by a fingerprint.
 * <p>
 * No ABHA number: it was sent when the login was opened, and the transaction stands in for it now.
 */
@Getter
@Setter
public class FingerprintLoginRequest {

    /** The transaction ABDM opened when the login was requested. We store nothing, so it comes back from you. */
    @NotBlank(message = "txnId is required — use the one returned when the fingerprint login was requested")
    private String txnId;

    /**
     * The PID block your fingerprint device produced, exactly as it produced it.
     * <p>
     * Send it untouched — it is already encrypted and signed by the device, and we relay it verbatim.
     * Encrypting it again destroys it, and ABDM's rejection will not say so.
     * <p>
     * Same field name the enrolment's fingerprint call uses, unlike the face — where enrolment says
     * {@code rdPidData} and login says {@code faceAuthPid}. Their naming is not consistent; ours follows
     * whichever call you are actually making.
     */
    @NotBlank(message = "fingerPrintAuthPid is required — the PID block from the fingerprint device")
    private String fingerPrintAuthPid;
}
