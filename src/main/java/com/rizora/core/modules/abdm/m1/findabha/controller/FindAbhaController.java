package com.rizora.core.modules.abdm.m1.findabha.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.SessionToken;
import com.rizora.core.common.response.ApiResponse;
import com.rizora.core.modules.abdm.m1.findabha.dto.request.FindAbhaChallengeRequest;
import com.rizora.core.modules.abdm.m1.findabha.dto.request.FindAbhaSearchRequest;
import com.rizora.core.modules.abdm.m1.findabha.dto.request.FindAbhaVerifyRequest;
import com.rizora.core.modules.abdm.m1.findabha.service.FindAbhaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Finding a citizen's ABHA when nobody knows the number.
 * <p>
 * The difference from verification: there, the caller already knows <em>which</em> ABHA they mean and
 * the citizen proves it is theirs. Here the caller knows only a mobile number, so ABDM is asked what
 * exists on it, the caller picks one, and only then does the citizen prove it.
 * <p>
 * Three calls: search, open a challenge on the ABHA you chose, answer it.
 */
@RestController
@RequestMapping("/api/v1/abha/find")
@RequiredArgsConstructor
public class FindAbhaController {

    private final FindAbhaService findAbhaService;

    /**
     * Finds the ABHAs registered against a mobile number.
     * <p>
     * Answers with a <strong>list</strong> — one number can belong to several ABHAs — and each entry
     * carries its own {@code txnId}. Keep the one from the entry you mean to use; the next call needs it.
     */
    @PostMapping("/search")
    public ApiResponse<JsonNode> search(
            @SessionToken String sessionToken,
            @Valid @RequestBody FindAbhaSearchRequest request
    ) {

        return ApiResponse.success(findAbhaService.search(sessionToken, request));
    }

    /**
     * Opens the challenge on the ABHA you chose, by its <strong>position</strong> in the search results.
     * <p>
     * The {@code index} is not an identifier — it is where the account sat in the list, counting from 0.
     * That is genuinely what ABDM wants, and it is why the search must come first.
     * <p>
     * {@code authMethod} decides how the citizen will prove the account is theirs, and therefore what
     * the next call must carry. ABDM's response has a <em>new</em> {@code txnId} — use that one to verify,
     * not the search's.
     */
    @PostMapping("/challenge")
    public ApiResponse<JsonNode> requestChallenge(
            @SessionToken String sessionToken,
            @Valid @RequestBody FindAbhaChallengeRequest request
    ) {

        return ApiResponse.success(findAbhaService.requestChallenge(sessionToken, request));
    }

    /**
     * Answers the challenge and completes the find.
     * <p>
     * Send an {@code otp} for the OTP methods, or a {@code pid} for the biometric ones — the
     * {@code authMethod} decides which, and sending the wrong one is rejected here rather than by ABDM.
     * <p>
     * ABDM's response carries a {@code token}: the citizen's own ABHA token, what {@code X-ABHA-Token}
     * wants on a profile call.
     */
    @PostMapping("/verify")
    public ApiResponse<JsonNode> verify(
            @SessionToken String sessionToken,
            @Valid @RequestBody FindAbhaVerifyRequest request
    ) {

        return ApiResponse.success(findAbhaService.verify(sessionToken, request));
    }
}
