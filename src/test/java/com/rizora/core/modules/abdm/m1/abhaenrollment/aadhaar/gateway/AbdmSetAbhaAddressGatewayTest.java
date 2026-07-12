package com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.abdm.AbdmAbhaAddressRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.request.SetAbhaAddressRequest;
import com.rizora.core.modules.abdm.shared.encryption.AbdmEncryptionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * ABDM spells "preferred" as an integer, so the boolean callers give us has to survive the trip as
 * 1 or 0 — and, critically, as a JSON number rather than the string "1" or the literal true, either
 * of which ABDM would reject. The serialised body is asserted for that reason.
 */
@ExtendWith(MockitoExtension.class)
class AbdmSetAbhaAddressGatewayTest {

    private static final String TOKEN = "session-token";
    private static final String TXN_ID = "txn-123";
    private static final String ADDRESS = "citizen1@sbx";

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private AbdmClient abdmClient;

    @Mock
    private AbdmEncryptionService abdmEncryptionService;

    @InjectMocks
    private AbdmAadhaarEnrollmentGateway abdmAadhaarEnrollmentGateway;

    @Captor
    private ArgumentCaptor<AbdmAbhaAddressRequest> abdmRequestCaptor;

    @Test
    void shouldCarryTheTransactionAndChosenAddressThrough() {

        abdmAadhaarEnrollmentGateway.setAbhaAddress(TOKEN, request(null));

        AbdmAbhaAddressRequest sent = captureAbdmRequest();

        assertEquals(TXN_ID, sent.txnId());
        assertEquals(ADDRESS, sent.abhaAddress());
    }

    /** Omitting the flag must mean preferred — an enrolment is setting the citizen's first address. */
    @Test
    void shouldDefaultToPreferredWhenTheCallerSaysNothing() {

        abdmAadhaarEnrollmentGateway.setAbhaAddress(TOKEN, request(null));

        assertEquals(1, captureAbdmRequest().preferred());
    }

    @Test
    void shouldEncodeTrueAsOneAndFalseAsZero() {

        abdmAadhaarEnrollmentGateway.setAbhaAddress(TOKEN, request(true));
        assertEquals(1, captureAbdmRequest().preferred());
    }

    @Test
    void shouldEncodeAnExplicitFalseAsZero() {

        abdmAadhaarEnrollmentGateway.setAbhaAddress(TOKEN, request(false));

        assertEquals(0, captureAbdmRequest().preferred());
    }

    /** ABDM wants a bare number here; "1" or true on the wire is a rejection. */
    @Test
    void shouldSerialisePreferredAsANumberNotABooleanOrAString() throws Exception {

        abdmAadhaarEnrollmentGateway.setAbhaAddress(TOKEN, request(true));

        String json = objectMapper.writeValueAsString(captureAbdmRequest());

        assertTrue(json.contains("\"preferred\":1"), json);
    }

    @Test
    void shouldPostToTheAbhaAddressEndpointWithoutEncryptingAnything() {

        abdmAadhaarEnrollmentGateway.setAbhaAddress(TOKEN, request(true));

        verify(abdmClient).post(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.ENROLLMENT_ABHA_ADDRESS),
                any(),
                eq(AbdmTokens.session(TOKEN)),
                eq(JsonNode.class)
        );

        verifyNoInteractions(abdmEncryptionService);
    }

    private AbdmAbhaAddressRequest captureAbdmRequest() {

        verify(abdmClient).post(any(), any(), abdmRequestCaptor.capture(), any(), any());

        return abdmRequestCaptor.getValue();
    }

    private SetAbhaAddressRequest request(Boolean preferred) {

        SetAbhaAddressRequest request = new SetAbhaAddressRequest();
        request.setTxnId(TXN_ID);
        request.setAbhaAddress(ADDRESS);
        request.setPreferred(preferred);

        return request;
    }
}
