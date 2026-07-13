package com.rizora.core.modules.abdm.shared.dto.abdm;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.rizora.core.modules.abdm.shared.constants.AbdmAuthMethod;

import java.util.List;

/**
 * ABDM's body for {@code POST /enrollment/enrol/byAadhaar}, exactly as they define it.
 * <p>
 * One endpoint, <strong>six</strong> ways of enrolling. Four prove the citizen is who they say — an OTP
 * they received, or a fingerprint, face or iris capture signed by a device. The other two do not prove
 * anything of the kind, and they are worth pausing on:
 * <ul>
 *   <li>{@link DemoAuth} sends the citizen's <em>demographics</em> and asks UIDAI whether they match the
 *       Aadhaar. No OTP, no device, no secret.</li>
 *   <li>{@link Child} authenticates <em>nobody</em>. A newborn has no Aadhaar and no finger to read. The
 *       parent is authenticated, by their ABHA token on the call, and the child is enrolled under it.</li>
 * </ul>
 * {@code authData} carries whichever block was used and omits the rest, so the flows differ only in which
 * block they fill — not in which endpoint they call.
 * <p>
 * The three biometric blocks hold the same kind of value under three different field names, because
 * that is what ABDM asks for: {@code fingerPrintAuthPid}, {@code rdPidData}, and {@code "Pid"} with a
 * capital P. They are kept as separate records for exactly that reason.
 */
public record AbdmEnrolByAadhaarRequest(AuthData authData, AbdmConsent consent) {

    /** An enrolment answered with an OTP. */
    public static AbdmEnrolByAadhaarRequest byOtp(Otp otp) {
        return new AbdmEnrolByAadhaarRequest(
                new AuthData(List.of(AbdmAuthMethod.OTP), otp, null, null, null, null, null),
                AbdmConsent.abhaEnrolment()
        );
    }

    /** An enrolment answered with a fingerprint. */
    public static AbdmEnrolByAadhaarRequest byBio(Bio bio) {
        return new AbdmEnrolByAadhaarRequest(
                new AuthData(List.of(AbdmAuthMethod.BIO), null, bio, null, null, null, null),
                AbdmConsent.abhaEnrolment()
        );
    }

    /** An enrolment answered with a face capture. */
    public static AbdmEnrolByAadhaarRequest byFace(Face face) {
        return new AbdmEnrolByAadhaarRequest(
                new AuthData(List.of(AbdmAuthMethod.FACE), null, null, face, null, null, null),
                AbdmConsent.abhaEnrolment()
        );
    }

    /** An enrolment answered with an iris scan. */
    public static AbdmEnrolByAadhaarRequest byIris(Iris iris) {
        return new AbdmEnrolByAadhaarRequest(
                new AuthData(List.of(AbdmAuthMethod.IRIS), null, null, null, iris, null, null),
                AbdmConsent.abhaEnrolment()
        );
    }

    /** An enrolment matched on the citizen's demographics rather than on anything they hold. */
    public static AbdmEnrolByAadhaarRequest byDemoAuth(DemoAuth demoAuth) {
        return new AbdmEnrolByAadhaarRequest(
                new AuthData(List.of(AbdmAuthMethod.DEMO_AUTH), null, null, null, null, demoAuth, null),
                AbdmConsent.abhaEnrolment()
        );
    }

    /** A child enrolled under the authenticated parent whose token this call carries. */
    public static AbdmEnrolByAadhaarRequest byChild(Child child) {
        return new AbdmEnrolByAadhaarRequest(
                new AuthData(List.of(AbdmAuthMethod.CHILD), null, null, null, null, null, child),
                AbdmConsent.abhaEnrolment()
        );
    }

    /**
     * Exactly one of the six blocks is ever set; the rest are omitted from the JSON entirely. Use the
     * factories above rather than this constructor, so the block can never disagree with the method named
     * in {@code authMethods}.
     *
     * @param authMethods how the citizen authenticated — one of {@code ["otp"]}, {@code ["bio"]},
     *                    {@code ["face"]}, {@code ["iris"]}, {@code ["demo_auth"]} or {@code ["child"]}
     * @param demoAuth    serialised as {@code demo_auth}. The {@link JsonProperty} is not decoration:
     *                    Jackson would emit {@code demoAuth} from the component name, and ABDM would read
     *                    the block as absent rather than as misspelled — the same trap as the iris's
     *                    capital-P {@code "Pid"}.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record AuthData(
            List<String> authMethods,
            Otp otp,
            Bio bio,
            Face face,
            Iris iris,
            @JsonProperty("demo_auth") DemoAuth demoAuth,
            Child child
    ) {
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
    /**
     * A demographic enrolment: the citizen's details are sent, and UIDAI answers whether they match the
     * Aadhaar. Nothing is challenged and nothing is captured, so there is no {@code txnId} and no PID.
     * <p>
     * <strong>Note the field name.</strong> The Aadhaar number is {@code aadhaarNumber} here, where the
     * three biometric blocks above call the identical value {@code aadhaar}. One record cannot serve both,
     * and no rule connects them — it is ABDM's fourth different name for a thing in this one class.
     * <p>
     * Everything but the Aadhaar number travels in plaintext, {@code profilePhoto} included. That is not
     * an oversight: RSA-OAEP under a 4096-bit key carries 470 bytes, and no photograph fits in 470 bytes.
     *
     * @param aadhaarNumber the Aadhaar number, RSA-encrypted and Base64-encoded — the only encrypted
     *                      field in the block
     * @param profilePhoto  a Base64 image, <em>not</em> encrypted. See above.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record DemoAuth(
            String aadhaarNumber,
            String name,
            String gender,
            String dateOfBirth,
            String mobile,
            String address,
            String pincode,
            String districtCode,
            String stateCode,
            String profilePhoto
    ) {
    }

    /**
     * A child enrolled under their parent.
     * <p>
     * <strong>Nothing in this block identifies anybody.</strong> There is no Aadhaar, no OTP, no capture
     * and nothing encrypted — a newborn has none of those. The authority for the call is the
     * <em>parent's</em> ABHA token in the {@code X-token} header, and this block merely describes the
     * child being created under it.
     * <p>
     * The date of birth arrives in three fields here. The call that <em>updates</em> a child, on
     * {@code PATCH /profile/account}, takes the same date as one {@code dob} string. Both are ABDM's.
     *
     * @param parentConsent ABDM's, and a <strong>string</strong> — {@code "true"}, quoted, not the JSON
     *                      boolean {@code true}. Copied as they have it.
     * @param password      the child's ABHA password, optional; ABDM's sample sends it empty
     * @param profilePhoto  a Base64 image, not encrypted, optional
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Child(
            String name,
            String gender,
            String dayOfBirth,
            String monthOfBirth,
            String yearOfBirth,
            String password,
            String profilePhoto,
            String parentConsent
    ) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Iris(String aadhaar, @JsonProperty("Pid") String pid, String mobile) {
    }
}
