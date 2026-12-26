package eternia.mimic;

/** The Earworm's tune: eight notes, sung over and over. Written for Eternia. */
final class Tune {
    private Tune() {}
    /** Semitones above the note block's lowest note; -1 is a rest. */
    static final int[] NOTES = {6, 9, 13, 12, 9, -1, 11, 8};
    static float pitch(int i) { return (float) Math.pow(2, (NOTES[i % NOTES.length] - 12) / 12.0); }
}
