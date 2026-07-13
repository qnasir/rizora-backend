package com.rizora.core.modules.abdm.m1.profilemanagement.closure;

import com.rizora.core.modules.abdm.shared.constants.AbdmScope;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.List;

/**
 * Whether the citizen's ABHA is being switched off or destroyed.
 * <p>
 * <strong>These two are the same request with one word changed, and only one of them can be taken
 * back.</strong> Same endpoints, same login hint, same OTP systems, the same six digits on the same phone,
 * the same {@code reasons} array, the same password block. On the wire:
 * <pre>
 *   {"scope": ["abha-profile", "de-activate"], ...}   the ABHA is switched off. It can be switched on.
 *   {"scope": ["abha-profile", "delete"],      ...}   the ABHA is gone. Nothing brings it back.
 * </pre>
 * Neither fails if you choose wrong. ABDM answers 200 to both.
 * <p>
 * <strong>So this is not a field a caller can send.</strong> It comes from which URL they called —
 * {@code /profile/deactivate/...} or {@code /profile/delete/...} — and the enum exists only to carry that
 * choice inward. A typo in a JSON value cannot turn a deactivation into a deletion; a typo in a path is a
 * 404. It is the same reasoning as link and de-link, and for a heavier reason.
 */
@Getter
@RequiredArgsConstructor
public enum AccountClosureAction {

    /**
     * Switch the ABHA off. <strong>Reversible</strong> — the citizen can be reactivated, and their record
     * survives in the meantime.
     */
    DEACTIVATE(AbdmScope.DEACTIVATE),

    /**
     * Destroy the ABHA. <strong>Irreversible.</strong> There is no restore, no grace period, and nobody to
     * appeal to.
     */
    DELETE(AbdmScope.DELETE);

    private final String scopeWord;

    /** Sent on the verify. The word is read from the constant, never built from a caller's input. */
    public List<String> scope() {
        return List.of(AbdmScope.ABHA_PROFILE, scopeWord);
    }

    /** Whether this is the one that cannot be taken back. */
    public boolean isIrreversible() {
        return this == DELETE;
    }
}
