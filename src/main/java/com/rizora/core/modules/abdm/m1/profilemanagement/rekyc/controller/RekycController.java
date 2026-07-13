package com.rizora.core.modules.abdm.m1.profilemanagement.rekyc.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbhaToken;
import com.rizora.core.common.http.SessionToken;
import com.rizora.core.common.response.ApiResponse;
import com.rizora.core.modules.abdm.m1.dto.request.VerifyOtpRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.rekyc.dto.request.RekycOtpRequest;
import com.rizora.core.modules.abdm.m1.profilemanagement.rekyc.service.RekycService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Re-running a citizen's KYC against UIDAI — refreshing the Aadhaar-backed details on an ABHA that already
 * exists.
 * <p>
 * Two calls, on the same two endpoints the email and mobile updates use, with the same body and the same
 * pair of tokens. <strong>And one thing that makes it behave quite differently for the citizen in front of
 * you: UIDAI sends this OTP, not ABDM.</strong>
 * <p>
 * So it lands on the mobile registered against their <em>Aadhaar</em> — not on a number anyone typed into
 * this request, and not necessarily on a phone they still hold. If they have changed their number and
 * never told UIDAI, this flow cannot complete, and nothing in the API will say so more clearly than a
 * failed OTP. That is not a bug you can fix in the request.
 * <p>
 * <strong>Both tokens are required.</strong> The citizen must already have proved who they are — a re-KYC
 * refreshes an identity, it does not establish one.
 */
@RestController
@RequestMapping("/api/v1/abha/profile/re-kyc")
@RequiredArgsConstructor
public class RekycController {

    private final RekycService rekycService;

    /**
     * Asks UIDAI to send the OTP.
     * <p>
     * The ABHA number names the citizen. It is not where the code goes — see above.
     * <p>
     * ABDM's response carries a {@code txnId}. Hold on to it; we store nothing.
     */
    @PostMapping("/otp")
    public ApiResponse<JsonNode> sendOtp(
            @SessionToken String sessionToken,
            @AbhaToken String abhaToken,
            @Valid @RequestBody RekycOtpRequest request
    ) {

        return ApiResponse.success(rekycService.sendOtp(sessionToken, abhaToken, request));
    }

    /** Answers the OTP. The citizen's KYC is refreshed against UIDAI's current record. */
    @PostMapping("/verify")
    public ApiResponse<JsonNode> verifyOtp(
            @SessionToken String sessionToken,
            @AbhaToken String abhaToken,
            @Valid @RequestBody VerifyOtpRequest request
    ) {

        return ApiResponse.success(rekycService.verifyOtp(sessionToken, abhaToken, request));
    }
}
