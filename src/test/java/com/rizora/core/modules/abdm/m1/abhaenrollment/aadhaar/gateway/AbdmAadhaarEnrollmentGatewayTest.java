package com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.shared.encryption.AbdmEncryptionService;
import com.rizora.core.modules.abdm.shared.constants.IdentifierType;
import com.rizora.core.modules.abdm.shared.dto.abdm.AbdmSendOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.request.SendOtpRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The translation from our request into ABDM's is the whole job of this class, so it is asserted
 * field by field: get any of scope / loginHint / otpSystem wrong and ABDM rejects the call.
 */
@ExtendWith(MockitoExtension.class)
class AbdmAadhaarEnrollmentGatewayTest {

    private static final String AADHAAR = "999999999999";
    private static final String CIPHERTEXT = "TgAbYm9ndXMtY2lwaGVydGV4dA==";
    private static final String TOKEN = "session-token";

    @Mock
    private AbdmClient abdmClient;

    @Mock
    private AbdmEncryptionService abdmEncryptionService;

    @InjectMocks
    private AbdmAadhaarEnrollmentGateway abdmAadhaarEnrollmentGateway;

    @Captor
    private ArgumentCaptor<AbdmSendOtpRequest> abdmRequestCaptor;

    @BeforeEach
    void encryptionYieldsCiphertext() {
        when(abdmEncryptionService.encrypt(any(), any())).thenReturn(CIPHERTEXT);
    }

    @Test
    void shouldSendTheAadhaarNumberEncryptedAndNeverInPlaintext() {

        abdmAadhaarEnrollmentGateway.sendOtp(TOKEN, request(AADHAAR, null));

        AbdmSendOtpRequest sent = captureAbdmRequest();

        assertEquals(CIPHERTEXT, sent.loginId());
        assertNotEquals(AADHAAR, sent.loginId());
    }

    @Test
    void shouldFillInTheScopeAndOtpSystemAbdmExpectsForAadhaar() {

        abdmAadhaarEnrollmentGateway.sendOtp(TOKEN, request(AADHAAR, null));

        AbdmSendOtpRequest sent = captureAbdmRequest();

        assertEquals(List.of("abha-enrol"), sent.scope());
        assertEquals("aadhaar", sent.loginHint());
        assertEquals("aadhaar", sent.otpSystem());
    }

    /**
     * ABDM rejects a null txnId on this flow, so an absent one has to go over the wire as "".
     * <p>
     * The JSON is asserted too, not just the record: the driving-licence flow shares this body and
     * needs the key <em>omitted</em>, so the field is serialised only when non-null. That must not
     * quietly start omitting it here, where an empty string is exactly what ABDM wants.
     */
    @Test
    void shouldSendAnEmptyTxnIdWhenTheCallerHasNoTransactionOpen() throws Exception {

        abdmAadhaarEnrollmentGateway.sendOtp(TOKEN, request(AADHAAR, null));

        AbdmSendOtpRequest sent = captureAbdmRequest();
        assertEquals("", sent.txnId());

        String json = new ObjectMapper().writeValueAsString(sent);
        assertTrue(json.contains("\"txnId\":\"\""), json);
    }

    @Test
    void shouldPassThroughATxnIdWhenTheCallerReRequestsAnOtp() {

        abdmAadhaarEnrollmentGateway.sendOtp(TOKEN, request(AADHAAR, "txn-123"));

        assertEquals("txn-123", captureAbdmRequest().txnId());
    }

    @Test
    void shouldCallTheEnrollmentOtpEndpointOnTheAbhaHostWithTheCallersToken() {

        abdmAadhaarEnrollmentGateway.sendOtp(TOKEN, request(AADHAAR, null));

        verify(abdmClient).post(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.ENROLLMENT_REQUEST_OTP),
                any(),
                eq(AbdmTokens.session(TOKEN)),
                eq(JsonNode.class)
        );
    }

    private AbdmSendOtpRequest captureAbdmRequest() {

        verify(abdmClient).post(any(), any(), abdmRequestCaptor.capture(), any(), any());

        return abdmRequestCaptor.getValue();
    }

    private SendOtpRequest request(String identifierValue, String txnId) {

        SendOtpRequest request = new SendOtpRequest();
        request.setIdentifierType(IdentifierType.AADHAAR);
        request.setIdentifierValue(identifierValue);
        request.setTxnId(txnId);

        return request;
    }
}
