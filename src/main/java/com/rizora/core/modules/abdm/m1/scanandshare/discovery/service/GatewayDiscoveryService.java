package com.rizora.core.modules.abdm.m1.scanandshare.discovery.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.modules.abdm.m1.scanandshare.discovery.gateway.AbdmGatewayDiscoveryGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GatewayDiscoveryService {

    private final AbdmGatewayDiscoveryGateway abdmGatewayDiscoveryGateway;

    /** ABDM's signing keys — for verifying their JWTs, not for encrypting anything. */
    public JsonNode certs() {

        return abdmGatewayDiscoveryGateway.certs();
    }

    /** ABDM's OIDC discovery document. */
    public JsonNode openidConfiguration() {

        return abdmGatewayDiscoveryGateway.openidConfiguration();
    }
}
