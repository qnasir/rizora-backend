package com.rizora.core.modules.abdm.shared.dto.abdm;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.rizora.core.modules.abdm.shared.constants.AbdmAuthMethod;

import java.util.List;

/**
 * ABDM's body for {@code POST /enrollment/enrol/byAadhaar}, exactly as they define it.
 * <p>
 * One endpoint, four ways of proving the citizen is who they say: an OTP they received, or a
 * fingerprint, face or iris capture signed by a device. {@code authData} carries whichever was used
 * and omits the rest, so the flows differ only in which block they fill — not in which endpoint they
 * call.
 * <p>
 * The three biometric blocks hold the same kind of value under three different field names, because
 * that is what ABDM asks for: {@code fingerPrintAuthPid}, {@code rdPidData}, and {@code "Pid"} with a
 * capital P. They are kept as separate records for exactly that reason.
 */
public record AbdmEnrolByAadhaarRequest(AuthData authData, AbdmConsent consent) {

    /** An enrolment answered with an OTP. */
    public static AbdmEnrolByAadhaarRequest byOtp(Otp otp) {
        return new AbdmEnrolByAadhaarRequest(
                new AuthData(List.of(AbdmAuthMethod.OTP), otp, null, null, null),
                AbdmConsent.abhaEnrolment()
        );
    }

    /** An enrolment answered with a fingerprint. */
    public static AbdmEnrolByAadhaarRequest byBio(Bio bio) {
        return new AbdmEnrolByAadhaarRequest(
                new AuthData(List.of(AbdmAuthMethod.BIO), null, bio, null, null),
                AbdmConsent.abhaEnrolment()
        );
    }

    /** An enrolment answered with a face capture. */
    public static AbdmEnrolByAadhaarRequest byFace(Face face) {
        return new AbdmEnrolByAadhaarRequest(
                new AuthData(List.of(AbdmAuthMethod.FACE), null, null, face, null),
                AbdmConsent.abhaEnrolment()
        );
    }

    /** An enrolment answered with an iris scan. */
    public static AbdmEnrolByAadhaarRequest byIris(Iris iris) {
        return new AbdmEnrolByAadhaarRequest(
                new AuthData(List.of(AbdmAuthMethod.IRIS), null, null, null, iris),
                AbdmConsent.abhaEnrolment()
        );
    }

    /**
     * Exactly one of {@code otp}, {@code bio}, {@code face} or {@code iris} is ever set; the rest are
     * omitted from the JSON entirely. Use the factories above rather than this constructor, so the
     * block can never disagree with the method named in {@code authMethods}.
     *
     * @param authMethods how the citizen authenticated — one of {@code ["otp"]}, {@code ["bio"]},
     *                    {@code ["face"]} or {@code ["iris"]}
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record AuthData(List<String> authMethods, Otp otp, Bio bio, Face face, Iris iris) {
    }

    /**
     * @param txnId    the transaction ABDM opened when the OTP was sent
     * @param otpValue the OTP, RSA-encrypted and Base64-encoded
     * @param mobile   plaintext mobile for ABHA communication; omitted from the JSON when absent,
     *                 in which case ABDM falls back to the Aadhaar-linked number
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Otp(String txnId, String otpValue, String mobile) {
    }

    /**
     * A biometric enrolment carries no txnId — the device's signed PID block <em>is</em> the proof,
     * so there is no earlier challenge to refer back to.
     *
     * @param aadhaar            the Aadhaar number, RSA-encrypted and Base64-encoded, as everywhere else
     * @param fingerPrintAuthPid the PID block the fingerprint device produced. Already encrypted and
     *                           signed by the device under UIDAI's rules, so we relay it untouched —
     *                           encrypting it again would destroy it.
     * @param mobile             plaintext mobile for ABHA communication; omitted when absent
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Bio(String aadhaar, String fingerPrintAuthPid, String mobile) {
    }

    /**
     * A face capture. Same idea as {@link Bio} and, like it, carries no txnId — but ABDM names the
     * PID field differently here ({@code rdPidData}, not {@code fingerPrintAuthPid}), so the two
     * cannot share a record even though they hold the same kind of value.
     *
     * @param aadhaar   the Aadhaar number, RSA-encrypted and Base64-encoded
     * @param rdPidData the PID block the RD-compliant face device produced. Already encrypted and
     *                  signed by the device — relayed untouched, never re-encrypted.
     * @param mobile    plaintext mobile for ABHA communication; omitted when absent
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Face(String aadhaar, String rdPidData, String mobile) {
    }

    /**
     * An iris scan. Same idea again, and ABDM names the PID field differently a third time — here it
     * is {@code "Pid"}, <strong>with a capital P</strong>.
     * <p>
     * That capital is the whole reason for the {@link JsonProperty}: Jackson would otherwise emit
     * {@code "pid"} from the component name, and ABDM would see the field as simply missing rather
     * than misspelled. The Java side keeps a conventional name; the wire keeps theirs.
     *
     * @param aadhaar the Aadhaar number, RSA-encrypted and Base64-encoded
     * @param pid     the PID block the iris device produced — serialised as {@code "Pid"}. Already
     *                encrypted and signed by the device; relayed untouched, never re-encrypted.
     * @param mobile  plaintext mobile for ABHA communication; omitted when absent
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Iris(String aadhaar, @JsonProperty("Pid") String pid, String mobile) {
    }
}
