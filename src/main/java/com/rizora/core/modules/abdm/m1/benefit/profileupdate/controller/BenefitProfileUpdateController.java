package com.rizora.core.modules.abdm.m1.benefit.profileupdate.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.SessionToken;
import com.rizora.core.common.response.ApiResponse;
import com.rizora.core.modules.abdm.m1.benefit.profileupdate.dto.request.BenefitProfileUpdateRequest;
import com.rizora.core.modules.abdm.m1.benefit.profileupdate.service.BenefitProfileUpdateService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Updating a citizen's ABHA profile against a benefit scheme.
 * <p>
 * <strong>No citizen token.</strong> The ABHA number in the body names the citizen — like the child
 * update, and unlike every other profile call in Rizora.
 * <p>
 * <strong>This endpoint can change a citizen's account status.</strong> That makes it the second call in
 * the benefit APIs that can do real harm while answering 200, after de-link. Read the note on
 * {@code accountStatus} before wiring it to anything a user can type into.
 */
@RestController
@RequestMapping("/api/v1/abha/benefit/profile")
@RequiredArgsConstructor
public class BenefitProfileUpdateController {

    private final BenefitProfileUpdateService benefitProfileUpdateService;

    /**
     * Updates the citizen's mobile, photo and account status.
     * <p>
     * A PATCH, because ABDM's is — a POST to their path is rejected.
     * <p>
     * Nothing in the body is encrypted, including the ABHA number: ABDM's sample sends it plaintext, and
     * their collection says "encrypted" wherever it means encrypted.
     */
    @PatchMapping
    public ApiResponse<JsonNode> updateProfile(
            @SessionToken String sessionToken,
            @Valid @RequestBody BenefitProfileUpdateRequest request
    ) {

        return ApiResponse.success(benefitProfileUpdateService.updateProfile(sessionToken, request));
    }
}
