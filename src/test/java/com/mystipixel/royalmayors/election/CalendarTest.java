package com.mystipixel.royalmayors.election;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CalendarTest {

    private static final ZoneId CHICAGO = ZoneId.of("America/Chicago");

    private Calendar calendar(Duration cycle, Duration voting) {
        return new Calendar(CHICAGO, LocalDateTime.parse("2027-01-01T18:00"), cycle, voting, Duration.ofDays(2));
    }

    @Test
    void closingHourSurvivesDaylightSaving() {
        Calendar c = calendar(Duration.ofDays(14), Duration.ofDays(7));
        // 2027-03-05 18:00 CST, two weeks later is after the March 14 change to CDT
        Instant close = ZonedDateTime.of(2027, 3, 5, 18, 0, 0, 0, CHICAGO).toInstant();
        Instant next = c.nextClose(close);
        assertEquals(18, next.atZone(CHICAGO).getHour());
        assertEquals(19, next.atZone(CHICAGO).getDayOfMonth());
        assertEquals(Duration.ofDays(14).minusHours(1), Duration.between(close, next));
    }

    @Test
    void firstCloseLinesUpWithTheAnchorGrid() {
        Calendar c = calendar(Duration.ofDays(14), Duration.ofDays(7));
        Instant now = ZonedDateTime.of(2027, 1, 20, 12, 0, 0, 0, CHICAGO).toInstant();
        Instant first = c.firstClose(now);
        // grid: Jan 1, Jan 15, Jan 29 ... ; at least 2 days away from Jan 20 -> Jan 29
        assertEquals(ZonedDateTime.of(2027, 1, 29, 18, 0, 0, 0, CHICAGO).toInstant(), first);
    }

    @Test
    void firstCloseBeforeTheAnchorWalksBackwards() {
        Calendar c = calendar(Duration.ofDays(14), Duration.ofDays(7));
        Instant now = ZonedDateTime.of(2026, 12, 11, 10, 0, 0, 0, CHICAGO).toInstant();
        Instant first = c.firstClose(now);
        assertTrue(!first.isBefore(now.plus(Duration.ofDays(2))));
        assertTrue(first.isBefore(now.plus(Duration.ofDays(16))));
        assertEquals(18, first.atZone(CHICAGO).getHour());
    }

    @Test
    void windowsThatPassedWhileOffAreSkipped() {
        Calendar c = calendar(Duration.ofDays(14), Duration.ofDays(7));
        Instant lastClose = ZonedDateTime.of(2027, 1, 1, 18, 0, 0, 0, CHICAGO).toInstant();
        Instant now = ZonedDateTime.of(2027, 2, 3, 12, 0, 0, 0, CHICAGO).toInstant();
        // Jan 15 and Jan 29 closed while off; Feb 12 is next
        Instant upcoming = c.upcomingClose(lastClose, now);
        assertEquals(ZonedDateTime.of(2027, 2, 12, 18, 0, 0, 0, CHICAGO).toInstant(), upcoming);
        assertEquals(ZonedDateTime.of(2027, 2, 5, 18, 0, 0, 0, CHICAGO).toInstant(), c.openFor(upcoming));
    }

    @Test
    void anElectionEndedEarlyKeepsTheCalendarOnTheGrid() {
        Calendar c = calendar(Duration.ofDays(14), Duration.ofDays(7));
        // the Jan 29 election was ended by hand on Jan 24 at 15:37
        Instant endedEarly = ZonedDateTime.of(2027, 1, 24, 15, 37, 0, 0, CHICAGO).toInstant();
        Instant next = c.upcomingClose(endedEarly, endedEarly);
        assertEquals(ZonedDateTime.of(2027, 2, 12, 18, 0, 0, 0, CHICAGO).toInstant(), next);
    }

    @Test
    void aShortElectionStartedByHandIsFollowedByTheGrid() {
        Calendar c = calendar(Duration.ofDays(14), Duration.ofDays(7));
        Instant manualClose = ZonedDateTime.of(2027, 1, 20, 10, 10, 0, 0, CHICAGO).toInstant();
        Instant next = c.upcomingClose(manualClose, manualClose);
        assertEquals(ZonedDateTime.of(2027, 1, 29, 18, 0, 0, 0, CHICAGO).toInstant(), next);
    }

    @Test
    void anOldAnchorWithAShortCycleStillFindsTheGrid() {
        Calendar c = new Calendar(CHICAGO, LocalDateTime.parse("2020-01-01T18:00"), Duration.ofMinutes(30),
                Duration.ofMinutes(10), Duration.ofMinutes(1));
        Instant now = Instant.parse("2027-06-01T12:07:00Z");
        Instant next = c.upcomingClose(now.minusSeconds(60), now);
        assertEquals(Instant.parse("2027-06-01T12:30:00Z"), next);
    }

    @Test
    void votingNeverLongerThanTheCycle() {
        Calendar c = calendar(Duration.ofDays(5), Duration.ofDays(9));
        assertEquals(Duration.ofDays(5), c.electionLength());
    }

    @Test
    void subDayCyclesStepByDuration() {
        Calendar c = new Calendar(CHICAGO, LocalDateTime.parse("2027-01-01T18:00"), Duration.ofHours(6),
                Duration.ofHours(2), Duration.ofMinutes(10));
        Instant close = Instant.parse("2027-01-01T00:00:00Z");
        assertEquals(Duration.ofHours(6), Duration.between(close, c.nextClose(close)));
    }
}
