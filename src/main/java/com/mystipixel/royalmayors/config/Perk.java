package com.mystipixel.royalmayors.config;

import org.bukkit.configuration.ConfigurationSection;

import java.util.List;

/**
 * One perk file, {@code perks/<id>.yml}. The effect blocks themselves are compiled by the perk layer from
 * {@link #section()}; this class only carries what the election core and the menus need.
 */
public record Perk(
        String id,
        String name,
        List<String> description,
        List<String> requiresPlugins,
        boolean minister,
        List<String> ministerDescription,
        ConfigurationSection section
) {

    public static Perk read(String id, ConfigurationSection section) {
        List<String> description = section.getStringList("description");
        List<String> ministerDescription = section.isList("minister-description")
                ? section.getStringList("minister-description")
                : description;
        return new Perk(
                id,
                section.getString("name", id),
                description,
                section.getStringList("requires-plugins"),
                section.getBoolean("minister", true),
                ministerDescription,
                section
        );
    }
}
