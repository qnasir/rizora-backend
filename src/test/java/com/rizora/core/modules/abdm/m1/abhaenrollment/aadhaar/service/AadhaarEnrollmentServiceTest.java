package com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.service;

import com.rizora.core.common.exception.InvalidRequestException;
import com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.request.SendMobileOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.request.SendOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.gateway.AbdmAadhaarEnrollmentGateway;
import com.rizora.core.modules.abdm.shared.constants.IdentifierType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class AadhaarEnrollmentServiceTest {

    @Mock
    private AbdmAadhaarEnrollmentGateway abdmAadhaarEnrollmentGateway;

    @InjectMocks
    private AadhaarEnrollmentService aadhaarEnrollmentService;

    private static final String TOKEN = "session-token";

    @Test
    void shouldSendAWellFormedAadhaarNumberOn() {

        SendOtpRequest request = request("999999999999");

        aadhaarEnrollmentService.sendOtp(TOKEN, request);

        verify(abdmAadhaarEnrollmentGateway).sendOtp(TOKEN, request);
    }

    /** Catch it here, not at ABDM: once the value is encrypted their rejection names no field. */
    @Test
    void shouldRejectAnAadhaarNumberOfTheWrongLengthWithoutCallingAbdm() {

        InvalidRequestException thrown = assertThrows(
                InvalidRequestException.class,
                () -> aadhaarEnrollmentService.sendOtp(TOKEN, request("99999999"))
        );

        assertEquals("identifierValue", thrown.getField());
        assertEquals(
                "identifierValue must be a 12-digit Aadhaar number when identifierType is AADHAAR",
                thrown.getMessage()
        );

        verifyNoInteractions(abdmAadhaarEnrollmentGateway);
    }

    @Test
    void shouldRejectANonNumericAadhaarNumber() {

        assertThrows(
                InvalidRequestException.class,
                () -> aadhaarEnrollmentService.sendOtp(TOKEN, request("99999999999X"))
        );

        verifyNoInteractions(abdmAadhaarEnrollmentGateway);
    }

    /**
     * MOBILE is a real identifier to ABDM but not on this step — it would go out as a mobile
     * loginHint under an abha-enrol scope, which ABDM rejects with nothing useful. Refuse to build
     * that combination at all, and say where the caller should have gone.
     */
    @Test
    void shouldRefuseAMobileIdentifierOnTheAadhaarStepAndNameTheRightEndpoint() {

        SendOtpRequest request = request("9876543210");
        request.setIdentifierType(IdentifierType.MOBILE);

        InvalidRequestException thrown = assertThrows(
                InvalidRequestException.class,
                () -> aadhaarEnrollmentService.sendOtp(TOKEN, request)
        );

        assertEquals("identifierType", thrown.getField());
        assertTrue(
                thrown.getMessage().contains("/api/v1/abha/enrollment/aadhaar/mobile/otp"),
                "the error should point at the endpoint that does support MOBILE, but said: "
                        + thrown.getMessage()
        );

        verifyNoInteractions(abdmAadhaarEnrollmentGateway);
    }

    @Test
    void shouldSendAMobileOtpOn() {

        SendMobileOtpRequest request = new SendMobileOtpRequest();
        request.setTxnId("txn-123");
        request.setMobile("9876543210");

        aadhaarEnrollmentService.sendMobileOtp(TOKEN, request);

        verify(abdmAadhaarEnrollmentGateway).sendMobileOtp(TOKEN, request);
    }

    private SendOtpRequest request(String identifierValue) {

        SendOtpRequest request = new SendOtpRequest();
        request.setIdentifierType(IdentifierType.AADHAAR);
        request.setIdentifierValue(identifierValue);

        return request;
    }
}
