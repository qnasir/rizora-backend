package com.rizora.core.modules.abdm.m1.abhaverification.abhaaddress.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.AbdmBinaryResponse;
import com.rizora.core.common.http.AbhaToken;
import com.rizora.core.common.http.SessionToken;
import com.rizora.core.common.response.ApiResponse;
import com.rizora.core.modules.abdm.m1.abhaverification.abhaaddress.dto.request.AbhaAddressRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.abhaaddress.dto.request.AbhaAddressSendOtpRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.abhaaddress.dto.request.AbhaAddressVerifyRequest;
import com.rizora.core.modules.abdm.m1.abhaverification.abhaaddress.service.AbhaAddressVerificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Verifying a citizen by their ABHA <strong>address</strong> — their {@code someone@sbx} handle.
 * <p>
 * Not a variation on verifying by ABHA number. This reaches an entirely separate family of ABDM
 * endpoints (their PHR APIs), under a different scope, and it answers with a profile and a card of its
 * own. An ABHA number identifies the account; an ABHA address is what the citizen actually types to
 * reach their own health record.
 * <p>
 * Five calls: ask how the address can be proved, send the OTP, answer it, then read the record or
 * download the card with the token that comes back.
 */
@RestController
@RequestMapping("/api/v1/abha/verification/abha-address")
@RequiredArgsConstructor
public class AbhaAddressVerificationController {

    private static final String PHR_CARD_FILE_NAME = "phr-card.png";
    private static final String PHR_QR_CODE_FILE_NAME = "phr-qr-code.png";

    private final AbhaAddressVerificationService abhaAddressVerificationService;

    /**
     * Asks which ways this ABHA address can be proved.
     * <p>
     * Worth calling first: what a given address supports depends on what the citizen has linked to it,
     * so guessing a method and being rejected is a round trip you did not need.
     * <p>
     * The address goes to ABDM in <strong>plaintext</strong> on this call, and encrypted on the next.
     * Both are right — this one asks how the address <em>could</em> be proved, which is not a secret.
     */
    @PostMapping("/search")
    public ApiResponse<JsonNode> searchAuthMethods(
            @SessionToken String sessionToken,
            @Valid @RequestBody AbhaAddressRequest request
    ) {

        return ApiResponse.success(
                abhaAddressVerificationService.searchAuthMethods(sessionToken, request)
        );
    }

    /**
     * Sends the OTP.
     * <p>
     * ABDM's response carries a {@code txnId}. Hold on to it — the verify step quotes it back, and we
     * store nothing, so if it is lost the verification has to start again.
     */
    @PostMapping("/otp")
    public ApiResponse<JsonNode> sendOtp(
            @SessionToken String sessionToken,
            @Valid @RequestBody AbhaAddressSendOtpRequest request
    ) {

        return ApiResponse.success(abhaAddressVerificationService.sendOtp(sessionToken, request));
    }

    /**
     * Answers the challenge and completes the verification.
     * <p>
     * Send an {@code otp} for the OTP methods, or a {@code pid} for the biometric ones — the
     * {@code authMethod} decides which, and sending the wrong one is rejected here rather than by ABDM.
     * <p>
     * ABDM's response carries the citizen's own token, and it is what the calls below want in
     * {@code X-ABHA-Token}. Unlike the mobile-number flow, nothing more needs choosing first: an ABHA
     * address identifies exactly one citizen.
     * <p>
     * Note that ABDM nests it differently depending on the method — {@code token} at the root for the
     * OTP flows, and inside a {@code tokens} object for the biometric one. We pass their response through
     * untouched, so read whichever your method returns.
     */
    @PostMapping("/verify")
    public ApiResponse<JsonNode> verify(
            @SessionToken String sessionToken,
            @Valid @RequestBody AbhaAddressVerifyRequest request
    ) {

        return ApiResponse.success(abhaAddressVerificationService.verify(sessionToken, request));
    }

    /**
     * Reads the health record behind the ABHA address.
     * <p>
     * A different profile from {@code GET /api/v1/abha/profile}: that one is the ABHA account, this one
     * is the PHR behind the address. Needs the citizen's token from the verify above.
     */
    @GetMapping("/profile")
    public ApiResponse<JsonNode> getProfile(
            @SessionToken String sessionToken,
            @AbhaToken String abhaToken
    ) {

        return ApiResponse.success(
                abhaAddressVerificationService.getProfile(sessionToken, abhaToken)
        );
    }

    /**
     * Downloads the PHR card.
     * <p>
     * ABDM calls this the {@code phr-card}, and it is <em>not</em> the ABHA card served at
     * {@code GET /api/v1/abha/profile/abha-card}. Different endpoint, different image.
     * <p>
     * Answers with the bytes rather than our JSON envelope, under the content type ABDM sent.
     */
    @GetMapping("/card")
    public ResponseEntity<byte[]> downloadCard(
            @SessionToken String sessionToken,
            @AbhaToken String abhaToken
    ) {

        return asDownload(
                abhaAddressVerificationService.downloadCard(sessionToken, abhaToken),
                PHR_CARD_FILE_NAME
        );
    }

    /**
     * Downloads the PHR QR code.
     * <p>
     * A different image from the ABHA account's QR code at {@code GET /api/v1/abha/profile/qr-code}, and
     * a different ABDM endpoint. Answers with the bytes rather than our JSON envelope.
     */
    @GetMapping("/qr-code")
    public ResponseEntity<byte[]> downloadQrCode(
            @SessionToken String sessionToken,
            @AbhaToken String abhaToken
    ) {

        return asDownload(
                abhaAddressVerificationService.downloadQrCode(sessionToken, abhaToken),
                PHR_QR_CODE_FILE_NAME
        );
    }

    /**
     * ABDM's bytes and ABDM's content type, with a filename attached for the browser.
     * <p>
     * Note {@code .build().toString()}: calling {@code toString()} on the builder instead compiles, and
     * writes the builder's identity string into the header.
     */
    private ResponseEntity<byte[]> asDownload(AbdmBinaryResponse response, String fileName) {

        return ResponseEntity.ok()
                .contentType(response.contentType())
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(fileName).build().toString()
                )
                .body(response.content());
    }
}
