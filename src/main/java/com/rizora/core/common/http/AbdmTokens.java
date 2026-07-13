package com.rizora.core.common.http;

import org.springframework.util.StringUtils;

/**
 * The bearer tokens an ABDM call may need. There are four, and they are not interchangeable:
 * <ul>
 *   <li>the <strong>session token</strong> ({@code Authorization}) says which <em>integrator</em> is
 *       calling — every authenticated ABDM API wants it;</li>
 *   <li>the <strong>ABHA token</strong> ({@code X-token}) says which <em>citizen</em> the call acts
 *       for — only APIs that touch someone's own profile want it;</li>
 *   <li>the <strong>transaction token</strong> ({@code T-token}) says which <em>login in progress</em>
 *       the call belongs to. It proves an OTP was answered but not yet <em>whose</em> ABHA is being
 *       opened — only the mobile flow's final step wants it;</li>
 *   <li>the <strong>refresh token</strong> ({@code R-token}) is what the citizen's token is renewed
 *       <em>from</em>. It is not a credential for anything else, and only one API takes it.</li>
 * </ul>
 * <strong>Three of these four arrive from ABDM in a field called {@code token} or {@code refreshToken},
 * they are all JWTs, and they look identical.</strong> Sending a transaction token where the citizen's
 * belongs fails in a way that mentions neither. Modelling them as one value built by named factories means
 * a call site cannot quietly pass one where another belongs.
 *
 * @param sessionToken     the integrator's token, or null on the session API itself
 * @param abhaToken        the citizen's token, or null when the call does not act on their profile
 * @param transactionToken the login-in-progress token, or null outside the mobile flow's last step
 * @param refreshToken     the citizen's refresh token, or null on every call but the token refresh
 */
public record AbdmTokens(
        String sessionToken,
        String abhaToken,
        String transactionToken,
        String refreshToken
) {

    /** The session API — it has no token yet; it is what mints one. */
    public static AbdmTokens none() {
        return new AbdmTokens(null, null, null, null);
    }

    public static AbdmTokens session(String sessionToken) {
        return new AbdmTokens(sessionToken, null, null, null);
    }

    /** For APIs that act on a citizen's own profile, which need both. */
    public static AbdmTokens sessionAndAbha(String sessionToken, String abhaToken) {
        return new AbdmTokens(sessionToken, abhaToken, null, null);
    }

    /**
     * For the step that finishes a login begun against something identifying more than one ABHA — a
     * mobile number. The transaction token proves the OTP was answered; the call it accompanies is what
     * names <em>which</em> ABHA, and only after it does a citizen's token exist at all.
     */
    public static AbdmTokens sessionAndTransaction(String sessionToken, String transactionToken) {
        return new AbdmTokens(sessionToken, null, transactionToken, null);
    }

    /**
     * For the one API that renews a citizen's token: the token refresh.
     * <p>
     * <strong>It carries no ABHA token</strong>, and that is the point — a refresh is what you reach for
     * when the ABHA token has expired, so requiring it would defeat the endpoint. The refresh token stands
     * in for the citizen entirely.
     */
    public static AbdmTokens sessionAndRefresh(String sessionToken, String refreshToken) {
        return new AbdmTokens(sessionToken, null, null, refreshToken);
    }

    public boolean hasSessionToken() {
        return StringUtils.hasText(sessionToken);
    }

    public boolean hasAbhaToken() {
        return StringUtils.hasText(abhaToken);
    }

    public boolean hasTransactionToken() {
        return StringUtils.hasText(transactionToken);
    }

    public boolean hasRefreshToken() {
        return StringUtils.hasText(refreshToken);
    }
}
