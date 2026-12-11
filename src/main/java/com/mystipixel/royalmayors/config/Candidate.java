package com.mystipixel.royalmayors.config;

import org.bukkit.configuration.ConfigurationSection;

import java.util.List;
import java.util.Locale;

/** One candidate file, {@code candidates/<id>.yml}. */
public record Candidate(
        String id,
        String name,
        String skin,
        Type type,
        List<String> description,
        List<String> perks,
        int startingPerks,
        boolean allPerks,
        List<String> requiresPlugins,
        int weight
) {

    public enum Type {
        REGULAR,
        SPECIAL
    }

    public boolean special() {
        return type == Type.SPECIAL;
    }

    public static Candidate read(String id, ConfigurationSection section) {
        Type type = "special".equals(section.getString("type", "regular").toLowerCase(Locale.ROOT))
                ? Type.SPECIAL
                : Type.REGULAR;
        return new Candidate(
                id,
                section.getString("name", id),
                section.getString("skin", ""),
                type,
                section.getStringList("description"),
                section.getStringList("perks"),
                Math.max(1, section.getInt("starting-perks", 1)),
                section.getBoolean("all-perks", type == Type.SPECIAL),
                section.getStringList("requires-plugins"),
                Math.max(1, section.getInt("weight", 10))
        );
    }
}
