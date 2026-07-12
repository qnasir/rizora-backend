package com.rizora.core.common.http;

import org.springframework.util.StringUtils;

/**
 * The bearer tokens an ABDM call may need. There are two, and they are not interchangeable:
 * <ul>
 *   <li>the <strong>session token</strong> ({@code Authorization}) says which <em>integrator</em> is
 *       calling — every authenticated ABDM API wants it;</li>
 *   <li>the <strong>ABHA token</strong> ({@code X-token}) says which <em>citizen</em> the call acts
 *       for — only APIs that touch someone's own profile want it.</li>
 * </ul>
 * Modelled as one value rather than a growing list of string parameters, so a call site cannot
 * quietly pass the citizen's token where the integrator's belongs.
 *
 * @param sessionToken the integrator's token, or null on the session API itself
 * @param abhaToken    the citizen's token, or null when the call does not act on their profile
 */
public record AbdmTokens(String sessionToken, String abhaToken) {

    /** The session API — it has no token yet; it is what mints one. */
    public static AbdmTokens none() {
        return new AbdmTokens(null, null);
    }

    public static AbdmTokens session(String sessionToken) {
        return new AbdmTokens(sessionToken, null);
    }

    /** For APIs that act on a citizen's own profile, which need both. */
    public static AbdmTokens sessionAndAbha(String sessionToken, String abhaToken) {
        return new AbdmTokens(sessionToken, abhaToken);
    }

    public boolean hasSessionToken() {
        return StringUtils.hasText(sessionToken);
    }

    public boolean hasAbhaToken() {
        return StringUtils.hasText(abhaToken);
    }
}
