package com.mystipixel.royalmayors.api.event;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** A new term started, by election or by an admin. Perks have already been swapped when this fires. */
public final class MayorChangeEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();
    private final String mayor;
    private final String minister;
    private final List<String> perks;
    private final String source;

    public MayorChangeEvent(String mayor, String minister, List<String> perks, String source) {
        this.mayor = mayor;
        this.minister = minister;
        this.perks = List.copyOf(perks);
        this.source = source;
    }

    public @Nullable String getMayor() {
        return mayor;
    }

    public @Nullable String getMinister() {
        return minister;
    }

    /** Every active perk id, the minister's included. */
    public List<String> getPerks() {
        return perks;
    }

    /** election, random, admin, or none when the office is empty. */
    public String getSource() {
        return source;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
