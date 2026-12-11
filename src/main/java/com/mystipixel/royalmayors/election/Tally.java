package com.mystipixel.royalmayors.election;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Counts one election. Most ballots wins; a tie goes to the earlier ballot slot. The runner-up becomes
 * minister unless either of the top two is a special, or the runner-up got no ballots at all.
 */
public final class Tally {

    public enum Outcome {
        ELECTED,
        LOW_TURNOUT_RANDOM,
        LOW_TURNOUT_EXTEND
    }

    public record Result(Outcome outcome, DrawnCandidate mayor, DrawnCandidate minister, int totalBallots) {
    }

    private Tally() {
    }

    public static Result count(List<DrawnCandidate> candidates, Map<String, Integer> ballots, int minBallots,
                               boolean randomOnLowTurnout, Random random) {
        int total = 0;
        for (DrawnCandidate candidate : candidates) {
            total += ballots.getOrDefault(candidate.candidateId(), 0);
        }
        if (candidates.isEmpty()) {
            return new Result(Outcome.LOW_TURNOUT_EXTEND, null, null, total);
        }
        if (total < Math.max(1, minBallots)) {
            if (!randomOnLowTurnout) {
                return new Result(Outcome.LOW_TURNOUT_EXTEND, null, null, total);
            }
            DrawnCandidate pick = candidates.get(random.nextInt(candidates.size()));
            return new Result(Outcome.LOW_TURNOUT_RANDOM, pick, null, total);
        }
        List<DrawnCandidate> ranked = new ArrayList<>(candidates);
        ranked.sort(Comparator
                .comparingInt((DrawnCandidate c) -> ballots.getOrDefault(c.candidateId(), 0)).reversed()
                .thenComparingInt(DrawnCandidate::slot));
        DrawnCandidate mayor = ranked.get(0);
        DrawnCandidate minister = null;
        if (ranked.size() > 1) {
            DrawnCandidate second = ranked.get(1);
            if (!mayor.special() && !second.special() && second.ministerPerk() != null
                    && ballots.getOrDefault(second.candidateId(), 0) > 0) {
                minister = second;
            }
        }
        return new Result(Outcome.ELECTED, mayor, minister, total);
    }
}
