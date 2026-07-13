package com.rizora.core.modules.abdm.m1.scanandshare.patientshare.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.modules.abdm.m1.scanandshare.patientshare.dto.abdm.AbdmOnShareRequest;
import com.rizora.core.modules.abdm.m1.scanandshare.patientshare.dto.request.OnShareRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Scan and share — <strong>the half of it that Rizora can make.</strong>
 * <p>
 * This flow runs in the opposite direction from everything else in the codebase, and that is the thing to
 * understand before reading a line of it:
 * <pre>
 *   1. The citizen scans a QR code at the hospital counter.
 *   2. ABDM POSTs their profile to the hospital's own bridge URL.   ← ABDM calls the hospital
 *   3. The hospital acknowledges, with the token number.            ← this class
 * </pre>
 * <strong>Step 2 never passes through Rizora.</strong> It goes to whatever URL the hospital registered with
 * {@code PATCH /api/v1/bridge/url}, which is theirs. Rizora holds no state, so it has no way to know which
 * hospital a given {@code hipId} belongs to, and no business receiving a citizen's profile on their behalf.
 * <p>
 * What we do is step 3 — and the one field that matters in it is a value the hospital read off <em>ABDM's
 * inbound request header</em>. See {@link OnShareRequest#getRequestId()}.
 */
@Component
@RequiredArgsConstructor
public class AbdmPatientShareGateway {

    private final AbdmClient abdmClient;

    /**
     * Acknowledges the pushed profile, and tells ABDM which token the patient was given.
     * <p>
     * ABDM's body nests these six values in three objects that carry no information of their own; the
     * record does that, so the hospital sends six flat fields.
     * <p>
     * Note the path: {@code /api/hiecm/patient-share/v3/on-share}. Everything else on this host lives under
     * {@code /api/hiecm/gateway/v3}, so the version is pinned separately — ABDM can move one without moving
     * the other.
     */
    public JsonNode onShare(String sessionToken, OnShareRequest request) {

        AbdmOnShareRequest abdmRequest = AbdmOnShareRequest.of(
                request.getStatus(),
                request.getAbhaAddress(),
                request.getContext(),
                request.getTokenNumber(),
                request.getExpiry(),
                request.getRequestId()
        );

        return abdmClient.post(
                AbdmHost.GATEWAY,
                AbdmEndpoints.Gateway.PATIENT_SHARE_ON_SHARE,
                abdmRequest,
                AbdmTokens.session(sessionToken),
                JsonNode.class
        );
    }
}
