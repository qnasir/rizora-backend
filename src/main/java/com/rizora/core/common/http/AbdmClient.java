package com.rizora.core.common.http;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rizora.core.common.exception.AbdmApiException;
import com.rizora.core.config.constants.AbdmHost;
import com.rizora.core.config.properties.AbdmProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * The only class in the codebase that performs an ABDM call. Gateways state <em>what</em>
 * they want (host, path, body, token); this states <em>how</em> ABDM is spoken to —
 * common headers, bearer auth, and turning a non-2xx into an {@link AbdmApiException}.
 */
@Component
@RequiredArgsConstructor
public class AbdmClient {

    private final WebClient webClient;
    private final AbdmProperties abdmProperties;
    private final ObjectMapper objectMapper;

    /** Unauthenticated POST — the session API itself, which has no token yet. */
    public <T> T post(AbdmHost host, String path, Object body, Class<T> responseType) {
        return exchange(HttpMethod.POST, host, path, body, AbdmTokens.none(), Map.of(), responseType);
    }

    public <T> T post(AbdmHost host, String path, Object body, AbdmTokens tokens, Class<T> responseType) {
        return exchange(HttpMethod.POST, host, path, body, tokens, Map.of(), responseType);
    }

    /**
     * For the POSTs that carry a parameter in a header as well as a body — the benefit APIs, which name
     * their scheme in {@code BENEFIT_NAME}. Keyed by ABDM's header names, which are theirs to spell.
     */
    public <T> T post(
            AbdmHost host,
            String path,
            Object body,
            AbdmTokens tokens,
            Map<String, String> extraHeaders,
            Class<T> responseType
    ) {
        return exchange(HttpMethod.POST, host, path, body, tokens, extraHeaders, responseType);
    }

    /**
     * ABDM edits a profile with PATCH, not POST — a distinction they enforce. The same path answers a
     * GET with the whole profile and a PATCH with a change to part of it.
     */
    public <T> T patch(AbdmHost host, String path, Object body, AbdmTokens tokens, Class<T> responseType) {
        return exchange(HttpMethod.PATCH, host, path, body, tokens, Map.of(), responseType);
    }

    /** A PATCH that also carries a parameter in a header — the child-ABHA update, which names a scheme. */
    public <T> T patch(
            AbdmHost host,
            String path,
            Object body,
            AbdmTokens tokens,
            Map<String, String> extraHeaders,
            Class<T> responseType
    ) {
        return exchange(HttpMethod.PATCH, host, path, body, tokens, extraHeaders, responseType);
    }

    public <T> T get(AbdmHost host, String path, AbdmTokens tokens, Class<T> responseType) {
        return exchange(HttpMethod.GET, host, path, null, tokens, Map.of(), responseType);
    }

    /**
     * For the handful of ABDM APIs that take a parameter in a header rather than in the body — the
     * enrolment transaction, for one. Keyed by ABDM's header names, which are theirs to spell.
     */
    public <T> T get(
            AbdmHost host,
            String path,
            AbdmTokens tokens,
            Map<String, String> extraHeaders,
            Class<T> responseType
    ) {
        return exchange(HttpMethod.GET, host, path, null, tokens, extraHeaders, responseType);
    }

    /**
     * Fetches a response that is not JSON — the ABHA card. Kept apart from {@link #exchange} on
     * purpose: that path reads the body as a String, which would quietly corrupt an image by
     * running its bytes through a charset decoder.
     */
    public AbdmBinaryResponse getBinary(AbdmHost host, String path, AbdmTokens tokens) {

        return request(HttpMethod.GET, host, path, tokens, Map.of(), MediaType.ALL)
                .exchangeToMono(response -> response
                        .bodyToMono(byte[].class)
                        .defaultIfEmpty(new byte[0])
                        .flatMap(content -> response.statusCode().isError()
                                // A failure body IS text, even here — ABDM answers errors in JSON.
                                ? Mono.error(new AbdmApiException(
                                        response.statusCode(),
                                        new String(content, StandardCharsets.UTF_8)))
                                : Mono.just(new AbdmBinaryResponse(
                                        content,
                                        response.headers()
                                                .contentType()
                                                .orElse(MediaType.APPLICATION_OCTET_STREAM)))))
                .block();
    }

