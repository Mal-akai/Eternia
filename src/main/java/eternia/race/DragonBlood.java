package eternia.race;

import eternia.text.Voice;
import eternia.artisans.PlayerPoints;
import eternia.dragonkind.DragonHeart;
import eternia.dragonkind.TaoAffinity;
import eternia.evolution.Step;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;

/**
 * Humans who are slowly turning into dragons (GOD/Noxys, 26 Dec 2026): "eating a set amount of dragon hearts or eating a
 * certain tier of heart, the dragon's magic starts to take over and convert your body, which does give you dragon magic."
 * The first sign is that their mana explodes. Then come scales, a lizardfolk's body, and at last a half-dragon's.
 *
 * Hearts eaten set how far the change can go; the body follows over days of play. The kind eaten most becomes their
 * element. Where each body begins is data, see {@link Step}.
 *
 * PROVISIONAL BALANCE: all numbers are first playtest values.
 */
public final class DragonBlood {
    private DragonBlood() {}
    public static final String LIZARDFOLK = "lizardfolk";
    private static final String DRAGON = "dragon";
    /** Journal keys: hearts eaten, how much of that has turned them, hearts by kind, and the last kind eaten. */
    private static final String EATEN = "dragonHearts", TURNED = "dragonTurned", KINDS = "dragonKinds";
    static final String LAST = "dragonLast";
    /** Scales show after this many hearts. The whole change takes three Minecraft days of play. */
    static final double SCALES = 2.5, PER_SECOND = 8 / 3600.0;
    /** A finished change leaves this many times the mana. */
    static final double MANA = 4;
    static final List<String> SCALE_SKILLS = List.of("dragon_eye", "dragon_claw"), LIZARD_SKILLS = List.of("dragon_eye", "dragon_claw", "dragon_breath");

    static void register() {
        NeoForge.EVENT_BUS.addListener((LivingEntityUseItemEvent.Finish e) -> { if (e.getEntity() instanceof ServerPlayer p) ate(p, e.getItem()); });
    }

    private static int hearts(String from) { return Step.race(from, Step.When.HEARTS).orElseThrow().hearts(); }
    /** The hearts it takes to go all the way. */
    static int full() { return hearts(LIZARDFOLK); }
    /** Bodies the dragon's magic can still change. */
    private static boolean open(String race) { return Step.race(race, Step.When.HEARTS).isPresent(); }

    public static boolean hasMana(ServerPlayer p, String race) {
        return !Undeath.undead(race) && turned(PlayerPoints.journal(p)) > 0;
    }

    static double turned(CompoundTag j) { return j.getDoubleOr(TURNED, 0); }
    /** The mana surge: from nothing to {@link #MANA} times, growing all the way through. */
    public static double mana(CompoundTag j) { double t = turned(j); return t <= 0 ? 1 : 1 + (MANA - 1) * Math.min(1, t / full()); }
    static void clear(CompoundTag j) { for (String k : new String[] {EATEN, TURNED, KINDS, LAST}) j.remove(k); }

    /** What shows on this body: {@link DragonLook#SCALES}, {@link DragonLook#HIDE} or 0. Dead flesh hides it. */
    static int look(ServerPlayer p, String race) {
        if (race.equals(LIZARDFOLK)) return DragonLook.HIDE;
        return Birth.humankind(race) && turned(PlayerPoints.journal(p)) >= SCALES ? DragonLook.SCALES : 0;
    }

    /** The element of their dragon magic: the kind of heart eaten most, or else their Word's. */
    static TaoAffinity affinity(ServerPlayer p) {
        var j = PlayerPoints.journal(p);
        var kinds = j.getCompoundOrEmpty(KINDS);
        TaoAffinity best = TaoAffinity.find(j.getStringOr(LAST, ""));
        for (String k : kinds.keySet()) if (best == null || kinds.getIntOr(k, 0) > kinds.getIntOr(best.key(), 0)) best = TaoAffinity.find(k);
        return best == null ? TaoAffinity.of(p) : best;
    }

    // ---- eating ------------------------------------------------------------------------------------------------

