package com.rizora.core.modules.abdm.m1.abhaenrollment.biometrics.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.SessionToken;
import com.rizora.core.common.response.ApiResponse;
import com.rizora.core.modules.abdm.m1.abhaenrollment.biometrics.dto.request.FaceEnrolRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.biometrics.dto.request.FingerprintEnrolRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.biometrics.dto.request.IrisEnrolRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.biometrics.service.BiometricEnrollmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Enrolling a citizen for an ABHA from a biometric — fingerprint, face or iris.
 * <p>
 * Each is a single call. Unlike the OTP flows there is no challenge to open first: the device signs
 * the capture, so there is no transaction and no {@code txnId} anywhere in this flow.
 */
@RestController
@RequestMapping("/api/v1/abha/enrollment/biometrics")
@RequiredArgsConstructor
public class BiometricEnrollmentController {

    private final BiometricEnrollmentService biometricEnrollmentService;

    /**
     * Enrols the citizen from a fingerprint.
     * <p>
     * The hospital sends a plaintext Aadhaar number, which we encrypt, and the PID block their
     * device produced, which we relay untouched — it is already encrypted and signed by the device.
     */
    @PostMapping("/fingerprint")
    public ApiResponse<JsonNode> enrolByFingerprint(
            @SessionToken String sessionToken,
            @Valid @RequestBody FingerprintEnrolRequest request
    ) {

        return ApiResponse.success(
                biometricEnrollmentService.enrolByFingerprint(sessionToken, request)
        );
    }

    /**
     * Enrols the citizen from a face capture.
     * <p>
     * Same division of labour as the fingerprint: the hospital sends a plaintext Aadhaar number,
     * which we encrypt, and the PID block their device produced, which we relay untouched.
     */
    @PostMapping("/face")
    public ApiResponse<JsonNode> enrolByFace(
            @SessionToken String sessionToken,
            @Valid @RequestBody FaceEnrolRequest request
    ) {

        return ApiResponse.success(biometricEnrollmentService.enrolByFace(sessionToken, request));
    }

    /**
     * Enrols the citizen from an iris scan.
     * <p>
     * Same division of labour again: the hospital sends a plaintext Aadhaar number, which we encrypt,
     * and the PID block their device produced, which we relay untouched.
     */
    @PostMapping("/iris")
    public ApiResponse<JsonNode> enrolByIris(
            @SessionToken String sessionToken,
            @Valid @RequestBody IrisEnrolRequest request
    ) {

        return ApiResponse.success(biometricEnrollmentService.enrolByIris(sessionToken, request));
    }
}
