package com.rizora.core.modules.abdm.m1.profilemanagement.closure.dto.request;

import com.rizora.core.common.validation.Otp;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * What a hospital sends to complete a deactivation or a deletion by OTP.
 * <p>
 * <strong>This is the call that acts.</strong> Which of the two it performs is decided by the URL, not by
 * anything in this body — and on the delete URL it cannot be undone.
 */
@Getter
@Setter
public class ClosureVerifyRequest {

    /** The transaction the OTP was sent against. We store nothing, so it comes back from you. */
    @NotBlank(message = "txnId is required — use the one returned when the OTP was sent")
    private String txnId;

    /** The 6-digit code the citizen received. Plaintext; we encrypt it before it leaves us. */
    @NotBlank(message = "otp is required")
    @Otp
    private String otp;

    /**
     * Why the citizen is closing their account. Relayed to ABDM verbatim, as their {@code reasons} array.
     * <p>
     * <strong>Required — and that is our reading, not a rule ABDM published.</strong> All of their samples
     * send it; but the deeper reason is that these are the calls that end an account, and a caller who
     * cannot say why they are making one may not have meant to.
     * <p>
     * We do not police the values. ABDM's own examples are {@code "aaaaa"} and {@code "bbbb"}, which tells
     * us nothing about a vocabulary, so there is none to enforce without inventing it.
     */
    @NotEmpty(message = "reasons is required — at least one reason the citizen is closing their ABHA")
    private List<@NotBlank(message = "a reason cannot be blank") String> reasons;
}
