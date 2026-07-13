package com.rizora.core.modules.abdm.m1.scanandshare.bridge.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.scanandshare.bridge.dto.abdm.AbdmRegisterBridgeServicesRequest;
import com.rizora.core.modules.abdm.m1.scanandshare.bridge.dto.request.RegisterBridgeServicesRequest;
import com.rizora.core.modules.abdm.m1.scanandshare.bridge.dto.request.UpdateBridgeUrlRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.List;
import java.util.Map;

/**
 * Setting a bridge up: where ABDM calls it back, and what it claims to be.
 * <p>
 * Nothing here concerns a citizen. There is no ABHA token anywhere in this class, nothing is encrypted, and
 * no OTP is sent — these are calls a hospital makes <strong>once</strong>, about itself, before it can do
 * anything else.
 * <p>
 * <strong>Two hosts, and that is the surprise.</strong> Three of the four calls go to the gateway; the
 * registration goes to ABDM's <em>Facility</em> host, which is a different base URL, a different version
 * prefix ({@code /v1}). ABDM's sample for it sends no {@code X-CM-ID}; ours does, because the header
 * filter stamps it on every outbound request. An ignored header is the cheap way to be wrong here.
 */
@Component
@RequiredArgsConstructor
public class AbdmBridgeGateway {

    private final AbdmClient abdmClient;

    /**
     * Points ABDM's callbacks at a URL.
     * <p>
     * A PATCH, because ABDM's is — a POST to their path is rejected.
     * <p>
     * There is nothing to validate on our side beyond the shape of the URL: whether it is really yours,
     * whether it is reachable, and whether ABDM can present a certificate to it are things only their first
     * callback will tell you. A wrong URL here does not error. It just means the replies stop arriving.
     */
    public JsonNode updateBridgeUrl(String sessionToken, UpdateBridgeUrlRequest request) {

        return abdmClient.patch(
                AbdmHost.GATEWAY,
                AbdmEndpoints.Gateway.BRIDGE_URL,
                Map.of("url", request.getUrl()),
                AbdmTokens.session(sessionToken),
                JsonNode.class
        );
    }

    /**
     * Registers — or updates — the bridge's HIP and HIU services against a facility.
     * <p>
     * <strong>On the Facility host, not the gateway.</strong> And note the path: ABDM spells it
     * {@code MutipleHRPAddUpdateServices}, missing an <em>l</em>. Theirs, and copied exactly; correcting it
     * would produce a 404 for a call that works.
     * <p>
     * The body renames two things on the way out — the list becomes {@code HRP}, and each entry's name
     * becomes {@code hipName} even when its type is {@code HIU}. See the ABDM record.
     */
    public JsonNode registerServices(String sessionToken, RegisterBridgeServicesRequest request) {

        List<AbdmRegisterBridgeServicesRequest.Hrp> hrp = request.getServices().stream()
                .map(service -> new AbdmRegisterBridgeServicesRequest.Hrp(
                        service.getBridgeId(),
                        service.getName(),
                        service.getType().name(),
                        service.getActive()
                ))
                .toList();

        AbdmRegisterBridgeServicesRequest abdmRequest = new AbdmRegisterBridgeServicesRequest(
                request.getFacilityId(),
                request.getFacilityName(),
                hrp
        );

        return abdmClient.post(
                AbdmHost.FACILITY,
                AbdmEndpoints.Facility.BRIDGES_ADD_UPDATE_SERVICES,
                abdmRequest,
                AbdmTokens.session(sessionToken),
                JsonNode.class
        );
    }

    /**
     * Looks up one registered service by its id.
     * <p>
     * {@code stateCode} and {@code districtCode} are optional — ABDM's own sample has them switched off —
     * and are omitted from the query string entirely when absent, rather than sent empty.
     */
    public JsonNode findServiceByServiceId(
            String sessionToken,
            String serviceId,
            String stateCode,
            String districtCode
    ) {

        UriComponentsBuilder path = UriComponentsBuilder.fromPath(
                AbdmEndpoints.Gateway.bridgeServiceByServiceId(serviceId));

        if (StringUtils.hasText(stateCode)) {
            path.queryParam("stateCode", stateCode);
        }

        if (StringUtils.hasText(districtCode)) {
            path.queryParam("districtCode", districtCode);
        }

        return abdmClient.get(
                AbdmHost.GATEWAY,
                path.toUriString(),
                AbdmTokens.session(sessionToken),
                JsonNode.class
        );
    }

    /**
     * Lists the services registered under the bridge.
     * <p>
     * <strong>Which bridge? The one the session token belongs to.</strong> Nothing is sent — no bridge id,
     * no parameters, no body. That is why ABDM's own name for it ("Find Services By Bridge ID") mentions an
     * id the request does not carry.
     */
    public JsonNode findServicesForBridge(String sessionToken) {

        return abdmClient.get(
                AbdmHost.GATEWAY,
                AbdmEndpoints.Gateway.BRIDGE_SERVICES,
                AbdmTokens.session(sessionToken),
                JsonNode.class
        );
    }
}
