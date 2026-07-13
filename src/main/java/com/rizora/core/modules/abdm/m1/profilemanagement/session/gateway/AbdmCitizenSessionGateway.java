package com.rizora.core.modules.abdm.m1.profilemanagement.session.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * The citizen's session: ending it, and renewing it.
 * <p>
 * <strong>Not to be confused with the integrator's session</strong>, which is what {@code m1.sessionandcert}
 * mints. That one says which <em>hospital</em> is calling, lives on the gateway host, and is exchanged for
 * with a client secret. These two act on the <em>citizen's</em> token, on the ABHA host, under
 * {@code /profile/account}. Two things called a session, and nothing in common but the word.
 * <p>
 * Between them these calls are the only place a fourth kind of JWT appears. ABDM hands the citizen a
 * {@code token} and a {@code refreshToken} when they log in; the first is what {@code X-token} carries
 * everywhere else in Rizora, and the second is good for exactly one thing — the call below.
 */
@Component
@RequiredArgsConstructor
public class AbdmCitizenSessionGateway {

    private final AbdmClient abdmClient;

    /**
     * Ends the citizen's session. Their ABHA token stops working.
     * <p>
     * ABDM serves this as a GET. We call it as they define it, but we do not <em>expose</em> it as one — a
     * GET that changes state is a thing proxies and browsers may replay or prefetch, and this one revokes
     * a credential.
     */
    public JsonNode logout(String sessionToken, String abhaToken) {

        return abdmClient.get(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.PROFILE_ACCOUNT_LOGOUT,
                AbdmTokens.sessionAndAbha(sessionToken, abhaToken),
                JsonNode.class
        );
    }

    /**
     * Renews the citizen's ABHA token from their refresh token.
     * <p>
     * <strong>No citizen token goes with this, and that is the point.</strong> A refresh is what a hospital
     * reaches for once the ABHA token has expired — demanding the expired token would defeat the endpoint.
     * The refresh token stands in for the citizen entirely, in ABDM's {@code R-token} header, and it is the
     * only call in the codebase that sends one.
     * <p>
     * <strong>We send the integrator's session token too, and ABDM's sample does not.</strong> Their
     * Postman request for this endpoint carries no {@code Authorization} at all — unlike every other call
     * on this host, including the logout beside it. That is either deliberate (the refresh token is the
     * whole credential) or an omission in their collection, and we cannot tell which from the outside.
     * <p>
     * We send it because an extra valid {@code Authorization} is far likelier to be ignored than a missing
     * required one is to be forgiven. It is worth one sandbox call to settle; if ABDM objects, the fix is
     * one factory call here.
     */
    public JsonNode refreshToken(String sessionToken, String refreshToken) {

        return abdmClient.get(
                AbdmHost.ABHA,
                AbdmEndpoints.Abha.PROFILE_ACCOUNT_REFRESH_TOKEN,
                AbdmTokens.sessionAndRefresh(sessionToken, refreshToken),
                JsonNode.class
        );
    }
}
