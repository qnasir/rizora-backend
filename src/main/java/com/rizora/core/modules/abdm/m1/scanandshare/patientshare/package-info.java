/**
 * Scan and share — and the first flow in Rizora that runs <em>towards</em> the hospital.
 * <p>
 * <pre>
 *   1. The citizen scans the QR code at the counter.
 *   2. ABDM POSTs their profile to the hospital's own bridge URL.   ← ABDM calls the hospital
 *   3. The hospital acknowledges, with the token number.            ← this package
 * </pre>
 * <p>
 * <strong>Step 2 is not here, and that is a decision rather than an omission.</strong> Rizora holds no
 * state. It has no mapping from a {@code hipId} to a hospital's server, so it cannot route a push, and it
 * has no business receiving a citizen's profile on someone else's behalf. Hospitals point their bridge URL
 * at their own receiver — which is what {@code PATCH /api/v1/bridge/url} is for — and ABDM posts to them
 * directly.
 * <p>
 * Building step 2 here would mean storing that mapping: the first persistent state in the platform, and a
 * different product. The shape of ABDM's push is documented instead, in {@code docs/API.md}, along with the
 * two things about it that will surprise whoever parses it — a <strong>masked</strong> date of birth
 * ({@code "1*"}, {@code "0*"}, {@code "19**"}) and an {@code abhaNumber} that ABDM's own sample sends
 * <strong>unquoted</strong>, as a JSON number.
 * <p>
 * Step 3 has one field worth all the attention: {@code requestId} is the {@code REQUEST-ID} <em>header</em>
 * of the inbound callback. Every other requestId in ABDM's world is one the caller generates. This is the
 * only one they generate and we hand back.
 */
package com.rizora.core.modules.abdm.m1.scanandshare.patientshare;
