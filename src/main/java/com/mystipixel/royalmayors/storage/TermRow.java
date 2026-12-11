package com.mystipixel.royalmayors.storage;

import java.util.List;

/** One term in office. {@code source} is election, random (low turnout) or admin. */
public record TermRow(long id, Long electionId, String mayor, String minister, List<String> perks,
                      String ministerPerk, long startedAt, String source) {

    public TermRow {
        perks = List.copyOf(perks);
    }
}
