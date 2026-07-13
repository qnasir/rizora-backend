package com.rizora.core.modules.abdm.m1.profilemanagement.password.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbhaToken;
import com.rizora.core.common.http.SessionToken;
import com.rizora.core.common.response.ApiResponse;
import com.rizora.core.modules.abdm.m1.dto.request.VerifyOtpRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.password.dto.request.ChangePasswordRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.password.dto.request.ForgotPasswordOtpRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.password.service.SetPasswordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Setting or changing the password on a citizen's ABHA.
 * <p>
 * <strong>Two routes to the same outcome, and which one you use depends on whether the citizen still
 * knows their current password.</strong>
 * <ul>
 *   <li><strong>They know it</strong> — {@code POST /change}. One call. The old password is what authorises
 *       the change; there is no OTP and no second step.</li>
 *   <li><strong>They have forgotten it</strong> — {@code POST /otp} then {@code POST /verify}. A code
 *       proves the citizen instead. You choose whether UIDAI or ABDM sends it, and therefore which phone
 *       rings.</li>
 * </ul>
 * <p>
 * <strong>On the OTP route, the new password is sent with the first call, not the second.</strong> ABDM
 * holds it against the transaction and the code commits it. There is no chance to change your mind in
 * between, and the verify step carries nothing but the OTP.
 * <p>
 * Every password in this controller is RSA-encrypted before it leaves us, and none is ever logged. Both
 * tokens are required throughout: a citizen changing their own password must already have proved who they
 * are.
 */
@RestController
@RequestMapping("/api/v1/abha/profile/password")
@RequiredArgsConstructor
public class SetPasswordController {

    private final SetPasswordService setPasswordService;

    /**
     * Changes the password, on the authority of the current one.
     * <p>
     * Use this when the citizen still knows their password. If they do not, there is nothing to send here
     * and no way to fake it — use {@code /otp} instead.
     * <p>
     * {@code confirmPassword} is optional. Send it and we check it matches before the call goes out;
     * leave it off and we do not send it at all. ABDM's own samples do both.
     */
    @PostMapping("/change")
    public ApiResponse<JsonNode> changeWithOldPassword(
            @SessionToken String sessionToken,
            @AbhaToken String abhaToken,
            @Valid @RequestBody ChangePasswordRequest request
    ) {

        return ApiResponse.success(
                setPasswordService.changeWithOldPassword(sessionToken, abhaToken, request));
    }

    /**
     * Sends an OTP so the password can be changed without the old one.
     * <p>
     * <strong>Send the new password here.</strong> It travels with this request, ABDM keeps it against the
     * transaction, and {@code /verify} is what commits it — the verify step carries only the code.
     * <p>
     * {@code otpChannel} decides which phone rings: {@code AADHAAR} reaches the mobile behind the citizen's
     * Aadhaar, {@code ABDM} the one registered against their ABHA. A citizen who has changed numbers and
     * never told UIDAI can complete one of these and not the other.
     */
    @PostMapping("/otp")
    public ApiResponse<JsonNode> sendOtp(
            @SessionToken String sessionToken,
            @AbhaToken String abhaToken,
            @Valid @RequestBody ForgotPasswordOtpRequest request
    ) {

        return ApiResponse.success(setPasswordService.sendOtp(sessionToken, abhaToken, request));
    }

    /**
     * Answers the OTP. The password sent with {@code /otp} is now the citizen's password.
     * <p>
     * Nothing but the code goes here — the password was already sent. If it was wrong, this call will
     * cheerfully commit it.
     */
    @PostMapping("/verify")
    public ApiResponse<JsonNode> verifyOtp(
            @SessionToken String sessionToken,
            @AbhaToken String abhaToken,
            @Valid @RequestBody VerifyOtpRequest request
    ) {

        return ApiResponse.success(setPasswordService.verifyOtp(sessionToken, abhaToken, request));
    }
}
