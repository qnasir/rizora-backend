package com.rizora.core.modules.abdm.m1.benefit.search.dto.request;

import com.rizora.core.common.validation.AbhaNumber;
import com.rizora.core.modules.abdm.m1.benefit.search.BenefitSearchIdentifier;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to ask what a citizen's standing is against a benefit scheme.
 * <p>
 * Exactly one of {@link #abhaNumber} and {@link #xmlUid}, and {@link #identifier} says which. Sending
 * both, or the wrong one, is rejected here with a message naming the field.
 * <p>
 * There is no way to search by the citizen's own token — ABDM does not offer one, so neither do we.
 */
@Getter
@Setter
public class BenefitSearchRequest {

    /**
     * The benefit scheme being asked about.
     * <p>
     * Relayed to ABDM verbatim, in their {@code BENEFIT_NAME} header. Required, as on the link calls.
     */
    @NotBlank(message = "benefitName is required — the benefit scheme you are asking about")
    private String benefitName;

    /** How the citizen is being named: {@code ABHA_NUMBER} or {@code XML_UID}. */
    @NotNull(message = "identifier is required — one of ABHA_NUMBER, XML_UID")
    private BenefitSearchIdentifier identifier;

    /**
     * The citizen's 14-digit ABHA number, plaintext — for {@code identifier: ABHA_NUMBER} only. We
     * encrypt it before it leaves us. Hyphens are accepted.
     */
    @AbhaNumber
    private String abhaNumber;

    /**
     * The UID from your Aadhaar offline e-KYC XML, plaintext — for {@code identifier: XML_UID} only. We
     * encrypt it before it leaves us, and we do not police its shape.
     */
    private String xmlUid;
}
