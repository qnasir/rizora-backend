package com.rizora.core.modules.abdm.m1.benefit.childabha.dto.request;

import com.rizora.core.common.validation.AbhaNumber;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * What a hospital sends to correct a child's ABHA details.
 * <p>
 * <strong>This call names the child by their ABHA number, and carries no citizen token at all</strong> —
 * unlike the two calls beside it, which act on whoever the {@code X-ABHA-Token} belongs to. It is the
 * only edit in Rizora that works that way, and it is ABDM's design.
 * <p>
 * The date of birth is one {@code dob} string here, where creating the same child took three separate
 * fields. Also ABDM's.
 */
@Getter
@Setter
public class UpdateChildAbhaRequest {

    /** The benefit scheme. Relayed in ABDM's hyphenated {@code Benefit-Name} header. */
    @NotBlank(message = "benefitName is required")
    private String benefitName;

    /**
     * The child's 14-digit ABHA number — the one ABDM returned when the child was created.
     * <p>
     * Plaintext. ABDM's sample sends it unencrypted, and their collection says {@code encrypted} plainly
     * wherever it means encrypted, so this is not an omission on their part to be second-guessed on ours.
     * Hyphens are accepted; we strip them before sending.
     */
    @NotBlank(message = "abhaNumber is required — the child's ABHA number")
    @AbhaNumber
    private String abhaNumber;

    /**
     * The child's date of birth, in the format ABDM expects.
     * <p>
     * Relayed untouched. Their sample gives it as a variable with no example, so there is no format for us
     * to enforce without guessing — and a guess here would turn their rejection into ours.
     */
    @NotBlank(message = "dob is required — the child's date of birth")
    private String dob;

    /** The child's name. */
    @NotBlank(message = "name is required")
    private String name;

    /** The child's gender. */
    @NotBlank(message = "gender is required")
    private String gender;
}
