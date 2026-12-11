package com.mystipixel.royalmayors.storage;

/** One stored election. {@code status} is open, tallied, skipped (never ran) or extended (low turnout). */
public record ElectionRow(long id, int number, long opensAt, long closesAt, String status, long seed,
                          String winner, String minister, int total) {

    public static final String OPEN = "open";
    public static final String TALLIED = "tallied";
    public static final String SKIPPED = "skipped";
    public static final String EXTENDED = "extended";

    public boolean open() {
        return OPEN.equals(status);
    }
}
