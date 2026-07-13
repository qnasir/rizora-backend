/**
 * Setting a bridge up with ABDM — the calls a hospital makes once, before anything else works.
 * <p>
 * Nothing here concerns a citizen: no ABHA token, no OTP, nothing encrypted. A hospital is telling ABDM
 * where to reach it and what it claims to be.
 * <p>
 * <strong>Two hosts.</strong> Three of the four calls go to the gateway. The registration goes to ABDM's
 * <em>Facility</em> host — a different base URL with its own {@code /v1} prefix. It is the only call in
 * Rizora that goes there, and the third ABDM host we speak to.
 * <p>
 * Three of ABDM's names are worth knowing before reading the code, because none of them is guessable:
 * <ul>
 *   <li>the service list is called <strong>{@code HRP}</strong>, capitalised, a word that appears nowhere
 *       else in their API;</li>
 *   <li>each entry's name field is <strong>{@code hipName}</strong> — even when the entry is an HIU;</li>
 *   <li>the registration path is <strong>{@code MutipleHRPAddUpdateServices}</strong>, missing an
 *       <em>l</em>. Their typo. Correcting it produces a 404 for a call that works.</li>
 * </ul>
 * <p>
 * And one that is worth knowing because it is not written down anywhere: {@code bridgeId} is your
 * <strong>client id</strong> — the same value you exchange for a session token. Two names, one thing.
 * <p>
 * These are gateway-level plumbing rather than anything specific to scan-and-share; they live here because
 * that is where ABDM's collection puts them, and M2 and M3 will want them too.
 */
package com.rizora.core.modules.abdm.m1.scanandshare.bridge;
