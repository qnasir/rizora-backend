package com.rizora.core.modules.abdm.m1.scanandshare.bridge.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.scanandshare.bridge.BridgeServiceType;
import com.rizora.core.modules.abdm.m1.scanandshare.bridge.dto.abdm.AbdmRegisterBridgeServicesRequest;
import com.rizora.core.modules.abdm.m1.scanandshare.bridge.dto.request.RegisterBridgeServicesRequest;
import com.rizora.core.modules.abdm.m1.scanandshare.bridge.dto.request.UpdateBridgeUrlRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * Bridge setup is where ABDM's naming is least guessable — a mis-capitalised list, a field called
 * {@code hipName} on an HIU, a path with a typo in it, and a whole third host. Every one of those fails as
 * a 404 or a silently-ignored field, so every one is pinned here.
 */
@ExtendWith(MockitoExtension.class)
class AbdmBridgeGatewayTest {

    private static final String SESSION_TOKEN = "session-token";

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private AbdmClient abdmClient;

    @InjectMocks
    private AbdmBridgeGateway abdmBridgeGateway;

    @Captor
    private ArgumentCaptor<Object> abdmRequestCaptor;

    @Captor
    private ArgumentCaptor<String> pathCaptor;

    @Captor
    private ArgumentCaptor<AbdmTokens> tokensCaptor;

    /**
     * <strong>ABDM's path has a typo in it, and we copy it.</strong> {@code MutipleHRPAddUpdateServices} —
     * no second {@code l}. Correcting it would produce a 404 for a call that works, so the misspelling is
     * pinned rather than left to somebody's spellchecker.
     */
    @Test
    void shouldPostToAbdmsMisspelledFacilityPathExactlyAsTheySpellIt() {

        abdmBridgeGateway.registerServices(SESSION_TOKEN, registerRequest());

        verify(abdmClient).post(
                eq(AbdmHost.FACILITY),
                pathCaptor.capture(),
                any(),
                any(),
                eq(JsonNode.class));

        assertEquals("/v1/bridges/MutipleHRPAddUpdateServices", pathCaptor.getValue());
        assertFalse(pathCaptor.getValue().contains("Multiple"), "their typo, and it is load-bearing");
    }

    /** The registration is the only call in Rizora that goes to ABDM's Facility host. */
    @Test
    void shouldRegisterOnTheFacilityHostAndNotTheGateway() {

        abdmBridgeGateway.registerServices(SESSION_TOKEN, registerRequest());

        verify(abdmClient).post(eq(AbdmHost.FACILITY), any(), any(), any(), any());
        verify(abdmClient, never()).post(eq(AbdmHost.GATEWAY), any(), any(), any(), any());
    }

    /**
     * <strong>The list serialises as {@code HRP}</strong>, capitalised. Jackson's default would emit
     * {@code hrp} from the Java field, and ABDM would read the list as <em>absent</em> rather than
     * misspelled — the same trap as the iris's {@code "Pid"} and demo-auth's {@code demo_auth}.
     */
    @Test
    void shouldSerialiseTheServiceListUnderAbdmsCapitalisedHrpKey() throws Exception {

        abdmBridgeGateway.registerServices(SESSION_TOKEN, registerRequest());

        JsonNode body = capturedBodyAsJson();

        assertTrue(body.has("HRP"), "ABDM's key, capitalised: " + body);
        assertFalse(body.has("hrp"), "Jackson's default would be read as an absent list");
        assertEquals(2, body.get("HRP").size());
    }

    /**
     * <strong>Each entry's name goes out as {@code hipName} — even the HIU one.</strong> ABDM's field, their
     * asymmetry. A reader who "fixed" the HIU entry to {@code hiuName} would have ABDM ignore the name.
     */
    @Test
    void shouldNameEveryEntryHipNameIncludingTheHiuOne() throws Exception {

        abdmBridgeGateway.registerServices(SESSION_TOKEN, registerRequest());

        JsonNode hrp = capturedBodyAsJson().get("HRP");

        JsonNode hip = hrp.get(0);
        JsonNode hiu = hrp.get(1);

        assertEquals("HIP", hip.get("type").asText());
        assertEquals("Rizora Hospital", hip.get("hipName").asText());

        assertEquals("HIU", hiu.get("type").asText());
        assertEquals(
                "Rizora Hospital",
                hiu.get("hipName").asText(),
                "hipName on an HIU entry — ABDM's field name, not a copy-paste of ours"
        );
        assertFalse(hiu.has("hiuName"), "there is no such field; ABDM would ignore it");
    }