    static void ate(ServerPlayer p, ItemStack what) {
        var kind = DragonHeart.of(what);
        if (kind == null) return;
        String race = Physiology.race(p);
        if (!open(race)) {
            if (Undeath.undead(race)) say(p, "{-Nothing happens.} You have to be alive for a heart to change you.");
            else if (race.equals("demon") || race.equals(BeastKind.RACE)) say(p, "{-Nothing happens.} Only humankind can be changed by a heart.");
            return;
        }
        var j = PlayerPoints.journal(p);
        if (j.getStringOr(Birth.AS, "").isEmpty()) j.putString(Birth.AS, race);   // so that a cure knows what to give back
        int eaten = j.getIntOr(EATEN, 0), now = Math.min(full(), eaten + DragonHeart.worth(what));
        var kinds = j.getCompoundOrEmpty(KINDS);
        kinds.putInt(kind.key(), kinds.getIntOr(kind.key(), 0) + DragonHeart.worth(what));
        j.put(KINDS, kinds);
        j.putString(LAST, kind.key());
        j.putInt(EATEN, now);
        // The first sign comes at once.
        if (eaten == 0) { j.putDouble(TURNED, .5); say(p, "{+Your mana explodes, and it keeps growing.} The heart is still beating, inside you."); burst(p); }
        PlayerPoints.save(p);
        Voice.SOUL.say(now >= full() ? "The dragon's magic takes hold" : "It beats beside your own", now >= full() ? "You will become a {+half-dragon}." : "Dragon hearts eaten: **" + now + " of " + full() + "**. Eat more to go further.").to(p);
    }

    private static void say(ServerPlayer p, String text) { Voice.SOUL.line(text).to(p); }
    private static void burst(ServerPlayer p) {
        var l = (ServerLevel) p.level();
        l.sendParticles(ParticleTypes.ENCHANT, p.getX(), p.getY() + 1, p.getZ(), 60, .4, .8, .4, .6);
        l.playSound(null, p.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, .5f, 1.4f);
    }

    // ---- turning -----------------------------------------------------------------------------------------------

    /** Once a second for every player; does nothing for those without a dragon's heart in them. */
    static void second(ServerPlayer p, String race) {
        var j = PlayerPoints.journal(p);
        double turned = turned(j);
        if (turned <= 0 || Undeath.undead(race)) return;
        PlayerPoints.restoreMana(p, Math.max(1, PlayerPoints.manaMax(p) / 100));
        if (open(race) && turned < j.getIntOr(EATEN, 0)) turn(p, j, race, Math.min(j.getIntOr(EATEN, 0), turned + PER_SECOND));
    }

    static void turn(ServerPlayer p, CompoundTag j, String race, double to) {
        double was = turned(j);
        j.putDouble(TURNED, to);
        if (was < SCALES && to >= SCALES) { say(p, "**Scales** are pushing through your skin: {+more health, armour and damage}. Open Codex > Racial to unlock {+Dragon Eye} and {+Dragon Claw}."); shown(p, race); }
        // A body can pass both borders in one go.
        for (var s = Step.race(race, Step.When.HEARTS); s.isPresent() && to >= s.get().hearts(); s = Step.race(race, Step.When.HEARTS)) {
            race = s.get().toRace();
            j.putString("race", race);
            j.remove(DragonKind.KIND);   // hearts make plain half-dragons
            if (race.equals(LIZARDFOLK)) { say(p, "You are **lizardfolk** now. Open Codex > Racial to unlock {+Dragon Breath}: **" + affinity(p).key() + "**."); }
            else { Physiology.grant(p); say(p, "{+Wings} tear free of your back. You are a **half-dragon**. Open Codex > Racial to unlock your {+dragon skills}."); }
            shown(p, race);
        }
        if (p.tickCount % 100 == 0) PlayerPoints.save(p);
    }


    private static void shown(ServerPlayer p, String race) {
        PlayerPoints.save(p);
        Physiology.passives(p, race);
        RaceLook.update(p, race);
        DragonLook.update(p, race);
        burst(p);
    }

    /** For testing: straight to a lizardfolk's or a half-dragon's body. */
    public static void force(ServerPlayer p, String race) {
        String now = Physiology.race(p), born = Birth.humankind(now) ? now : Birth.as(p);
        Birth.set(p, born);
        var j = PlayerPoints.journal(p);
        int hearts = race.equals(DRAGON) ? full() : hearts(born);
        j.putInt(EATEN, hearts);
        turn(p, j, born, hearts);
    }

