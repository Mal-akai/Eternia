package eternia.life;

/**
 * Ways energy can be taken from a soul at death. One shared policy table, so every creature, ability and
 * weapon uses the same rules instead of inventing its own.
 *
 * Canon: an ordinary kill yields only a portion; dragons' Soul Devouring consumes body and soul to maximise
 * energy gained but never destroys the soul's identity (it still goes to Gaia's artificial sun); most
 * creatures cannot touch souls at all.
 *
 * PROVISIONAL BALANCE: the efficiencies are placeholders; the exact percentages are an open canon question.
 */
public enum Extraction {
    /** Automatic Tao gained from an ordinary kill (gameplay convenience for humans meditating over kills). */
    ORDINARY_KILL(0.35, true),
    /** Dragon Soul Devouring: much higher yield; the anti-farm ledger still applies to stop farming. */
    SOUL_DEVOURING(0.85, true);

    public final double efficiency;
    public final boolean antiFarm;

    Extraction(double efficiency, boolean antiFarm) { this.efficiency = efficiency; this.antiFarm = antiFarm; }
}
