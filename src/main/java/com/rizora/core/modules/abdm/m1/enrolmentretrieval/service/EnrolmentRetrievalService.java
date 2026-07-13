package com.rizora.core.modules.abdm.m1.enrolmentretrieval.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.modules.abdm.m1.dto.request.VerifyOtpRequest;
import com.rizora.core.modules.abdm.m1.enrolmentretrieval.dto.request.RetrieveEnrolmentOtpRequest;
import com.rizora.core.modules.abdm.m1.enrolmentretrieval.gateway.AbdmEnrolmentRetrievalGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EnrolmentRetrievalService {

    private final AbdmEnrolmentRetrievalGateway abdmEnrolmentRetrievalGateway;

    /** Sends the OTP. Every field's shape is settled by the annotations on the request. */
    public JsonNode sendOtp(String sessionToken, RetrieveEnrolmentOtpRequest request) {

        return abdmEnrolmentRetrievalGateway.sendOtp(sessionToken, request);
    }

    /** Answers the OTP and retrieves the enrolment. */
    public JsonNode verifyOtp(String sessionToken, VerifyOtpRequest request) {

        return abdmEnrolmentRetrievalGateway.verifyOtp(sessionToken, request);
    }
}
