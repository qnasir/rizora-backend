/**
 * The citizen's session — ending it, and renewing it.
 * <p>
 * <strong>Two things in this codebase are called a session, and they have nothing in common but the
 * word.</strong> {@code m1.sessionandcert} mints the <em>integrator's</em> token: it says which hospital is
 * calling, it lives on the gateway host, and it is bought with a client secret. This package acts on the
 * <em>citizen's</em> token, on the ABHA host, under {@code /profile/account}.
 * <p>
 * It is also the only place a fourth kind of JWT appears. A login hands back two of them:
 * <pre>
 *   token         → the citizen's ABHA token. X-token on every profile call.
 *   refreshToken  → good for exactly one thing: the refresh here.
 * </pre>
 * They look identical, and ABDM gives them adjacent header names — {@code X-token}, {@code T-token},
 * {@code R-token}. Sending one where another belongs fails in a way that names neither.
 * <p>
 * <strong>The refresh takes no ABHA token</strong>, and that is deliberate rather than an omission: a
 * refresh is what a hospital reaches for once the ABHA token has expired. Demanding it would defeat the
 * endpoint.
 * <p>
 * One place we depart from ABDM's shape: they serve both of these as GETs. We call them as GETs but expose
 * them as POSTs, because a GET with a side effect is a thing proxies and browsers may replay — and one of
 * these revokes a credential.
 */
package com.rizora.core.modules.abdm.m1.profilemanagement.session;
