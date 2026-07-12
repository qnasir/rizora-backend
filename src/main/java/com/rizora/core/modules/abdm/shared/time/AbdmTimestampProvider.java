package com.rizora.core.modules.abdm.shared.time;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * The timestamp ABDM wants <em>inside a request body</em>.
 * <p>
 * Deliberately not the same as the {@code TIMESTAMP} header, which is ISO-8601 in UTC with a
 * literal Z. Body timestamps are {@code yyyy-MM-dd HH:mm:ss} with no zone marker at all, which
 * ABDM reads as Indian time — send UTC here and you are 5½ hours adrift of their clock, which they
 * reject without saying why.
 * <p>
 * One class so that if ABDM's expectation ever shifts, it shifts here and nowhere else.
 */
@Component
public class AbdmTimestampProvider {

    private static final DateTimeFormatter BODY_TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");

    private final Clock clock;

    public AbdmTimestampProvider() {
        this(Clock.system(INDIA));
    }

    /** For tests, which need a clock that does not move. */
    AbdmTimestampProvider(Clock clock) {
        this.clock = clock;
    }

    public String now() {
        return BODY_TIMESTAMP.format(clock.instant().atZone(clock.getZone()));
    }
}
