/**
 * Re-running a citizen's KYC against UIDAI.
 * <p>
 * The same two endpoints as the contact updates, the same body, the same tokens — and the same gateway,
 * because the three flows differ only in the values {@code ProfileOtpPurpose} holds. This one cost a
 * single enum constant.
 * <p>
 * <strong>It is also what proved that enum needed a third field.</strong> When only email and mobile
 * existed, both were checked by ABDM's own sender and {@code otpSystem} was written as a constant, with a
 * comment explaining why it could never vary. Re-KYC is checked by <em>UIDAI</em>. Two agreeing samples
 * had been mistaken for a rule; the value is a field now, stated per flow.
 * <p>
 * That difference is not cosmetic. It decides <em>which phone rings</em>: a contact update sends the code
 * to the detail being added, so the citizen can always receive it. A re-KYC sends it to the mobile
 * registered against their Aadhaar — which they may no longer hold, in which case the flow simply cannot
 * complete.
 */
package com.rizora.core.modules.abdm.m1.profilemanagement.rekyc;
