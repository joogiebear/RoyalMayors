package com.mystipixel.royalmayors.hooks;

import com.mystipixel.royalmayors.MayorController;
import com.mystipixel.royalmayors.RoyalMayorsPlugin;
import com.mystipixel.royalmayors.election.DrawnCandidate;
import com.mystipixel.royalmayors.election.Office;
import com.mystipixel.royalmayors.election.Snapshot;
import com.mystipixel.royalmayors.util.Durations;
import org.bukkit.OfflinePlayer;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Every {@code %royalmayors_<id>%} placeholder. Shared by the eco registration and the PlaceholderAPI
 * expansion. Reads only the in-memory snapshot, so it is cheap to call from scoreboards.
 */
public final class Placeholders {

    public static final List<String> IDS;

    static {
        List<String> ids = new ArrayList<>(List.of("mayor", "mayor_id", "minister", "minister_id", "phase",
                "time_left", "election_number", "ballots", "voted", "choice", "perk_count"));
        for (int i = 1; i <= 8; i++) {
            ids.add("perk_" + i);
        }
        for (int i = 1; i <= 9; i++) {
            ids.add("candidate_" + i);
            ids.add("candidate_" + i + "_id");
            ids.add("candidate_" + i + "_percent");
        }
        IDS = List.copyOf(ids);
    }

    private final RoyalMayorsPlugin plugin;

    public Placeholders(RoyalMayorsPlugin plugin) {
        this.plugin = plugin;
    }

    public String resolve(OfflinePlayer player, String id) {
        MayorController controller = plugin.controller();
        if (controller == null) {
            return "";
        }
        Snapshot snap = controller.snapshot();
        Office office = Office.current();
        switch (id) {
            case "mayor":
                return office.mayor() == null ? plugin.messages().raw("none") : controller.name(office.mayor());
            case "mayor_id":
                return office.mayor() == null ? "" : office.mayor();
            case "minister":
                return office.minister() == null ? plugin.messages().raw("none") : controller.name(office.minister());
            case "minister_id":
                return office.minister() == null ? "" : office.minister();
            case "phase":
                return plugin.messages().raw(snap.electionOpen() ? "phase-election" : "phase-term");
            case "time_left":
                if (snap.electionOpen()) {
                    return Durations.format(Duration.ofMillis(snap.election().closesAt() - snap.now()));
                }
                return snap.nextOpensAt() > 0
                        ? Durations.format(Duration.ofMillis(Math.max(0, snap.nextOpensAt() - snap.now())))
                        : "";
            case "election_number":
                return snap.election() == null ? "0" : Integer.toString(snap.election().number());
            case "ballots":
                return snap.totalBallots() < plugin.settings().hideResultsBelow ? plugin.messages().raw("results-hidden")
                        : Integer.toString(snap.totalBallots());
            case "voted":
                return Boolean.toString(player != null && controller.myBallot(player.getUniqueId()) != null);
            case "choice": {
                String mine = player == null ? null : controller.myBallot(player.getUniqueId());
                return mine == null ? "" : controller.name(mine);
            }
            case "perk_count":
                return Integer.toString(office.allPerks().size());
            default:
                break;
        }
        if (id.startsWith("perk_")) {
            int n = number(id.substring(5));
            List<String> perks = new ArrayList<>(office.allPerks());
            return n >= 1 && n <= perks.size() ? controller.perkName(perks.get(n - 1)) : "";
        }
        if (id.startsWith("candidate_")) {
            String rest = id.substring(10);
            String suffix = "";
            int underscore = rest.indexOf('_');
            if (underscore > 0) {
                suffix = rest.substring(underscore + 1);
                rest = rest.substring(0, underscore);
            }
            int n = number(rest);
            List<DrawnCandidate> list = snap.electionOpen() ? snap.candidates() : List.of();
            if (n < 1 || n > list.size()) {
                return "";
            }
            DrawnCandidate d = list.get(n - 1);
            return switch (suffix) {
                case "id" -> d.candidateId();
                case "percent" -> controller.share(snap, d.candidateId());
                default -> controller.name(d.candidateId());
            };
        }
        return null;
    }

    private static int number(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
