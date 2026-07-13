package com.rizora.core.modules.abdm.m1.scanandshare.discovery.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.response.ApiResponse;
import com.rizora.core.modules.abdm.m1.scanandshare.discovery.service.GatewayDiscoveryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * ABDM's public discovery documents. <strong>Neither needs a token</strong> — not yours, not a citizen's.
 * <p>
 * These are the only endpoints in Rizora that take no authentication at all, because the things behind them
 * are published to the world.
 */
@RestController
@RequestMapping("/api/v1/gateway")
@RequiredArgsConstructor
public class GatewayDiscoveryController {

    private final GatewayDiscoveryService gatewayDiscoveryService;

    /**
     * ABDM's <strong>signing</strong> keys — the JWK set you verify their JWTs against.
     * <p>
     * <strong>This is not {@code GET /api/v1/certificate/public-key}, and the names will mislead
     * you.</strong>
     * <pre>
     *   /api/v1/certificate/public-key  → the RSA key we ENCRYPT Aadhaar numbers and OTPs with
     *   /api/v1/gateway/certs           → the keys ABDM SIGNS its tokens with
     * </pre>
     * One keeps a citizen's data secret on the way to ABDM. The other proves a token came from ABDM.
     * Neither will do the other's job.
     */
    @GetMapping("/certs")
    public ApiResponse<JsonNode> certs() {

        return ApiResponse.success(gatewayDiscoveryService.certs());
    }

    /** ABDM's OIDC discovery document — where they say what their own endpoints are. */
    @GetMapping("/openid-configuration")
    public ApiResponse<JsonNode> openidConfiguration() {

        return ApiResponse.success(gatewayDiscoveryService.openidConfiguration());
    }
}
