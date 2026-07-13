/**
 * Switching a deactivated ABHA back on.
 * <p>
 * <strong>It is not the mirror of the deactivation it undoes, and that is the whole point of reading this
 * note.</strong> The two look like a pair and behave like different species:
 * <pre>
 *   de-activate → ["abha-profile", "de-activate"]                  /profile/account/verify   needs X-token
 *   re-activate → ["abha-login", "aadhaar-verify", "re-activate"]  /profile/login/verify     no token at all
 * </pre>
 * Different endpoints, a different root scope, no {@code reasons} array — and no citizen token. There
 * cannot be one: a citizen whose ABHA is switched off holds no valid token for it. So reactivating has to
 * <em>be</em> a login rather than an action taken by an authenticated person, and the verify step
 * <strong>answers with the token</strong> instead of asking for it.
 * <p>
 * The consequence for anyone maintaining this: never add an {@code X-ABHA-Token} here "for consistency"
 * with the neighbouring flows. It would be demanding a credential the citizen cannot possess.
 * <p>
 * Two smaller things ABDM does here that no rule predicts:
 * <ul>
 *   <li><strong>The channel moves the scope.</strong> An Aadhaar code verifies under
 *       {@code aadhaar-verify}, an ABDM one under {@code mobile-verify} — so the two OTP routes differ in
 *       two values, where the closure flows next door differ in one.</li>
 *   <li><strong>The ABHA number is encrypted on the OTP route and plaintext on the password route.</strong>
 *       Same number, same module, two treatments. Their password block takes it in the clear, as the
 *       ordinary password login does.</li>
 * </ul>
 * <p>
 * {@code re-activate} is a third scope on a login and is <em>kept</em> on the verify — like
 * {@code retrieval}, unlike {@code search-abha}, which find-ABHA drops. Three flows built the same way, two
 * rules between them, neither derivable from the other.
 */
package com.rizora.core.modules.abdm.m1.profilemanagement.reactivate;
