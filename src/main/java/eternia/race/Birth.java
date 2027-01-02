package eternia.race;

import eternia.artisans.PlayerPoints;
import net.minecraft.server.level.ServerPlayer;

/**
 * What a human is born as (GOD/Noxys, 26 Dec 2026). Elves are "humans born with absurd amounts of mana compared to
 * physical points", halflings "being the opposite": almost no mana and all body. Nobody picks either; a d100 leaning
 * decides, and a White Room reroll rolls it again. Both are still humankind: they keep the Wish and the double mastery.
 * Since 2 Jan 2027 there are more births than these, all of them in {@link HumanKind}; this class is how they are given.
 *
 * PROVISIONAL BALANCE: all numbers but the odds are first playtest values.
 */
public final class Birth {
    private Birth() {}
    public static final String ELF = "elf", HALFLING = "halfling";
    /** Journal keys: what they were born as (never lost by turning), and the roll that waits in the White Room. */
    public static final String AS = "bornAs";
    static final String LEANING = "leaning";
    /** The roll that waits in the White Room: one of {@link HumanKind}. */
    static final String OFFER = "humanOffer";

    public static boolean humankind(String race) { return HumanKind.of(race) != null; }
    /** Out of 100, 1 is all body and 100 all mana: a halfling or an elf is at an end, everybody else between them. */
    private static int leaning(String birth, net.minecraft.util.RandomSource r) { return birth.equals(HALFLING) ? 1 + r.nextInt(12) : birth.equals(ELF) ? 89 + r.nextInt(12) : 13 + r.nextInt(76); }
    /** Which training comes easier: 0 physical, 1 balanced, 2 Magika. */
    static int aptitude(int leaning) { return leaning <= 38 ? 0 : leaning <= 62 ? 1 : 2; }

    /** How much of a human's mana and stamina this birth holds. */
    public static double mana(String birth) { var k = HumanKind.of(birth); return k == null ? 1 : k.mana; }
    public static double stamina(String birth) { var k = HumanKind.of(birth); return k == null ? 1 : k.stamina; }

    public static String name(String race) { var k = HumanKind.of(race); return k == null ? race : k.named(); }
    public static String title(String race) { var k = HumanKind.of(race); return k == null || k == HumanKind.HUMAN ? "Humankind" : k.title(); }
    /** What sets them apart, for {@link eternia.text.Emphasis}. */
    public static String traits(String race) { var k = HumanKind.of(race); return k == null ? "" : k.traits(); }

    /** What this soul would be if it chose Humankind, rolled once and kept until a reroll. */
    public static String offered(ServerPlayer p) {
        var j = PlayerPoints.journal(p);
        if (!humankind(j.getStringOr(OFFER, ""))) reroll(p);
        return j.getStringOr(OFFER, "human");
    }
    public static void reroll(ServerPlayer p) { offer(p, Births.roll("human", p.getRandom())); }
    /** Lets this be what choosing Humankind makes of them. */
    public static void offer(ServerPlayer p, String birth) {
        var j = PlayerPoints.journal(p);
        j.putString(OFFER, birth);
        j.putInt(LEANING, leaning(birth, p.getRandom()));
        PlayerPoints.save(p);
    }

    /** Seals a birth into a new human. */
    public static void give(ServerPlayer p, String birth) {
        PlayerPoints.journal(p).putInt("aptitude", aptitude(PlayerPoints.journal(p).getIntOr(LEANING, 50)));
        set(p, birth);
        PlayerPoints.fill(p);
    }
    /** Whether they were born to humankind, whatever they are now. */
    static boolean born(ServerPlayer p) { return humankind(Physiology.race(p)) || humankind(PlayerPoints.journal(p).getStringOr(AS, "")); }
    /** Makes a living human, elf or halfling of them, with no dragon in their blood. */
    public static void set(ServerPlayer p, String birth) {
        var j = PlayerPoints.journal(p);
        j.putString(AS, birth);
        j.putString("race", birth);
        DragonBlood.clear(j);
        Vampire.clear(j);
        body(p, birth);
    }
    private static void body(ServerPlayer p, String birth) {
        PlayerPoints.save(p);
        Physiology.passives(p, birth);
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
        RaceLook.update(p, birth);
    }

