package eternia.unique;

import eternia.text.Voice;
import static eternia.unique.Cataclysms.*;
import static eternia.unique.LastLaws.*;

import eternia.power.Element;
import eternia.power.Stats;
import eternia.power.Status;
import eternia.power.Vfx.Theme;
import eternia.progress.Might;
import eternia.vfx.SpellFx;
import eternia.world.Volcanoes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import eternia.power.Vfx;

/** Truth Bearer and Veil of Lies Broken (nothing stays hidden), Scales of Judgment and Equilibrium (nobody is better than anybody). */
final class Truths {
    private Truths() {}
    static final String TRUTH = "path_uncover_mythic", VEIL = "path_uncover_transcendent", JUDGE = "path_balance_mythic", EVEN = "path_balance_transcendent";
    private static final int GOLD = 0xffe08a, WHITE = 0xfff6da, SCALE = 0xe8b04a, SEA = 0x7fd6c2;

    static void skills(Map<String, Uniques.Skill> out) {
        put(out, TRUTH, Theme.LIGHT, Truths::showYourself, Truths::xray, Truths::weakSpot, Truths::trapRadar, Truths::truthBearer);
        put(out, VEIL, Theme.LIGHT, Truths::cards, Truths::truthHurts, Truths::sleeve, Truths::dare, Truths::noMoreLies);
        put(out, JUDGE, Theme.PHYSICAL, Truths::ownSize, Truths::fair, Truths::handicap, Truths::trade, Truths::judgment);
        put(out, EVEN, Theme.PHYSICAL, Truths::realityCheck, Truths::exactly, Truths::split, Truths::seesaw, Truths::equilibrium);
    }

    // ---- Truth Bearer ----

