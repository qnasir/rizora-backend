/**
 * Retrieving the enrolment number of an ABHA that was started but never finished.
 * <p>
 * The whole module is a mobile-OTP login with <strong>one extra word in the scope</strong>. Same two
 * endpoints, same login hint, same OTP system, same body shape as verifying a citizen by mobile — and
 * {@code retrieval} is the only thing that makes it a retrieval. Leave it out and you have logged the
 * citizen in instead, with no error to say so.
 * <p>
 * That is why the scope lives in one constant here and is handed to both halves of the flow. ABDM matches
 * the request and the verify on it, and a mismatch surfaces as a rejected OTP — never as a scope problem.
 * <p>
 * Read it beside {@code m1.findabha}, which is built identically and behaves oppositely: that flow adds
 * {@code search-abha} to the request and <strong>drops it</strong> on the verify, where this one keeps
 * {@code retrieval} on both. Two third scopes, two opposite rules, neither derivable from the other.
 * <p>
 * Not to be confused with find-ABHA either way: that searches for an ABHA which exists. This retrieves an
 * enrolment that was never completed.
 */
package com.rizora.core.modules.abdm.m1.enrolmentretrieval;
