package com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.mobileotp.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.AbhaNumberLoginMethod;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.dto.request.AbhaNumberRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.dto.request.VerifyOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.gateway.AbdmAbhaNumberLoginGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Verification by ABHA number, proved with an OTP that ABDM sends to the ABHA-registered mobile.
 * <p>
 * The same flow as the Aadhaar-OTP one beside it, and deliberately the same code — the only difference
 * between them is {@link AbhaNumberLoginMethod}, which is named once here.
 */
@Service
@RequiredArgsConstructor
public class AbhaNumberMobileOtpService {

    private static final AbhaNumberLoginMethod METHOD = AbhaNumberLoginMethod.MOBILE_OTP;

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
     * <p>
     * The same {@link #METHOD} that sent the OTP is handed to the gateway, so this half cannot run
     * under a different scope from the half that opened the transaction.
     */
    public JsonNode verifyOtp(String sessionToken, VerifyOtpRequest request) {

        return abdmAbhaNumberLoginGateway.verifyOtp(sessionToken, METHOD, request);
    }
}
