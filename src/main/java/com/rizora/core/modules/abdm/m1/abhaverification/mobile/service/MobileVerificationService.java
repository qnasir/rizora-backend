package com.rizora.core.modules.abdm.m1.abhaverification.mobile.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.modules.abdm.m1.abhaverification.dto.request.VerifyOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.mobile.dto.request.MobileSendOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.mobile.dto.request.SelectAbhaRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.mobile.gateway.AbdmMobileLoginGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class MobileVerificationService {

    private final AbdmMobileLoginGateway abdmMobileLoginGateway;

    /**
     * Opens the verification. Every field's shape is already settled by the annotations on
     * {@link MobileSendOtpRequest}.
     */
    public JsonNode sendOtp(String sessionToken, MobileSendOtpRequest request) {

        return abdmMobileLoginGateway.sendOtp(sessionToken, request);
    }

    /**
     * Answers the OTP. Every field's shape is already settled by the annotations on
     * {@link VerifyOtpRequest}.
     */
    public JsonNode verifyOtp(String sessionToken, VerifyOtpRequest request) {

        return abdmMobileLoginGateway.verifyOtp(sessionToken, request);
    }

    /**
     * Names which ABHA the login was for. Every field's shape is already settled by the annotations on
     * {@link SelectAbhaRequest}.
     */
    public JsonNode selectAbha(String sessionToken, String transactionToken, SelectAbhaRequest request) {

        return abdmMobileLoginGateway.selectAbha(sessionToken, transactionToken, request);
    }
}
