package com.rizora.core.modules.abdm.m1.profilemanagement.password.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.exception.InvalidRequestException;
import com.rizora.core.modules.abdm.m1.dto.request.VerifyOtpRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.ProfileOtpPurpose;
import com.rizora.core.modules.abdm.m1.profilemanagement.gateway.AbdmProfileAccountOtpGateway;
import com.rizora.core.modules.abdm.m1.profilemanagement.password.dto.request.ChangePasswordRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.password.dto.request.ForgotPasswordOtpRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.password.gateway.AbdmSetPasswordGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class SetPasswordService {

    private final AbdmSetPasswordGateway abdmSetPasswordGateway;
    private final AbdmProfileAccountOtpGateway abdmProfileAccountOtpGateway;

    /** Replaces the password, authorised by the old one. One call, no OTP. */
    public JsonNode changeWithOldPassword(
            String sessionToken,
            String abhaToken,
            ChangePasswordRequest request
    ) {

        validateConfirmationMatches(request);

        return abdmSetPasswordGateway.changeWithOldPassword(sessionToken, abhaToken, request);
    }

    /**
     * Opens the OTP route, <strong>carrying the new password with it</strong>.
     * <p>
     * The password goes now and the code confirms it later — see {@link ForgotPasswordOtpRequest}. The
     * channel the caller chose decides who sends that code, and the enum is what turns that choice into an
     * {@code otpSystem}.
     */
    public JsonNode sendOtp(String sessionToken, String abhaToken, ForgotPasswordOtpRequest request) {

        // The channel says who sends the code; the purpose says what the code is for. The mapping lives
        // here rather than on the enum because the same channel means something else in the delete flow —
        // and the two must not be reachable from one another.
        ProfileOtpPurpose purpose = switch (request.getOtpChannel()) {
            case AADHAAR -> ProfileOtpPurpose.PASSWORD_CHANGE_AADHAAR_OTP;
            case ABDM -> ProfileOtpPurpose.PASSWORD_CHANGE_ABDM_OTP;
        };

        return abdmProfileAccountOtpGateway.sendOtp(
                sessionToken, abhaToken, purpose, request.getNewPassword());
    }

    /**
     * Answers the OTP, and the password sent with it is committed.
     * <p>
     * The purpose here only supplies a scope, and both password purposes carry the same one
     * ({@code [abha-profile, change-password]}) — so which of the two channels opened the transaction does
     * not need to be remembered by the caller. ABDM matches the halves on the scope, and the scope agrees.
     */
    public JsonNode verifyOtp(String sessionToken, String abhaToken, VerifyOtpRequest request) {

        return abdmProfileAccountOtpGateway.verifyOtp(
                sessionToken, abhaToken, ProfileOtpPurpose.PASSWORD_CHANGE_ABDM_OTP, request);
    }

    /**
     * A confirmation that does not match the password it confirms is unambiguously a caller mistake, and
     * one worth catching before it becomes a round trip.
     * <p>
     * This check is ours, not ABDM's. It cannot reject anything they would have accepted — a mismatched
     * confirmation is not a thing anyone means — and the alternative is an error, from them, about two
     * values nobody can read back.
     */
    private void validateConfirmationMatches(ChangePasswordRequest request) {

        if (!StringUtils.hasText(request.getConfirmPassword())) {
            return;
        }

        if (!request.getConfirmPassword().equals(request.getNewPassword())) {
            throw new InvalidRequestException(
                    "confirmPassword",
                    "confirmPassword does not match newPassword. Both are encrypted before they leave us,"
                            + " so ABDM's rejection would name two values you cannot read back — we check"
                            + " it here instead. Leave confirmPassword out entirely if you do not want it"
                            + " checked"
            );
        }
    }
}
