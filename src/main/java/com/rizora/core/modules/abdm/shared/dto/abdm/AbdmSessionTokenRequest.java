package com.rizora.core.modules.abdm.shared.dto.abdm;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class AbdmSessionTokenRequest {

    private String clientId;
    private String clientSecret;
    private String grantType;

}