    private static void unmask(LivingEntity e, double seconds) { e.removeEffect(MobEffects.INVISIBILITY); effect(e, MobEffects.GLOWING, seconds, 1); }
    /** Every mimic within r that plays furniture has to stop. */
    private static int mimics(ServerPlayer p, int r) {
        int n = 0;
        for (BlockPos q : hidden(p, r, s -> eternia.mimic.Kind.of(s) != null)) if (eternia.mimic.Disguise.at(p.level(), q) != null && eternia.mimic.Disguise.reveal(p.level(), q, p, false) != null) n++;
        return n;
    }
    /** Blocks of a kind around a player, nearest first. Whole parts of the land that hold none are skipped, so this stays cheap. */
    private static List<BlockPos> hidden(ServerPlayer p, int r, java.util.function.Predicate<net.minecraft.world.level.block.state.BlockState> which) {
        var l = p.level(); var c = p.blockPosition(); var out = new ArrayList<BlockPos>();
        for (int cx = c.getX() - r >> 4; cx <= c.getX() + r >> 4; cx++) for (int cz = c.getZ() - r >> 4; cz <= c.getZ() + r >> 4; cz++) {
            var chunk = l.getChunkSource().getChunkNow(cx, cz);
            if (chunk == null) continue;
            for (int sy = Math.max(l.getMinSectionY(), c.getY() - r >> 4); sy <= Math.min(l.getMaxSectionY(), c.getY() + r >> 4); sy++) {
                var part = chunk.getSection(l.getSectionIndexFromSectionY(sy));
                if (part.hasOnlyAir() || !part.maybeHas(which)) continue;
                for (int i = 0; i < 4096; i++) if (which.test(part.getBlockState(i & 15, i >> 8, i >> 4 & 15))) { var q = new BlockPos((cx << 4) + (i & 15), (sy << 4) + (i >> 8), (cz << 4) + (i >> 4 & 15)); if (q.distSqr(c) <= r * r) out.add(q); }
            }
        }
        out.sort(Comparator.comparingDouble(q -> q.distSqr(c)));
        return out;
    }
    private static boolean showYourself(ServerPlayer p, double power) {
        fx(p, p.position(), SpellFx.SCAN, GOLD, 24, 24, 0, Vfx.Theme.LIGHT); sound(p, p.position(), SoundEvents.BEACON_ACTIVATE, 1.4f, 1.8f); int unseen = 0;
        for (var e : Rule.foes(p, p.position(), 24)) { if (e.isInvisible()) unseen++; unmask(e, 15); if (e.distanceTo(p) <= 12) blow(p, e, 8 * power, Element.LIGHT); }
        int boxes = mimics(p, 24);
        return say(p, unseen + boxes == 0 ? "Nobody was hiding" : s(unseen, "hidden foe", "hidden foes") + " and " + s(boxes, "mimic", "mimics") + " found");
    }
    /** Lights that shine through rock while this lasts. */
    static final class Lit extends Rule {
        final List<Entity> lights = new ArrayList<>();
        Lit(ServerPlayer p, String id, int ticks) { super(p, id, 0, ticks); }
        void add(BlockPos q, int rgb) { var e = Volcanoes.glint(level, q, level.getBlockState(q), rgb); if (e != null) lights.add(e); }
        @Override void tick() { if (beat(0, 10)) lights.removeIf(e -> { boolean gone = level.getBlockState(e.blockPosition()).isAir(); if (gone) e.discard(); return gone; }); }
        @Override void end(boolean over) { lights.forEach(Entity::discard); lights.clear(); }
    }
    private static final Map<String, Integer> SHINE = Map.of("diamond", 0x4ff4ea, "gold", 0xffd45a, "iron", 0xf0c09a, "copper", 0xff8a4a, "emerald", 0x4aff7a, "lapis", 0x4a7aff, "redstone", 0xff3a3a, "coal", 0x9a9ab0, "quartz", 0xffffff, "star", 0xfff6a0);
    /** The colour an ore shines in. Eternia's own metals are violet. */
    private static int shine(net.minecraft.world.level.block.state.BlockState s) { String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath(); for (var x : SHINE.entrySet()) if (id.contains(x.getKey())) return x.getValue(); return 0xc99aff; }
    private static boolean xray(ServerPlayer p, double power) {
        var ores = hidden(p, 16, s -> s.is(Tags.Blocks.ORES) || net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).toString().equals("eternia:star_fragment"));
        fx(p, p.position(), SpellFx.SCAN, SEA, 16, 24, 0, Vfx.Theme.PSYCHIC); sound(p, p.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.6f, 1.2f);
        if (ores.isEmpty()) return say(p, "No ore within 16 blocks");
        var lit = Rule.start(new Lit(p, TRUTH + "_2", Uniques.ticks(30, power)));
        for (var q : ores.subList(0, Math.min(48, ores.size()))) lit.add(q, shine(p.level().getBlockState(q)));
        return say(p, s(ores.size(), "ore block", "ore blocks") + " within 16 blocks. The nearest: " + p.level().getBlockState(ores.getFirst()).getBlock().getName().getString());
    }
    private static boolean weakSpot(ServerPlayer p, double power) {
        var t = pick(p, 28);
        if (t == null) return nobody(p);
        int ticks = Uniques.ticks(15, power); unmask(t, ticks / 20.0); Rule.part(t, Attributes.ARMOR, "weakspot", -.5, ticks); Rule.part(t, Attributes.ARMOR_TOUGHNESS, "weakspot", -.5, ticks);
        fx(p, middle(t), SpellFx.MARK, GOLD, 1, 60, 0, Vfx.Theme.LIGHT); sound(p, t.position(), SoundEvents.ARROW_HIT_PLAYER, 1, .6f);
        Rule.start(new Rule(p, TRUTH + "_3", 0, ticks) { @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (who == t && from != null && (from == by || Laws.friend(by, from))) { e.setAmount(e.getAmount() * 1.2f); Laws.puff(t, ParticleTypes.CRIT, 6); } } });
        return say(p, Laws.name(t) + ": " + Math.round(t.getHealth()) + " of " + Math.round(t.getMaxHealth()) + " health");
    }
    private static boolean trapRadar(ServerPlayer p, double power) {
        fx(p, p.position(), SpellFx.SCAN, 0xff7a5a, 24, 24, 0, Vfx.Theme.LIGHT); sound(p, p.position(), SoundEvents.TRIPWIRE_CLICK_ON, 1.6f, .8f);
        var traps = hidden(p, 24, s -> s.is(Blocks.DISPENSER) || s.is(Blocks.TRIPWIRE_HOOK) || s.is(BlockTags.PRESSURE_PLATES) || s.is(Blocks.TNT) || s.is(Blocks.TRAPPED_CHEST) || s.is(Blocks.SCULK_SHRIEKER));
        var nests = hidden(p, 24, s -> s.is(Blocks.SPAWNER) || s.is(Blocks.TRIAL_SPAWNER));
        var boxes = hidden(p, 24, s -> eternia.mimic.Kind.of(s) != null).stream().filter(q -> eternia.mimic.Disguise.at(p.level(), q) != null).toList();
        if (traps.isEmpty() && nests.isEmpty() && boxes.isEmpty()) return say(p, "No traps, spawners or mimics within 24 blocks");
        var lit = Rule.start(new Lit(p, TRUTH + "_4", Uniques.ticks(45, power)));
        traps.stream().limit(24).forEach(q -> lit.add(q, 0xff5a3a)); nests.stream().limit(8).forEach(q -> lit.add(q, 0xc04aff)); boxes.stream().limit(8).forEach(q -> lit.add(q, 0xffd45a));
        return say(p, s(traps.size(), "trap", "traps") + ", " + s(nests.size(), "spawner", "spawners") + " and " + s(boxes.size(), "mimic", "mimics") + " within 24 blocks");
    }
    private static boolean truthBearer(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power); fx(p, p.position(), SpellFx.FIELD, GOLD, 14, ticks, 0, Vfx.Theme.LIGHT); fx(p, p.position().add(0, 3, 0), SpellFx.SPHERE, WHITE, .7, ticks, 0, Vfx.Theme.LIGHT); mimics(p, 14);
        Rule.start(new Rule(p, TRUTH + "_5", 14, ticks) {
            { follows = true; }
            @Override void tick() {
                if (!beat(0, 20)) return;
                for (var e : foes()) { unmask(e, 1.6); blow(by, e, 5 * power, Element.LIGHT); }
                for (var e : friends()) { e.removeEffect(MobEffects.BLINDNESS); e.removeEffect(MobEffects.DARKNESS); }
            }
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (from != null && in(who) && foe(by, who) && (from == by || Laws.friend(by, from))) e.setAmount(e.getAmount() * 1.2f); }
            @Override boolean refuses(MobEffectEvent.Applicable e) {
                var what = e.getEffectInstance().getEffect(); var who = e.getEntity();
                return in(who) && (foe(by, who) ? what.is(MobEffects.INVISIBILITY) : what.is(MobEffects.BLINDNESS) || what.is(MobEffects.DARKNESS));
            }
        });
        return true;
    }

    // ---- Veil of Lies Broken ----

    private static boolean cards(ServerPlayer p, double power) {
        fx(p, p.position(), SpellFx.SCAN, WHITE, 14, 24, 0, Vfx.Theme.LIGHT); sound(p, p.position(), SoundEvents.BOOK_PAGE_TURN, 2, 1); mimics(p, 14); var lines = new ArrayList<String>();
        for (var e : Laws.around(p.level(), p.position(), 14)) {
            if (Rule.quiet(e)) continue;
            unmask(e, 12); if (e instanceof net.minecraft.world.entity.decoration.ArmorStand) continue;
            if (Rule.foe(p, e)) blow(p, e, 9 * power, Element.LIGHT);
            if (lines.size() < 8 && (e instanceof ServerPlayer || Rule.foe(p, e))) lines.add("• " + (e == p ? p.getName().getString() : Laws.name(e)) + ": " + Math.max(0, Math.round(e.getHealth())) + "/" + Math.round(e.getMaxHealth()) + " health, " + Math.round(e.getAttributeValue(Attributes.ARMOR)) + " armour");
        }
        var text = net.minecraft.network.chat.Component.literal("Cards on the table:\n" + String.join("\n", lines)).withColor(GOLD);
        for (var o : p.level().players()) if (o.position().distanceTo(p.position()) <= 14) Voice.SOUL.say("Cards on the table", String.join("\n", lines)).from("No more lies").to(o);
        return true;
    }
    private static boolean truthHurts(ServerPlayer p, double power) {
        var t = pick(p, 26);
        if (t == null) return nobody(p);
        int lies = effects(t, true).size() + (t.getAbsorptionAmount() > 0 ? 1 : 0) + (t.isInvisible() ? 1 : 0); unmask(t, 8);
        fx(p, t.position(), SpellFx.PILLAR, WHITE, 1.4, 16, 12, Vfx.Theme.LIGHT); sound(p, t.position(), SoundEvents.BEACON_POWER_SELECT, 1.4f, 1.6f);
        blow(p, t, (11 + 4 * Math.min(5, lies)) * power, Element.LIGHT); return lies == 0 || say(p, s(lies, "lie", "lies") + " told against them");
    }
    private static boolean sleeve(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power); fx(p, p.position(), SpellFx.FIELD, WHITE, 13, ticks, 0, Vfx.Theme.LIGHT);
        Rule.start(new Rule(p, VEIL + "_3", 13, ticks) {
            { tick(); }
            @Override void tick() { for (var e : everyone()) { e.removeEffect(MobEffects.INVISIBILITY); Rule.lend(e, Stats.DODGE, "sleeve", -200, AttributeModifier.Operation.ADD_VALUE, 8); } }
            @Override boolean refuses(MobEffectEvent.Applicable e) { return in(e.getEntity()) && e.getEffectInstance().getEffect().is(MobEffects.INVISIBILITY); }
        });
        Laws.tell(p.level(), p.position(), 15, "No tricks here: nobody can dodge or hide"); return true;
    }
    private static boolean dare(ServerPlayer p, double power) {
        var t = pick(p, 22);
        if (t == null) return nobody(p);
        int ticks = Uniques.ticks(8, power); fx(p, t.position().add(0, t.getBbHeight() + .4, 0), SpellFx.MARK, GOLD, .9, ticks, 0, Vfx.Theme.LIGHT); sound(p, t.position(), SoundEvents.RAID_HORN.value(), 8, 1.5f);
        if (t instanceof ServerPlayer o) say(o, "Strike " + p.getName().getString() + " every 2 seconds, or it hurts");
        Rule.start(new Rule(p, VEIL + "_4", 0, ticks) {
            private long last = now();
            @Override void dealt(LivingDamageEvent.Post e, LivingEntity who, LivingEntity from) { if (who == by && from == t) last = now(); }
            @Override void tick() {
                if (!t.isAlive() || t.level() != level) { done = true; return; }
                if (!beat(0, 20)) return;
                if (t instanceof Mob m && !Uniques.boss(m) && Workers.fights(m) && m.getTarget() != by) Uniques.hunt(m, by);
                if (now() - last >= 40 && !quiet(t)) { fx(by, middle(t), SpellFx.STRIKE, GOLD, 1.2, 10, 0, Vfx.Theme.LIGHT); blow(by, t, 7 * power, Element.LIGHT); }
            }
        });
        return true;
    }
    private static boolean noMoreLies(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power); fx(p, p.position(), SpellFx.DOME, WHITE, 14, ticks, 0, Vfx.Theme.LIGHT); fx(p, p.position(), SpellFx.FIELD, GOLD, 14, ticks, 0, Vfx.Theme.LIGHT); sound(p, p.position(), SoundEvents.GLASS_BREAK, 2, .6f); mimics(p, 14);
        Rule.start(new Rule(p, VEIL + "_5", 14, ticks) {
            { bare(); }
            private void bare() {
                for (var e : everyone()) {
                    e.removeEffect(MobEffects.INVISIBILITY); e.setAbsorptionAmount(0); for (var x : List.of(MobEffects.ABSORPTION, MobEffects.RESISTANCE, Status.MAGIC_BARRIER, Status.PHYSICAL_BARRIER)) e.removeEffect(x);
                    Rule.lend(e, Stats.DODGE, "lies", -200, AttributeModifier.Operation.ADD_VALUE, 8); Rule.part(e, Attributes.ARMOR, "lies", -.5, 8);
                }
            }
            @Override void tick() { bare(); if (beat(0, 20)) for (var e : foes()) { unmask(e, 1.6); blow(by, e, 6 * power, Element.LIGHT); } }
            @Override boolean refuses(MobEffectEvent.Applicable e) { var w = e.getEffectInstance().getEffect(); return in(e.getEntity()) && (w.is(MobEffects.INVISIBILITY) || w.is(MobEffects.ABSORPTION) || w.is(MobEffects.RESISTANCE) || w.is(Status.MAGIC_BARRIER) || w.is(Status.PHYSICAL_BARRIER)); }
        });
        Laws.tell(p.level(), p.position(), 18, "Nothing false holds here: no barriers, no hiding, no dodging, half armour"); return true;
    }

    // ---- Scales of Judgment ----

    static double share(LivingEntity e) { return e.getHealth() / Math.max(1, e.getMaxHealth()); }
    private static boolean ownSize(ServerPlayer p, double power) {
        var t = pick(p, 18);
        if (t == null) return nobody(p);
        double more = Math.clamp(t.getMaxHealth() / p.getMaxHealth(), 1, 2);
        fx(p, middle(t), SpellFx.STRIKE, SCALE, 1.4 * more, 14, 0, Vfx.Theme.LIGHT); sound(p, t.position(), SoundEvents.ANVIL_LAND, .8f, 1.3f); blow(p, t, 14 * more * power, Element.NONE); return true;
    }
    private static boolean fair(ServerPlayer p, double power) {
        fx(p, p.position(), SpellFx.WARD, SCALE, 1.6, 60, 0, Vfx.Theme.LIGHT);
        Rule.start(new Rule(p, JUDGE + "_2", 0, Uniques.ticks(12, power)) {
            @Override void dealt(LivingDamageEvent.Post e, LivingEntity who, LivingEntity from) {
                if (who != by || from == null || !foe(by, from)) return;
                float n = Math.min(12, e.getInflictedDamage());
                Laws.later(by, 1, () -> { if (Laws.gone(from, by) || quiet(from)) return; from.damageCooldownTime = 0; Might.exact(() -> from.hurtServer(level, by.damageSources().indirectMagic(by, by), n)); Laws.puff(from, ParticleTypes.ENCHANTED_HIT, 8); });
            }
        });
        return say(p, "Whatever they do to you, they get too");
    }
    private static boolean handicap(ServerPlayer p, double power) {
        fx(p, p.position(), SpellFx.IMBUE, SCALE, 1.8, 40, 0, Vfx.Theme.LIGHT);
        Rule.start(new Rule(p, JUDGE + "_3", 0, Uniques.ticks(15, power)) {
            private double odds() { return .08 * Math.min(5, foes(by, by.position(), 10).size()); }
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (who == by && from != null) e.setAmount((float) (e.getAmount() * (1 - odds()))); else if (from == by) e.setAmount((float) (e.getAmount() * (1 + odds()))); }
        });
        return say(p, "The more of them, the stronger you");
    }
    private static boolean trade(ServerPlayer p, double power) {
        var t = pick(p, 20);
        if (t == null) return nobody(p);
        var bad = effects(p, false); var good = Uniques.boss(t) ? List.<MobEffectInstance>of() : effects(t, true);
        blow(p, t, 8 * power, Element.NONE); if (!t.isAlive()) return true;
        for (var x : bad) { p.removeEffect(x.getEffect()); t.addEffect(new MobEffectInstance(x.getEffect(), Math.min(600, x.isInfiniteDuration() ? 600 : x.getDuration()), Math.min(2, x.getAmplifier())), p); }
        for (var x : good) { t.removeEffect(x.getEffect()); p.addEffect(new MobEffectInstance(x.getEffect(), Math.min(600, x.isInfiniteDuration() ? 600 : x.getDuration()), Math.min(2, x.getAmplifier()))); }
        fx(p, t.position(), SpellFx.RESONATE, SCALE, 2, 24, 0, Vfx.Theme.LIGHT); fx(p, p.position(), SpellFx.RESONATE, SCALE, 2, 24, 0, Vfx.Theme.LIGHT); sound(p, p.position(), SoundEvents.VILLAGER_YES, 1.2f, .9f);
        return say(p, "You gave " + s(bad.size(), "bad effect", "bad effects") + " and took " + s(good.size(), "good one", "good ones"));
    }
    private static boolean judgment(ServerPlayer p, double power) {
        var all = Rule.foes(p, p.position(), 16);
        if (all.isEmpty()) return Uniques.refuse(p, "Nobody here to judge");
        fx(p, p.position().add(0, 5, 0), SpellFx.ZONE, SCALE, 5, 40, 0, Vfx.Theme.LIGHT); sound(p, p.position(), SoundEvents.BELL_BLOCK, 3, .5f); Laws.tell(p.level(), p.position(), 18, "Everyone is weighed. The healthier, the heavier");
        Laws.later(p, 25, () -> { for (var e : all) if (!Laws.gone(e, p) && !Rule.quiet(e)) { double n = 12 + 28 * Math.clamp(share(e) - share(p) + .25, 0, 1); fx(p, e.position(), SpellFx.PILLAR, SCALE, .6 + n / 25, 16, 14, Vfx.Theme.LIGHT); sound(p, e.position(), SoundEvents.ANVIL_LAND, 1, .7f); blow(p, e, n * power, Element.NONE); } });
        return true;
    }

    // ---- Equilibrium ----

    private static void plain(LivingEntity e, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> what, double most, int ticks) {
        double v = e.getAttribute(what) == null ? 0 : e.getAttributeValue(what); if (v <= most) return;
        Rule.part(e, what, "plain", Math.max(most / v - 1, Uniques.boss(e) ? -.25 : e instanceof ServerPlayer ? -.5 : -1), ticks);
    }
    private static boolean realityCheck(ServerPlayer p, double power) {
        var t = pick(p, 22);
        if (t == null) return nobody(p);
        int ticks = Uniques.ticks(12, power); Rule.back(t, "plain"); blow(p, t, 7 * power, Element.NONE);
        plain(t, Attributes.ATTACK_DAMAGE, 3, ticks); plain(t, Attributes.ARMOR, 2, ticks); plain(t, Attributes.ARMOR_TOUGHNESS, 0, ticks); plain(t, Attributes.MOVEMENT_SPEED, t instanceof ServerPlayer ? .1 : .2, ticks);
        fx(p, t.position(), SpellFx.DISPEL, SEA, 2, 24, 0, Vfx.Theme.PSYCHIC); sound(p, t.position(), SoundEvents.ZOMBIE_VILLAGER_CONVERTED, .6f, 1.6f); return true;
    }
    static final float SAME = 6;
    /** One size of blow for everyone. The mighty can be hurt less than that, never more easily than before. */
    private static void same(LivingDamageEvent.Pre e, LivingEntity who) { e.setNewDamage(Uniques.boss(who) ? Math.min(SAME, e.getNewDamage()) : SAME); }
    private static boolean exactly(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power); fx(p, p.position(), SpellFx.FIELD, SEA, 13, ticks, 0, Vfx.Theme.PSYCHIC);
        Rule.start(new Rule(p, EVEN + "_2", 13, ticks) { @Override void soak(LivingDamageEvent.Pre e, LivingEntity who, LivingEntity from) { if (from != null && in(who)) same(e, who); } });
        Laws.tell(p.level(), p.position(), 15, "Every blow here does exactly " + (int) SAME + " damage, whoever strikes"); return true;
    }
    private static boolean split(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power); fx(p, p.position(), SpellFx.FIELD, SCALE, 13, ticks, 0, Vfx.Theme.LIGHT);
        Rule.start(new Rule(p, EVEN + "_3", 13, ticks) {
            private boolean paying;
            @Override void soak(LivingDamageEvent.Pre e, LivingEntity who, LivingEntity from) {
                if (paying || from == null || !in(who) || !in(from)) return;
                float half = e.getNewDamage() / 2; e.setNewDamage(half);
                Laws.later(by, 1, () -> {
                    if (!from.isAlive() || from.level() != level) return;
                    paying = true;
                    try { if (from == by) price(by, half); else { from.damageCooldownTime = 0; Might.exact(() -> from.hurtServer(level, foe(by, from) ? by.damageSources().indirectMagic(by, by) : from.damageSources().magic(), half)); from.damageCooldownTime = 0; } } finally { paying = false; }
                });
            }
        });
        Laws.tell(p.level(), p.position(), 15, "Whoever strikes pays half of it here"); return true;
    }
    private static boolean seesaw(ServerPlayer p, double power) {
        fx(p, p.position(), SpellFx.FRACTURE, SEA, 8, 30, 0, Vfx.Theme.EARTH); fx(p, p.position(), SpellFx.RING, SEA, 10, 14, 0, Vfx.Theme.EARTH); shake(p, p.position(), 20, 1.2, 10); sound(p, p.position(), SoundEvents.ANVIL_LAND, 1.2f, .6f);
        for (var e : Laws.around(p.level(), p.position(), 10)) {
            if (e == p || Rule.quiet(e) || !Rule.foe(p, e)) continue;
            blow(p, e, 10 * power, Element.EARTH); if (!e.isAlive()) continue;
            toss(e, 0, Uniques.boss(e) ? .3 : 1.1, 0);
            Laws.later(p, 26, () -> { if (!Laws.gone(e, p) && !Rule.quiet(e)) { toss(e, 0, -1.6, 0); blow(p, e, 8 * power, Element.EARTH); fx(p, e.position(), SpellFx.FRACTURE, SEA, 2, 20, 0, Vfx.Theme.EARTH); } });
        }
        return true;
    }
    private static boolean equilibrium(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(14, power); fx(p, p.position(), SpellFx.DOME, SEA, 14, ticks, 0, Vfx.Theme.PSYCHIC); fx(p, p.position().add(0, 5, 0), SpellFx.ZONE, SCALE, 6, ticks, 0, Vfx.Theme.LIGHT); sound(p, p.position(), SoundEvents.BELL_RESONATE, 2, .6f);
        Rule.start(new Rule(p, EVEN + "_5", 14, ticks) {
            private boolean weighing;
            @Override void soak(LivingDamageEvent.Pre e, LivingEntity who, LivingEntity from) { if (!weighing && from != null && in(who)) same(e, who); }
            @Override void tick() {
                if (!beat(0, 20)) return;
                var top = everyone().stream().filter(e -> e == by || foe(by, e)).max(Comparator.comparingDouble(Truths::share)).orElse(null);
                if (top == null) return;
                fx(by, top.position(), SpellFx.PILLAR, SCALE, 1, 14, 12, Vfx.Theme.LIGHT); sound(by, top.position(), SoundEvents.NOTE_BLOCK_BELL.value(), 1.6f, .6f); weighing = true;
                try { if (top == by) price(by, 4); else blow(by, top, 11 * power, Element.NONE); } finally { weighing = false; }
            }
        });
        Laws.tell(p.level(), p.position(), 18, "Every blow does " + (int) SAME + ". Each second the healthiest one here pays"); return true;
    }
}
