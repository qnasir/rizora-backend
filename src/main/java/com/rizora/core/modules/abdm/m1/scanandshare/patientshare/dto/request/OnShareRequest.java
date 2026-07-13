package com.rizora.core.modules.abdm.m1.scanandshare.patientshare.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to acknowledge a profile ABDM pushed at them.
 * <p>
 * <strong>This is the reply to a call Rizora never saw.</strong> When a citizen scans the QR code at your
 * counter, ABDM posts their profile to <em>your</em> bridge URL — directly, not through us. This endpoint is
 * how you tell ABDM you got it, and what token number you gave the patient.
 * <p>
 * Flat here, nested on the wire. ABDM wraps these six fields in three objects; we do that for you.
 */
@Getter
@Setter
public class OnShareRequest {

    /**
     * <strong>The {@code REQUEST-ID} <em>header</em> from the callback ABDM sent you.</strong> Not a field
     * in its body — a header.
     * <p>
     * This is what ties your acknowledgement to the push it answers, and it is the easiest thing in this
     * flow to get wrong: every other {@code requestId} in ABDM's world is one <em>you</em> generate. This
     * one is one <em>they</em> did, and you must read it off the inbound request and hand it back.
     * <p>
     * Send the wrong value and ABDM cannot match the acknowledgement to anything. The patient is left
     * waiting at your counter while their app says the share is still pending.
     */
    @NotBlank(message = "requestId is required — the REQUEST-ID HEADER from the callback ABDM sent you,"
            + " not a value you generate")
    private String requestId;

    /**
     * Whether you accepted the profile. ABDM's samples show only {@code SUCCESS}.
     * <p>
     * Relayed verbatim. We know one valid value and will not build an allow-list from one sighting — a
     * status they later add would be rejected by us before they ever saw it.
     */
    @NotBlank(message = "status is required — ABDM's only documented value is SUCCESS")
    private String status;

    /** The citizen's ABHA address, as it arrived in the callback. */
    @NotBlank(message = "abhaAddress is required — the citizen's, from the callback you are answering")
    private String abhaAddress;

    /**
     * The token number you gave the patient — the queue number they will be called by.
     * <p>
     * This is the whole point of the flow from the citizen's side: they scan, and their phone shows the
     * number they are holding.
     */
    @NotBlank(message = "tokenNumber is required — the queue number you gave the patient")
    private String tokenNumber;

    /**
     * The counter or department the token is for. ABDM's samples give it as a bare string — {@code "5"} —
     * with nothing to say what it counts, so we relay it and do not interpret it.
     * <p>
     * Note the callback's {@code metaData.context} is a different value in the same flow. ABDM uses one word
     * for both.
     */
    @NotBlank(message = "context is required — the counter or department the token is for")
    private String context;

    /**
     * How long the token is good for. ABDM's sample says {@code "1800"}, which is presumably seconds, and
     * they do not say so anywhere.
     * <p>
     * Sent as a string, exactly as they have it.
     */
    @NotBlank(message = "expiry is required — how long the token is valid, e.g. 1800")
    private String expiry;
}
