package com.rizora.core.modules.abdm.m1.abhaverification.abhanumber;

import com.rizora.core.modules.abdm.shared.constants.AbdmAuthMethod;
import com.rizora.core.modules.abdm.shared.constants.AbdmOtpSystem;
import com.rizora.core.modules.abdm.shared.constants.AbdmScope;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.List;

/**
 * The ways a citizen can prove an ABHA number is theirs, <em>where ABDM opens a transaction first</em>.
 * <p>
 * All of these run the same two calls — open the login, then close it — against the same two ABDM
 * endpoints, with the same {@code loginHint}. Everything that separates them is here: the scope, which
 * system checks the proof, and which auth block closes it. So the difference between the flows is a few
 * lines you can read side by side rather than several near-identical gateways.
 * <p>
 * The scope and the OTP system are held <em>together</em>, and this is the point of the type. ABDM
 * matches the two halves of a transaction on the scope, so the closing call must send precisely the
 * scope its opening call used. Passing them around as loose arguments would let a caller open under one
 * scope and close under another, and ABDM does not report that as a scope problem — the proof simply
 * fails, and the bug reads as a bad OTP or a bad capture. Naming the method once makes it impossible.
 * <p>
 * The password flow is deliberately <strong>not</strong> here: it has no transaction, no OTP system and
 * no login hint, so it would be a member that is null in half its fields. It keeps its own gateway.
 */
@Getter
@RequiredArgsConstructor
public enum AbhaNumberLoginMethod {

    /**
     * UIDAI sends an OTP, to the mobile linked to the <em>Aadhaar</em> behind the ABHA — which the
     * citizen may no longer have.
     */
    AADHAAR_OTP(
            List.of(AbdmScope.ABHA_LOGIN, AbdmScope.AADHAAR_VERIFY),
            AbdmOtpSystem.AADHAAR,
            AbdmAuthMethod.OTP
    ),

    /**
     * ABDM sends an OTP itself, to the mobile registered against the <em>ABHA</em>. Same login hint as
     * {@link #AADHAAR_OTP} — the hint says what the loginId holds, not who sends the OTP.
     */
    MOBILE_OTP(
            List.of(AbdmScope.ABHA_LOGIN, AbdmScope.MOBILE_VERIFY),
            AbdmOtpSystem.ABDM,
            AbdmAuthMethod.OTP
    ),

    /**
     * The citizen's face, matched against UIDAI's record.
     * <p>
     * Reads strangely and is correct: it declares {@code otpSystem: "aadhaar"} even though no OTP is
     * sent to anyone. The opening call is ABDM's {@code request/otp} endpoint whatever the proof turns
     * out to be — all it really does here is open a transaction and hand back a {@code txnId} for the
     * face capture to quote. The field is named for the common case, not for this one.
     */
    FACE(
            List.of(AbdmScope.ABHA_LOGIN, AbdmScope.AADHAAR_FACE_VERIFY),
            AbdmOtpSystem.AADHAAR,
            AbdmAuthMethod.FACE
    ),

    /**
     * The citizen's fingerprint, matched against UIDAI's record.
     * <p>
     * Named FINGERPRINT here and {@code bio} to ABDM — their auth method and their scope both say
     * "bio" where the face's say "face". Calling the constant BIO would carry that vagueness into our
     * own code, where it would mean nothing to a hospital; the mapping to ABDM's word is right here and
     * nowhere else.
     */
    FINGERPRINT(
            List.of(AbdmScope.ABHA_LOGIN, AbdmScope.AADHAAR_BIO_VERIFY),
            AbdmOtpSystem.AADHAAR,
            AbdmAuthMethod.BIO
    ),

    /** The citizen's iris, matched against UIDAI's record. */
    IRIS(
            List.of(AbdmScope.ABHA_LOGIN, AbdmScope.AADHAAR_IRIS_VERIFY),
            AbdmOtpSystem.AADHAAR,
            AbdmAuthMethod.IRIS
    );

    /** Sent on both halves of the login, and must be identical on each. */
    private final List<String> scope;

    /** ABDM's {@code otpSystem} — who checks the proof, and for an OTP, which mobile it lands on. */
    private final String otpSystem;

    /** ABDM's {@code authMethods} value on the closing call — and therefore which auth block it carries. */
    private final String authMethod;
}
