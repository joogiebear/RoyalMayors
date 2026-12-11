package com.mystipixel.royalmayors.election;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * Election timing on the configured zone's wall clock. Whole-day lengths step by calendar days, so a
 * daylight saving change never moves the closing hour. Stored election rows are the truth: this class only
 * says when the next election that has no row yet should run.
 */
public final class Calendar {

    private final ZoneId zone;
    private final LocalDateTime anchor;
    private final Duration cycle;
    private final Duration electionLength;
    private final Duration firstElectionMin;

    public Calendar(ZoneId zone, LocalDateTime anchor, Duration cycle, Duration electionLength, Duration firstElectionMin) {
        this.zone = zone;
        this.anchor = anchor;
        this.cycle = cycle;
        // voting can never be longer than the cycle, or two elections would overlap
        this.electionLength = electionLength.compareTo(cycle) > 0 ? cycle : electionLength;
        this.firstElectionMin = firstElectionMin;
    }

    public ZoneId zone() {
        return zone;
    }

    public Duration cycle() {
        return cycle;
    }

    public Duration electionLength() {
        return electionLength;
    }

    /** One cycle after {@code close}, on the wall clock. */
    public Instant nextClose(Instant close) {
        return step(close.atZone(zone), 1).toInstant();
    }

    /** When the election that closes at {@code close} opens. */
    public Instant openFor(Instant close) {
        return minus(close.atZone(zone), electionLength).toInstant();
    }

    /**
     * Close time of the election after one that closed at {@code previousClose}. Cycles whose voting window
     * passed entirely before {@code now} are skipped: nobody could vote in them, so the sitting term just
     * runs on until the next window.
     */
    public Instant upcomingClose(Instant previousClose, Instant now) {
        ZonedDateTime close = step(previousClose.atZone(zone), 1);
        int guard = 0;
        while (!close.toInstant().isAfter(now) && guard++ < 100_000) {
            close = step(close, 1);
        }
        return close.toInstant();
    }

    /**
     * Close time for the very first election, when no election has ever run: the first anchor-grid
     * boundary at least the configured minimum away, so the calendar lines up with the anchor from then on.
     */
    public Instant firstClose(Instant now) {
        Instant earliest = now.plus(firstElectionMin);
        ZonedDateTime close = anchor.atZone(zone);
        int guard = 0;
        while (close.toInstant().isAfter(earliest) && guard++ < 100_000) {
            close = step(close, -1);
        }
        while (close.toInstant().isBefore(earliest) && guard++ < 200_000) {
            close = step(close, 1);
        }
        return close.toInstant();
    }

    private ZonedDateTime step(ZonedDateTime time, int direction) {
        if (wholeDays(cycle)) {
            return time.plusDays(direction * cycle.toDays());
        }
        return direction > 0 ? time.plus(cycle) : time.minus(cycle);
    }

    private static ZonedDateTime minus(ZonedDateTime time, Duration length) {
        if (wholeDays(length)) {
            return time.minusDays(length.toDays());
        }
        return time.minus(length);
    }

    private static boolean wholeDays(Duration duration) {
        return duration.toSeconds() % 86400 == 0;
    }
}
