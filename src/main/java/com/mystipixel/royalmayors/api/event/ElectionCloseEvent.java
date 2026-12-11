package com.mystipixel.royalmayors.api.event;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** An election was counted. {@code winner} is null when the sitting term carries on. */
public final class ElectionCloseEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();
    private final int number;
    private final String winner;
    private final String minister;
    private final int ballots;

    public ElectionCloseEvent(int number, String winner, String minister, int ballots) {
        this.number = number;
        this.winner = winner;
        this.minister = minister;
        this.ballots = ballots;
    }

    public int getNumber() {
        return number;
    }

    public @Nullable String getWinner() {
        return winner;
    }

    public @Nullable String getMinister() {
        return minister;
    }

    public int getBallots() {
        return ballots;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
