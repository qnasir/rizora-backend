package com.rizora.core.modules.abdm.m1.scanandshare.bridge.dto.request;

import com.rizora.core.modules.abdm.m1.scanandshare.bridge.BridgeServiceType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * What a hospital sends to register their bridge's services against a facility.
 * <p>
 * A bridge is usually both a HIP and a HIU, and ABDM takes them as a list — so registering both is one
 * call with two entries, not two calls.
 */
@Getter
@Setter
public class RegisterBridgeServicesRequest {

    /** The facility's ABDM id — e.g. {@code IN0710000001}. Not the bridge id; the building's. */
    @NotBlank(message = "facilityId is required — the facility's ABDM id, e.g. IN0710000001")
    private String facilityId;

    /** The facility's name, as ABDM should record it. */
    @NotBlank(message = "facilityName is required")
    private String facilityName;

    /**
     * The services being registered. At least one.
     * <p>
     * Send a {@code HIP} entry and a {@code HIU} entry to be both, which is what most hospitals want:
     * providing records to others, and reading records from them.
     */
    @NotEmpty(message = "services is required — at least one HIP or HIU service to register")
    private List<@Valid @NotNull Service> services;

    /** One service on the bridge. ABDM calls the list of these {@code HRP}. */
    @Getter
    @Setter
    public static class Service {

        /**
         * The bridge's id — which is your <strong>client id</strong>, the same one you exchange for a
         * session token.
         * <p>
         * ABDM calls it {@code bridgeId} here and {@code clientId} there. One value, two names, and no
         * hint from either that they are the same thing.
         */
        @NotBlank(message = "bridgeId is required — your client id, the one you get session tokens with")
        private String bridgeId;

        /** The name this service is known by. ABDM's field is {@code hipName} even for an HIU entry. */
        @NotBlank(message = "name is required — the name this service is known by")
        private String name;

        /** {@code HIP} if you provide records, {@code HIU} if you consume them. */
        @NotNull(message = "type is required — HIP (you provide records) or HIU (you consume them)")
        private BridgeServiceType type;

        /**
         * Whether the service is switched on.
         * <p>
         * Required rather than defaulted: this endpoint updates as well as adds, so a caller who omits it
         * on a re-registration would be relying on us to guess whether they meant to disable a live
         * service. We would rather they said.
         */
        @NotNull(message = "active is required — say plainly whether this service is switched on."
                + " This call updates as well as adds, and we will not guess")
        private Boolean active;
    }
}
