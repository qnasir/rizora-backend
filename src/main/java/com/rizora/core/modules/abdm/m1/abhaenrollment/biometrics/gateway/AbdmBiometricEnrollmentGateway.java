package com.rizora.core.modules.abdm.m1.abhaenrollment.biometrics.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.abhaenrollment.biometrics.dto.request.FaceEnrolRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.biometrics.dto.request.FingerprintEnrolRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.biometrics.dto.request.IrisEnrolRequest;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmEnrolByAadhaarRequest;
import com.rizora.core.modules.abdm.shared.encryption.AbdmEncryptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Translates our biometric enrolment requests into ABDM's. Responses go back to the caller untouched.
 */
@Component
@RequiredArgsConstructor
public class AbdmBiometricEnrollmentGateway {

    private final AbdmClient abdmClient;
    private final AbdmEncryptionService abdmEncryptionService;

    /**
     * Enrols the citizen from a fingerprint.
     * <p>
     * Lands on the same {@code enrol/byAadhaar} endpoint the OTP flow's final step does — the
     * difference is entirely in the body: {@code authMethods: ["bio"]} and a {@code bio} block where
     * the OTP flow puts an {@code otp} one.
     * <p>
     * Only the Aadhaar number is encrypted here. The PID block arrives already encrypted and signed
     * by the device, and is relayed exactly as received.
     */
    public JsonNode enrolByFingerprint(String sessionToken, FingerprintEnrolRequest request) {

        String encryptedAadhaar = abdmEncryptionService.encrypt(
                request.getAadhaarNumber(),
                sessionToken
        );

        AbdmEnrolByAadhaarRequest abdmRequest = AbdmEnrolByAadhaarRequest.byBio(
                new AbdmEnrolByAadhaarRequest.Bio(
                        encryptedAadhaar,
                        request.getFingerPrintAuthPid(),
                        request.getMobile()
                )
        );

        return enrol(sessionToken, abdmRequest);
    }

    /**
     * Enrols the citizen from a face capture.
     * <p>
     * Structurally the same as {@link #enrolByFingerprint}, but not a variant of it: ABDM names the
     * auth method after the trait here ({@code face}, where a fingerprint is {@code bio}) and names
     * the PID field {@code rdPidData} rather than {@code fingerPrintAuthPid}.
     * <p>
     * As with the fingerprint, only the Aadhaar number is encrypted. The PID block arrives already
     * encrypted and signed by the device, and is relayed exactly as received.
     */
    public JsonNode enrolByFace(String sessionToken, FaceEnrolRequest request) {

        String encryptedAadhaar = abdmEncryptionService.encrypt(
                request.getAadhaarNumber(),
                sessionToken
        );

        AbdmEnrolByAadhaarRequest abdmRequest = AbdmEnrolByAadhaarRequest.byFace(
                new AbdmEnrolByAadhaarRequest.Face(
                        encryptedAadhaar,
                        request.getRdPidData(),
                        request.getMobile()
                )
        );

        return enrol(sessionToken, abdmRequest);
    }

    /**
     * Enrols the citizen from an iris scan.
     * <p>
     * The third biometric, and the third name ABDM gives the same kind of value — here the PID field
     * is {@code "Pid"}, capital P. That spelling is enforced by the ABDM record, not by the caller.
     * <p>
     * As with the others, only the Aadhaar number is encrypted; the PID block is relayed as received.
     */
    public JsonNode enrolByIris(String sessionToken, IrisEnrolRequest request) {

        String encryptedAadhaar = abdmEncryptionService.encrypt(
                request.getAadhaarNumber(),
                sessionToken
        );

        AbdmEnrolByAadhaarRequest abdmRequest = AbdmEnrolByAadhaarRequest.byIris(
                new AbdmEnrolByAadhaarRequest.Iris(
                        encryptedAadhaar,
                        request.getIrisPid(),
                        request.getMobile()
                )
        );

        return enrol(sessionToken, abdmRequest);
    }

    /** Every biometric enrolment lands on the same endpoint; only the auth block differs. */
    private JsonNode enrol(String sessionToken, AbdmEnrolByAadhaarRequest abdmRequest) {

        return abdmClient.post(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.ENROLLMENT_ENROL_BY_AADHAAR,
                abdmRequest,
                AbdmTokens.session(sessionToken),
                JsonNode.class
        );
    }
}
