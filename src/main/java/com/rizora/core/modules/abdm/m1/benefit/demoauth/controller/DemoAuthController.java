package com.rizora.core.modules.abdm.m1.benefit.demoauth.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.SessionToken;
import com.rizora.core.common.response.ApiResponse;
import com.rizora.core.modules.abdm.m1.benefit.demoauth.dto.request.DemoAuthEnrolRequest;
import com.rizora.core.modules.abdm.m1.benefit.demoauth.service.DemoAuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Enrolling a citizen for an ABHA by demographic authentication.
 * <p>
 * <strong>The citizen proves nothing and holds nothing.</strong> No OTP reaches their phone, no finger
 * touches a scanner. Their name, gender, date of birth and address are sent with their Aadhaar number,
 * and UIDAI answers whether the two agree. The demographics <em>are</em> the credential.
 * <p>
 * Which makes the accuracy of what you send the whole story: a name spelled the way the citizen writes it
 * rather than the way Aadhaar holds it does not enrol them slightly wrong — it fails to enrol them, and
 * ABDM's rejection will not tell you which field disagreed.
 * <p>
 * One call, and it creates an ABHA. There is no second step and no transaction to hold on to.
 */
@RestController
@RequestMapping("/api/v1/abha/benefit/demo-auth")
@RequiredArgsConstructor
public class DemoAuthController {

    private final DemoAuthService demoAuthService;

    /**
     * Enrols the citizen.
     * <p>
     * The Aadhaar number is RSA-encrypted before it leaves us. The photo is not — and cannot be: RSA under
     * ABDM's key carries 470 bytes, which is not a photograph. Send it as plain Base64.
     * <p>
     * ABDM's response carries the new ABHA. We store none of it.
     */
    @PostMapping("/enrol")
    public ApiResponse<JsonNode> enrol(
            @SessionToken String sessionToken,
            @Valid @RequestBody DemoAuthEnrolRequest request
    ) {

        return ApiResponse.success(demoAuthService.enrol(sessionToken, request));
    }
}
