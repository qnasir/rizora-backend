/**
 * ABDM capabilities that are not tied to one milestone.
 * <p>
 * <strong>The rule that keeps this structure from rotting:</strong> a milestone package may depend
 * on {@code shared}, but never on another milestone. The moment {@code m2} imports from {@code m1},
 * the folders stop meaning anything. So anything a second milestone will need — encryption, ABDM's
 * public key, ABDM's shared vocabulary — is hoisted here rather than left where it was first written.
 * <p>
 * Encryption lives here and not in {@code m1.sessionandcert} for exactly that reason: the
 * certificate <em>endpoint</em> is an M1 deliverable, but every milestone that sends an Aadhaar
 * number, a mobile number or an OTP needs the key behind it.
 */
package com.rizora.core.modules.abdm.shared;
