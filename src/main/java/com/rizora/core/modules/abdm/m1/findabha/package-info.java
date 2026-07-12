/**
 * Finding a citizen's ABHA when nobody knows the number.
 * <p>
 * Not the same thing as verification, though it ends the same way. Verification starts from an ABHA the
 * caller can already name and asks the citizen to prove it is theirs. This starts from a mobile number
 * and asks ABDM what exists — which may be several accounts — then has the caller pick one and the
 * citizen prove it.
 * <p>
 * Three of ABDM's conventions break here, and each would fail quietly:
 * <ul>
 *   <li><strong>{@code loginHint: "index"}.</strong> The {@code loginId} is not an identifier but a
 *       <em>position</em> — which of the search results the caller means, counting from 0. It is
 *       RSA-encrypted like any other loginId, which is ceremony rather than secrecy, but ABDM requires
 *       it. See {@link com.rizora.core.modules.abdm.shared.constants.AbdmLoginHint#INDEX}.</li>
 *   <li><strong>The request-OTP call carries a {@code txnId}.</strong> Every other one in this codebase
 *       opens the transaction and omits the field. Here the search already opened it.</li>
 *   <li><strong>The two halves do not share a scope.</strong> The request carries {@code search-abha};
 *       the verify drops it. Everywhere else in Rizora those must be identical, and a mismatch reads as
 *       a bad OTP rather than as a scope error — which is exactly why this flow keeps its own
 *       {@link com.rizora.core.modules.abdm.m1.findabha.FindAbhaAuthMethod} rather than reusing the
 *       verification module's, and why that type names both scopes side by side.</li>
 * </ul>
 * Five auth methods, all reaching the same two ABDM endpoints: two OTP flavours and the three
 * biometrics. The method decides the scope, the OTP system, and which auth block the verify carries —
 * so a face capture cannot be sent under a fingerprint's key.
 */
package com.rizora.core.modules.abdm.m1.findabha;
