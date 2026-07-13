package com.rizora.core.modules.abdm.m1.benefit.linkdelink.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmHeaders;
import com.rizora.core.common.http.SessionToken;
import com.rizora.core.common.response.ApiResponse;
import com.rizora.core.modules.abdm.m1.benefit.linkdelink.dto.request.BenefitLinkRequest;
import com.rizora.core.modules.abdm.m1.benefit.linkdelink.service.BenefitLinkService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Putting an ABHA onto a benefit scheme, and taking it off again.
 * <p>
 * <strong>ABDM does both of these on one endpoint, separated by a single word in the body.</strong> We
 * do not. Link and de-link are two URLs here, because the two calls are otherwise identical and one of
 * them undoes a citizen's benefits — and a mistyped JSON value should not be able to turn one into the
 * other silently, with a 200 in reply. Choosing which one you meant is choosing which one to call.
 * <p>
 * The citizen can be named three ways, and the {@code identifier} field says which: by their own token
 * in {@code X-ABHA-Token}, by their ABHA number, or by the UID from an Aadhaar offline e-KYC XML. Exactly
 * one of the three, and sending two is refused rather than guessed at.
 */
@RestController
@RequestMapping("/api/v1/abha/benefit")
@RequiredArgsConstructor
public class BenefitLinkController {

    private final BenefitLinkService benefitLinkService;

    /**
     * Links the ABHA to the scheme named in {@code benefitName}.
     *
     * @param abhaToken the citizen's token — required only when {@code identifier} is {@code ABHA_TOKEN},
     *                  and refused otherwise. It is optional <em>here</em>, rather than resolved by
     *                  {@code @AbhaToken}, precisely because whether it is needed depends on a field in
     *                  the body; the service is what enforces the pairing, and it names the header when
     *                  it is missing.
     */
    @PostMapping("/link")
    public ApiResponse<JsonNode> link(
            @SessionToken String sessionToken,
            @RequestHeader(value = AbdmHeaders.ABHA_TOKEN, required = false) String abhaToken,
            @Valid @RequestBody BenefitLinkRequest request
    ) {

        return ApiResponse.success(benefitLinkService.link(sessionToken, abhaToken, request));
    }

    /**
     * Takes the ABHA off the scheme named in {@code benefitName}.
     * <p>
     * The same body as {@link #link}, and on ABDM's side the same call — only the scope differs. Which is
     * exactly why it is not the same call here.
     *
     * @param abhaToken as on {@link #link}: required only for {@code identifier: ABHA_TOKEN}.
     */
    @PostMapping("/de-link")
    public ApiResponse<JsonNode> deLink(
            @SessionToken String sessionToken,
            @RequestHeader(value = AbdmHeaders.ABHA_TOKEN, required = false) String abhaToken,
            @Valid @RequestBody BenefitLinkRequest request
    ) {

        return ApiResponse.success(benefitLinkService.deLink(sessionToken, abhaToken, request));
    }
}
