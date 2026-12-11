package com.mystipixel.royalmayors.election;

import java.util.List;

/** The perks a candidate has built up between elections, and whether they gained one last time. */
public record CandidateState(String candidateId, List<String> heldPerks, boolean gainedLastTime) {

    public CandidateState {
        heldPerks = List.copyOf(heldPerks);
    }
}
