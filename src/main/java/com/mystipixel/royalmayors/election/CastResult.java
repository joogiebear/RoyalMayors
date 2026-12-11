package com.mystipixel.royalmayors.election;

/** Outcome of one attempt to cast or change a ballot. */
public enum CastResult {
    NEW,
    CHANGED,
    SAME,
    CLOSED,
    NOT_CANDIDATE,
    LOCKED,
    TOO_NEW,
    ADDRESS_LIMIT,
    ERROR;

    public boolean accepted() {
        return this == NEW || this == CHANGED;
    }
}
