package com.mystipixel.royalmayors.hooks;

import com.mystipixel.royalmayors.RoyalMayorsPlugin;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;

/** PlaceholderAPI front end for {@code %royalmayors_<id>%}; see {@link Placeholders}. */
public final class MayorsExpansion extends PlaceholderExpansion {

    private final RoyalMayorsPlugin plugin;
    private final Placeholders placeholders;

    public MayorsExpansion(RoyalMayorsPlugin plugin, Placeholders placeholders) {
        this.plugin = plugin;
        this.placeholders = placeholders;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "royalmayors";
    }

    @Override
    public @NotNull String getAuthor() {
        return "joogiebear";
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        String value = placeholders.resolve(player, params);
        // names come from configs with & codes; PlaceholderAPI callers expect finished colours
        return value == null ? null : com.mystipixel.royalmayors.util.Messages.color(value);
    }
}
