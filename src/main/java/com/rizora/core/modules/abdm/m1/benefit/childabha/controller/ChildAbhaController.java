package com.rizora.core.modules.abdm.m1.benefit.childabha.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbhaToken;
import com.rizora.core.common.http.SessionToken;
import com.rizora.core.common.response.ApiResponse;
import com.rizora.core.modules.abdm.m1.benefit.childabha.dto.request.CreateChildAbhaRequest;
import com.rizora.core.modules.abdm.m1.benefit.childabha.dto.request.UpdateChildAbhaRequest;
import com.rizora.core.modules.abdm.m1.benefit.childabha.service.ChildAbhaService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Creating and managing an ABHA for a child.
 * <p>
 * <strong>The child never authenticates. The parent does.</strong> A newborn has no Aadhaar, no
 * fingerprint and no mobile, so there is nothing to send an OTP to and nothing to scan. What ABDM
 * authenticates is the parent — by their ABHA token — and the child is created underneath them, on the
 * parent's stated consent.
 * <p>
 * <strong>Two of these three calls take the parent's token, and one does not.</strong> That is not a
 * mistake:
 * <ul>
 *   <li>{@code GET /children} and {@code POST /children} identify the <em>parent</em> — the child has no
 *       identity yet, which is precisely why they need creating;</li>
 *   <li>{@code PATCH /children} identifies the <em>child</em>, by ABHA number in the body, and takes no
 *       citizen token at all. ABDM asks for none.</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/v1/abha/benefit/children")
@RequiredArgsConstructor
@Validated
public class ChildAbhaController {

    private final ChildAbhaService childAbhaService;

    /**
     * Lists the children already enrolled under the parent.
     * <p>
     * The parent's token is the whole query — there is nothing else to ask. {@code benefitName} names the
     * scheme, and travels to ABDM as a header.
     *
     * @param parentAbhaToken the <strong>parent's</strong> ABHA token, not the child's
     */
    @GetMapping
    public ApiResponse<JsonNode> listChildren(
            @SessionToken String sessionToken,
            @AbhaToken String parentAbhaToken,
            @RequestParam @NotBlank(message = "benefitName is required") String benefitName
    ) {

        return ApiResponse.success(
                childAbhaService.listChildren(sessionToken, parentAbhaToken, benefitName));
    }

    /**
     * Creates the child's ABHA.
     * <p>
     * Nothing in the body is encrypted, because nothing in it is a secret — there is no Aadhaar here and
     * no credential of any kind. The parent's token in {@code X-ABHA-Token} is the authority for the call.
     * <p>
     * {@code parentConsent} must be {@code true}. That is Rizora's rule rather than ABDM's, and it is
     * there so that a child's health identity cannot be created because a flag was left unset.
     *
     * @param parentAbhaToken the <strong>parent's</strong> ABHA token
     */
    @PostMapping
    public ApiResponse<JsonNode> createChild(
            @SessionToken String sessionToken,
            @AbhaToken String parentAbhaToken,
            @Valid @RequestBody CreateChildAbhaRequest request
    ) {

        return ApiResponse.success(childAbhaService.createChild(sessionToken, parentAbhaToken, request));
    }

    /**
     * Corrects a child's details — their name, gender or date of birth.
     * <p>
     * <strong>No {@code X-ABHA-Token} on this one.</strong> The child is named by their ABHA number in the
     * body, and ABDM asks for no citizen token; sending one would be a second answer to a question the
     * body has already answered. If you have the parent's token to hand, it is not wanted here.
     * <p>
     * Note also that the date of birth is one {@code dob} string, where creating the same child took
     * {@code dayOfBirth}, {@code monthOfBirth} and {@code yearOfBirth} separately. Both shapes are ABDM's.
     */
    @PatchMapping
    public ApiResponse<JsonNode> updateChild(
            @SessionToken String sessionToken,
            @Valid @RequestBody UpdateChildAbhaRequest request
    ) {

        return ApiResponse.success(childAbhaService.updateChild(sessionToken, request));
    }
}
