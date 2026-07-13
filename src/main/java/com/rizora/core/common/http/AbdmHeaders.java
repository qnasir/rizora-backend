package com.rizora.core.common.http;

/**
 * Header names, kept apart by direction: the ones hospitals send <em>us</em>, and the ones we send
 * <em>ABDM</em>. They are not the same names, and conflating them is how a token ends up in the
 * wrong header.
 */
public final class AbdmHeaders {

    private AbdmHeaders() {}

    /**
     * <strong>Inbound.</strong> The caller's ABDM session token. Rizora stores nothing, so the
     * caller supplies it on every request that reaches an authenticated ABDM API.
     * <p>
     * Deliberately not {@code Authorization}: that belongs to whatever authenticates the hospital
     * to <em>us</em>. Keeping the two apart means adding our own auth later does not disturb this one.
     */
    public static final String SESSION_TOKEN = "X-ABDM-Session-Token";

    /**
     * <strong>Inbound.</strong> The citizen's ABHA token — the {@code token} returned when their
     * ABHA was created. Only endpoints that act on that citizen's own profile ask for it.
     */
    public static final String ABHA_TOKEN = "X-ABHA-Token";

    /**
     * <strong>Inbound.</strong> The transaction token from a mobile login's OTP step — ABDM's
     * {@code token} on that response, which is <em>not</em> the citizen's ABHA token however much it
     * looks like one. It proves the OTP was answered; the call that carries it is what says which ABHA
     * is being opened. Only the mobile flow's last step asks for it.
     */
    public static final String TRANSACTION_TOKEN = "X-ABDM-Transaction-Token";

    /**
     * <strong>Outbound.</strong> What ABDM calls the citizen's token. Their name, not ours — we
     * only ever write it here.
     */
    public static final String ABDM_X_TOKEN = "X-token";

    /**
     * <strong>Inbound.</strong> The citizen's refresh token — ABDM's {@code refreshToken}, returned
     * alongside their ABHA token when they logged in.
     * <p>
     * Only the token-refresh endpoint asks for it, and that endpoint asks for <em>nothing else</em> of the
     * citizen's: no ABHA token, because a refresh is what you reach for once that has expired.
     */
    public static final String REFRESH_TOKEN = "X-ABHA-Refresh-Token";

    /**
     * <strong>Outbound.</strong> What ABDM calls the transaction token. A third header for a third
     * bearer token, and a "Bearer &lt;jwt&gt;" like the other two.
     */
    public static final String ABDM_T_TOKEN = "T-token";

    /**
     * <strong>Outbound.</strong> What ABDM calls the refresh token. A fourth header, a fourth JWT, and
     * "Bearer &lt;jwt&gt;" like the rest.
     * <p>
     * The naming is theirs and it is nearly a rhyme: {@code X-token} for the citizen, {@code T-token} for
     * the transaction, {@code R-token} for the refresh. Three one-letter prefixes for three tokens that
     * look identical on the wire.
     */
    public static final String ABDM_R_TOKEN = "R-token";

    /**
     * <strong>Outbound.</strong> ABDM's transaction id — note the underscore and the capitals, which
     * are theirs. Most of their APIs take the transaction in the body; a few take it here instead.
     */
    public static final String ABDM_TRANSACTION_ID = "Transaction_Id";

    /**
     * <strong>Outbound.</strong> Which Consent Manager the call is for — {@code sbx} in sandbox.
     * <p>
     * Not a token and not a secret: it names the ABDM environment, and the value differs between sandbox
     * and production, which is why it is configuration ({@code abdm.cm-id}) rather than a constant.
     * <p>
     * <strong>Sent by {@link AbdmHeaderFilter}, on every request, and not by {@link AbdmClient}.</strong>
     * Adding it there as well would send it twice.
     */
    public static final String ABDM_CM_ID = "X-CM-ID";

    /**
     * <strong>Outbound.</strong> Which benefit scheme a call concerns — the first header ABDM asks us
     * for that carries no token and means nothing to the rest of the platform.
     * <p>
     * It is a <em>parameter</em> wearing a header's clothes: it says which scheme an ABHA is being
     * linked to, which is ordinary business data. So hospitals send it to us in the body, like any other
     * field, and it becomes a header only here, at the last moment before the wire.
     * <p>
     * <strong>Note the underscore, and see {@link #ABDM_BENEFIT_NAME_HYPHENATED}.</strong> ABDM asks for
     * the same information under two genuinely different header names, and this is not a case-styling
     * quibble — an underscore is not a hyphen, and a server matching on one will not see the other.
     */
    public static final String ABDM_BENEFIT_NAME = "BENEFIT_NAME";

    /**
     * <strong>Outbound.</strong> The same information as {@link #ABDM_BENEFIT_NAME}, under a different
     * header name — because ABDM asks for it under two names and there is no rule saying which.
     * <pre>
     *   BENEFIT_NAME   → /profile/benefit/linkAndDelink, /profile/benefit/search, /profile/account *
     *   Benefit-Name   → /enrollment/enrol/byAadhaar, /enrollment/profile/children, /profile/account *
     * </pre>
     * <strong>* Yes, {@code /profile/account} is on both lines.</strong> ABDM's own collection sends the
     * hyphenated header when that endpoint updates a child and the underscored one when it updates a
     * profile against a benefit — same path, same verb, two different headers. That is not a rule we can
     * derive from; it is a contradiction we can only copy. Each gateway sends whichever ABDM's sample for
     * <em>that request</em> sends, and the disagreement is recorded here rather than resolved, because
     * resolving it would mean guessing which of their two samples is the broken one.
     * <p>
     * <strong>The underscore is a real difference; the capitalisation is not.</strong> HTTP field names
     * are case-insensitive, so ABDM's {@code BENEFIT-NAME} on the child-update call and their
     * {@code Benefit-Name} elsewhere are one and the same header, and one constant serves both. But
     * {@code BENEFIT_NAME} and {@code BENEFIT-NAME} differ in a character that <em>is</em> part of the
     * name, so they are two headers and need two constants.
     * <p>
     * Sending the wrong one is not an error anyone would see: the header simply would not arrive, and
     * ABDM would answer as though no scheme had been named. Worth one sandbox call to settle.
     */
    public static final String ABDM_BENEFIT_NAME_HYPHENATED = "Benefit-Name";
}
