package com.rizora.core.modules.abdm.m1.scanandshare.bridge.dto.abdm;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * ABDM's body for {@code POST /v1/bridges/MutipleHRPAddUpdateServices}, on the Facility host.
 * <p>
 * Two of ABDM's names here would be lost if this record simply mirrored our own request:
 * <ul>
 *   <li>the list is called <strong>{@code HRP}</strong> — Health Repository Provider, capitalised, and a
 *       word that appears nowhere else in their API. Jackson would emit {@code hrp} from a Java field, and
 *       ABDM would read the list as absent rather than misspelled;</li>
 *   <li>each entry's name field is <strong>{@code hipName}</strong> — even when the entry's {@code type} is
 *       {@code HIU}. Their field, their asymmetry.</li>
 * </ul>
 * So the wire names live here and the readable ones live in the request a hospital sends.
 *
 * @param hrp the services. Serialised as {@code HRP}; see above.
 */
public record AbdmRegisterBridgeServicesRequest(
        String facilityId,
        String facilityName,
        @JsonProperty("HRP") List<Hrp> hrp
) {

    /**
     * @param hipName the service's name — and yes, {@code hipName} even for an HIU entry
     * @param type    {@code "HIP"} or {@code "HIU"}
     */
    public record Hrp(String bridgeId, String hipName, String type, boolean active) {
    }
}
