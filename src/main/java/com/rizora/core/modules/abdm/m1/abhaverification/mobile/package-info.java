/**
 * Verifying a citizen by their mobile number.
 * <p>
 * The first subject in this section that is <strong>not unique</strong>. An ABHA number identifies one
 * account; a mobile number can be registered against several. Everything odd about this flow follows
 * from that:
 * <ul>
 *   <li><strong>Three calls, not two.</strong> Send the OTP, answer it, then say which ABHA you meant.
 *       The third is required even when there is only one — ABDM has no shortcut.</li>
 *   <li><strong>The verify step's {@code token} is not the citizen's token.</strong> It is a
 *       <em>transaction</em> token: the OTP is answered, but no account has been chosen, so there is no
 *       citizen to have a token yet. ABDM returns it in the same field where the ABHA-number flows
 *       return the real thing, which is the trap.</li>
 *   <li><strong>A third bearer token in the plumbing.</strong> That transaction token goes back in
 *       ABDM's {@code T-token} header, alongside the session token — see
 *       {@link com.rizora.core.common.http.AbdmTokens}.</li>
 * </ul>
 * Note also what does <em>not</em> distinguish this flow: the scope. It is
 * {@code [abha-login, mobile-verify]} — exactly what the ABHA-number flow's mobile-OTP method sends.
 * Only the {@code loginHint} differs ({@code mobile} against {@code abha-number}). Two flows, same
 * scope, same OTP system, different meaning.
 */
package com.rizora.core.modules.abdm.m1.abhaverification.mobile;
