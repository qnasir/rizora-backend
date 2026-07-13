package com.rizora.core.modules.abdm.m1.scanandshare.patientshare.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.scanandshare.patientshare.dto.abdm.AbdmOnShareRequest;
import com.rizora.core.modules.abdm.m1.scanandshare.patientshare.dto.request.OnShareRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

/**
 * The acknowledgement is a small body with one dangerous field: a {@code requestId} that ABDM generated and
 * the hospital must hand back. Get it wrong and nothing errors — the patient simply stands at the counter
 * while their phone says the share is pending.
 */
@ExtendWith(MockitoExtension.class)
class AbdmPatientShareGatewayTest {

    private static final String SESSION_TOKEN = "session-token";
    private static final String ABDM_REQUEST_ID = "20a1b39a-87d7-456a-a95b-df0844c0a9c6";

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private AbdmClient abdmClient;

    @InjectMocks
    private AbdmPatientShareGateway abdmPatientShareGateway;

    @Captor
    private ArgumentCaptor<Object> abdmRequestCaptor;

    @Captor
    private ArgumentCaptor<AbdmTokens> tokensCaptor;

    /**
     * <strong>The hospital's six flat fields become ABDM's three nested objects</strong>, and the
     * correlating {@code requestId} lands in {@code response}, not in the acknowledgement beside the rest.
     */
    @Test
    void shouldNestTheSixFlatFieldsIntoAbdmsThreeObjects() throws Exception {

        abdmPatientShareGateway.onShare(SESSION_TOKEN, request());

        JsonNode body = capturedBodyAsJson();

        assertEquals("SUCCESS", body.get("acknowledgement").get("status").asText());
        assertEquals("citizen@sbx", body.get("acknowledgement").get("abhaAddress").asText());

        JsonNode profile = body.get("acknowledgement").get("profile");

        assertEquals("5", profile.get("context").asText());
        assertEquals("15", profile.get("tokenNumber").asText());
        assertEquals("1800", profile.get("expiry").asText());

        assertEquals(
                ABDM_REQUEST_ID,
                body.get("response").get("requestId").asText(),
                "in response, not in acknowledgement — ABDM's shape"
        );

        assertFalse(body.get("acknowledgement").has("requestId"), body.toString());
    }

    /**
     * The token number is the whole point of the flow from the citizen's side — it is the number their
     * phone shows them. It must survive the nesting intact.
     */
    @Test
    void shouldCarryTheTokenNumberTheHospitalGaveThePatient() {

        abdmPatientShareGateway.onShare(SESSION_TOKEN, request());

        AbdmOnShareRequest sent = capturedBody();

        assertEquals("15", sent.acknowledgement().profile().tokenNumber());
        assertEquals(ABDM_REQUEST_ID, sent.response().requestId());
    }

    /**
     * Scan-and-share sits under its own path segment, and its own version — {@code /patient-share/v3}, not
     * the {@code /gateway/v3} everything else on this host uses.
     */
    @Test
    void shouldPostToAbdmsPatientSharePathAndNotTheGatewayOne() {

        abdmPatientShareGateway.onShare(SESSION_TOKEN, request());

        verify(abdmClient).post(
                eq(AbdmHost.GATEWAY),
                eq(AbdmEndpoints.Gateway.PATIENT_SHARE_ON_SHARE),
                any(),
                tokensCaptor.capture(),
                eq(JsonNode.class));

        assertTrue(
                AbdmEndpoints.Gateway.PATIENT_SHARE_ON_SHARE.startsWith("/api/hiecm/patient-share/v3"),
                "not /api/hiecm/gateway/v3 — the two versions move independently"
        );

        assertEquals(SESSION_TOKEN, tokensCaptor.getValue().sessionToken());
        assertFalse(
                tokensCaptor.getValue().hasAbhaToken(),
                "the citizen is not authenticated here — they scanned a code, they did not log in"
        );
    }

    private AbdmOnShareRequest capturedBody() {

        verify(abdmClient).post(any(), any(), abdmRequestCaptor.capture(), any(), any());

        return (AbdmOnShareRequest) abdmRequestCaptor.getValue();
    }

    private JsonNode capturedBodyAsJson() throws Exception {

        return objectMapper.readTree(objectMapper.writeValueAsString(capturedBody()));
    }

    private OnShareRequest request() {

        OnShareRequest request = new OnShareRequest();
        request.setRequestId(ABDM_REQUEST_ID);
        request.setStatus("SUCCESS");
        request.setAbhaAddress("citizen@sbx");
        request.setContext("5");
        request.setTokenNumber("15");
        request.setExpiry("1800");

        return request;
    }
}
