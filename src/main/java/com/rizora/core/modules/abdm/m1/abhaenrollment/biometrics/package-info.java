/**
 * "ABHA enrolment via Biometrics" — a sibling of
 * {@link com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar} and
 * {@link com.rizora.core.modules.abdm.m1.abhaenrollment.drivinglicence}.
 * <p>
 * The shape of this flow is different from both: a biometric device signs its own capture, so there
 * is no OTP to send, no transaction to open, and no {@code txnId} anywhere. Each enrolment —
 * fingerprint, face, iris — is a single call.
 * <p>
 * It lands on the same {@code enrol/byAadhaar} endpoint the Aadhaar OTP flow finishes on. Only the
 * {@code authData} block differs, which is why
 * {@link com.rizora.core.modules.abdm.shared.dto.abdm.AbdmEnrolByAadhaarRequest} carries both and
 * lives in {@code shared} — not because this package reaches into the aadhaar one, which it must not.
 */
package com.rizora.core.modules.abdm.m1.abhaenrollment.biometrics;
