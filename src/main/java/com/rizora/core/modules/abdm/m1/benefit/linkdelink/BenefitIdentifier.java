package com.rizora.core.modules.abdm.m1.benefit.linkdelink;

import com.rizora.core.modules.abdm.shared.constants.AbdmLoginHint;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Which citizen is being linked, and how ABDM is told so.
 * <p>
 * Three ways to name the same person, on one endpoint. Two of them put an encrypted value in
 * {@code loginId} and say what it is in {@code loginHint}; the third puts nothing in the body at all and
 * lets the citizen's own token speak for them.
 * <p>
 * <strong>{@link #ABHA_TOKEN} is not a login hint with a different value — it is the absence of one.</strong>
 * ABDM omits {@code loginHint} and {@code loginId} entirely on that call, and identifies the citizen from
 * the {@code X-token} header instead. So the hint here is genuinely null, and the request record has a
 * separate factory for that shape rather than a nullable field two callers must remember to leave alone.
 */
@Getter
@RequiredArgsConstructor
public enum BenefitIdentifier {

    /**
     * The citizen's own ABHA token, in the {@code X-ABHA-Token} header. Nothing identifies them in the
     * body — see the note on this class.
     * <p>
     * The only one of the three that needs the citizen present, and the only one whose ABDM call carries
     * a second bearer token.
     */
    ABHA_TOKEN(null),

    /** The citizen's 14-digit ABHA number, encrypted, in {@code loginId}. */
    ABHA_NUMBER(AbdmLoginHint.ABHA_NUMBER),

    /**
     * The UID from an Aadhaar offline e-KYC XML, encrypted, in {@code loginId}.
     * <p>
     * We do not interpret it. Whatever the hospital's e-KYC produced is what we encrypt and send — the
     * value's shape is UIDAI's business and ABDM's, and guessing a format for it here could only ever
     * reject something valid.
     */
    XML_UID(AbdmLoginHint.XML_UID);

    /**
     * ABDM's {@code loginHint} — and {@code null} for {@link #ABHA_TOKEN}, where there is no hint to
     * send because there is no identifier in the body to describe. (A constant would read better than
     * the bare {@code null} above, but an enum constant may not reference a static field of its own
     * class, so the meaning has to live here instead.)
     */
    private final String loginHint;

    /**
     * Whether the citizen must present their own token — and, equally, whether the body carries no
     * identifier at all.
     */
    public boolean isCitizenToken() {
        return loginHint == null;
    }
}
