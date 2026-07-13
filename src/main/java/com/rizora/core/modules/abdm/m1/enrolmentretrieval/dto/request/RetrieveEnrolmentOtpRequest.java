package com.rizora.core.modules.abdm.m1.enrolmentretrieval.dto.request;

import com.rizora.core.common.validation.Mobile;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to start retrieving an enrolment number.
 * <p>
 * One field. The mobile is the citizen's registered number, and everything else ABDM needs — the scope,
 * the login hint, the OTP system — is decided by which endpoint was called, so there is nothing for the
 * caller to get wrong.
 */
@Getter
@Setter
public class RetrieveEnrolmentOtpRequest {

    /** The citizen's registered mobile number, plaintext. We encrypt it before it leaves us. */
    @NotBlank(message = "mobile is required — the citizen's registered mobile number")
    @Mobile
    private String mobile;
}
