package com.rizora.core.modules.abdm.m1.scanandshare.bridge.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.modules.abdm.m1.scanandshare.bridge.dto.request.RegisterBridgeServicesRequest;
import com.rizora.core.modules.abdm.m1.scanandshare.bridge.dto.request.UpdateBridgeUrlRequest;
import com.rizora.core.modules.abdm.m1.scanandshare.bridge.gateway.AbdmBridgeGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class BridgeService {

    private final AbdmBridgeGateway abdmBridgeGateway;

    /** Points ABDM's callbacks at a URL. */
    public JsonNode updateBridgeUrl(String sessionToken, UpdateBridgeUrlRequest request) {

        return abdmBridgeGateway.updateBridgeUrl(sessionToken, request);
    }

    /** Registers or updates the bridge's HIP and HIU services against a facility. */
    public JsonNode registerServices(String sessionToken, RegisterBridgeServicesRequest request) {

        return abdmBridgeGateway.registerServices(sessionToken, request);
    }

    /** Looks one service up by its id. The two codes are optional filters. */
    public JsonNode findServiceByServiceId(
            String sessionToken,
            String serviceId,
            String stateCode,
            String districtCode
    ) {

        return abdmBridgeGateway.findServiceByServiceId(sessionToken, serviceId, stateCode, districtCode);
    }

    /** Lists the services on the bridge the session token belongs to. */
    public JsonNode findServicesForBridge(String sessionToken) {

        return abdmBridgeGateway.findServicesForBridge(sessionToken);
    }
}
