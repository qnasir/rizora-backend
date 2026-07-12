package com.rizora.core.modules.abdm.m1.findabha.dto.request;

import com.rizora.core.modules.abdm.m1.findabha.FindAbhaAuthMethod;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to open the challenge on one of the ABHAs a search returned.
 */
@Getter
@Setter
public class FindAbhaChallengeRequest {

    /** The transaction the search opened. We store nothing, so it comes back from you. */
    @NotBlank(message = "txnId is required — use the one returned by the search")
    private String txnId;

    /**
     * Which of the ABHAs the search returned. Its position in the list, counting from 0.
     * <p>
     * Not an identifier — a <em>position</em>. That is genuinely what ABDM wants here, and it is why a
     * search must come first: an index means nothing without the list it points into. We encrypt it
     * before sending, which is ceremony rather than secrecy, but ABDM requires it.
     */
    @NotBlank(message = "index is required — which of the ABHAs the search returned, counting from 0")
    @Pattern(regexp = "^\\d+$", message = "index must be a whole number, e.g. 0 for the first result")
    private String index;

    /**
     * How the citizen will prove the ABHA is theirs.
     * <p>
     * This decides both the scope and the OTP system on the wire, and it decides what the verify step
     * must carry — a code for the OTP methods, a device capture for the biometric ones. Send the same
     * value to both calls.
     */
    @NotNull(message = "authMethod is required — one of MOBILE_OTP, AADHAAR_OTP, FINGERPRINT, FACE, IRIS")
    private FindAbhaAuthMethod authMethod;
}
