package com.rizora.core.modules.abdm.shared.dto.abdm;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * ABDM's body for {@code POST /enrollment/request/otp}, exactly as they define it. Shared, because
 * every enrolment flow opens with this same call — only the scope and the identifier differ.
 *
 * @param txnId     the transaction, when there is one. The Aadhaar flow's first OTP sends an empty
 *                  string here (ABDM rejects a null there); the driving-licence flow omits the field
 *                  altogether. So null means "leave it out", not "send null".
 * @param scope     what the OTP is for — and, via {@code dl-flow}, which enrolment route it belongs to
 * @param loginHint what {@code loginId} holds
 * @param loginId   the identifier, RSA-encrypted and Base64-encoded
 * @param otpSystem which system sends the OTP
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AbdmSendOtpRequest(
        String txnId,
        List<String> scope,
        String loginHint,
        String loginId,
        String otpSystem
) {
}
