package com.rizora.core.modules.abdm.m1.profilemanagement.closure.service;

import com.rizora.core.modules.abdm.m1.profilemanagement.OtpChannel;
import com.rizora.core.modules.abdm.m1.profilemanagement.ProfileOtpPurpose;
import com.rizora.core.modules.abdm.m1.profilemanagement.closure.AccountClosureAction;
import com.rizora.core.modules.abdm.m1.profilemanagement.closure.dto.request.ClosureByPasswordRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.closure.dto.request.ClosureOtpRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.closure.dto.request.ClosureVerifyRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.closure.gateway.AbdmAccountClosureGateway;
import com.rizora.core.modules.abdm.m1.profilemanagement.gateway.AbdmProfileAccountOtpGateway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class AccountClosureServiceTest {

    private static final String SESSION_TOKEN = "session-token";
    private static final String ABHA_TOKEN = "citizen-token";
    private static final String ABHA_NUMBER = "91-1234-1234-1234";
    private static final List<String> REASONS = List.of("moved abroad");

    @Mock
    private AbdmAccountClosureGateway abdmAccountClosureGateway;

    @Mock
    private AbdmProfileAccountOtpGateway abdmProfileAccountOtpGateway;

    @InjectMocks
    private AccountClosureService accountClosureService;

    /**
     * <strong>Every one of the four combinations, written out.</strong> Two actions times two channels, and
     * each must reach its own purpose — because a deactivation that picked a deleting purpose would send
     * the deleting scope, and ABDM would answer 200.
     */
    @ParameterizedTest
    @CsvSource({
            "DEACTIVATE, AADHAAR, DEACTIVATE_AADHAAR_OTP",
            "DEACTIVATE, ABDM,    DEACTIVATE_ABDM_OTP",
            "DELETE,     AADHAAR, DELETE_AADHAAR_OTP",
            "DELETE,     ABDM,    DELETE_ABDM_OTP"
    })
    void shouldMapEveryActionAndChannelToItsOwnPurpose(
            AccountClosureAction action,
            OtpChannel channel,
            ProfileOtpPurpose expected
    ) {

        ClosureOtpRequest request = new ClosureOtpRequest();
        request.setAbhaNumber(ABHA_NUMBER);
        request.setOtpChannel(channel);

        accountClosureService.sendOtp(SESSION_TOKEN, ABHA_TOKEN, action, request);

        verify(abdmProfileAccountOtpGateway)
                .sendOtp(eq(SESSION_TOKEN), eq(ABHA_TOKEN), eq(expected), eq(ABHA_NUMBER));
    }

    /**
     * <strong>Sending the code closes nothing.</strong> The harmless half must not reach the gateway that
     * acts — if it ever did, an OTP request would end the ABHA it was asking about.
     */
    @ParameterizedTest
    @EnumSource(AccountClosureAction.class)
    void shouldCloseNothingWhenMerelySendingTheCode(AccountClosureAction action) {

        ClosureOtpRequest request = new ClosureOtpRequest();
        request.setAbhaNumber(ABHA_NUMBER);
        request.setOtpChannel(OtpChannel.ABDM);

        accountClosureService.sendOtp(SESSION_TOKEN, ABHA_TOKEN, action, request);

        verifyNoInteractions(abdmAccountClosureGateway);
    }

    /** Answering the code is what acts, and it carries the action the URL chose. */
    @ParameterizedTest
    @EnumSource(AccountClosureAction.class)
    void shouldCarryTheActionThroughToTheClosingGateway(AccountClosureAction action) {

        ClosureVerifyRequest request = new ClosureVerifyRequest();
        request.setTxnId("txn-1");
        request.setOtp("123456");
        request.setReasons(REASONS);

        accountClosureService.verifyOtpAndClose(SESSION_TOKEN, ABHA_TOKEN, action, request);

        verify(abdmAccountClosureGateway)
                .verifyOtpAndClose(SESSION_TOKEN, ABHA_TOKEN, action, request);
        verifyNoInteractions(abdmProfileAccountOtpGateway);
    }

    /** The password route opens no transaction at all — one call, and it is done. */
    @ParameterizedTest
    @EnumSource(AccountClosureAction.class)
    void shouldCloseOnThePasswordAloneWithoutOpeningATransaction(AccountClosureAction action) {

        ClosureByPasswordRequest request = new ClosureByPasswordRequest();
        request.setPassword("citizen-password");
        request.setReasons(REASONS);

        accountClosureService.closeWithPassword(SESSION_TOKEN, ABHA_TOKEN, action, request);

        verify(abdmAccountClosureGateway)
                .verifyPasswordAndClose(SESSION_TOKEN, ABHA_TOKEN, action, request);
        verifyNoInteractions(abdmProfileAccountOtpGateway);
    }

    /** A deactivation must never reach a deleting purpose, whichever channel it chose. */
    @Test
    void shouldNeverReachADeletingPurposeFromADeactivation() {

        ClosureOtpRequest request = new ClosureOtpRequest();
        request.setAbhaNumber(ABHA_NUMBER);
        request.setOtpChannel(OtpChannel.AADHAAR);

        accountClosureService.sendOtp(
                SESSION_TOKEN, ABHA_TOKEN, AccountClosureAction.DEACTIVATE, request);

        verify(abdmProfileAccountOtpGateway, org.mockito.Mockito.never())
                .sendOtp(any(), any(), eq(ProfileOtpPurpose.DELETE_AADHAAR_OTP), any());
        verify(abdmProfileAccountOtpGateway, org.mockito.Mockito.never())
                .sendOtp(any(), any(), eq(ProfileOtpPurpose.DELETE_ABDM_OTP), any());
    }
}
