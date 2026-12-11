package com.mystipixel.royalmayors.election;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RemindersTest {

    private static final List<Duration> LIST = List.of(Duration.ofDays(1), Duration.ofHours(1),
            Duration.ofMinutes(10), Duration.ofMinutes(5));

    @Test
    void aTenMinuteElectionOnlyGetsTheFiveMinuteReminder() {
        Set<String> sent = new HashSet<>();
        long length = Duration.ofMinutes(10).toMillis();
        assertFalse(Reminders.due(LIST, 1, length - 1000, length, sent));
        assertFalse(Reminders.due(LIST, 1, Duration.ofMinutes(6).toMillis(), length, sent));
        assertTrue(Reminders.due(LIST, 1, Duration.ofMinutes(5).toMillis() - 3000, length, sent));
        assertFalse(Reminders.due(LIST, 1, Duration.ofMinutes(4).toMillis(), length, sent));
    }

    @Test
    void aLongElectionGetsEachReminderOnce() {
        Set<String> sent = new HashSet<>();
        long length = Duration.ofDays(7).toMillis();
        assertFalse(Reminders.due(LIST, 2, Duration.ofDays(3).toMillis(), length, sent));
        assertTrue(Reminders.due(LIST, 2, Duration.ofHours(23).toMillis(), length, sent));
        assertFalse(Reminders.due(LIST, 2, Duration.ofHours(22).toMillis(), length, sent));
        assertTrue(Reminders.due(LIST, 2, Duration.ofMinutes(59).toMillis(), length, sent));
        assertTrue(Reminders.due(LIST, 2, Duration.ofMinutes(9).toMillis(), length, sent));
        assertTrue(Reminders.due(LIST, 2, Duration.ofMinutes(4).toMillis(), length, sent));
    }
}