    private <T> T exchange(
            HttpMethod method,
            AbdmHost host,
            String path,
            Object body,
            AbdmTokens tokens,
            Map<String, String> extraHeaders,
            Class<T> responseType
    ) {

        WebClient.RequestBodySpec requestSpec =
                request(method, host, path, tokens, extraHeaders, MediaType.APPLICATION_JSON);

        WebClient.RequestHeadersSpec<?> headersSpec = body == null
                ? requestSpec
                : requestSpec.contentType(MediaType.APPLICATION_JSON).bodyValue(body);

        String rawBody = headersSpec
                .exchangeToMono(response -> response
                        .bodyToMono(String.class)
                        .defaultIfEmpty("")
                        .flatMap(responseBody -> response.statusCode().isError()
                                ? Mono.error(new AbdmApiException(response.statusCode(), responseBody))
                                : Mono.just(responseBody)))
                .block();

        return deserialize(rawBody, responseType);
    }

    /** Everything every ABDM call has in common: the URL, the two bearer tokens, any extra headers. */
    private WebClient.RequestBodySpec request(
            HttpMethod method,
            AbdmHost host,
            String path,
            AbdmTokens tokens,
            Map<String, String> extraHeaders,
            MediaType accept
    ) {

        WebClient.RequestBodySpec requestSpec = webClient
                .method(method)
                .uri(abdmProperties.baseUrl(host) + path)
                .accept(accept);

        // REQUEST-ID, TIMESTAMP and X-CM-ID are not here: AbdmHeaderFilter stamps them on every outbound
        // request, so no gateway has to remember them and this method has only tokens to think about.

        if (tokens.hasSessionToken()) {
            requestSpec = requestSpec.header(HttpHeaders.AUTHORIZATION, bearer(tokens.sessionToken()));
        }

        // ABDM wants the citizen's token in its own header, and it too is a "Bearer <jwt>".
        if (tokens.hasAbhaToken()) {
            requestSpec = requestSpec.header(AbdmHeaders.ABDM_X_TOKEN, bearer(tokens.abhaToken()));
        }

        // And a third header for the third token — the login in progress, not the citizen.
        if (tokens.hasTransactionToken()) {
            requestSpec = requestSpec.header(AbdmHeaders.ABDM_T_TOKEN, bearer(tokens.transactionToken()));
        }

        // A fourth, for the one API that renews a citizen's token from it.
        if (tokens.hasRefreshToken()) {
            requestSpec = requestSpec.header(AbdmHeaders.ABDM_R_TOKEN, bearer(tokens.refreshToken()));
        }

        for (Map.Entry<String, String> header : extraHeaders.entrySet()) {
            requestSpec = requestSpec.header(header.getKey(), header.getValue());
        }

        return requestSpec;
    }

    /** Hospitals hand us the token however they like; ABDM only ever wants one shape. */
    private String bearer(String sessionToken) {

        String trimmed = sessionToken.trim();

        return trimmed.regionMatches(true, 0, "Bearer ", 0, 7)
                ? trimmed
                : "Bearer " + trimmed;
    }

    private <T> T deserialize(String rawBody, Class<T> responseType) {

        if (responseType == Void.class || !StringUtils.hasText(rawBody)) {
            return null;
        }

        // Callers asking for String want the payload untouched — ABDM's cert API can answer in raw PEM.
        if (responseType == String.class) {
            return responseType.cast(rawBody);
        }

        try {
            return objectMapper.readValue(rawBody, responseType);
        } catch (JsonProcessingException ex) {
            throw new AbdmApiException(HttpStatus.BAD_GATEWAY, rawBody);
        }
    }
}
