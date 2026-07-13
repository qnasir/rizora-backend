/**
 * Enrolling a citizen for an ABHA by demographic authentication.
 * <p>
 * The citizen holds nothing and proves nothing. Their name, gender, date of birth and address are sent
 * with their Aadhaar number, and UIDAI answers whether they match. The demographics <em>are</em> the
 * credential — which is why the accuracy of what a hospital types matters more here than anywhere else in
 * Rizora, and why a mismatch fails the enrolment outright rather than recording something slightly wrong.
 * <p>
 * One call, on the same {@code /enrollment/enrol/byAadhaar} endpoint the OTP and biometric enrolments
 * use. Only {@code authMethods: ["demo_auth"]} tells the six of them apart.
 * <p>
 * Two of ABDM's names catch people out here: the Aadhaar number is {@code aadhaarNumber} in this block
 * where the biometrics call it {@code aadhaar}, and the scheme header is {@code Benefit-Name} where the
 * link and search calls spell it {@code BENEFIT_NAME}. Neither is a variant of the other.
 */
package com.rizora.core.modules.abdm.m1.benefit.demoauth;
