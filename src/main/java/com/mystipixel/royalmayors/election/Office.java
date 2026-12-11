package com.mystipixel.royalmayors.election;

import java.util.List;
import java.util.Set;

/**
 * Who is in office right now and which perks are on, as the perk layer and the libreforge conditions see
 * it. Replaced as a whole on the main thread whenever the term changes.
 */
public record Office(String mayor, String minister, List<String> mayorPerks, String ministerPerk, String source) {

    public static final Office EMPTY = new Office(null, null, List.of(), null, "none");

    private static volatile Office current = EMPTY;
    private static volatile boolean electionOpen;

    public Office {
        mayorPerks = List.copyOf(mayorPerks);
    }

    public static Office current() {
        return current;
    }

    public static void set(Office office) {
        current = office == null ? EMPTY : office;
    }

    public static boolean electionOpen() {
        return electionOpen;
    }

    public static void setElectionOpen(boolean open) {
        electionOpen = open;
    }

    /** The minister perk, unless the mayor already has it. */
    public String effectiveMinisterPerk() {
        return ministerPerk != null && !mayorPerks.contains(ministerPerk) ? ministerPerk : null;
    }

    public Set<String> allPerks() {
        java.util.LinkedHashSet<String> out = new java.util.LinkedHashSet<>(mayorPerks);
        if (effectiveMinisterPerk() != null) {
            out.add(ministerPerk);
        }
        return out;
    }
}
