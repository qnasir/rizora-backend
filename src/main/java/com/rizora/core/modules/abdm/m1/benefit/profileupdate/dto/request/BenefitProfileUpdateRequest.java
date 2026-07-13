package com.rizora.core.modules.abdm.m1.benefit.profileupdate.dto.request;

import com.rizora.core.common.validation.AbhaNumber;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to update a citizen's profile against a benefit scheme.
 * <p>
 * Like the child update, this call names the citizen by their ABHA number in the body and carries
 * <strong>no citizen token</strong>. Unlike it, it can change the citizen's {@link #accountStatus} — which
 * is the one field here worth being careful with.
 * <p>
 * Nothing in this body is encrypted.
 */
@Getter
@Setter
public class BenefitProfileUpdateRequest {

    /**
     * The benefit scheme. Relayed to ABDM in {@code BENEFIT_NAME} — the <strong>underscored</strong>
     * header, which is what their sample for this call sends.
     * <p>
     * Note that the child update, on this very same ABDM endpoint, sends the hyphenated {@code
     * Benefit-Name} instead. Those are two different headers, and ABDM's collection contradicts itself.
     * We copy each sample as written rather than guess which of the two is their mistake.
     */
    @NotBlank(message = "benefitName is required — the benefit scheme this update is against")
    private String benefitName;

    /**
     * The citizen's 14-digit ABHA number. Plaintext — ABDM's sample sends it unencrypted, and their
     * collection says "encrypted" plainly wherever it means it. Hyphens are accepted and stripped.
     */
    @NotBlank(message = "abhaNumber is required — the citizen's ABHA number")
    @AbhaNumber
    private String abhaNumber;

    /**
     * The citizen's ABHA account status, and <strong>the dangerous field on this call</strong>.
     * <p>
     * ABDM's only documented value is {@code ACTIVE}. We do not police it, and that is a deliberate
     * choice: their vocabulary is not published for us to encode, and an allow-list built on the one
     * value we happen to have seen could only ever reject a legitimate status ABDM had added.
     * <p>
     * So whatever you send is what the citizen's account becomes. If ABDM accepts a value meaning
     * <em>deactivated</em>, sending it here will deactivate a real person's health identity, and the
     * answer will be a cheerful 200. Send {@code ACTIVE} unless you know exactly what else means.
     */
    @NotBlank(message = "accountStatus is required — ABDM's only documented value is ACTIVE")
    private String accountStatus;

    /** The citizen's mobile number, plaintext. Optional. */
    private String mobile;

    /**
     * The citizen's photo, Base64-encoded and not encrypted — RSA under ABDM's key carries 470 bytes,
     * which is not a photograph. Optional; ABDM's sample leaves it empty.
     */
    private String profilePhoto;
}
