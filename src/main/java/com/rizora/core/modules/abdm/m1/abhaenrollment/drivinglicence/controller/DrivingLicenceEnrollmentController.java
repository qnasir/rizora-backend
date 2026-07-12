package com.rizora.core.modules.abdm.m1.abhaenrollment.drivinglicence.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.SessionToken;
import com.rizora.core.common.response.ApiResponse;
import com.rizora.core.modules.abdm.m1.abhaenrollment.drivinglicence.dto.request.CreateEnrolmentNumberRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.drivinglicence.dto.request.SendOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.drivinglicence.dto.request.VerifyOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.drivinglicence.service.DrivingLicenceEnrollmentService;
import com.rizora.core.modules.abdm.shared.dto.request.SessionTokenRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Enrolling a citizen for an ABHA using their driving licence.
 */
@RestController
@RequestMapping("/api/v1/abha/enrollment/driving-licence")
@RequiredArgsConstructor
public class DrivingLicenceEnrollmentController {

    private final DrivingLicenceEnrollmentService drivingLicenceEnrollmentService;

    /**
     * Mints the session token the driving-licence flow runs on.
     * <p>
     * Deliberately a separate endpoint from {@code POST /api/v1/session/token}: these APIs sit on
     * ABDM's older v0.5 gateway, which issues its own token and will not accept a v3 one. Use the
     * {@code accessToken} from here for the rest of this flow, and the v3 one everywhere else.
     */
    @PostMapping("/session/token")
    public ApiResponse<JsonNode> generateSessionToken(
            @Valid @RequestBody SessionTokenRequest request
    ) {

        return ApiResponse.success(drivingLicenceEnrollmentService.generateSessionToken(request));
    }

    /**
     * Opens the enrolment with an OTP to the citizen's mobile. The licence details come later, once
     * the mobile is proven.
     * <p>
     * The hospital sends a plaintext number; we encrypt it and add the scope that marks this an
     * enrolment by driving licence rather than by Aadhaar. Keep the {@code txnId} from the response.
     */
    @PostMapping("/otp")
    public ApiResponse<JsonNode> sendOtp(
            @SessionToken String sessionToken,
            @Valid @RequestBody SendOtpRequest request
    ) {

        return ApiResponse.success(drivingLicenceEnrollmentService.sendOtp(sessionToken, request));
    }

    /**
     * Answers the OTP, proving the citizen owns the mobile the enrolment was opened with.
     * <p>
     * The hospital sends the plaintext OTP; we encrypt it, stamp the request with the timestamp ABDM
     * wants in the body, and repeat the scope the OTP was requested under so ABDM can pair the two.
     */
    @PostMapping("/otp/verify")
    public ApiResponse<JsonNode> verifyOtp(
            @SessionToken String sessionToken,
            @Valid @RequestBody VerifyOtpRequest request
    ) {

        return ApiResponse.success(drivingLicenceEnrollmentService.verifyOtp(sessionToken, request));
    }

    /**
     * Sends the citizen's licence details and creates the enrolment number, once their mobile is
     * proven.
     * <p>
     * Nothing here is encrypted — unlike the Aadhaar flow, ABDM takes the licence number and the
     * citizen's details in plaintext. Photos are base64-encoded images; we relay them as given.
     */
    @PostMapping("/enrolment-number")
    public ApiResponse<JsonNode> createEnrolmentNumber(
            @SessionToken String sessionToken,
            @Valid @RequestBody CreateEnrolmentNumberRequest request
    ) {

        return ApiResponse.success(
                drivingLicenceEnrollmentService.createEnrolmentNumber(sessionToken, request)
        );
    }
}
