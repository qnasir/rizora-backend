package com.rizora.core.modules.abdm.m1.profilemanagement.closure.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbhaToken;
import com.rizora.core.common.http.SessionToken;
import com.rizora.core.common.response.ApiResponse;
import com.rizora.core.modules.abdm.m1.profilemanagement.closure.AccountClosureAction;
import com.rizora.core.modules.abdm.m1.profilemanagement.closure.dto.request.ClosureByPasswordRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.closure.dto.request.ClosureOtpRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.closure.dto.request.ClosureVerifyRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.closure.service.AccountClosureService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Deactivating or deleting a citizen's ABHA.
 * <p>
 * <strong>Two actions that differ in one word on the wire, and in everything for the citizen.</strong>
 * <pre>
 *   /deactivate  → the ABHA is switched off. It can be switched back on.
 *   /delete      → the ABHA is destroyed. It cannot be undone.
 * </pre>
 * On ABDM's side these are the same request with {@code "de-activate"} against {@code "delete"} in the
 * scope, and neither fails if you send the wrong one — they answer 200 either way. <strong>So the choice
 * is the URL, never a field.</strong> A typo in a JSON value cannot turn a deactivation into a deletion; a
 * typo in a path is a 404.
 * <p>
 * Both actions offer the same two routes:
 * <ul>
 *   <li><strong>By OTP</strong> — {@code /otp} then {@code /verify}. A code goes to the citizen's phone;
 *       answering it acts.</li>
 *   <li><strong>By password</strong> — {@code /password}. One call, nothing in between.</li>
 * </ul>
 * <p>
 * <strong>Every route requires a reason.</strong> ABDM asks for one and Rizora insists on it.
 */
@RestController
@RequestMapping("/api/v1/abha/profile")
@RequiredArgsConstructor
public class AccountClosureController {

    private final AccountClosureService accountClosureService;

    /**
     * Sends an OTP to deactivate the citizen's ABHA.
     * <p>
     * <strong>This deactivates nothing.</strong> A code arrives on a phone; {@code /deactivate/verify} is
     * what acts.
     */
    @PostMapping("/deactivate/otp")
    public ApiResponse<JsonNode> sendDeactivateOtp(
            @SessionToken String sessionToken,
            @AbhaToken String abhaToken,
            @Valid @RequestBody ClosureOtpRequest request
    ) {

        return ApiResponse.success(accountClosureService.sendOtp(
                sessionToken, abhaToken, AccountClosureAction.DEACTIVATE, request));
    }

    /**
     * Answers the OTP. <strong>The ABHA is switched off.</strong>
     * <p>
     * Reversible — the citizen's record survives and they can be reactivated. This is the deletion's
     * gentler twin, and one word apart from it on the wire.
     */
    @PostMapping("/deactivate/verify")
    public ApiResponse<JsonNode> verifyDeactivate(
            @SessionToken String sessionToken,
            @AbhaToken String abhaToken,
            @Valid @RequestBody ClosureVerifyRequest request
    ) {

        return ApiResponse.success(accountClosureService.verifyOtpAndClose(
                sessionToken, abhaToken, AccountClosureAction.DEACTIVATE, request));
    }

    /** Deactivates the ABHA using the citizen's password. One call, no OTP. Reversible. */
    @PostMapping("/deactivate/password")
    public ApiResponse<JsonNode> deactivateWithPassword(
            @SessionToken String sessionToken,
            @AbhaToken String abhaToken,
            @Valid @RequestBody ClosureByPasswordRequest request
    ) {

        return ApiResponse.success(accountClosureService.closeWithPassword(
                sessionToken, abhaToken, AccountClosureAction.DEACTIVATE, request));
    }

    /**
     * Sends an OTP to delete the citizen's ABHA.
     * <p>
     * <strong>This deletes nothing.</strong> It is the harmless half — a code arrives on a phone.
     * {@code /delete/verify} is what destroys the ABHA.
     */
    @PostMapping("/delete/otp")
    public ApiResponse<JsonNode> sendDeleteOtp(
            @SessionToken String sessionToken,
            @AbhaToken String abhaToken,
            @Valid @RequestBody ClosureOtpRequest request
    ) {

        return ApiResponse.success(accountClosureService.sendOtp(
                sessionToken, abhaToken, AccountClosureAction.DELETE, request));
    }

    /**
     * Answers the OTP. <strong>The citizen's ABHA is destroyed. This cannot be undone.</strong>
     * <p>
     * ABDM answers {@code 200} and the identity is gone. There is nothing to roll back and nobody to ask.
     * If you meant to switch it off rather than end it, that is {@code /deactivate/verify}.
     */
    @PostMapping("/delete/verify")
    public ApiResponse<JsonNode> verifyDelete(
            @SessionToken String sessionToken,
            @AbhaToken String abhaToken,
            @Valid @RequestBody ClosureVerifyRequest request
    ) {

        return ApiResponse.success(accountClosureService.verifyOtpAndClose(
                sessionToken, abhaToken, AccountClosureAction.DELETE, request));
    }

    /**
     * Deletes the ABHA using the citizen's password. <strong>One call. No OTP. No undo.</strong>
     * <p>
     * The most destructive single request in Rizora: no code is sent, no transaction is opened, and nothing
     * stands between this call and the end of a citizen's health identity except the password inside it.
     * <p>
     * If you are wiring this to a screen, prefer the OTP route — it at least puts six digits and a phone
     * between the intent and the act. And consider whether {@code /deactivate/password} is what you
     * actually wanted.
     */
    @PostMapping("/delete/password")
    public ApiResponse<JsonNode> deleteWithPassword(
            @SessionToken String sessionToken,
            @AbhaToken String abhaToken,
            @Valid @RequestBody ClosureByPasswordRequest request
    ) {

        return ApiResponse.success(accountClosureService.closeWithPassword(
                sessionToken, abhaToken, AccountClosureAction.DELETE, request));
    }
}
