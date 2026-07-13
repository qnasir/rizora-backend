package com.rizora.core.modules.abdm.m1.profilemanagement.closure.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * What a hospital sends to deactivate or delete an ABHA using the citizen's password.
 * <p>
 * <strong>One call. No OTP, no transaction, no second step to think again in.</strong> On the delete URL
 * this is the single most destructive request Rizora exposes — the OTP route at least puts a code on the
 * citizen's phone between the intent and the act.
 */
@Getter
@Setter
public class ClosureByPasswordRequest {

    /**
     * The citizen's current ABHA password, plaintext. We RSA-encrypt it before it leaves us and never log
     * it.
     * <p>
     * It is the sole authorisation for the call.
     */
    @NotBlank(message = "password is required — the citizen's ABHA password, which is the only thing"
            + " authorising this")
    private String password;

    /** Why the citizen is closing their account. Required, for the reason given on the OTP route. */
    @NotEmpty(message = "reasons is required — at least one reason the citizen is closing their ABHA")
    private List<@NotBlank(message = "a reason cannot be blank") String> reasons;
}
