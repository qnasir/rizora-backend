/**
 * Verifying a citizen by their Aadhaar number.
 * <p>
 * The simplest flow in the section, and the one that best shows why the section is shaped as it is. On
 * the wire it is <em>almost</em> the ABHA-number flow's Aadhaar-OTP method:
 * <pre>
 *   abha-number / aadhaar-otp:  scope [abha-login, aadhaar-verify]  otpSystem aadhaar  loginHint abha-number
 *   aadhaar     (this one):     scope [abha-login, aadhaar-verify]  otpSystem aadhaar  loginHint aadhaar
 * </pre>
 * Same scope. Same OTP system. Same two endpoints. <strong>One field apart</strong> — and that field
 * changes what the encrypted {@code loginId} beside it is taken to be, and therefore which citizen is
 * being verified. This is the third flow in the section whose whole meaning rests on the
 * {@link com.rizora.core.modules.abdm.shared.constants.AbdmLoginHint}, and the reason the hint and the
 * OTP system were never modelled as a pair.
 * <p>
 * Two calls rather than the mobile flow's three: an Aadhaar identifies exactly one ABHA, so there is
 * nothing to choose between and no transaction token in the middle. The {@code token} the verify step
 * returns is the citizen's.
 */
package com.rizora.core.modules.abdm.m1.abhaverification.aadhaar;
