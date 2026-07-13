package com.rizora.core.modules.abdm.m1.enrolmentretrieval.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizora.core.common.http.SessionToken;
import com.rizora.core.common.response.ApiResponse;
import com.rizora.core.modules.abdm.m1.dto.request.VerifyOtpRequest;
import com.rizora.core.modules.abdm.m1.enrolmentretrieval.dto.request.RetrieveEnrolmentOtpRequest;
import com.rizora.core.modules.abdm.m1.enrolmentretrieval.service.EnrolmentRetrievalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Retrieving the enrolment number of an ABHA that was started but never finished.
 * <p>
 * Two calls, both on the login endpoints, and the citizen proves themselves with an OTP to their
 * registered mobile — exactly as they would to log in. <strong>The only thing that makes this a retrieval
 * rather than a login is one extra word in the scope</strong>, which Rizora sends for you and which is
 * not a field you can set.
 * <p>
 * Do not confuse this with <em>Find ABHA</em> ({@code /api/v1/abha/find}). That searches for an ABHA that
 * exists, by mobile number, and hands back a list. This retrieves an <em>enrolment</em> — an ABHA whose
 * creation was left incomplete.
 */
@RestController
@RequestMapping("/api/v1/abha/enrolment-number/retrieve")
@RequiredArgsConstructor
public class EnrolmentRetrievalController {

    private final EnrolmentRetrievalService enrolmentRetrievalService;

    /**
     * Sends the OTP.
     * <p>
     * ABDM's own sender delivers it, to the mobile registered against the enrolment. The response carries
     * a {@code txnId} — hold on to it, because we store nothing.
     */
    @PostMapping("/otp")
    public ApiResponse<JsonNode> sendOtp(
            @SessionToken String sessionToken,
            @Valid @RequestBody RetrieveEnrolmentOtpRequest request
    ) {

        return ApiResponse.success(enrolmentRetrievalService.sendOtp(sessionToken, request));
    }

    /**
     * Answers the OTP and retrieves the enrolment.
     * <p>
     * The {@code token} in ABDM's response is a <strong>transaction token</strong>, not the citizen's ABHA
     * token — a mobile number can belong to several ABHAs, and this call has not yet said which. It is the
     * same trap as the mobile login's second step, and the two are the same field name on the same
     * endpoint.
     */
    @PostMapping("/verify")
    public ApiResponse<JsonNode> verifyOtp(
            @SessionToken String sessionToken,
            @Valid @RequestBody VerifyOtpRequest request
    ) {

        return ApiResponse.success(enrolmentRetrievalService.verifyOtp(sessionToken, request));
    }
}
