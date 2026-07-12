/**
 * Verifying a citizen by their ABHA number, with an OTP sent by UIDAI to their Aadhaar-linked mobile.
 * <p>
 * Two calls: request the OTP, then answer it.
 * <p>
 * The combination ABDM wants here is worth stating plainly, because it is the whole content of the
 * request and none of it is guessable:
 * <ul>
 *   <li>{@code scope: ["abha-login", "aadhaar-verify"]} — logging in, by proving the Aadhaar</li>
 *   <li>{@code loginHint: "abha-number"} — the loginId is an ABHA number</li>
 *   <li>{@code otpSystem: "aadhaar"} — UIDAI sends it, so it lands on the Aadhaar-linked mobile</li>
 * </ul>
 * The hint and the OTP system are <em>independent</em> choices here. The sibling mobile-OTP flow sends
 * the same {@code abha-number} hint with {@code otpSystem: "abdm"}, which is exactly why these two
 * fields are not modelled as a pair — see
 * {@link com.rizora.core.modules.abdm.shared.constants.AbdmLoginHint}. Both values are held together in
 * {@link com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.AbhaNumberLoginMethod}, and the
 * calls themselves are the shared
 * {@link com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.gateway.AbdmAbhaNumberLoginGateway}.
 * <p>
 * There is no {@code txnId} on the way in: this call opens the transaction, and ABDM's response is
 * what carries the {@code txnId} the verify step then quotes back.
 */
package com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.aadhaarotp;
