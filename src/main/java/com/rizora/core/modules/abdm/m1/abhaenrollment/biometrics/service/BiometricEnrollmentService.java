package com.rizora.core.modules.abdm.m1.abhaenrollment.biometrics.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.modules.abdm.m1.abhaenrollment.biometrics.dto.request.FaceEnrolRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.biometrics.dto.request.FingerprintEnrolRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.biometrics.dto.request.IrisEnrolRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.biometrics.gateway.AbdmBiometricEnrollmentGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class BiometricEnrollmentService {

    private final AbdmBiometricEnrollmentGateway abdmBiometricEnrollmentGateway;

    /**
     * Enrols the citizen from a fingerprint. Every field's shape is already settled by the
     * annotations on {@link FingerprintEnrolRequest}.
     */
    public JsonNode enrolByFingerprint(String sessionToken, FingerprintEnrolRequest request) {

        return abdmBiometricEnrollmentGateway.enrolByFingerprint(sessionToken, request);
    }

    /**
     * Enrols the citizen from a face capture. Every field's shape is already settled by the
     * annotations on {@link FaceEnrolRequest}.
     */
    public JsonNode enrolByFace(String sessionToken, FaceEnrolRequest request) {

        return abdmBiometricEnrollmentGateway.enrolByFace(sessionToken, request);
    }

    /**
     * Enrols the citizen from an iris scan. Every field's shape is already settled by the annotations
     * on {@link IrisEnrolRequest}.
     */
    public JsonNode enrolByIris(String sessionToken, IrisEnrolRequest request) {

        return abdmBiometricEnrollmentGateway.enrolByIris(sessionToken, request);
    }
}
