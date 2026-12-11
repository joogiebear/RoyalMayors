package com.mystipixel.royalmayors.util;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class DurationsTest {

    @Test
    void parsesAndRejects() {
        assertEquals(Duration.ofDays(14), Durations.parse("14d", null));
        assertEquals(Duration.ofDays(3).plusHours(12), Durations.parse("3d12h", null));
        assertEquals(Duration.ofMinutes(90), Durations.parse("90m", null));
        assertNull(Durations.parse("14 days", null));
        assertNull(Durations.parse("0d", null));
        assertNull(Durations.parse("", null));
        assertEquals("2d 3h", Durations.format(Duration.ofHours(51)));
        assertEquals("40s", Durations.format(Duration.ofSeconds(40)));
    }
}
