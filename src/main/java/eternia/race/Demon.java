package eternia.race;

import eternia.text.Voice;
import eternia.artisans.PlayerPoints;
import eternia.power.Hit;
import eternia.power.Status;
import eternia.progress.Abilities;
import eternia.text.Emphasis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Demonkind's five tiers (GOD/Noxys, 27 Dec 2026): Cambion, Servitor, Constable, Adjudicator, Baron or Baroness. A demon
 * is made of energy, so it rises by devouring the Tao of what it kills, and mana is its life: at none, it comes apart.
 * What each tier opens is written on the skills themselves ("tier" in race_skills.json); the passive half is here.
 *
 * PROVISIONAL BALANCE: the powers are GOD/Noxys's, all numbers are first playtest values.
 */
public final class Demon {
    private Demon() {}
    public static final String RACE = "demon";
    public static final int CAMBION = 1, SERVITOR = 2, CONSTABLE = 3, ADJUDICATOR = 4, BARON = 5;
    /** Journal keys: tier, devoured essence, and the birth. They survive death like the race itself. */
    static final String TIER = "demonTier", ESSENCE = "demonEssence", KIND = "demonKind", OFFER = "demonOffer";

    static final String[] NAMES = {"", "Cambion", "Servitor", "Constable", "Adjudicator", "Baron/Baroness"};
    /** Essence each tier takes, and the share of a kill's Tao that becomes essence. A zombie is worth about 35. */
    static final int[] NEEDS = {0, 0, 1000, 5000, 20000, 60000};
    static final double SHARE = .35;
    /** Mana against a human's, by tier, and the least any demon has: with none it could not live. */
    static final double[] MANA = {1, 2, 2.5, 3, 3.5, 4};
    static final int LEAST_MANA = 100;
    /** Pure natural metals cut this much deeper; stolen energy and blows to the spirit do this much from Servitor on. */
    static final float METAL = 1.5f, RESIST = .5f;
    static final TagKey<Item> PURE_METAL = TagKey.create(Registries.ITEM, Physiology.id("pure_metals"));

    static final String[] GAINS = {"",
        "**Dematerialize** and **low demon arts**.",
        "{+Half energy theft and spirit damage}. {-Pure metal weapons hurt 50% more}: iron, gold and copper.",
        "**Walk through walls** as a ghost (not bedrock, silver or lead). **Magical Sight** and **mid demon arts**.",
        "**Exorcism**, **Possession** and **high demon arts**.",
        "**Command** lesser demons, **walk between worlds**, make **soul deals**, pass **Judgement** and see souls."};

    /** Where the marks on the skin have spread to. */
    private static final String[] MARKS = {"", "one forearm", "both arms", "your chest and back", "your legs and face", "your brow, and they burn in the dark"};

    // ---- state -------------------------------------------------------------------------------------------------

    public static boolean is(ServerPlayer p) { return Physiology.race(p).equals(RACE); }
    public static boolean is(LivingEntity e) { return e instanceof ServerPlayer p && is(p); }
    private static CompoundTag j(ServerPlayer p) { return PlayerPoints.journal(p); }
    /** 1 to 5, or 0 for anyone who is not a demon. */
    public static int tier(ServerPlayer p) { return is(p) ? tier(j(p)) : 0; }
    private static int tier(CompoundTag j) { return Math.clamp(j.getIntOr(TIER, 1), CAMBION, BARON); }
    public static DemonKind kind(ServerPlayer p) { return is(p) ? DemonKind.of(j(p).getStringOr(KIND, "")) : DemonKind.PLAIN; }

    /** What the Codex shows for a race: demons add their tier and birth ("demon:3:greed"), see {@link Lineage}. */
    public static String shown(ServerPlayer p) { String r = Physiology.race(p); return r.equals(RACE) ? r + ":" + tier(p) + ":" + kind(p).id() : r.equals("dragon") ? DragonKind.of(p).shown() : BeastKind.of(p) != null ? BeastKind.of(p).shown() : r; }

    /** The largest Mana a demon's journal holds. Everyone else's stays as it was. */
    public static int mana(CompoundTag j, int before) {
        return j.getStringOr("race", "").equals(RACE) ? Math.max(LEAST_MANA, (int) Math.round(before * MANA[tier(j)])) : before;
    }

