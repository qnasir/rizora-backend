/**
 * Verifying a citizen by their ABHA number and an iris scan.
 * <p>
 * The third biometric, and by now the pattern needs no explaining: open a transaction, send the capture,
 * get the citizen's ABHA token back. ABDM's names for this one are the only new information —
 * {@code aadhaar-iris-verify}, {@code iris}, {@code irisAuthPid} — and the last of those is a trap:
 * the <em>enrolment's</em> iris call takes the same capture under the name {@code "Pid"}, capital P.
 * <p>
 * Two mistakes in ABDM's own published sample for this flow are worth recording, because a caller
 * working from their documentation would inherit both:
 * <ul>
 *   <li>The request-OTP URL in their collection is {@code /api/v3/login/request/otp} — the
 *       {@code /profile} segment is missing. The cURL in that same request's description has it, as does
 *       every other login call. We use the {@code /profile} path.</li>
 *   <li>Their verify sample sends {@code authMethods: ["iris"]} around a block named {@code "face"}. The
 *       working request body says {@code "iris"}. Ours cannot express the broken form:
 *       {@link com.rizora.core.modules.abdm.shared.dto.abdm.AbdmLoginVerifyRequest} pairs the auth method
 *       with its block in a factory, so the two cannot disagree.</li>
 * </ul>
 */
package com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.biometrics.iris;
