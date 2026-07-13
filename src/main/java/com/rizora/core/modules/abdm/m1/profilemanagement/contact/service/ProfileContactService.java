package com.rizora.core.modules.abdm.m1.profilemanagement.contact.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.modules.abdm.m1.dto.request.VerifyOtpRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.ProfileOtpPurpose;
import com.rizora.core.modules.abdm.m1.profilemanagement.contact.dto.request.UpdateEmailRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.contact.dto.request.UpdateMobileRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.gateway.AbdmProfileAccountOtpGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * The purpose is chosen by which method was called, never by a field a caller can send — so an email can
 * never be sent under the mobile hint, and there is no combination to validate.
 */
@Service
@RequiredArgsConstructor
public class ProfileContactService {

    private final AbdmProfileAccountOtpGateway abdmProfileAccountOtpGateway;

    /** Sends an OTP to the email being added. */
    public JsonNode sendEmailOtp(String sessionToken, String abhaToken, UpdateEmailRequest request) {

        return abdmProfileAccountOtpGateway.sendOtp(
                sessionToken, abhaToken, ProfileOtpPurpose.EMAIL, request.getEmail());
    }

    /** Answers it, and the email is attached. */
    public JsonNode verifyEmailOtp(String sessionToken, String abhaToken, VerifyOtpRequest request) {

        return abdmProfileAccountOtpGateway.verifyOtp(
                sessionToken, abhaToken, ProfileOtpPurpose.EMAIL, request);
    }

    /** Sends an OTP to the mobile being added. */
    public JsonNode sendMobileOtp(String sessionToken, String abhaToken, UpdateMobileRequest request) {

        return abdmProfileAccountOtpGateway.sendOtp(
                sessionToken, abhaToken, ProfileOtpPurpose.MOBILE, request.getMobile());
    }

    /** Answers it, and the mobile is attached. */
    public JsonNode verifyMobileOtp(String sessionToken, String abhaToken, VerifyOtpRequest request) {

        return abdmProfileAccountOtpGateway.verifyOtp(
                sessionToken, abhaToken, ProfileOtpPurpose.MOBILE, request);
    }
}
