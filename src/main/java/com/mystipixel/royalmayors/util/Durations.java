package com.mystipixel.royalmayors.util;

import java.time.Duration;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Parses lengths like {@code 14d}, {@code 3d12h}, {@code 90m} or {@code 45s}. */
public final class Durations {

    private static final Pattern PART = Pattern.compile("(\\d+)\\s*([dhms])");

    private Durations() {
    }

    /** The parsed length, or {@code fallback} when the text is empty, malformed or not positive. */
    public static Duration parse(String text, Duration fallback) {
        if (text == null || text.isBlank()) {
            return fallback;
        }
        String clean = text.trim().toLowerCase(Locale.ROOT).replace(" ", "");
        Matcher matcher = PART.matcher(clean);
        Duration total = Duration.ZERO;
        int end = 0;
        while (matcher.find()) {
            if (matcher.start() != end) {
                return fallback;
            }
            end = matcher.end();
            long amount = Long.parseLong(matcher.group(1));
            total = switch (matcher.group(2)) {
                case "d" -> total.plusDays(amount);
                case "h" -> total.plusHours(amount);
                case "m" -> total.plusMinutes(amount);
                default -> total.plusSeconds(amount);
            };
        }
        if (end != clean.length() || total.isZero() || total.isNegative()) {
            return fallback;
        }
        return total;
    }

    /** Like {@link #parse}, but {@code 0} (or {@code 0s}, {@code 0d}...) means "off" and gives zero. */
    public static Duration parseOrZero(String text, Duration fallback) {
        if (text != null && text.trim().matches("0+\\s*[dhms]?")) {
            return Duration.ZERO;
        }
        return parse(text, fallback);
    }

    /** Short human text: {@code 3d 4h}, {@code 2h 5m}, {@code 40s}. */
    public static String format(Duration duration) {
        long seconds = Math.max(0, duration.getSeconds());
        long days = seconds / 86400;
        long hours = (seconds % 86400) / 3600;
        long minutes = (seconds % 3600) / 60;
        long secs = seconds % 60;
        if (days > 0) {
            return days + "d " + hours + "h";
        }
        if (hours > 0) {
            return hours + "h " + minutes + "m";
        }
        if (minutes > 0) {
            return minutes + "m " + secs + "s";
        }
        return secs + "s";
    }
}
