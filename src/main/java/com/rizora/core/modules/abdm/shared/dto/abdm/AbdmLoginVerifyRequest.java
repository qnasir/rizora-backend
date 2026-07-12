package com.rizora.core.modules.abdm.shared.dto.abdm;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.rizora.core.modules.abdm.shared.constants.AbdmAuthMethod;

import java.util.List;

/**
 * ABDM's body for {@code POST /profile/login/verify}, exactly as they define it — the second half of
 * every verification, whatever the citizen was identified by.
 * <p>
 * Shared, and shaped like {@link AbdmEnrolByAadhaarRequest}: one endpoint serves every way of proving
 * the identity, and the auth block that is filled decides which. Five now do — OTP, password, face,
 * fingerprint and iris — and each was a new block and a new factory rather than a new request.
 * <p>
 * <strong>Not the same body as {@link AbdmAuthByAbdmRequest}</strong>, which answers the <em>enrolment</em>
 * OTP. They are close enough to be worth confusing — same scope-and-authData shape, same auth methods —
 * but that one carries a {@code timeStamp} inside the OTP block and this one does not, and they are
 * posted to different endpoints. Folding the two together would silently send ABDM a field it never
 * asked for on one of the two paths.
 *
 * @param scope    what the login is for. Must be the <em>same</em> scope the OTP was requested under,
 *                 or ABDM cannot match the two halves of the transaction.
 * @param authData how the citizen is proving the identity
 */
public record AbdmLoginVerifyRequest(List<String> scope, AuthData authData) {

    /** Proves the identity with an OTP. */
    public static AbdmLoginVerifyRequest byOtp(List<String> scope, Otp otp) {

        return new AbdmLoginVerifyRequest(
                scope,
                new AuthData(List.of(AbdmAuthMethod.OTP), otp, null, null, null, null)
        );
    }

    /** Proves the identity with the password the citizen set on their ABHA. */
    public static AbdmLoginVerifyRequest byPassword(List<String> scope, Password password) {

        return new AbdmLoginVerifyRequest(
                scope,
                new AuthData(List.of(AbdmAuthMethod.PASSWORD), null, password, null, null, null)
        );
    }

    /** Proves the identity with a face capture, matched against UIDAI's record. */
    public static AbdmLoginVerifyRequest byFace(List<String> scope, Face face) {

        return new AbdmLoginVerifyRequest(
                scope,
                new AuthData(List.of(AbdmAuthMethod.FACE), null, null, face, null, null)
        );
    }

    /** Proves the identity with a fingerprint, matched against UIDAI's record. */
    public static AbdmLoginVerifyRequest byFingerprint(List<String> scope, Bio bio) {

        return new AbdmLoginVerifyRequest(
                scope,
                new AuthData(List.of(AbdmAuthMethod.BIO), null, null, null, bio, null)
        );
    }

    /** Proves the identity with an iris scan, matched against UIDAI's record. */
    public static AbdmLoginVerifyRequest byIris(List<String> scope, Iris iris) {

        return new AbdmLoginVerifyRequest(
                scope,
                new AuthData(List.of(AbdmAuthMethod.IRIS), null, null, null, null, iris)
        );
    }

    /**
     * The auth block. {@code authMethods} and the block below it must agree — which is why nothing
     * builds this directly; the factories above pair them. The blocks not in use are omitted entirely.
     * <p>
     * Worth knowing that this is not a theoretical concern: ABDM's own published sample for the iris
     * login sends {@code authMethods: ["iris"]} wrapped around a block named {@code "face"}. Their
     * working request body says {@code "iris"}, so the sample is simply wrong — but a caller copying it
     * would send a body no server could read. Going through the factories, that body cannot be built.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record AuthData(
            List<String> authMethods,
            Otp otp,
            Password password,
            Face face,
            Bio bio,
            Iris iris
    ) {
    }

    /**
     * @param txnId    the transaction the OTP was sent against
     * @param otpValue the OTP, RSA-encrypted and Base64-encoded
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Otp(String txnId, String otpValue) {
    }

    /**
     * The password block — and note it does <em>not</em> carry a {@code txnId}. The password flow has no
     * transaction: nothing was sent to the citizen, so there is nothing to refer back to.
     * <p>
     * The two fields are treated differently, which is easy to get backwards. The ABHA number goes in
     * <strong>plaintext</strong>; only the password is encrypted. ABDM identifies the account from that
     * number, so encrypting it here would leave them unable to find whose password to check.
     *
     * @param abhaNumber the citizen's ABHA number, plaintext. Serialised as {@code "ABHANumber"} —
     *                   ABDM's spelling, capitals and all. Without the annotation Jackson would emit
     *                   {@code "abhaNumber"} and ABDM would read the field as <em>missing</em>.
     * @param password   the password, RSA-encrypted and Base64-encoded
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Password(@JsonProperty("ABHANumber") String abhaNumber, String password) {
    }

    /**
     * The face block.
     * <p>
     * <strong>The PID field here is {@code faceAuthPid}.</strong> The enrolment's face call — the same
     * capture, from the same device — calls it {@code rdPidData} (see
     * {@link AbdmEnrolByAadhaarRequest.Face}). Same data, same device, two names, and which one is right
     * depends only on whether the citizen is enrolling or logging in. Reaching for the enrolment record
     * here would send a field ABDM does not read, and the rejection would not mention the name.
     * <p>
     * Unlike the enrolment's face block there is no Aadhaar number: this flow opened a transaction
     * first, and the {@code txnId} is what identifies the citizen. Nothing here is encrypted by us — the
     * PID block arrives already encrypted and signed by the device, and is relayed exactly as received.
     *
     * @param txnId       the transaction opened when the login was requested
     * @param faceAuthPid the PID block from the face device, untouched
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Face(String txnId, String faceAuthPid) {
    }

    /**
     * The fingerprint block.
     * <p>
     * Called {@code bio} because that is ABDM's word for a fingerprint — they name this one after the
     * mechanism and the other biometrics after the trait. The PID field, {@code fingerPrintAuthPid},
     * happens to match the enrolment's; the face's does not. There is no rule to learn here, only the
     * table: each flow's field name is whatever ABDM decided it was.
     * <p>
     * Like the face block, there is no Aadhaar number — the transaction identifies the citizen — and
     * nothing here is encrypted by us. The PID arrives already encrypted and signed by the device.
     *
     * @param txnId              the transaction opened when the login was requested
     * @param fingerPrintAuthPid the PID block from the fingerprint device, untouched
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Bio(String txnId, String fingerPrintAuthPid) {
    }

    /**
     * The iris block.
     * <p>
     * <strong>The PID field is {@code irisAuthPid}</strong> — a plain camelCase name, which is worth
     * saying out loud because the <em>enrolment's</em> iris call takes the same capture under the name
     * {@code "Pid"}, capital P (see {@link AbdmEnrolByAadhaarRequest.Iris}). That one needs a
     * {@code @JsonProperty} to survive Jackson; this one does not. Two calls, one device, and the field
     * names have nothing in common.
     * <p>
     * Like the other biometrics: no Aadhaar number — the transaction identifies the citizen — and
     * nothing here is encrypted by us. The PID arrives already encrypted and signed by the device.
     *
     * @param txnId       the transaction opened when the login was requested
     * @param irisAuthPid the PID block from the iris device, untouched
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Iris(String txnId, String irisAuthPid) {
    }
}
