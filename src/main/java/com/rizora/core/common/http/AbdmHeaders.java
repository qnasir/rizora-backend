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
     * <strong>Outbound.</strong> What ABDM calls the transaction token. A third header for a third
     * bearer token, and a "Bearer &lt;jwt&gt;" like the other two.
     */
    public static final String ABDM_T_TOKEN = "T-token";

    /**
     * <strong>Outbound.</strong> ABDM's transaction id — note the underscore and the capitals, which
     * are theirs. Most of their APIs take the transaction in the body; a few take it here instead.
     */
    public static final String ABDM_TRANSACTION_ID = "Transaction_Id";
}
