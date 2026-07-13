package com.rizora.core.modules.abdm.m1.profilemanagement.reactivate.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.modules.abdm.m1.profilemanagement.OtpChannel;
import com.rizora.core.modules.abdm.m1.profilemanagement.reactivate.ReactivationOtpMethod;
import com.rizora.core.modules.abdm.m1.profilemanagement.reactivate.dto.request.ReactivateByPasswordRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.reactivate.dto.request.ReactivateOtpRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.reactivate.dto.request.ReactivateVerifyRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.reactivate.gateway.AbdmReactivateAbhaGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ReactivateAbhaService {

    private final AbdmReactivateAbhaGateway abdmReactivateAbhaGateway;

    /** Sends the OTP. Nothing is reactivated yet. */
    public JsonNode sendOtp(String sessionToken, ReactivateOtpRequest request) {

        return abdmReactivateAbhaGateway.sendOtp(
                sessionToken, methodFor(request.getOtpChannel()), request);
    }

    /** Answers it. The ABHA is switched back on, and ABDM's response carries the citizen's token. */
    public JsonNode verifyOtp(String sessionToken, ReactivateVerifyRequest request) {

        return abdmReactivateAbhaGateway.verifyOtp(
                sessionToken, methodFor(request.getOtpChannel()), request);
    }

    /** Switches the ABHA back on with the citizen's password. One call. */
    public JsonNode reactivateWithPassword(String sessionToken, ReactivateByPasswordRequest request) {

        return abdmReactivateAbhaGateway.reactivateWithPassword(sessionToken, request);
    }

    /**
     * The channel a hospital chose, turned into the method ABDM needs.
     * <p>
     * <strong>The channel moves the scope, not just the sender.</strong> An Aadhaar code is verified under
     * {@code aadhaar-verify}, an ABDM one under {@code mobile-verify} — so this mapping is what keeps the
     * two halves of a transaction agreeing, and both halves call it.
     */
    private ReactivationOtpMethod methodFor(OtpChannel channel) {

        return switch (channel) {
            case AADHAAR -> ReactivationOtpMethod.AADHAAR_OTP;
            case ABDM -> ReactivationOtpMethod.MOBILE_OTP;
        };
    }
}
