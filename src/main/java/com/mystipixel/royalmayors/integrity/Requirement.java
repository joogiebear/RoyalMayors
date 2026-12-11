package com.mystipixel.royalmayors.integrity;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A ballot requirement such as {@code %ecoskills_total_level% >= 25}. The left side is resolved with the
 * player's placeholders, then compared as a number (or as text for {@code ==} and {@code !=}).
 */
public record Requirement(String left, String op, String right, String raw) {

    private static final Pattern FORM = Pattern.compile("^(.+?)\\s*(>=|<=|==|!=|>|<)\\s*(.+)$");

    public static Requirement parse(String raw) {
        Matcher m = FORM.matcher(raw.trim());
        if (!m.matches()) {
            return null;
        }
        return new Requirement(m.group(1).trim(), m.group(2), m.group(3).trim(), raw.trim());
    }

    /** Whether the resolved left and right sides satisfy the operator. Unparseable numbers fail. */
    public boolean test(String resolvedLeft, String resolvedRight) {
        Double a = number(resolvedLeft);
        Double b = number(resolvedRight);
        if (a == null || b == null) {
            String l = resolvedLeft.trim().toLowerCase(Locale.ROOT);
            String r = resolvedRight.trim().toLowerCase(Locale.ROOT);
            return switch (op) {
                case "==" -> l.equals(r);
                case "!=" -> !l.equals(r);
                default -> false;
            };
        }
        return switch (op) {
            case ">=" -> a >= b;
            case "<=" -> a <= b;
            case ">" -> a > b;
            case "<" -> a < b;
            case "==" -> a.doubleValue() == b.doubleValue();
            default -> a.doubleValue() != b.doubleValue();
        };
    }

    private static Double number(String text) {
        try {
            return Double.parseDouble(text.trim().replace(",", ""));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
