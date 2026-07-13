package com.rizora.core.modules.abdm.m1.profilemanagement.closure.dto.abdm;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.rizora.core.modules.abdm.m1.profilemanagement.closure.AccountClosureAction;
import com.rizora.core.modules.abdm.shared.constants.AbdmAuthMethod;

import java.util.List;

/**
 * ABDM's body for deactivating or deleting an ABHA — {@code POST /profile/account/verify}.
 * <p>
 * One body for both, because ABDM sends one body for both: the two differ in a single word of scope, which
 * comes from the {@link AccountClosureAction} the URL chose and never from a caller.
 * <p>
 * <strong>Two things here appear nowhere else in Rizora.</strong>
 * <ul>
 *   <li>{@code reasons} — a top-level array beside {@code authData}. No other verify body has a third
 *       field at all.</li>
 *   <li>{@link Password} — a block holding <em>one</em> field, also called {@code password}. It is the
 *       <strong>third</strong> shape ABDM gives a block of that name, and the three are mutually
 *       incompatible:
 *       <pre>
 *   login    → {"ABHANumber": "...", "password": "..."}       proves it, to log in
 *   change   → {"oldPassword": "...", "newPassword": "..."}   replaces it
 *   closure  → {"password": "..."}                            ends the account with it
 *       </pre>
 *       All three send {@code authMethods: ["password"]}. Only the scope tells them apart.</li>
 * </ul>
 */
public record AbdmAccountClosureRequest(List<String> scope, AuthData authData, List<String> reasons) {

    /** Closing on the strength of an OTP the citizen has just answered. */
    public static AbdmAccountClosureRequest byOtp(
            AccountClosureAction action,
            Otp otp,
            List<String> reasons
    ) {

        return new AbdmAccountClosureRequest(
                action.scope(),
                new AuthData(List.of(AbdmAuthMethod.OTP), otp, null),
                reasons
        );
    }

    /** Closing on the strength of the citizen's password. No OTP, no transaction — one call, and it is done. */
    public static AbdmAccountClosureRequest byPassword(
            AccountClosureAction action,
            Password password,
            List<String> reasons
    ) {

        return new AbdmAccountClosureRequest(
                action.scope(),
                new AuthData(List.of(AbdmAuthMethod.PASSWORD), null, password),
                reasons
        );
    }

    /** Exactly one of the two blocks is set; the other is omitted from the JSON entirely. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record AuthData(List<String> authMethods, Otp otp, Password password) {
    }

    /** @param otpValue the OTP, RSA-encrypted */
    public record Otp(String txnId, String otpValue) {
    }

    /**
     * One field, named for the record that holds it.
     *
     * @param password the citizen's current password, RSA-encrypted. On a delete it is the sole
     *                 authorisation for destroying their health identity.
     */
    public record Password(String password) {
    }
}
