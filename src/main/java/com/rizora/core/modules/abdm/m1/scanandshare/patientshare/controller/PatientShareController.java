package com.rizora.core.modules.abdm.m1.scanandshare.patientshare.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.SessionToken;
import com.rizora.core.common.response.ApiResponse;
import com.rizora.core.modules.abdm.m1.scanandshare.patientshare.dto.request.OnShareRequest;
import com.rizora.core.modules.abdm.m1.scanandshare.patientshare.service.PatientShareService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Scan and share — a citizen scans the QR code at your counter, and their profile arrives at your desk.
 * <p>
 * <strong>This flow runs the other way round, and Rizora is only in half of it.</strong>
 * <pre>
 *   1. The citizen scans your QR code.
 *   2. ABDM POSTs their profile to YOUR bridge URL.      ← ABDM calls you. Not us.
 *   3. You acknowledge, with the token number.           ← this endpoint
 * </pre>
 * <p>
 * <strong>Step 2 does not pass through Rizora, and cannot.</strong> ABDM posts to whatever URL you
 * registered with {@code PATCH /api/v1/bridge/url} — which is <em>yours</em>. Rizora stores nothing, so it
 * has no mapping from a {@code hipId} to your server, and no business holding a citizen's profile on your
 * behalf. You receive that push directly; the shape it arrives in is documented in {@code docs/API.md}.
 * <p>
 * What Rizora does is step 3.
 */
@RestController
@RequestMapping("/api/v1/scan-share")
@RequiredArgsConstructor
public class PatientShareController {

    private final PatientShareService patientShareService;

    /**
     * Acknowledges the profile ABDM pushed at you, and tells them the token number you gave the patient.
     * <p>
     * <strong>{@code requestId} is the {@code REQUEST-ID} <em>header</em> of the callback you are
     * answering</strong> — not a value you generate, and not a field in its body.
     * <p>
     * This is the one place in ABDM's API where a {@code requestId} travels the other way, and it is the
     * easiest thing here to get wrong. Send anything else and ABDM cannot match your acknowledgement to the
     * push: the patient stands at your counter while their phone says the share is still pending.
     * <p>
     * The six fields are flat here and nested in three objects on the wire. We do the wrapping.
     */
    @PostMapping("/on-share")
    public ApiResponse<JsonNode> onShare(
            @SessionToken String sessionToken,
            @Valid @RequestBody OnShareRequest request
    ) {

        return ApiResponse.success(patientShareService.onShare(sessionToken, request));
    }
}
