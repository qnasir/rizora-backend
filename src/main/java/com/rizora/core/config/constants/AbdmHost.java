package com.rizora.core.config.constants;

/**
 * ABDM exposes its APIs across several hosts (the gateway and the ABHA service do not
 * share a base URL, and each moves independently between environments).
 * <p>
 * Every host gets a base URL from {@code abdm.base-urls.<host>}; adding a new ABDM
 * host later means one constant here plus one property line per profile.
 */
public enum AbdmHost {

    /** Gateway APIs — sessions, consent, data flow. e.g. https://dev.abdm.gov.in */
    GATEWAY,

    /** ABHA APIs — enrollment, profile, certificate. e.g. https://abhasbx.abdm.gov.in */
    ABHA,

    /**
     * Facility APIs — registering a bridge's HIP/HIU services against a facility.
     * e.g. https://facilitysbx.abdm.gov.in
     * <p>
     * A third host, with a version prefix of its own ({@code /v1}). ABDM's sample for it sends no
     * {@code X-CM-ID}; we send one anyway, because {@code AbdmHeaderFilter} stamps it on everything and an
     * ignored header there is cheaper to be wrong about than a missing one on the gateway.
     */
    FACILITY
}
