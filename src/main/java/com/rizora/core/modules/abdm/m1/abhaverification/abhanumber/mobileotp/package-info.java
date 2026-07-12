/**
 * Verifying a citizen by their ABHA number, with an OTP that ABDM sends to the mobile registered
 * against the ABHA.
 * <p>
 * The sibling of {@code aadhaarotp}, and worth reading next to it, because the two differ in exactly
 * two values:
 * <ul>
 *   <li>{@code scope: ["abha-login", "mobile-verify"]} — rather than {@code aadhaar-verify}</li>
 *   <li>{@code otpSystem: "abdm"} — rather than {@code aadhaar}</li>
 * </ul>
 * The {@code loginHint} is {@code abha-number} in <em>both</em>. That is the whole reason the hint and
 * the OTP system are modelled as independent fields rather than a pair — see
 * {@link com.rizora.core.modules.abdm.shared.constants.AbdmLoginHint}. Both values live together in
 * {@link com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.AbhaNumberLoginMethod}, and the
 * call itself is the shared
 * {@link com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.gateway.AbdmAbhaNumberLoginGateway}.
 */
package com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.mobileotp;
