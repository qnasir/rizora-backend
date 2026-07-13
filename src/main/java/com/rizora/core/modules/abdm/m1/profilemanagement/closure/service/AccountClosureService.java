package com.rizora.core.modules.abdm.m1.profilemanagement.closure.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.modules.abdm.m1.profilemanagement.OtpChannel;
import com.rizora.core.modules.abdm.m1.profilemanagement.ProfileOtpPurpose;
import com.rizora.core.modules.abdm.m1.profilemanagement.closure.AccountClosureAction;
import com.rizora.core.modules.abdm.m1.profilemanagement.closure.dto.request.ClosureByPasswordRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.closure.dto.request.ClosureOtpRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.closure.dto.request.ClosureVerifyRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.closure.gateway.AbdmAccountClosureGateway;
import com.rizora.core.modules.abdm.m1.profilemanagement.gateway.AbdmProfileAccountOtpGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AccountClosureService {

    private final AbdmAccountClosureGateway abdmAccountClosureGateway;
    private final AbdmProfileAccountOtpGateway abdmProfileAccountOtpGateway;

    /**
     * Sends the OTP. <strong>Nothing is deactivated or deleted by this call</strong> — it puts a code on
     * the citizen's phone, and the code is what acts when it is answered.
     * <p>
     * It runs through the ordinary account-OTP gateway, because sending a code is harmless whatever it is
     * for. What is not harmless is the scope it carries, and that comes from the action the URL chose.
     */
    public JsonNode sendOtp(
            String sessionToken,
            String abhaToken,
            AccountClosureAction action,
            ClosureOtpRequest request
    ) {

        return abdmProfileAccountOtpGateway.sendOtp(
                sessionToken, abhaToken, purposeFor(action, request.getOtpChannel()), request.getAbhaNumber());
    }

    /** Answers the OTP. The account is deactivated or deleted, as the action says. */
    public JsonNode verifyOtpAndClose(
            String sessionToken,
            String abhaToken,
            AccountClosureAction action,
            ClosureVerifyRequest request
    ) {

        return abdmAccountClosureGateway.verifyOtpAndClose(sessionToken, abhaToken, action, request);
    }

    /** Closes the account on the citizen's password alone. One call, no transaction. */
    public JsonNode closeWithPassword(
            String sessionToken,
            String abhaToken,
            AccountClosureAction action,
            ClosureByPasswordRequest request
    ) {

        return abdmAccountClosureGateway.verifyPasswordAndClose(sessionToken, abhaToken, action, request);
    }

    /**
     * Four purposes, from two actions and two channels — and each names its own scope and its own
     * {@code otpSystem}.
     * <p>
     * Written out rather than derived. The alternative was to build the purpose from an action and a
     * channel with some cleverness, and the day that cleverness is slightly wrong is the day a hospital
     * asks to deactivate a citizen and deletes them instead.
     */
    private ProfileOtpPurpose purposeFor(AccountClosureAction action, OtpChannel channel) {

        return switch (action) {
            case DEACTIVATE -> switch (channel) {
                case AADHAAR -> ProfileOtpPurpose.DEACTIVATE_AADHAAR_OTP;
                case ABDM -> ProfileOtpPurpose.DEACTIVATE_ABDM_OTP;
            };
            case DELETE -> switch (channel) {
                case AADHAAR -> ProfileOtpPurpose.DELETE_AADHAAR_OTP;
                case ABDM -> ProfileOtpPurpose.DELETE_ABDM_OTP;
            };
        };
    }
}
