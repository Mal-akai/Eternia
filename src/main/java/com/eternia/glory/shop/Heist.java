package com.eternia.glory.shop;

/** A robbery that is still going: the bet, its kind of coin, and how many grabs have worked. Saved, so nothing is lost by logging out. */
public record Heist(boolean divine, long stake, int done) {
    static final Heist NONE = new Heist(false, 0, 0);
    boolean on() { return stake > 0; }
    long pot() { return done == 0 ? stake : stake * Gamble.POT[done - 1]; }
}
