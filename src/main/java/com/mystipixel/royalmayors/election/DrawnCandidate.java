package com.mystipixel.royalmayors.election;

import java.util.List;

/** One slot on a ballot: who, the perks they run on, and their minister perk (null for specials). */
public record DrawnCandidate(String candidateId, List<String> perks, String ministerPerk, int slot, boolean special) {

    public DrawnCandidate {
        perks = List.copyOf(perks);
    }
}