    /** Both roles go in one call, because ABDM takes a list. */
    @Test
    void shouldRegisterBothRolesInASingleCall() {

        abdmBridgeGateway.registerServices(SESSION_TOKEN, registerRequest());

        verify(abdmClient).post(any(), any(), abdmRequestCaptor.capture(), any(), any());

        AbdmRegisterBridgeServicesRequest sent =
                (AbdmRegisterBridgeServicesRequest) abdmRequestCaptor.getValue();

        assertEquals(2, sent.hrp().size());
        assertEquals("IN0710000001", sent.facilityId());
    }

    /** The bridge URL is a PATCH. ABDM enforces the verb, and a POST to their path is rejected. */
    @Test
    void shouldPatchTheBridgeUrlRatherThanPostIt() {

        UpdateBridgeUrlRequest request = new UpdateBridgeUrlRequest();
        request.setUrl("https://rizora.example.com/abdm");

        abdmBridgeGateway.updateBridgeUrl(SESSION_TOKEN, request);

        verify(abdmClient).patch(
                eq(AbdmHost.GATEWAY),
                eq(AbdmEndpoints.Gateway.BRIDGE_URL),
                abdmRequestCaptor.capture(),
                any(),
                eq(JsonNode.class));

        verify(abdmClient, never()).post(any(), any(), any(), any(), any());

        assertEquals(
                java.util.Map.of("url", "https://rizora.example.com/abdm"),
                abdmRequestCaptor.getValue()
        );
    }

    /** The optional filters are left off the query string entirely, not sent empty. */
    @Test
    void shouldOmitTheOptionalFiltersFromTheQueryStringWhenTheyAreAbsent() {

        abdmBridgeGateway.findServiceByServiceId(SESSION_TOKEN, "IN0710000001", null, null);

        verify(abdmClient).get(eq(AbdmHost.GATEWAY), pathCaptor.capture(), any(), eq(JsonNode.class));

        String path = pathCaptor.getValue();

        assertEquals("/api/hiecm/gateway/v3/bridge-service/serviceId/IN0710000001", path);
        assertFalse(path.contains("stateCode"), "absent, not empty: " + path);
        assertFalse(path.contains("?"), path);
    }

    /** ...and included when they are given. */
    @Test
    void shouldPutTheFiltersInTheQueryStringWhenTheyAreGiven() {

        abdmBridgeGateway.findServiceByServiceId(SESSION_TOKEN, "IN0710000001", "10", "20");

        verify(abdmClient).get(any(), pathCaptor.capture(), any(), any());

        String path = pathCaptor.getValue();

        assertTrue(path.contains("stateCode=10"), path);
        assertTrue(path.contains("districtCode=20"), path);
    }

    /**
     * Listing the bridge's services sends <strong>nothing</strong> — the session token is what says which
     * bridge. ABDM's own name for it mentions an id the request does not carry.
     */
    @Test
    void shouldListTheBridgesServicesWithNothingButTheSessionToken() {

        abdmBridgeGateway.findServicesForBridge(SESSION_TOKEN);

        verify(abdmClient).get(
                eq(AbdmHost.GATEWAY),
                eq(AbdmEndpoints.Gateway.BRIDGE_SERVICES),
                tokensCaptor.capture(),
                eq(JsonNode.class));

        AbdmTokens tokens = tokensCaptor.getValue();

        assertEquals(SESSION_TOKEN, tokens.sessionToken());
        assertFalse(tokens.hasAbhaToken(), "no citizen is involved in any of this");
    }

    private JsonNode capturedBodyAsJson() throws Exception {

        verify(abdmClient).post(any(), any(), abdmRequestCaptor.capture(), any(), any());

        return objectMapper.readTree(objectMapper.writeValueAsString(abdmRequestCaptor.getValue()));
    }

    private RegisterBridgeServicesRequest registerRequest() {

        RegisterBridgeServicesRequest request = new RegisterBridgeServicesRequest();
        request.setFacilityId("IN0710000001");
        request.setFacilityName("Rizora Hospital");
        request.setServices(List.of(
                service("RIZORA_BRIDGE", BridgeServiceType.HIP),
                service("RIZORA_BRIDGE", BridgeServiceType.HIU)
        ));

        return request;
    }

    private RegisterBridgeServicesRequest.Service service(String bridgeId, BridgeServiceType type) {

        RegisterBridgeServicesRequest.Service service = new RegisterBridgeServicesRequest.Service();
        service.setBridgeId(bridgeId);
        service.setName("Rizora Hospital");
        service.setType(type);
        service.setActive(true);

        return service;
    }
}
