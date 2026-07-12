package com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.biometrics.face.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to verify a citizen by a face capture.
 * <p>
 * No ABHA number: it was sent when the login was opened, and the transaction stands in for it now.
 */
@Getter
@Setter
public class FaceLoginRequest {

    /** The transaction ABDM opened when the login was requested. We store nothing, so it comes back from you. */
    @NotBlank(message = "txnId is required — use the one returned when the face login was requested")
    private String txnId;

    /**
     * The PID block your face device produced, exactly as it produced it.
     * <p>
     * Send it untouched — it is already encrypted and signed by the device, and we relay it verbatim.
     * Encrypting it again destroys it, and ABDM's rejection will not say so.
     * <p>
     * Named for ABDM's own field on this call. Note that the <em>enrolment</em> face endpoint takes the
     * same capture under the name {@code rdPidData} — same device, same bytes, different field. If you
     * are calling both flows, the value is interchangeable even though the key is not.
     */
    @NotBlank(message = "faceAuthPid is required — the PID block from the face device")
    private String faceAuthPid;
}
