package com.rizora.core.modules.abdm.m1.scanandshare.bridge.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.SessionToken;
import com.rizora.core.common.response.ApiResponse;
import com.rizora.core.modules.abdm.m1.scanandshare.bridge.dto.request.RegisterBridgeServicesRequest;
import com.rizora.core.modules.abdm.m1.scanandshare.bridge.dto.request.UpdateBridgeUrlRequest;
import com.rizora.core.modules.abdm.m1.scanandshare.bridge.service.BridgeService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Setting your bridge up with ABDM — the calls you make <strong>once</strong>, before anything else works.
 * <p>
 * Nothing here concerns a citizen. No ABHA token, no OTP, nothing encrypted. This is a hospital telling
 * ABDM where to reach it and what it claims to be.
 * <p>
 * Only your session token is needed on all four.
 */
@RestController
@RequestMapping("/api/v1/bridge")
@RequiredArgsConstructor
@Validated
public class BridgeController {

    private final BridgeService bridgeService;

    /**
     * Points ABDM's callbacks at your URL.
     * <p>
     * <strong>Every asynchronous reply ABDM sends you arrives here</strong> — consent notifications,
     * care-context links, the answers to discovery requests. Get it wrong and nothing errors: ABDM's calls
     * simply go somewhere else, and your integration looks like it is being ignored.
     * <p>
     * A PATCH, because ABDM's is.
     */
    @PatchMapping("/url")
    public ApiResponse<JsonNode> updateBridgeUrl(
            @SessionToken String sessionToken,
            @Valid @RequestBody UpdateBridgeUrlRequest request
    ) {

        return ApiResponse.success(bridgeService.updateBridgeUrl(sessionToken, request));
    }

    /**
     * Registers — or updates — your HIP and HIU services against a facility.
     * <p>
     * A bridge is usually <em>both</em>: a HIP when it hands records over, a HIU when it asks for them.
     * Send both entries in one call; ABDM takes a list.
     * <p>
     * Note that {@code bridgeId} is <strong>your client id</strong> — the same value you exchange for a
     * session token. ABDM calls it one thing here and another there, with no hint that they are the same.
     * <p>
     * This is the one call in Rizora that reaches ABDM's Facility host rather than the gateway or the ABHA
     * service.
     */
    @PostMapping("/services")
    public ApiResponse<JsonNode> registerServices(
            @SessionToken String sessionToken,
            @Valid @RequestBody RegisterBridgeServicesRequest request
    ) {

        return ApiResponse.success(bridgeService.registerServices(sessionToken, request));
    }

    /**
     * Looks up a registered service by its id.
     * <p>
     * {@code stateCode} and {@code districtCode} are optional filters and are left off the call to ABDM
     * entirely when you omit them.
     */
    @GetMapping("/services/{serviceId}")
    public ApiResponse<JsonNode> findServiceByServiceId(
            @SessionToken String sessionToken,
            @PathVariable @NotBlank(message = "serviceId is required") String serviceId,
            @RequestParam(required = false) String stateCode,
            @RequestParam(required = false) String districtCode
    ) {

        return ApiResponse.success(
                bridgeService.findServiceByServiceId(sessionToken, serviceId, stateCode, districtCode));
    }

    /**
     * Lists the services registered on your bridge.
     * <p>
     * <strong>Which bridge? The one your session token belongs to.</strong> There is nothing to send — no
     * id, no parameters. ABDM's own name for this ("Find Services By Bridge ID") mentions an id that the
     * request does not carry.
     */
    @GetMapping("/services")
    public ApiResponse<JsonNode> findServicesForBridge(@SessionToken String sessionToken) {

        return ApiResponse.success(bridgeService.findServicesForBridge(sessionToken));
    }
}
