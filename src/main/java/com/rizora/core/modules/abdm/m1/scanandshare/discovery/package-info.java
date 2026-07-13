/**
 * ABDM's public discovery documents — their signing keys, and their OIDC configuration.
 * <p>
 * The only endpoints in Rizora that take <strong>no authentication at all</strong>, because the things
 * behind them are published to the world.
 * <p>
 * <strong>{@code /certs} is not the certificate API Rizora already had.</strong> The names are close enough
 * to reach for the wrong one, and the two do unrelated jobs:
 * <pre>
 *   /profile/public/certificate  (ABHA host)     the RSA key we ENCRYPT Aadhaar numbers and OTPs with
 *   /certs                       (gateway host)  the JWK set ABDM SIGNS its tokens with
 * </pre>
 * One keeps a citizen's data secret on the way to ABDM. The other proves a token came from ABDM. Neither
 * will do the other's job, and the failure from using the wrong one is not obvious.
 */
package com.rizora.core.modules.abdm.m1.scanandshare.discovery;
