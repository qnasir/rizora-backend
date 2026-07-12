package com.rizora.core.common.response;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * The single envelope every Rizora endpoint answers with, so hospitals can write one
 * response handler instead of one per ABDM API.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(boolean success, T data, ErrorResponse error) {

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(true, data, null);
    }

    public static <T> ApiResponse<T> failure(ErrorResponse error) {
        return new ApiResponse<>(false, null, error);
    }
}
