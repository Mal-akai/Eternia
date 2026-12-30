package eternia.dragonkind;
/** The numbers behind the wing powers, in one place. */
final class WingBalance {
    // Light: every HEAL_EVERY ticks, friends within HEAL_RANGE blocks get HEAL_FLAT health plus a share of their maximum.
    static final int HEAL_RANGE=40,HEAL_EVERY=40;
    static final float HEAL_FLAT=1,HEAL_SHARE=.02f;
    // Psychic: twice a second, foes in range are pushed and slowed; once a second they are hurt for a share of the wing power.
    static final int FIELD_RANGE=50,SHOT_RANGE=60,FIELD_FOES=48,FIELD_SHOTS=32;
    static final float FIELD_DAMAGE=.08f;
    static final double FIELD_PUSH=.7,FIELD_LIFT=.14;
    /** How many creatures at most get a visible mark each time. */
    static final int MARKS=12;

    static float taken(String affinity){
        return switch(affinity){case "earth"->.15f;case "glacial"->.25f;default->.5f;};
    }
    /** The wearer's blow, strength and soul included, and a little more. */
    static float power(double attack){
        return (float)(10+1.5*attack);
    }
}
