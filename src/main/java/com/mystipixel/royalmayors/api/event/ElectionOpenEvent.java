package com.mystipixel.royalmayors.api.event;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** An election opened. Fires on every server that sees it, once per server. */
public final class ElectionOpenEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();
    private final int number;
    private final List<String> candidates;
    private final long closesAt;

    public ElectionOpenEvent(int number, List<String> candidates, long closesAt) {
        this.number = number;
        this.candidates = List.copyOf(candidates);
        this.closesAt = closesAt;
    }

    public int getNumber() {
        return number;
    }

    public List<String> getCandidates() {
        return candidates;
    }

    public long getClosesAt() {
        return closesAt;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
