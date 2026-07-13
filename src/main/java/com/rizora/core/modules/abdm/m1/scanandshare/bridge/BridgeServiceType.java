package com.rizora.core.modules.abdm.m1.scanandshare.bridge;

/**
 * What a bridge service does for ABDM.
 * <p>
 * A single bridge can register as both, and usually does — the two are roles, not alternatives:
 * <ul>
 *   <li>{@code HIP} — a <em>Health Information Provider</em>. You hold records and hand them over when a
 *       citizen consents. A hospital writing discharge summaries is a HIP.</li>
 *   <li>{@code HIU} — a <em>Health Information User</em>. You ask for records other people hold. The same
 *       hospital, reading a citizen's history from elsewhere, is a HIU.</li>
 * </ul>
 * ABDM takes an array of these, so registering both is one call with two entries — not two calls.
 */
public enum BridgeServiceType {

    /** You provide records. */
    HIP,

    /** You consume them. */
    HIU
}
