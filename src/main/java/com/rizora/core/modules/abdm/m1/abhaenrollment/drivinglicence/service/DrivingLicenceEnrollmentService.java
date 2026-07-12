package com.rizora.core.modules.abdm.m1.abhaenrollment.drivinglicence.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.modules.abdm.m1.abhaenrollment.drivinglicence.dto.request.CreateEnrolmentNumberRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.drivinglicence.dto.request.SendOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.drivinglicence.dto.request.VerifyOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.drivinglicence.gateway.AbdmDrivingLicenceEnrollmentGateway;
import com.rizora.core.modules.abdm.shared.dto.request.SessionTokenRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DrivingLicenceEnrollmentService {

    private final AbdmDrivingLicenceEnrollmentGateway abdmDrivingLicenceEnrollmentGateway;

    public JsonNode generateSessionToken(SessionTokenRequest request) {

        return abdmDrivingLicenceEnrollmentGateway.generateSessionToken(request);
    }

    /**
     * Opens the enrolment with an OTP to the citizen's mobile. Every field's shape is already settled
     * by the annotations on {@link SendOtpRequest}.
     */
    public JsonNode sendOtp(String sessionToken, SendOtpRequest request) {

        return abdmDrivingLicenceEnrollmentGateway.sendOtp(sessionToken, request);
    }

    /**
     * Answers the OTP. Every field's shape is already settled by the annotations on
     * {@link VerifyOtpRequest}.
     */
    public JsonNode verifyOtp(String sessionToken, VerifyOtpRequest request) {

        return abdmDrivingLicenceEnrollmentGateway.verifyOtp(sessionToken, request);
    }

    /**
     * Sends the licence details and creates the enrolment number. Every field's shape is already
     * settled by the annotations on {@link CreateEnrolmentNumberRequest}.
     */
    public JsonNode createEnrolmentNumber(String sessionToken, CreateEnrolmentNumberRequest request) {

        return abdmDrivingLicenceEnrollmentGateway.createEnrolmentNumber(sessionToken, request);
    }
}
