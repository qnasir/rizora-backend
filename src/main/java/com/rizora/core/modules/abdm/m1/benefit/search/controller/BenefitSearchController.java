package com.rizora.core.modules.abdm.m1.benefit.search.controller;

import com.rizora.core.common.validation.AbhaNumber;
import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.SessionToken;
import com.rizora.core.common.response.ApiResponse;
import com.rizora.core.modules.abdm.m1.benefit.search.dto.request.BenefitSearchRequest;
import com.rizora.core.modules.abdm.m1.benefit.search.service.BenefitSearchService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Asking what a citizen's standing is against a benefit scheme.
 * <p>
 * Two ways of asking, and they are not variants of one call — ABDM built them differently and they
 * behave differently. Read both before choosing.
 * <p>
 * Neither of these changes anything. They are the safe corner of the benefit APIs, unlike the link and
 * de-link pair next door.
 */
@RestController
@RequestMapping("/api/v1/abha/benefit")
@RequiredArgsConstructor
@Validated
public class BenefitSearchController {

    private final BenefitSearchService benefitSearchService;

    /**
     * Searches by an encrypted identifier — the citizen's ABHA number, or the UID from an Aadhaar offline
     * e-KYC XML.
     * <p>
     * The identifier is RSA-encrypted before it leaves us, and the scheme you name in {@code benefitName}
     * is sent to ABDM with it. <strong>Prefer this over the GET below</strong> whenever you can: it is the
     * only one of the two that keeps the citizen's number out of a URL, and the only one that names the
     * scheme you are asking about.
     * <p>
     * There is no search by the citizen's token. ABDM does not offer one.
     */
    @PostMapping("/search")
    public ApiResponse<JsonNode> search(
            @SessionToken String sessionToken,
            @Valid @RequestBody BenefitSearchRequest request
    ) {

        return ApiResponse.success(benefitSearchService.search(sessionToken, request));
    }

    /**
     * Searches by ABHA number alone.
     * <p>
     * <strong>The number travels in the URL, in plaintext</strong> — ABDM's design, and unavoidable if you
     * call this endpoint at all. URLs are logged in places bodies are not: access logs, proxies, anything
     * between you and us and between us and ABDM. The POST above sends the very same number sealed under
     * RSA, so if you have the choice, that is the one to make.
     * <p>
     * It also names no scheme: there is no {@code benefitName} here, because ABDM's own call sends none.
     * What comes back is therefore whatever they decide to answer with, not a scheme you selected.
     * <p>
     * Hyphens are accepted and stripped before the URL is built.
     */
    @GetMapping("/abha/{abhaNumber}")
    public ApiResponse<JsonNode> searchByAbhaNumber(
            @SessionToken String sessionToken,
            @PathVariable
            @AbhaNumber
            String abhaNumber
    ) {

        return ApiResponse.success(benefitSearchService.searchByAbhaNumber(sessionToken, abhaNumber));
    }
}
