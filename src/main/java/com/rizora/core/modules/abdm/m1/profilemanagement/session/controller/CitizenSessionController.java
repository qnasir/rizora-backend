package com.rizora.core.modules.abdm.m1.profilemanagement.session.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbhaToken;
import com.rizora.core.common.http.RefreshToken;
import com.rizora.core.common.http.SessionToken;
import com.rizora.core.common.response.ApiResponse;
import com.rizora.core.modules.abdm.m1.profilemanagement.session.service.CitizenSessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The citizen's session — ending it, and renewing it.
 * <p>
 * <strong>Not the same thing as your own session</strong> ({@code POST /api/v1/session/token}), which says
 * which <em>hospital</em> is calling and is bought with a client secret. These act on the <em>citizen's</em>
 * token. Two things called a session, and nothing in common but the word.
 * <p>
 * When a citizen logs in, ABDM hands back two JWTs:
 * <pre>
 *   token         → the citizen's ABHA token. This is X-ABHA-Token on every profile call.
 *   refreshToken  → good for exactly one thing: the refresh below.
 * </pre>
 * They look identical. They are not.
 */
@RestController
@RequestMapping("/api/v1/abha/profile/session")
@RequiredArgsConstructor
public class CitizenSessionController {

    private final CitizenSessionService citizenSessionService;

    /**
     * Ends the citizen's session. Their ABHA token stops working, and every call that needs it will fail
     * from here on.
     * <p>
     * ABDM serves this as a GET. <strong>We expose it as a POST</strong>, deliberately: a GET that changes
     * state is a thing proxies, browsers and link-prefetchers may replay, and this one revokes a
     * credential. The call we make to ABDM is still their GET.
     */
    @PostMapping("/logout")
    public ApiResponse<JsonNode> logout(
            @SessionToken String sessionToken,
            @AbhaToken String abhaToken
    ) {

        return ApiResponse.success(citizenSessionService.logout(sessionToken, abhaToken));
    }

    /**
     * Renews the citizen's ABHA token.
     * <p>
     * <strong>Send the refresh token, not the ABHA token — and do not send the ABHA token at all.</strong>
     * That is not an oversight in this API: a refresh is what you reach for once the ABHA token has
     * expired, so asking for it would defeat the endpoint.
     * <pre>
     * X-ABDM-Session-Token:  eyJ...   ← yours
     * X-ABHA-Refresh-Token:  eyJ...   ← the citizen's refreshToken, from their login response
     * </pre>
     * The two JWTs ABDM hands back at login look the same and are not. {@code token} is the ABHA token;
     * {@code refreshToken} is this one, and it is good for nothing else.
     *
     * @param refreshToken the citizen's {@code refreshToken}, not their {@code token}
     */
    @PostMapping("/refresh")
    public ApiResponse<JsonNode> refreshToken(
            @SessionToken String sessionToken,
            @RefreshToken String refreshToken
    ) {

        return ApiResponse.success(citizenSessionService.refreshToken(sessionToken, refreshToken));
    }
}
