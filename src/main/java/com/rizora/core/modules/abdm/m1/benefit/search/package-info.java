/**
 * Asking what a citizen's standing is against a benefit scheme.
 * <p>
 * Two ABDM endpoints answer the same question and agree on almost nothing:
 * <ul>
 *   <li>{@code POST /profile/benefit/search} — the identifier RSA-encrypted in the body, the scheme named
 *       in {@code BENEFIT_NAME}, {@code scope: ["search"]};</li>
 *   <li>{@code GET /profile/benefit/abha/{abhaNumber}} — the same ABHA number <strong>in plaintext, in
 *       the URL</strong>, no scheme named at all, no scope, no body.</li>
 * </ul>
 * They sit next to each other in ABDM's own collection. Nothing here reconciles them, because there is
 * nothing to reconcile them to — both are relayed as ABDM has them, and the difference is documented
 * rather than smoothed away.
 * <p>
 * Unlike the link/de-link pair next door, nothing in this package changes anything. A wrong search is a
 * wrong answer, not a wrong action — but it is still refused rather than guessed at when a request names
 * two citizens, because an answer about the wrong person looks exactly like an answer about the right one.
 * <p>
 * Note the scope is {@code search}, not {@code search-abha}. Those belong to different flows entirely.
 */
package com.rizora.core.modules.abdm.m1.benefit.search;
