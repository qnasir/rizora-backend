/**
 * Verifying a citizen by the password on their ABHA.
 * <p>
 * Two calls — look the ABHA up, then verify the password — and the flow that breaks every pattern the
 * other two ABHA-number methods established:
 * <ul>
 *   <li><strong>No transaction.</strong> Nothing is sent to the citizen, so there is no {@code txnId}
 *       to open, carry, or quote back. The search does not start one; the verify does not want one.</li>
 *   <li><strong>No {@code loginHint}, no {@code otpSystem}.</strong> There is no OTP to route.</li>
 *   <li><strong>The ABHA number travels in plaintext.</strong> Everywhere else we encrypt it. Here ABDM
 *       needs to read it to find the account, and only the password is encrypted.</li>
 *   <li><strong>ABDM spells the field {@code "ABHANumber"}</strong>, capitals and all, in both bodies.</li>
 * </ul>
 * That is why this has its own gateway rather than another constant on
 * {@link com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.AbhaNumberLoginMethod} — an enum
 * whose members are half null is worse than two honest gateways. The one thing the flows genuinely share
 * is {@code profile/login/verify}, and that body is shared, as
 * {@link com.rizora.core.modules.abdm.shared.dto.abdm.AbdmLoginVerifyRequest} with a factory per method.
 */
package com.rizora.core.modules.abdm.m1.abhaverification.abhanumber.password;
