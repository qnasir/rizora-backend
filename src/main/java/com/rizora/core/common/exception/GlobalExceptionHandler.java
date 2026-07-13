package com.rizora.core.common.exception;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.rizora.core.common.response.ApiResponse;
import com.rizora.core.common.response.ErrorResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    /** ABDM error bodies have never agreed on one field name, so we look for any of these. */
    private static final String[] MESSAGE_FIELDS = {"message", "detail", "errorMessage"};

    /** ...nor on whether the message sits at the root or inside a wrapper object. */
    private static final String[] NESTED_ERROR_FIELDS = {"error", "details"};

    private final ObjectMapper objectMapper;

    @ExceptionHandler(AbdmApiException.class)
    public ResponseEntity<ApiResponse<Void>> handleAbdmApi(AbdmApiException exception) {

        Object details = parseOrRaw(exception.getRawBody());

        log.warn("ABDM call failed with status {}: {}", exception.getStatus().value(), exception.getRawBody());

        return ResponseEntity
                .status(exception.getStatus())
                .body(ApiResponse.failure(new ErrorResponse(
                        "ABDM_ERROR",
                        messageFrom(details, exception),
                        details
                )));
    }

    @ExceptionHandler(AbdmEncryptionException.class)
    public ResponseEntity<ApiResponse<Void>> handleEncryption(AbdmEncryptionException exception) {

        log.error("ABDM encryption failed", exception);

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.failure(ErrorResponse.of("ENCRYPTION_ERROR", exception.getMessage())));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(MethodArgumentNotValidException exception) {

        Map<String, String> fieldErrors = new LinkedHashMap<>();

        exception.getBindingResult().getFieldErrors().forEach(fieldError ->
                fieldErrors.putIfAbsent(fieldError.getField(), fieldError.getDefaultMessage())
        );

        return validationFailure(fieldErrors);
    }

    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidRequest(InvalidRequestException exception) {

        return validationFailure(Map.of(exception.getField(), exception.getMessage()));
    }

    /**
     * A constraint on a path variable or a query parameter — not on a body field, which is
     * {@link MethodArgumentNotValidException}'s job. Spring raises a different exception for each, and
     * without this one a malformed ABHA number in a URL would be a 500: the caller told we had broken,
     * when what they had was a typo.
     * <p>
     * The violation's property path arrives as {@code method.parameter}, so it is trimmed to the last
     * segment — a caller should be told {@code abhaNumber}, not {@code searchByAbhaNumber.abhaNumber}.
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleConstraintViolation(
            ConstraintViolationException exception
    ) {

        Map<String, String> fieldErrors = new LinkedHashMap<>();

        exception.getConstraintViolations().forEach(violation -> {
            String path = violation.getPropertyPath().toString();
            String field = path.substring(path.lastIndexOf('.') + 1);
            fieldErrors.putIfAbsent(field, violation.getMessage());
        });

        return validationFailure(fieldErrors);
    }

    /** A required header was left off entirely — in practice, always one of the tokens. */
    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ApiResponse<Void>> handleMissingHeader(MissingRequestHeaderException exception) {

        return validationFailure(Map.of(exception.getHeaderName(), "is required"));
    }

    /**
     * A required query parameter was left off. Without this it would be a 500 — Spring throws before
     * any validation runs, so the caller would be told we broke rather than that they did.
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiResponse<Void>> handleMissingParameter(
            MissingServletRequestParameterException exception
    ) {

        return validationFailure(Map.of(exception.getParameterName(), "is required"));
    }


    /**
     * An unreadable body — most often an enum we do not recognise, e.g. an identifierType of
     * "PASSPORT". Jackson throws before validation ever runs, so without this the caller would get
     * a 500 for what is plainly their own typo.
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleUnreadableBody(HttpMessageNotReadableException exception) {

        if (exception.getCause() instanceof InvalidFormatException cause) {
            return validationFailure(Map.of(fieldOf(cause), unacceptableValueMessage(cause)));
        }

        return ResponseEntity
                .badRequest()
                .body(ApiResponse.failure(ErrorResponse.of(
                        "VALIDATION_ERROR",
                        "The request body could not be read as JSON"
                )));
    }

    /**
     * A URL we do not serve.
     * <p>
     * Without this the catch-all below turns a typo'd path into a 500 — so a hospital that misspells an
     * endpoint, or calls one that has moved, is told Rizora is broken rather than that the URL is wrong.
     * That is the most expensive kind of wrong answer: it sends them to us instead of to their own code.
     */
    @ExceptionHandler({NoResourceFoundException.class, NoHandlerFoundException.class})
    public ResponseEntity<ApiResponse<Void>> handleUnknownPath(Exception exception) {

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.failure(ErrorResponse.of(
                        "NOT_FOUND",
                        "No such endpoint. Check the path and the HTTP method against docs/API.md"
                )));
    }

    /**
     * The right verb on a path we do serve — a POST where ABDM wants a PATCH, say. Worth telling apart
     * from an unknown path: the endpoint exists, and the caller is one word away from reaching it.
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> handleWrongMethod(
            HttpRequestMethodNotSupportedException exception
    ) {

        String supported = exception.getSupportedHttpMethods() == null
                ? "a different method"
                : exception.getSupportedHttpMethods().toString();

        return ResponseEntity
                .status(HttpStatus.METHOD_NOT_ALLOWED)
                .body(ApiResponse.failure(ErrorResponse.of(
                        "METHOD_NOT_ALLOWED",
                        exception.getMethod() + " is not supported here — this endpoint takes " + supported
                )));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception exception) {

        log.error("Unhandled error", exception);

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.failure(ErrorResponse.of(
                        "INTERNAL_ERROR",
                        "Something went wrong while processing the request"
                )));
    }

    private ResponseEntity<ApiResponse<Void>> validationFailure(Map<String, String> fieldErrors) {

        return ResponseEntity
                .badRequest()
                .body(ApiResponse.failure(new ErrorResponse(
                        "VALIDATION_ERROR",
                        "One or more fields in the request are invalid",
                        fieldErrors
                )));
    }

    private String fieldOf(InvalidFormatException cause) {

        return cause.getPath().isEmpty()
                ? "body"
                : cause.getPath().get(cause.getPath().size() - 1).getFieldName();
    }

    /** For an enum, spell out what we would have accepted — guessing is not the caller's job. */
    private String unacceptableValueMessage(InvalidFormatException cause) {

        Class<?> targetType = cause.getTargetType();

        if (targetType != null && targetType.isEnum()) {
            String accepted = Arrays.stream(targetType.getEnumConstants())
                    .map(constant -> ((Enum<?>) constant).name())
                    .collect(Collectors.joining(", "));

            return "'" + cause.getValue() + "' is not valid here. Use one of: " + accepted;
        }

        return "'" + cause.getValue() + "' is not a valid value for this field";
    }

    /** ABDM's body is JSON far more often than not; keep it structured when it is. */
    private Object parseOrRaw(String rawBody) {

        if (!StringUtils.hasText(rawBody)) {
            return null;
        }

        try {
            return objectMapper.readValue(rawBody, Object.class);
        } catch (JsonProcessingException ex) {
            return rawBody;
        }
    }

    private String messageFrom(Object details, AbdmApiException exception) {

        if (details == null) {
            return exception.getMessage();
        }

        String message = findMessage(objectMapper.valueToTree(details));

        return message != null ? message : exception.getMessage();
    }

    /**
     * ABDM puts the human-readable reason at the top level on some APIs and nested under an
     * "error" object on others (the session API answers {@code {"error":{"message":"..."}}}),
     * so search one level down rather than only at the root.
     */
    private String findMessage(JsonNode node) {

        if (node == null || !node.isObject()) {
            return null;
        }

        for (String field : MESSAGE_FIELDS) {
            JsonNode value = node.get(field);

            if (value != null && value.isTextual() && StringUtils.hasText(value.asText())) {
                return value.asText();
            }
        }

        for (String field : NESTED_ERROR_FIELDS) {
            String nested = findMessage(node.get(field));

            if (nested != null) {
                return nested;
            }
        }

        return null;
    }
}
