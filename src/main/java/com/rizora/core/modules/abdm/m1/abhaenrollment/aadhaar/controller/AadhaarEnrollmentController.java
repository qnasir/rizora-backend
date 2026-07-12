package com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmBinaryResponse;
import com.rizora.core.common.http.AbhaToken;
import com.rizora.core.common.http.SessionToken;
import com.rizora.core.common.response.ApiResponse;
import com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.request.CreateAbhaRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.request.SendEmailVerificationLinkRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.request.SendMobileOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.request.SetAbhaAddressRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.request.SendOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.dto.request.VerifyMobileOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaenrollment.aadhaar.service.AadhaarEnrollmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Enrolling a citizen for an ABHA using their Aadhaar number. Two steps: send the OTP, then answer
 * it. The path is scoped to {@code /aadhaar} because M1 also enrols by driving licence.
 */
@RestController
@RequestMapping("/api/v1/abha/enrollment/aadhaar")
@RequiredArgsConstructor
public class AadhaarEnrollmentController {

    /** What the browser or client will name the downloaded file. */
    private static final String ABHA_CARD_FILE_NAME = "abha-card.png";

    private final AadhaarEnrollmentService aadhaarEnrollmentService;

    /**
     * Step 1. Sends the OTP that opens the enrolment. The hospital sends a plaintext Aadhaar number;
     * we encrypt it, add the scope and OTP system ABDM wants, and return ABDM's answer verbatim.
     * Keep the {@code txnId} from it — step 2 needs it.
     */
    @PostMapping("/otp")
    public ApiResponse<JsonNode> sendOtp(
            @SessionToken String sessionToken,
            @Valid @RequestBody SendOtpRequest request
    ) {

        return ApiResponse.success(aadhaarEnrollmentService.sendOtp(sessionToken, request));
    }

    /**
     * Step 2. Answers the OTP and creates the ABHA. The hospital sends the plaintext OTP; we encrypt
     * it, wrap it in ABDM's authData/consent structure, and return ABDM's answer verbatim — which
     * carries the new ABHA profile and the citizen's token.
     */
    @PostMapping("/enrol")
    public ApiResponse<JsonNode> createAbha(
            @SessionToken String sessionToken,
            @Valid @RequestBody CreateAbhaRequest request
    ) {

        return ApiResponse.success(aadhaarEnrollmentService.createAbha(sessionToken, request));
    }

    /**
     * Sends an OTP to a mobile number during an enrolment already in progress, so the citizen can
     * prove they own it. The hospital sends the plaintext number; we encrypt it and pair it with the
     * scope and OTP system ABDM demands for a mobile challenge.
     */
    @PostMapping("/mobile/otp")
    public ApiResponse<JsonNode> sendMobileOtp(
            @SessionToken String sessionToken,
            @Valid @RequestBody SendMobileOtpRequest request
    ) {

        return ApiResponse.success(aadhaarEnrollmentService.sendMobileOtp(sessionToken, request));
    }

    /**
     * Answers the mobile OTP, proving the citizen owns the number. The hospital sends the plaintext
     * OTP; we encrypt it and stamp the request with the timestamp ABDM wants in the body.
     */
    @PostMapping("/mobile/verify")
    public ApiResponse<JsonNode> verifyMobileOtp(
            @SessionToken String sessionToken,
            @Valid @RequestBody VerifyMobileOtpRequest request
    ) {

        return ApiResponse.success(aadhaarEnrollmentService.verifyMobileOtp(sessionToken, request));
    }

    /**
     * Lists the ABHA addresses the citizen could claim, for them to pick from.
     * <p>
     * A GET, since it only reads — so the transaction is a query parameter here rather than a body
     * field. ABDM wants it in a header; that is our problem, not the caller's.
     */
    @GetMapping("/address-suggestions")
    public ApiResponse<JsonNode> suggestAbhaAddresses(
            @SessionToken String sessionToken,
            @RequestParam String txnId
    ) {

        return ApiResponse.success(aadhaarEnrollmentService.suggestAbhaAddresses(sessionToken, txnId));
    }

    /**
     * Reads the citizen's ABHA profile.
     * <p>
     * Needs the citizen's own ABHA token as well as the session token — it returns their health
     * details, so ABDM wants to know whose, not just who is asking.
     */
    @GetMapping("/profile")
    public ApiResponse<JsonNode> getProfile(
            @SessionToken String sessionToken,
            @AbhaToken String abhaToken
    ) {

        return ApiResponse.success(aadhaarEnrollmentService.getProfile(sessionToken, abhaToken));
    }

    /**
     * Downloads the citizen's ABHA card as an image.
     * <p>
     * The one endpoint that does not answer in the {@code {success, data, error}} envelope: on
     * success it returns the image bytes themselves, with the content type ABDM gave them, so a
     * caller can save or serve the file directly. Failures are still the usual JSON envelope, so a
     * client should branch on the response's content type.
     */
    @GetMapping("/abha-card")
    public ResponseEntity<byte[]> downloadAbhaCard(
            @SessionToken String sessionToken,
            @AbhaToken String abhaToken
    ) {

        AbdmBinaryResponse card = aadhaarEnrollmentService.downloadAbhaCard(sessionToken, abhaToken);

        return ResponseEntity.ok()
                .contentType(card.contentType())
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(ABHA_CARD_FILE_NAME).build().toString()
                )
                .body(card.content());
    }

    /**
     * Claims the ABHA address the citizen chose — normally one of the suggestions above.
     */
    @PostMapping("/abha-address")
    public ApiResponse<JsonNode> setAbhaAddress(
            @SessionToken String sessionToken,
            @Valid @RequestBody SetAbhaAddressRequest request
    ) {

        return ApiResponse.success(aadhaarEnrollmentService.setAbhaAddress(sessionToken, request));
    }

    /**
     * Emails the citizen a link to verify an email address on their ABHA.
     * <p>
     * The first endpoint here that needs the citizen's own ABHA token as well as the session token —
     * it acts on a profile that already exists, rather than on an enrolment in progress. The ABHA
     * token is the {@code token} that came back when the ABHA was created.
     */
    @PostMapping("/email/verification-link")
    public ApiResponse<JsonNode> sendEmailVerificationLink(
            @SessionToken String sessionToken,
            @AbhaToken String abhaToken,
            @Valid @RequestBody SendEmailVerificationLinkRequest request
    ) {

        return ApiResponse.success(
                aadhaarEnrollmentService.sendEmailVerificationLink(sessionToken, abhaToken, request)
        );
    }
}
