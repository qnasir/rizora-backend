package com.rizora.core.modules.abdm.m1.profilemanagement.password.service;

import com.rizora.core.common.exception.InvalidRequestException;
import com.rizora.core.modules.abdm.m1.profilemanagement.ProfileOtpPurpose;
import com.rizora.core.modules.abdm.m1.profilemanagement.gateway.AbdmProfileAccountOtpGateway;
import com.rizora.core.modules.abdm.m1.profilemanagement.OtpChannel;
import com.rizora.core.modules.abdm.m1.profilemanagement.password.dto.request.ChangePasswordRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.password.dto.request.ForgotPasswordOtpRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.password.gateway.AbdmSetPasswordGateway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class SetPasswordServiceTest {

    private static final String SESSION_TOKEN = "session-token";
    private static final String ABHA_TOKEN = "citizen-token";
    private static final String NEW = "new-password";

    @Mock
    private AbdmSetPasswordGateway abdmSetPasswordGateway;

    @Mock
    private AbdmProfileAccountOtpGateway abdmProfileAccountOtpGateway;

    @InjectMocks
    private SetPasswordService setPasswordService;

    /**
     * <strong>The new password goes with the OTP request, not with the OTP.</strong> ABDM holds it against
     * the transaction and the code commits it — so this is the call that decides what the citizen's
     * password becomes, and the verify step has no say in it.
     */
    @ParameterizedTest
    @EnumSource(OtpChannel.class)
    void shouldCarryTheNewPasswordOnTheOtpRequestAndPickTheChannelsOtpSystem(OtpChannel channel) {

        ForgotPasswordOtpRequest request = new ForgotPasswordOtpRequest();
        request.setNewPassword(NEW);
        request.setOtpChannel(channel);

        setPasswordService.sendOtp(SESSION_TOKEN, ABHA_TOKEN, request);

        ProfileOtpPurpose expected = channel == OtpChannel.AADHAAR
                ? ProfileOtpPurpose.PASSWORD_CHANGE_AADHAAR_OTP
                : ProfileOtpPurpose.PASSWORD_CHANGE_ABDM_OTP;

        verify(abdmProfileAccountOtpGateway)
                .sendOtp(eq(SESSION_TOKEN), eq(ABHA_TOKEN), eq(expected), eq(NEW));
    }

    /** The old-password route goes to its own gateway, and never near the OTP one. */
    @Test
    void shouldChangeWithTheOldPasswordWithoutTouchingTheOtpFlow() {

        ChangePasswordRequest request = changeRequest(null);

        setPasswordService.changeWithOldPassword(SESSION_TOKEN, ABHA_TOKEN, request);

        verify(abdmSetPasswordGateway).changeWithOldPassword(SESSION_TOKEN, ABHA_TOKEN, request);
        verifyNoInteractions(abdmProfileAccountOtpGateway);
    }

    /**
     * A confirmation that does not match is caught before the call goes out.
     * <p>
     * It has to be caught <em>here</em>: both values are RSA-encrypted before they leave us, so ABDM's own
     * rejection would name two strings the caller cannot read back and cannot compare.
     */
    @Test
    void shouldRefuseAConfirmationThatDoesNotMatchTheNewPassword() {

        ChangePasswordRequest request = changeRequest("something-else");

        InvalidRequestException thrown = assertThrows(
                InvalidRequestException.class,
                () -> setPasswordService.changeWithOldPassword(SESSION_TOKEN, ABHA_TOKEN, request)
        );

        assertEquals("confirmPassword", thrown.getField());
        assertTrue(thrown.getMessage().contains("does not match"), thrown.getMessage());

        verifyNoInteractions(abdmSetPasswordGateway);
    }

    /** A matching confirmation is fine, and so is none at all — ABDM's samples do both. */
    @Test
    void shouldAcceptAMatchingConfirmationAndAlsoNoneAtAll() {

        setPasswordService.changeWithOldPassword(SESSION_TOKEN, ABHA_TOKEN, changeRequest(NEW));
        setPasswordService.changeWithOldPassword(SESSION_TOKEN, ABHA_TOKEN, changeRequest(null));

        verify(abdmSetPasswordGateway, org.mockito.Mockito.times(2))
                .changeWithOldPassword(eq(SESSION_TOKEN), eq(ABHA_TOKEN), org.mockito.ArgumentMatchers.any());
    }

    private ChangePasswordRequest changeRequest(String confirmPassword) {

        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setOldPassword("old-password");
        request.setNewPassword(NEW);
        request.setConfirmPassword(confirmPassword);

        return request;
    }
}
