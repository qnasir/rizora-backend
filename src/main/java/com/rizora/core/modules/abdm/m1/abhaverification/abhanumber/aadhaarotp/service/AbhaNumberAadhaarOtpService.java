package com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.aadhaarotp.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.AbhaNumberLoginMethod;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.dto.request.AbhaNumberRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.dto.request.VerifyOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.gateway.AbdmAbhaNumberLoginGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Verification by ABHA number, proved with a UIDAI OTP.
 * <p>
 * The method is named once, here, and both halves of the flow are handed the same one — which is what
 * guarantees the verify step runs under the scope its OTP was sent under.
 */
@Service
@RequiredArgsConstructor
public class AbhaNumberAadhaarOtpService {

    private static final AbhaNumberLoginMethod METHOD = AbhaNumberLoginMethod.AADHAAR_OTP;

    private final AbdmAbhaNumberLoginGateway abdmAbhaNumberLoginGateway;

    /**
     * Opens the verification. Every field's shape is already settled by the annotations on
     * {@link AbhaNumberRequest}.
     */
    public JsonNode sendOtp(String sessionToken, AbhaNumberRequest request) {

        return abdmAbhaNumberLoginGateway.requestLogin(sessionToken, METHOD, request);
    }

    /**
     * Closes the verification. Every field's shape is already settled by the annotations on
     * {@link VerifyOtpRequest}.
     */
    public JsonNode verifyOtp(String sessionToken, VerifyOtpRequest request) {

        return abdmAbhaNumberLoginGateway.verifyOtp(sessionToken, METHOD, request);
    }
}
