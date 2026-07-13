package com.rizora.core.modules.abdm.m1.profilemanagement.session.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmClient;
import com.rizora.core.common.http.AbdmTokens;
import com.rizora.core.config.constants.AbdmEndpoints;
import com.rizora.core.config.constants.AbdmHost;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

/**
 * Four JWTs now travel through this codebase, three of them the citizen's, and they look identical. These
 * two calls are where the newest one appears — and where the temptation to "also send the ABHA token, to be
 * safe" would break the endpoint that exists precisely because the ABHA token has expired.
 */
@ExtendWith(MockitoExtension.class)
class AbdmCitizenSessionGatewayTest {

    private static final String SESSION_TOKEN = "session-token";
    private static final String ABHA_TOKEN = "citizen-token";
    private static final String REFRESH_TOKEN = "citizen-refresh-token";

    @Mock
    private AbdmClient abdmClient;

    @InjectMocks
    private AbdmCitizenSessionGateway abdmCitizenSessionGateway;

    @Captor
    private ArgumentCaptor<AbdmTokens> tokensCaptor;

    /** A logout acts on the citizen, so it carries the citizen's token — and no refresh token. */
    @Test
    void shouldLogOutWithTheCitizensTokenAndNoRefreshToken() {

        abdmCitizenSessionGateway.logout(SESSION_TOKEN, ABHA_TOKEN);

        verify(abdmClient).get(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.PROFILE_ACCOUNT_LOGOUT),
                tokensCaptor.capture(),
                eq(JsonNode.class));

        AbdmTokens tokens = tokensCaptor.getValue();

        assertEquals(SESSION_TOKEN, tokens.sessionToken());
        assertEquals(ABHA_TOKEN, tokens.abhaToken(), "whose session is being ended");
        assertFalse(tokens.hasRefreshToken(), "no R-token belongs on a logout");
        assertFalse(tokens.hasTransactionToken());
    }

    /**
     * <strong>The refresh carries no ABHA token, and that is the whole point.</strong>
     * <p>
     * A hospital calls this <em>because</em> the citizen's token has expired. Sending the expired token
     * "for consistency" with every other profile call would defeat the endpoint — and it is exactly the
     * change somebody will make while tidying.
     */
    @Test
    void shouldRefreshWithTheRefreshTokenAloneAndNeverTheExpiredAbhaToken() {

        abdmCitizenSessionGateway.refreshToken(SESSION_TOKEN, REFRESH_TOKEN);

        verify(abdmClient).get(
                eq(AbdmHost.ABHA),
                eq(AbdmEndpoints.Abha.PROFILE_ACCOUNT_REFRESH_TOKEN),
                tokensCaptor.capture(),
                eq(JsonNode.class));

        AbdmTokens tokens = tokensCaptor.getValue();

        assertEquals(REFRESH_TOKEN, tokens.refreshToken(), "the R-token — the fourth JWT");
        assertTrue(tokens.hasRefreshToken());

        assertNull(
                tokens.abhaToken(),
                "a refresh is what you reach for once the ABHA token has expired — asking for it would"
                        + " defeat the endpoint"
        );
        assertFalse(tokens.hasTransactionToken());
    }

    /**
     * We send the integrator's token on the refresh, where ABDM's sample sends none. Flagged in the gateway
     * and worth a sandbox call — but pinned here so the choice is visible rather than accidental.
     */
    @Test
    void shouldStillIdentifyTheIntegratorOnTheRefreshEvenThoughAbdmsSampleDoesNot() {

        abdmCitizenSessionGateway.refreshToken(SESSION_TOKEN, REFRESH_TOKEN);

        verify(abdmClient).get(any(), any(), tokensCaptor.capture(), any());

        assertEquals(
                SESSION_TOKEN,
                tokensCaptor.getValue().sessionToken(),
                "an extra valid Authorization is likelier to be ignored than a missing one is to be forgiven"
        );
    }

    /** The two paths are adjacent and neither says what it does — worth pinning by constant. */
    @Test
    void shouldUseAbdmsTwoRequestPathsWhichAreNamedNothingLikeTheirPurpose() {

        assertTrue(AbdmEndpoints.Abha.PROFILE_ACCOUNT_LOGOUT.endsWith("/profile/account/request/logout"));
        assertTrue(AbdmEndpoints.Abha.PROFILE_ACCOUNT_REFRESH_TOKEN.endsWith("/profile/account/request/token"));
    }
}
