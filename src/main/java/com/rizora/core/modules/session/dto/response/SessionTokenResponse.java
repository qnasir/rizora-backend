package com.rizora.core.modules.session.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class SessionTokenResponse {

    private String accessToken;

    private Integer expiresIn;

    private String refreshToken;

    private String tokenType;

    private Integer refreshExpiresIn;
}