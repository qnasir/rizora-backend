package com.rizora.core.modules.abdm.m1.findabha.service;

import com.rizora.core.common.exception.InvalidRequestException;
import com.rizora.core.modules.abdm.m1.findabha.FindAbhaAuthMethod;
import com.rizora.core.modules.abdm.m1.findabha.dto.request.FindAbhaVerifyRequest;
import com.rizora.core.modules.abdm.m1.findabha.gateway.AbdmFindAbhaGateway;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * One request body carries both an {@code otp} and a {@code pid}, and the method decides which belongs.
 * A caller who sends the wrong one gets a message naming the field — rather than ABDM's, which would
 * describe a bad OTP they never sent.
 */
@ExtendWith(MockitoExtension.class)
class FindAbhaServiceTest {

    private static final String TOKEN = "session-token";
    private static final String TXN_ID = "challenge-txn";
    private static final String OTP = "123456";
    private static final String PID = "<PidData>device-signed</PidData>";

    @Mock
    private AbdmFindAbhaGateway abdmFindAbhaGateway;

    @InjectMocks
    private FindAbhaService findAbhaService;

    @ParameterizedTest
    @EnumSource(value = FindAbhaAuthMethod.class, names = {"MOBILE_OTP", "AADHAAR_OTP"})
    void shouldRejectAnOtpMethodAnsweredWithADeviceCapture(FindAbhaAuthMethod method) {

        FindAbhaVerifyRequest request = request(method);
        request.setPid(PID);

        InvalidRequestException exception =
                assertThrows(InvalidRequestException.class, () -> findAbhaService.verify(TOKEN, request));

        assertEquals("pid", exception.getField());
        assertTrue(exception.getMessage().contains("FINGERPRINT, FACE or IRIS"), exception.getMessage());

        verify(abdmFindAbhaGateway, never()).verify(any(), any());
    }

    @ParameterizedTest
    @EnumSource(value = FindAbhaAuthMethod.class, names = {"FINGERPRINT", "FACE", "IRIS"})
    void shouldRejectABiometricMethodAnsweredWithACode(FindAbhaAuthMethod method) {

        FindAbhaVerifyRequest request = request(method);
        request.setOtp(OTP);

        InvalidRequestException exception =
                assertThrows(InvalidRequestException.class, () -> findAbhaService.verify(TOKEN, request));

        assertEquals("otp", exception.getField());

        verify(abdmFindAbhaGateway, never()).verify(any(), any());
    }

    @ParameterizedTest
    @EnumSource(value = FindAbhaAuthMethod.class, names = {"MOBILE_OTP", "AADHAAR_OTP"})
    void shouldRejectAnOtpMethodWithNoCodeAtAll(FindAbhaAuthMethod method) {

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> findAbhaService.verify(TOKEN, request(method))
        );

        assertEquals("otp", exception.getField());
    }

    @ParameterizedTest
    @EnumSource(value = FindAbhaAuthMethod.class, names = {"FINGERPRINT", "FACE", "IRIS"})
    void shouldRejectABiometricMethodWithNoCaptureAtAll(FindAbhaAuthMethod method) {

        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> findAbhaService.verify(TOKEN, request(method))
        );

        assertEquals("pid", exception.getField());
    }

    /** The credential that does match the method goes straight through. */
    @ParameterizedTest
    @EnumSource(FindAbhaAuthMethod.class)
    void shouldPassThroughWhenTheCredentialMatchesTheMethod(FindAbhaAuthMethod method) {

        FindAbhaVerifyRequest request = request(method);

        if (method.isOtp()) {
            request.setOtp(OTP);
        } else {
            request.setPid(PID);
        }

        findAbhaService.verify(TOKEN, request);

        verify(abdmFindAbhaGateway).verify(TOKEN, request);
    }

    private FindAbhaVerifyRequest request(FindAbhaAuthMethod method) {

        FindAbhaVerifyRequest request = new FindAbhaVerifyRequest();
        request.setTxnId(TXN_ID);
        request.setAuthMethod(method);

        return request;
    }
}
