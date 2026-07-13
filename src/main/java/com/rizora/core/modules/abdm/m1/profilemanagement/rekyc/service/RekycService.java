package com.rizora.core.modules.abdm.m1.profilemanagement.rekyc.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.modules.abdm.m1.dto.request.VerifyOtpRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.ProfileOtpPurpose;
import com.rizora.core.modules.abdm.m1.profilemanagement.gateway.AbdmProfileAccountOtpGateway;
import com.rizora.core.modules.abdm.m1.profilemanagement.rekyc.dto.request.RekycOtpRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RekycService {

    private final AbdmProfileAccountOtpGateway abdmProfileAccountOtpGateway;

    /** Asks UIDAI to send the OTP. It goes to the Aadhaar-linked phone, not to anything sent here. */
    public JsonNode sendOtp(String sessionToken, String abhaToken, RekycOtpRequest request) {

        return abdmProfileAccountOtpGateway.sendOtp(
                sessionToken, abhaToken, ProfileOtpPurpose.RE_KYC, request.getAbhaNumber());
    }

    /** Answers it, and the citizen's KYC is refreshed. */
    public JsonNode verifyOtp(String sessionToken, String abhaToken, VerifyOtpRequest request) {

        return abdmProfileAccountOtpGateway.verifyOtp(
                sessionToken, abhaToken, ProfileOtpPurpose.RE_KYC, request);
    }
}
