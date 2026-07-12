package com.rizora.core.modules.abdm.shared.dto.abdm;

import java.util.List;

/**
 * ABDM's body for {@code POST /enrollment/auth/byAbdm}, exactly as they define it. Shared: both
 * enrolment flows answer their OTP here, and only the scope tells them apart.
 * <p>
 * Close to the enrol body but not the same, so it keeps its own record rather than folding into one
 * full of nulls: the scope sits at the top level, there is no consent block, and the OTP carries a
 * timestamp.
 */
public record AbdmAuthByAbdmRequest(List<String> scope, AuthData authData) {

    public record AuthData(List<String> authMethods, Otp otp) {
    }

    /**
     * @param timeStamp when the request was made, {@code yyyy-MM-dd HH:mm:ss} in Indian time
     * @param txnId     the transaction the OTP was sent against
     * @param otpValue  the OTP, RSA-encrypted and Base64-encoded
     */
    public record Otp(String timeStamp, String txnId, String otpValue) {
    }
}