    static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(Demon::incoming);
        bus.addListener((eternia.power.SpiritDamageEvent e) -> { if (e.victim() instanceof ServerPlayer p && tier(p) >= SERVITOR) e.setAmount(e.amount() * RESIST); });
        bus.addListener((RegisterCommandsEvent e) -> { Consent.register(e); DemonCommand.register(e.getDispatcher()); });
        Possession.register();
        DemonArts.register();
        SoulDeal.register();
        SpiritWorld.register();
        Legends.register();
    }

    // ---- rising ------------------------------------------------------------------------------------------------

    /** Called with the Tao a creature still held when this player killed it. */
    public static void devoured(ServerPlayer p, int tao) { if (tao > 0 && is(p)) feed(p, Math.max(1, (int) (tao * SHARE))); }

    static int essence(ServerPlayer p) { return j(p).getIntOr(ESSENCE, 0); }
    static void feed(ServerPlayer p, int essence) {
        int now = (int) Math.min(1_000_000L, essence(p) + (long) essence);
        j(p).putInt(ESSENCE, now);
        PlayerPoints.save(p);
        while (tier(p) < BARON && now >= NEEDS[tier(p) + 1]) rise(p, tier(p) + 1);
    }

    private static void rise(ServerPlayer p, int tier) {
        j(p).putInt(TIER, tier);
        body(p);
        PlayerPoints.fill(p);
        var l = (ServerLevel) p.level();
        l.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.getX(), p.getY() + 1, p.getZ(), 80, .5, .9, .5, .06);
        l.playSound(null, p.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, .5f, 1.5f);
        Voice.SOUL.say("You are a " + NAMES[tier] + " now", "The souls you took make you **more**. Tier **" + tier + "**.\n" + GAINS[tier]
            + "\n**Your marks** spread to " + MARKS[tier] + "."
            + "\nUnlock new skills in **Codex > Racial**.").to(p);
    }

    /** Makes a demon of this tier and birth, for testing and for the White Room. */
    static void set(ServerPlayer p, int tier, DemonKind kind) {
        var j = j(p);
        DragonBlood.clear(j); Vampire.clear(j);
        j.remove(Birth.AS);   // an elf's mana or a halfling's body belongs to humankind
        j.remove(DragonKind.KIND);
        j.putString("race", RACE);
        j.putInt(TIER, tier);
        j.putInt(ESSENCE, Math.clamp(j.getIntOr(ESSENCE, 0), NEEDS[tier], tier == BARON ? Integer.MAX_VALUE : NEEDS[tier + 1] - 1));
        j.putString(KIND, kind.id());
        body(p);
    }
    static void body(ServerPlayer p) {
        PlayerPoints.save(p);
        String race = Physiology.race(p);
        Physiology.passives(p, race);
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
        RaceLook.update(p, race);
        DragonLook.update(p, race);
        RaceLook.appearance(p, race);
        DemonLook.update(p);
    }

    // ---- birth -------------------------------------------------------------------------------------------------

    /** What this soul would be if it chose Demonkind, rolled once and kept until a reroll. */
    public static DemonKind offered(ServerPlayer p) {
        String o = j(p).getStringOr(OFFER, "");
        return o.isEmpty() ? reroll(p) : DemonKind.of(o);
    }
    public static DemonKind reroll(ServerPlayer p) {
        var k = DemonKind.born(1 + p.getRandom().nextInt(100), p.getRandom().nextInt(14));
        j(p).putString(OFFER, k == DemonKind.PLAIN ? "plain" : k.id());
        PlayerPoints.save(p);
        return k;
    }
    /** Seals a birth into a new demon, or changes the birth of one who is alive; their tier and essence stay. */
    public static void give(ServerPlayer p, DemonKind k) {
        set(p, is(p) ? tier(p) : CAMBION, k);
        if (k.legend()) Voice.WORLD.say("One in a hundred", "**" + p.getScoreboardName() + "** is born a **" + k.full().toUpperCase(java.util.Locale.ROOT) + "**.").toAll(p.level().getServer());
        for (String id : skills(p)) if (needs(p, id) <= tier(p) && !kindOf(id).isEmpty()) { PlayerPoints.learn(p, id); eternia.progress.Progress.autoSlot(p, id); }
    }

    // ---- living on mana ----------------------------------------------------------------------------------------

    static int drain(ServerPlayer p, int amount) {
        int take = Math.min(Math.max(0, amount), PlayerPoints.mana(p));
        return take > 0 && PlayerPoints.payMana(p, take) ? take : 0;
    }
    /** Takes mana from anyone. Demons of tier II and up lose only half. Returns what was taken. */
    static int steal(LivingEntity from, int amount) {
        if (from instanceof ServerPlayer p) return drain(p, tier(p) >= SERVITOR ? Math.round(amount * RESIST) : amount);
        var v = eternia.power.Vitals.of(from);
        int take = (int) Math.min(amount, v.mana());
        v.setMana(v.mana() - take);
        return take;
    }

    static void tick(ServerPlayer p) {
        if (p.tickCount % 5 == 0 && !Physiology.ghost(p)) Phasing.remember(p);
        if (Physiology.ghost(p) && !Phasing.inside(p)) Phasing.remember(p);
        if (p.isCreative() || p.isSpectator() || !p.isAlive()) return;
        var l = (ServerLevel) p.level();
        boolean ghost = Physiology.ghost(p), wearing = Possession.busy(p);
        if (kind(p).legend()) Legends.tick(p, kind(p));
        if (p.tickCount % 20 == 0) {
            int max = PlayerPoints.manaMax(p);
            // A body refills fast. Ghost form drains it instead, unless the demon is wearing somebody.
            if (ghost && !wearing) drain(p, Math.max(1, (int) Math.round(Math.max(3, max * .04) * (100 - eternia.progress.MasteryRules.saving(eternia.progress.Mastery.level(p, "demon_dematerialize"))) / 100)));
            else if (!ghost) PlayerPoints.restoreMana(p, Math.max(1, (int) Math.round(max * .03)));
            var poison = p.getEffect(Status.MANA_POISON);
            if (poison != null) steal(p, (int) Math.ceil(max * .06 * (poison.getAmplifier() + 1)));
            if (ghost && !wearing && PlayerPoints.mana(p) <= 0) { Phasing.out(p); Physiology.setGhost(p, false); }
        }
        // Mana Is Life: an empty demon comes apart.
        if (PlayerPoints.mana(p) < 1 && p.tickCount % 10 == 0) {
            p.hurtServer(l, p.damageSources().magic(), 2f);
            l.sendParticles(ParticleTypes.SOUL, p.getX(), p.getY() + 1, p.getZ(), 6, .3, .5, .3, .02);
            if (p.tickCount % 40 == 0) p.sendSystemMessage(Emphasis.CHAT.of("{-YOUR BODY IS COMING APART.} **Restore your mana!**"), true);
        }
        if (ghost && !wearing && p.tickCount % 4 == 0) l.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.getX(), p.getY() + .9, p.getZ(), 2, .25, .5, .25, .01);
    }

    // ---- damage ------------------------------------------------------------------------------------------------

    static boolean spiritual(DamageSource s) { return Hit.read(s).isSpiritual() || s.is(DamageTypes.SONIC_BOOM) || s.is(DamageTypes.WITHER); }
    static boolean pureMetal(DamageSource s) {
        return s.getDirectEntity() instanceof IronGolem || s.getDirectEntity() == s.getEntity() && s.getEntity() instanceof LivingEntity by && by.getMainHandItem().is(PURE_METAL);
    }

    private static void incoming(LivingIncomingDamageEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || tier(p) < SERVITOR) return;
        if (spiritual(e.getSource())) e.setAmount(e.getAmount() * RESIST);
        if (pureMetal(e.getSource())) {
            e.setAmount(e.getAmount() * METAL);
            ((ServerLevel) p.level()).sendParticles(ParticleTypes.SMOKE, p.getX(), p.getY() + 1, p.getZ(), 8, .3, .4, .3, .02);
        }
    }

    // ---- contests ----------------------------------------------------------------------------------------------

    /** What a demon's powers are resisted against, as in the tabletop game: a d20 and a bonus must reach this. */
    static int difficulty(ServerPlayer p) { return 8 + 2 * tier(p); }
    static int bonus(LivingEntity e) {
        if (e instanceof ServerPlayer p) return 3 + (is(p) ? 2 * tier(p) : Math.min(7, eternia.life.Souls.of(p).capacity() / 500));
        return Math.min(10, (int) (e.getMaxHealth() / 20));
    }
    static boolean boss(LivingEntity e) { return e.typeHolder().is(Tags.EntityTypes.BOSSES); }

    /** Launch test only: what the die shows, or 0 for a fair one. */
    static int die;
    static int roll(ServerPlayer by) { return die > 0 ? die : 1 + by.getRandom().nextInt(20); }

    /** One saving throw, told to the demon. A 20 always holds and a 1 never does; bosses always hold. */
    static boolean resists(ServerPlayer by, LivingEntity e, boolean disadvantage) { return resists(by, e, disadvantage, boss(e)); }
    static boolean resists(ServerPlayer by, LivingEntity e, boolean disadvantage, boolean always) {
        int a = roll(by), roll = disadvantage ? Math.min(a, roll(by)) : a;
        boolean holds = holds(roll, bonus(e), difficulty(by), always);
        Voice.SOUL.say(holds ? "It resists" : "It gives in", "**" + e.getName().getString() + "** rolls **" + roll + "**" + (disadvantage ? " (disadvantage)" : "") + " + " + bonus(e) + " against " + difficulty(by) + ".").from("Contest of wills").to(by);
        return holds;
    }
    static boolean holds(int roll, int bonus, int difficulty, boolean boss) { return boss || roll == 20 || roll != 1 && roll + bonus >= difficulty; }

    // ---- skills ------------------------------------------------------------------------------------------------

    private static int tierOf(String skill) { var d = Abilities.DATA_SKILLS.get(skill); return d != null && d.has("tier") ? d.get("tier").getAsInt() : 0; }
    private static String kindOf(String skill) { var d = Abilities.DATA_SKILLS.get(skill); return d != null && d.has("kind") ? d.get("kind").getAsString() : ""; }

    /** Every demon skill this demon has or can rise to, lowest tier first. */
    /** The skill a demon is born with: its birth's own, or a low art for a demon without one. */
    static String own(ServerPlayer p) { return own(kind(p)); }
    static String own(DemonKind k) {
        if (k == DemonKind.PLAIN) return "demon_art_hellspark";
        if (k == DemonKind.DEVIL) return "demon_deal";
        for (String id : Abilities.DATA_SKILLS.keySet()) if (kindOf(id).equals(k.id())) return id;
        return "demon_art_hellspark";
    }
    static List<String> skills(ServerPlayer p) {
        var out = new ArrayList<String>();
        for (String id : Abilities.DATA_SKILLS.keySet()) if (id.startsWith("demon_") && blood(p, id)) out.add(id);
        out.sort(java.util.Comparator.comparingInt(id -> needs(p, id)));
        return out;
    }
    /** "kind" names a birth ("greed"), a family ("virtue", "sin"), or nothing for every demon. */
    private static boolean blood(ServerPlayer p, String skill) {
        String of = kindOf(skill);
        var k = kind(p);
        return of.isEmpty() || of.equals(k.id()) || of.equals("virtue") && k.virtue() || of.equals("sin") && k.sin();
    }
    /** The tier at which this demon may use a skill. Virtues exorcise and devils deal from birth. */
    static int needs(ServerPlayer p, String skill) {
        if (skill.equals("demon_exorcism") && kind(p).virtue() || skill.equals("demon_deal") && kind(p) == DemonKind.DEVIL) return CAMBION;
        return tierOf(skill);
    }

    /** Why this player cannot use a demon skill now, or null. */
    public static String blocked(ServerPlayer p, String skill) {
        if (!skill.startsWith("demon_")) return null;
        if (!is(p) || !blood(p, skill)) return "This power left you with your demon blood.";
        if (tier(p) < needs(p, skill)) return "Only a " + NAMES[needs(p, skill)] + " can do this.";
        return null;
    }

    /** The code behind a skill with an "act" in race_skills.json. */
    public static boolean act(ServerPlayer p, String what) { refused = false; return what.equals(DragonForm.ID) ? DragonForm.cast(p) : DemonArts.act(p, what); }

    private static boolean refused;
    /** Says why a skill does nothing; the player then pays nothing. */
    static boolean refuse(ServerPlayer p, String why) { refused = true; p.sendSystemMessage(Emphasis.CHAT.of(why), true); return false; }
    public static boolean refused() { boolean was = refused; refused = false; return was; }
}
