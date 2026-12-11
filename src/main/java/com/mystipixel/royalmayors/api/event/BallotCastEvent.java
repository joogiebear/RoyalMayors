package com.mystipixel.royalmayors.api.event;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;

/** A player is about to cast or change a ballot. Cancel it to refuse the ballot. */
public final class BallotCastEvent extends PlayerEvent implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();
    private final String candidate;
    private final String previous;
    private boolean cancelled;

    public BallotCastEvent(Player player, String candidate, String previous) {
        super(player);
        this.candidate = candidate;
        this.previous = previous;
    }

    public String getCandidate() {
        return candidate;
    }

    /** The candidate the player chose before, or null for a first ballot. */
    public String getPrevious() {
        return previous;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancel) {
        this.cancelled = cancel;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
