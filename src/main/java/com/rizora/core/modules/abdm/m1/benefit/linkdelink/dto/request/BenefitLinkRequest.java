package com.rizora.core.modules.abdm.m1.benefit.linkdelink.dto.request;

import com.rizora.core.common.validation.AbhaNumber;
import com.rizora.core.modules.abdm.m1.benefit.linkdelink.BenefitIdentifier;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to link an ABHA to a benefit scheme, or to take it off one.
 * <p>
 * The same body serves both, because the two calls differ in nothing but intent — and intent is in the
 * URL here, not in this record. See {@code BenefitAction}.
 * <p>
 * Exactly one of {@link #abhaNumber}, {@link #xmlUid} and the {@code X-ABHA-Token} header identifies the
 * citizen, and {@link #identifier} says which. Sending the wrong one, or more than one, is rejected with
 * a message naming the field.
 */
@Getter
@Setter
public class BenefitLinkRequest {

    /**
     * The benefit scheme this concerns.
     * <p>
     * Relayed to ABDM verbatim, in their {@code BENEFIT_NAME} header. We do not validate it beyond
     * requiring that it is there: the set of valid scheme names is ABDM's and it will change without us,
     * so an allow-list here could only ever reject a scheme that had just started working.
     */
    @NotBlank(message = "benefitName is required — the benefit scheme this ABHA is being linked to")
    private String benefitName;

    /**
     * How the citizen is being named: {@code ABHA_TOKEN}, {@code ABHA_NUMBER} or {@code XML_UID}.
     * <p>
     * This decides what else the request must carry, and it is the only field that does.
     */
    @NotNull(message = "identifier is required — one of ABHA_TOKEN, ABHA_NUMBER, XML_UID")
    private BenefitIdentifier identifier;

    /**
     * The citizen's 14-digit ABHA number, plaintext — for {@code identifier: ABHA_NUMBER} only. We
     * encrypt it before it leaves us.
     * <p>
     * Hyphens are accepted, because that is how the number is printed on the card a hospital is reading
     * it off. The gateway settles on the one form ABDM wants.
     */
    @AbhaNumber
    private String abhaNumber;

    /**
     * The UID from your Aadhaar offline e-KYC XML, plaintext — for {@code identifier: XML_UID} only. We
     * encrypt it before it leaves us.
     * <p>
     * Sent as you give it to us. Its shape is UIDAI's to define, so we do not police it — a pattern here
     * could only reject something ABDM would have accepted.
     */
    private String xmlUid;
}
