package com.rizora.core.modules.abdm.m1.abhaverification.aadhaar.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.modules.abdm.m1.abhaverification.aadhaar.dto.request.AadhaarSendOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.aadhaar.gateway.AbdmAadhaarLoginGateway;
import com.rizora.core.modules.abdm.m1.abhaverification.dto.request.VerifyOtpRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AadhaarVerificationService {

    private final AbdmAadhaarLoginGateway abdmAadhaarLoginGateway;

    /**
     * Opens the verification. Every field's shape is already settled by the annotations on
     * {@link AadhaarSendOtpRequest}.
     */
    public JsonNode sendOtp(String sessionToken, AadhaarSendOtpRequest request) {

        return abdmAadhaarLoginGateway.sendOtp(sessionToken, request);
    }

    /**
     * Closes the verification. Every field's shape is already settled by the annotations on
     * {@link VerifyOtpRequest}.
     */
    public JsonNode verifyOtp(String sessionToken, VerifyOtpRequest request) {

        return abdmAadhaarLoginGateway.verifyOtp(sessionToken, request);
    }
}
