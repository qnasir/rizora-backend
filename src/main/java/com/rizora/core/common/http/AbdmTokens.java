package com.rizora.core.common.http;

import org.springframework.util.StringUtils;

/**
 * The bearer tokens an ABDM call may need. There are three, and they are not interchangeable:
 * <ul>
 *   <li>the <strong>session token</strong> ({@code Authorization}) says which <em>integrator</em> is
 *       calling — every authenticated ABDM API wants it;</li>
 *   <li>the <strong>ABHA token</strong> ({@code X-token}) says which <em>citizen</em> the call acts
 *       for — only APIs that touch someone's own profile want it;</li>
 *   <li>the <strong>transaction token</strong> ({@code T-token}) says which <em>login in progress</em>
 *       the call belongs to. It proves an OTP was answered but not yet <em>whose</em> ABHA is being
 *       opened — only the mobile flow's final step wants it.</li>
 * </ul>
 * The last two are the dangerous pair. ABDM returns both in a response field called {@code token}, both
 * are JWTs, and they look identical. Sending a transaction token where the citizen's belongs fails in a
 * way that mentions neither. Modelling them as one value built by named factories means a call site
 * cannot quietly pass one where the other belongs.
 *
 * @param sessionToken     the integrator's token, or null on the session API itself
 * @param abhaToken        the citizen's token, or null when the call does not act on their profile
 * @param transactionToken the login-in-progress token, or null outside the mobile flow's last step
 */
public record AbdmTokens(String sessionToken, String abhaToken, String transactionToken) {

    /** The session API — it has no token yet; it is what mints one. */
    public static AbdmTokens none() {
        return new AbdmTokens(null, null, null);
    }

    public static AbdmTokens session(String sessionToken) {
        return new AbdmTokens(sessionToken, null, null);
    }

    /** For APIs that act on a citizen's own profile, which need both. */
    public static AbdmTokens sessionAndAbha(String sessionToken, String abhaToken) {
        return new AbdmTokens(sessionToken, abhaToken, null);
    }

    /**
     * For the step that finishes a login begun against something identifying more than one ABHA — a
     * mobile number. The transaction token proves the OTP was answered; the call it accompanies is what
     * names <em>which</em> ABHA, and only after it does a citizen's token exist at all.
     */
    public static AbdmTokens sessionAndTransaction(String sessionToken, String transactionToken) {
        return new AbdmTokens(sessionToken, null, transactionToken);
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
}
