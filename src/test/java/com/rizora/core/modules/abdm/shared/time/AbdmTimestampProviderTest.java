package com.rizora.core.modules.abdm.shared.time;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ABDM reads a body timestamp with no zone marker as Indian time. Send it UTC and every request is
 * 5½ hours adrift of their clock — which they reject without telling you why. Both the format and
 * the offset are pinned here, because neither failure would be obvious from the error ABDM returns.
 */
class AbdmTimestampProviderTest {

    /** 2026-07-12T06:30:00Z is 2026-07-12 12:00:00 in India. */
    private static final Instant NOON_IN_INDIA = Instant.parse("2026-07-12T06:30:00Z");

    @Test
    void shouldStampIndianTimeNotUtc() {

        AbdmTimestampProvider provider = new AbdmTimestampProvider(
                Clock.fixed(NOON_IN_INDIA, ZoneId.of("Asia/Kolkata"))
        );

        assertEquals("2026-07-12 12:00:00", provider.now());
    }

    /** Guards the whole point of the class: a UTC clock must not produce a UTC-looking stamp. */
    @Test
    void shouldStillStampIndianTimeWhenTheServerRunsInUtc() {

        AbdmTimestampProvider provider = new AbdmTimestampProvider(
                Clock.fixed(NOON_IN_INDIA, ZoneOffset.UTC).withZone(ZoneId.of("Asia/Kolkata"))
        );

        assertEquals("2026-07-12 12:00:00", provider.now());
    }

    /** The format ABDM wants in a body — not the ISO-with-Z one the TIMESTAMP header uses. */
    @Test
    void shouldNotUseTheIsoFormatTheHeaderUses() {

        String stamped = new AbdmTimestampProvider().now();

        assertTrue(stamped.matches("^\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}$"), stamped);
        assertTrue(!stamped.contains("T") && !stamped.endsWith("Z"), stamped);
    }
}
