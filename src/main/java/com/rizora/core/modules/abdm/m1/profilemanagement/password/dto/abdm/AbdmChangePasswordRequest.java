package com.rizora.core.modules.abdm.m1.profilemanagement.password.dto.abdm;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.rizora.core.modules.abdm.shared.constants.AbdmAuthMethod;
import com.rizora.core.modules.abdm.shared.constants.AbdmScope;

import java.util.List;

/**
 * ABDM's body for changing a password by proving the old one — {@code POST /profile/account/verify}.
 * <p>
 * <strong>Read this beside {@code AbdmLoginVerifyRequest.Password}, because they collide.</strong> Both
 * put {@code authMethods: ["password"]} on the wire. Both call their block {@code password}. And they hold
 * completely different fields, for opposite purposes:
 * <pre>
 *   login    → {"ABHANumber": "...", "password": "..."}      proves a password, on /profile/login/verify
 *   change   → {"oldPassword": "...", "newPassword": "..."}  replaces it, on /profile/account/verify
 * </pre>
 * The <em>scope</em> is the only thing in either request that says which is meant — {@code password-verify}
 * against {@code change-password}. That is why this is a separate record rather than another factory on
 * the shared one: a single type holding both field sets could be built into a body that proves nothing and
 * changes nothing, and ABDM would answer with something unhelpful.
 */
public record AbdmChangePasswordRequest(List<String> scope, AuthData authData) {

    /** Every field in the block is RSA-encrypted before it gets here. Nothing is a password in the clear. */
    public static AbdmChangePasswordRequest of(Password password) {

        return new AbdmChangePasswordRequest(
                List.of(AbdmScope.ABHA_PROFILE, AbdmScope.CHANGE_PASSWORD),
                new AuthData(List.of(AbdmAuthMethod.PASSWORD), password)
        );
    }

    public record AuthData(List<String> authMethods, Password password) {
    }

    /**
     * @param oldPassword     the password being replaced, encrypted. This is what authorises the change —
     *                        there is no OTP on this route.
     * @param newPassword     the password being set, encrypted
     * @param confirmPassword encrypted, and <strong>omitted from the JSON when absent</strong>. ABDM's own
     *                        two samples disagree about whether it belongs: one sends it, one does not. So
     *                        it is optional here and each caller reproduces whichever sample they meant.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Password(String oldPassword, String newPassword, String confirmPassword) {
    }
}
