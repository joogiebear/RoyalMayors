package com.mystipixel.royalmayors.config;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Predicate;
import java.util.logging.Logger;

/**
 * Candidates and perks loaded from their folders. A file that fails to parse keeps its last good version
 * (when there is one), so a typo during a term never switches a perk off. Files starting with {@code _}
 * are examples and are skipped.
 */
public final class Content {

    private final Logger logger;
    // swapped on the main thread at reload, read on the database thread
    private volatile Map<String, Perk> perks = Map.of();
    private volatile Map<String, Candidate> candidates = Map.of();

    public Content(Logger logger) {
        this.logger = logger;
    }

    public void load(File dataFolder, Predicate<String> pluginPresent) {
        this.perks = loadFolder(new File(dataFolder, "perks"), perks, Perk::read);
        this.candidates = loadFolder(new File(dataFolder, "candidates"), candidates, Candidate::read);

        for (Candidate candidate : candidates.values()) {
            for (String perk : candidate.perks()) {
                if (!perks.containsKey(perk)) {
                    logger.warning("Candidate " + candidate.id() + " lists perk '" + perk
                            + "', but perks/" + perk + ".yml does not exist. That perk is skipped.");
                }
            }
            if (!available(candidate.requiresPlugins(), pluginPresent)) {
                logger.info("Candidate " + candidate.id() + " is off the ballot: needs " + candidate.requiresPlugins());
            }
        }
    }

    private <T> Map<String, T> loadFolder(File folder, Map<String, T> previous,
                                          BiFunction<String, YamlConfiguration, T> reader) {
        Map<String, T> out = new LinkedHashMap<>();
        File[] files = folder.listFiles((dir, name) -> name.endsWith(".yml") && !name.startsWith("_"));
        if (files == null) {
            return out;
        }
        java.util.Arrays.sort(files);
        for (File file : files) {
            String id = file.getName().substring(0, file.getName().length() - 4).toLowerCase(Locale.ROOT);
            YamlConfiguration yaml = new YamlConfiguration();
            try {
                yaml.load(file);
                out.put(id, reader.apply(id, yaml));
            } catch (IOException | InvalidConfigurationException | RuntimeException e) {
                T old = previous.get(id);
                if (old != null) {
                    out.put(id, old);
                    logger.severe(folder.getName() + "/" + file.getName() + " has an error, keeping the last good version: "
                            + e.getMessage());
                } else {
                    logger.severe(folder.getName() + "/" + file.getName() + " has an error and was skipped: " + e.getMessage());
                }
            }
        }
        return out;
    }

    public static boolean available(List<String> plugins, Predicate<String> pluginPresent) {
        for (String plugin : plugins) {
            if (!pluginPresent.test(plugin)) {
                return false;
            }
        }
        return true;
    }

    public Map<String, Perk> perks() {
        return Collections.unmodifiableMap(perks);
    }

    public Map<String, Candidate> candidates() {
        return Collections.unmodifiableMap(candidates);
    }

    public Perk perk(String id) {
        return id == null ? null : perks.get(id);
    }

    public Candidate candidate(String id) {
        return id == null ? null : candidates.get(id);
    }
}