    /**
     * Rolls the birth again for God Coins (GOD/Noxys, 27 Dec 2026: "a race reroll option"), at the same odds as a new
     * soul. A living human, elf or halfling becomes the result at once and keeps everything else, dragon blood included.
     * Someone still in the White Room only changes what choosing Humankind would make them. Returns the new birth.
     */
    public static String again(ServerPlayer p, boolean made) {
        reroll(p);
        String birth = offered(p);
        if (made) {
            var j = PlayerPoints.journal(p);
            j.putInt("aptitude", aptitude(j.getIntOr(LEANING, 50)));
            j.putString(AS, birth);
            j.putString("race", birth);
            body(p, birth);
        }
        return birth;
    }
    /** The odds in words, for the reroll page. */
    public static String odds() { return Births.odds("human"); }
    /** What they were born as; characters from before this existed are human. */
    public static String as(ServerPlayer p) { String b = PlayerPoints.journal(p).getStringOr(AS, ""); return humankind(b) ? b : "human"; }

    /** An elf draws mana in all the time: 2% a second. */
    static void elfTick(ServerPlayer p) {
        if (p.tickCount % 20 != 0) return;
        PlayerPoints.restoreMana(p, Math.max(1, PlayerPoints.manaMax(p) / 50));
        var v = eternia.power.Vitals.of(p);
        v.setMana(v.mana() + v.maxMana() * .02);
    }

    public static String test(ServerPlayer p) {
        var j = PlayerPoints.journal(p);
        String race = j.getStringOr("race", ""), birth = j.getStringOr(AS, "");
        int leaning = j.getIntOr(LEANING, 0);
        String offer = j.getStringOr(OFFER, ""); var odds = Births.chances("human");
        try {
            set(p, "human"); int mana = PlayerPoints.manaMax(p), stamina = PlayerPoints.staminaMax(p); float health = p.getMaxHealth(), height = p.getScale();
            set(p, ELF); int elfMana = PlayerPoints.manaMax(p), elfStamina = PlayerPoints.staminaMax(p); float elfHealth = p.getMaxHealth();
            boolean seen = p.getData(RaceLook.TYPE).equals(ELF);
            set(p, HALFLING); int smallMana = PlayerPoints.manaMax(p), smallStamina = PlayerPoints.staminaMax(p); float smallHealth = p.getMaxHealth(), smallHeight = p.getScale();
            boolean ok = odds.get(ELF) == 12 && odds.get(HALFLING) == 12 && odds.get("human") == 40 && odds.size() == HumanKind.values().length && seen && mana > 0 && elfMana == mana * 4 && elfStamina < stamina && elfHealth == health - 4
                && smallMana <= Math.max(1, mana / 10) && smallStamina == stamina * 2 && smallHealth == health + 6 && smallHeight < height && eternia.progress.Mastery.human(p);
            offer(p, ELF); ok &= offered(p).equals(ELF) && aptitude(j.getIntOr(LEANING, 0)) == 2; offer(p, HALFLING); ok &= offered(p).equals(HALFLING) && aptitude(j.getIntOr(LEANING, 0)) == 0;
            return "births " + (ok ? "OK" : "FAILED") + ": mana human " + mana + ", elf " + elfMana + ", halfling " + smallMana + "; stamina " + stamina + ", " + elfStamina + ", " + smallStamina
                + "; health " + health + ", " + elfHealth + ", " + smallHealth + "; height " + height + ", " + smallHeight;
        } finally {
            j.putString("race", race); j.putString(AS, birth); j.putInt(LEANING, leaning); j.putString(OFFER, offer); PlayerPoints.save(p);
            Physiology.passives(p, race); RaceLook.update(p, race); p.setHealth(p.getMaxHealth());
        }
    }
}