    // ---- CI ----------------------------------------------------------------------------------------------------

    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }
    private static ItemStack heart(String kind, int age) {
        var s = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse("eternia_dragonkind:" + kind + "_heart")));
        DragonHeart.stamp(s, age);
        return s;
    }

    public static String test(ServerPlayer p) {
        var j = PlayerPoints.journal(p);
        var before = j.copy();
        var mode = p.gameMode();
        try {
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);   // a spectator, as in the White Room, can unlock nothing
            Birth.set(p, "human");
            j.remove("skills");
            for (String key : List.of(NaturalWings.POWER, NaturalWings.BLOCK, NaturalWings.FLIGHT, NaturalWings.AIR, NaturalWings.FLAPS)) j.remove(key);
            int mana = PlayerPoints.manaMax(p);
            check(heart("inferno", 2).has(net.minecraft.core.component.DataComponents.CONSUMABLE), "a heart cannot be eaten");
            check(DragonHeart.worth(heart("inferno", 2)) == 1 && DragonHeart.worth(heart("inferno", 4)) == full(), "an old heart is not enough by itself");
            j.putString("race", "demon"); ate(p, heart("inferno", 4)); check(turned(j) == 0, "a half-demon was changed"); j.putString("race", "human");
            ate(p, heart("glacial", 2));
            check(PlayerPoints.manaMax(p) > mana && look(p, "human") == 0, "the mana surge did not come first");
            for (int i = 0; i < 3; i++) ate(p, heart("inferno", 2));
            for (int i = 0; i < 3600; i++) second(p, Physiology.race(p));
            check(Physiology.race(p).equals("human") && look(p, "human") == DragonLook.SCALES && Math.abs(turned(j) - 4) < .01, "four hearts did not stop at scales: " + turned(j));
            check(affinity(p) == TaoAffinity.FIRE && p.getData(DragonLook.TYPE).stage() == DragonLook.SCALES, "the element is not the kind eaten most");
            Undeath.become(p, Undeath.GHOUL); ate(p, heart("inferno", 4)); check(j.getIntOr(EATEN, 0) == 4, "dead flesh was changed"); Undeath.become(p, "human");
            check(Physiology.race(p).equals("human") && turned(j) > 3.9, "a cure took the dragon out");
            ate(p, heart("inferno", 2));
            for (int i = 0; i < 460; i++) second(p, Physiology.race(p));
            check(Physiology.race(p).equals(LIZARDFOLK) && Undeath.kind(p).equals("human") && p.getData(DragonLook.TYPE).stage() == DragonLook.HIDE, "five hearts did not make a lizardfolk");
            check(!RaceSync.unlock(p, "dragon_wings"), "lizardfolk unlocked wings");
            RaceSync.unlock(p, "dragon_breath");
            check(PlayerPoints.skills(p).contains("dragon_breath"), "a lizardfolk has no dragon magic");
            ate(p, heart("inferno", 4));
            for (int i = 0; i < 1360; i++) second(p, Physiology.race(p));
            RaceSync.unlock(p, "dragon_wings");
            check(!RaceSync.unlock(p, "dragon_wings"), "duplicate unlock");
            check(Physiology.race(p).equals(DRAGON) && p.getData(DragonLook.TYPE).stage() == DragonLook.FULL && PlayerPoints.skills(p).contains("dragon_wings"), "the change did not finish");
            check(!RaceSync.unlock(p, NaturalWings.POWER), "free powered glide");
            j.putInt(NaturalWings.AIR, NaturalWings.POWER_AT);
            check(RaceSync.unlock(p, NaturalWings.POWER) && !RaceSync.unlock(p, NaturalWings.BLOCK), "powered glide milestone");
            j.putInt(NaturalWings.AIR, NaturalWings.FLIGHT_AT);
            check(RaceSync.unlock(p, NaturalWings.BLOCK) && !RaceSync.unlock(p, NaturalWings.FLIGHT), "flight without flaps");
            j.putInt(NaturalWings.FLAPS, NaturalWings.BOOSTS);
            check(RaceSync.unlock(p, NaturalWings.FLIGHT) && !RaceSync.unlock(p, "demon_mana_sense"), "dragon flight eligibility");
            check(PlayerPoints.manaMax(p) == (int) Math.round(mana * MANA), "mana is " + PlayerPoints.manaMax(p) + ", not " + MANA + " times " + mana);
            return "dragon blood OK (mana " + mana + " to " + PlayerPoints.manaMax(p) + ")";
        } catch (RuntimeException e) {
            return "dragon blood FAILED: " + e.getMessage();
        } finally {
            p.setGameMode(mode);
            for (String k : List.copyOf(j.keySet())) j.remove(k);
            for (String k : before.keySet()) j.put(k, before.get(k).copy());
            PlayerPoints.save(p);
            String race = Physiology.race(p);
            Physiology.passives(p, race); RaceLook.update(p, race); DragonLook.update(p, race);
            p.setHealth(p.getMaxHealth());
        }
    }
}
