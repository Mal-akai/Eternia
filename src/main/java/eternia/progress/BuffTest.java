package eternia.progress;

import eternia.artisans.PlayerPoints;
import eternia.dev.Mock;
import eternia.progress.Buffs.Kind;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Launch test: every ability has its buffs, and each of them does what its text says, on real players. CI requires "ability buffs OK". */
public final class BuffTest {
    private BuffTest() {}
    private static final List<String> WRONG = new ArrayList<>();
    private static void check(boolean ok, String what) { if (!ok) WRONG.add(what); }
    private static void about(String what, double got, double wanted) { check(Math.abs(got - wanted) < .03, what + " is " + got + ", not " + wanted); }

    private static ServerPlayer p;
    /** The remixed ability of this Word and rarity, at this level. */
    private static Packages.Pack be(String word, String tier, int level) {
        var pack = Packages.byId("path_" + word.toLowerCase(java.util.Locale.ROOT) + "_" + tier);
        Packages.choose(p, pack);
        PlayerPoints.journal(p).putInt("packageMastery", AbilityLevel.casts(level));
        PlayerPoints.body(p); p.removeAllEffects(); p.setHealth(p.getMaxHealth());
        return pack;
    }
    private static void none() { PlayerPoints.journal(p).putString("package", ""); PlayerPoints.body(p); }
    private static float lost(LivingEntity e, DamageSource s, float amount) { eternia.combat.Clash.fresh(p);
        e.setHealth(e.getMaxHealth()); e.setAbsorptionAmount(0); e.damageCooldownTime = 0;
        float was = e.getHealth();
        e.hurtServer(p.level(), s, amount);
        return was - e.getHealth();
    }

    public static String test(ServerLevel l) {
        WRONG.clear();
        var at = l.getRespawnData().pos();
        ServerPlayer other = null; LivingEntity husk = null;
        try {
            // The list: nothing is left out, and nothing in it is never used.
            var all = new ArrayList<>(Packages.ALL.values()); all.addAll(Packages.FORMS.values());
            for (var x : all) {
                check(Buffs.of(x, 1).size() == (x.form() > 0 ? 2 : 1) && Buffs.of(x, 25).size() == 2, x.id() + " has no buffs");
                check(Packages.next(x) != null || Buffs.passive(x, 100) != null, x.id() + " gains nothing at level 100");
                check(Buffs.preview(x).contains("ALWAYS ON") && Packages.preview(x).contains("ALWAYS ON"), x.id() + " doesn't show its buffs");
            }
            var used = EnumSet.noneOf(Kind.class);
            Buffs.WORDS.values().forEach(s -> { used.add(s.first()); used.add(s.second()); check(s.first() != s.second(), "twice the same: " + s); });
            check(used.equals(EnumSet.allOf(Kind.class)), "never used: " + EnumSet.complementOf(used));
            for (var k : Kind.values()) check(k.at(PowerRarity.RARE, 1) == k.least && k.at(PowerRarity.TRANSCENDENT, 100) == k.most
                && k.at(PowerRarity.RARE, 100) < k.most && k.at(PowerRarity.EPIC, 1) >= k.least, k + " has the wrong range");

            p = Mock.join(l, "buffs", at.getX() + .5, l.getMaxY() - 5, at.getZ() + .5); p.setNoGravity(true);
            other = Mock.join(l, "buffs_foe", at.getX() + 2.5, l.getMaxY() - 5, at.getZ() + .5); other.setNoGravity(true);
            for (var x : List.of(p, other)) { x.getAttribute(eternia.power.Stats.CRIT_CHANCE).setBaseValue(-1000); x.getAttribute(eternia.power.Stats.DODGE).setBaseValue(-1000); }
            husk = EntityTypes.HUSK.create(l, EntitySpawnReason.COMMAND);
            ((net.minecraft.world.entity.Mob) husk).setNoAi(true); husk.setNoGravity(true); husk.snapTo(p.getX(), p.getY(), p.getZ() + 2, 180, 0);
            husk.getPersistentData().putInt(Awakened.TAG, -1); husk.getAttribute(Attributes.ARMOR).setBaseValue(0); l.addFreshEntity(husk);

            crafts(l);

            // Attributes, from nothing to a Transcendent ability at level 100 and back.
            none();
            float health = p.getMaxHealth(); double strike = p.getAttributeValue(Attributes.ATTACK_DAMAGE), swing = p.getAttributeValue(Attributes.ATTACK_SPEED), blade = Might.blade(p),
                walk = p.getAttribute(Attributes.MOVEMENT_SPEED).getBaseValue(), jump = p.getAttributeValue(Attributes.JUMP_STRENGTH), mine = p.getAttributeValue(Attributes.BLOCK_BREAK_SPEED);
            be("ENDURE", "rare", 1); about("health at first", p.getMaxHealth(), health * 1.1);
            be("ENDURE", "transcendent", 100); about("health at last", p.getMaxHealth(), health * 1.4);
            float full = p.getMaxHealth(); p.setHealth(full - 1); p = Mock.again(p); p.doTick();
            about("health after coming back", p.getHealth(), full - 1);
            p.setNoGravity(true); p.getAttribute(eternia.power.Stats.CRIT_CHANCE).setBaseValue(-1000); p.getAttribute(eternia.power.Stats.DODGE).setBaseValue(-1000);
            be("SEVER", "transcendent", 100); about("health of another ability", p.getMaxHealth(), health);
            about("strikes", p.getAttributeValue(Attributes.ATTACK_DAMAGE), strike * 1.25); about("the weapon part of skills", Might.blade(p), blade);
            about("attack speed", p.getAttributeValue(Attributes.ATTACK_SPEED), swing * 1.2);
            be("HASTEN", "transcendent", 10); check(p.getAttribute(Attributes.MOVEMENT_SPEED).getModifier(Buffs.id("speed")) != null && p.getAttribute(Attributes.ATTACK_SPEED).getModifier(Buffs.id("swing")) == null, "the second buff came before level 25");
            be("LIFT", "transcendent", 100); about("jump", p.getAttributeValue(Attributes.JUMP_STRENGTH), jump * 1.3);
            be("GATHER", "transcendent", 100); about("mining", p.getAttributeValue(Attributes.BLOCK_BREAK_SPEED), mine * 1.4); about("standing firm", p.getAttribute(Attributes.KNOCKBACK_RESISTANCE).getModifier(Buffs.id("knock")).amount(), .6);
            be("BREATHE", "transcendent", 100); about("breath", p.getAttributeValue(Attributes.OXYGEN_BONUS), 3); about("swimming", p.getAttributeValue(Attributes.WATER_MOVEMENT_EFFICIENCY), .8);
            be("SHRINK", "transcendent", 100); about("dodge", p.getAttribute(eternia.power.Stats.DODGE).getModifier(Buffs.id("dodge")).amount(), 8);
            be("FOCUS", "transcendent", 100); about("critical", p.getAttribute(eternia.power.Stats.CRIT_CHANCE).getModifier(Buffs.id("crit")).amount(), 12);
            var skill = Abilities.ALL.get(Packages.owned(p).skills().get(0).cast());
            check(Progress.cost(p, skill) == Math.round(skill.cost() * .8f), "a skill of " + skill.cost() + " costs " + Progress.cost(p, skill));

            // Being hurt.
            var src = l.damageSources();
            record Hurt(String word, String tier, DamageSource by, double less) {}
            for (var h : List.of(new Hurt("KINDLE", "transcendent", src.inFire(), .6), new Hurt("KINDLE", "rare", src.inFire(), .2), new Hurt("FREEZE", "transcendent", src.freeze(), .72),
                new Hurt("PURIFY", "transcendent", src.wither(), .6), new Hurt("PURIFY", "transcendent", src.magic(), .6), new Hurt("LIFT", "transcendent", src.fall(), .8),
                new Hurt("DISRUPT", "transcendent", src.indirectMagic(other, other), .2), new Hurt("GUARD", "transcendent", src.playerAttack(other), .12), new Hurt("KINDLE", "transcendent", src.playerAttack(other), 0))) {
                none(); p.removeAllEffects(); float bare = lost(p, h.by, 6);
                be(h.word, h.tier, h.tier.equals("rare") ? 1 : 99);   // a level short of the passive
                double wanted = h.less == 0 ? 0 : h.tier.equals("rare") ? h.less : -1, got = 1 - lost(p, h.by, 6) / bare;
                if (wanted < 0) check(Math.abs(got - h.less) < .02, h.word + " against " + h.by.getMsgId() + " takes off " + got + ", not " + h.less); else about(h.word + " against " + h.by.getMsgId(), got, wanted);
            }
            none(); float before = lost(p, src.fellOutOfWorld(), 4); be("GUARD", "transcendent", 100); about("the void", lost(p, src.fellOutOfWorld(), 4), before);

            // Healing, accuracy, being noticed, arrows, blows given back.
            none(); p.setHealth(4); p.heal(4); about("plain healing", p.getHealth(), 8);
            be("MEND", "transcendent", 100); p.setHealth(4); p.heal(4); about("healing", p.getHealth(), 10);
            be("REVEAL", "transcendent", 100); about("accuracy", p.getAttribute(eternia.power.Stats.ACCURACY).getModifier(Buffs.id("aim")).amount(), 20);
            none(); double seen = p.getVisibilityPercent(l, husk); be("HIDE", "transcendent", 99); about("being noticed", p.getVisibilityPercent(l, husk) / seen, .5);
            var arrow = EntityTypes.ARROW.create(l, EntitySpawnReason.COMMAND);
            none(); float shot = lost(husk, src.arrow(arrow, p), 5); be("MARK", "transcendent", 99); about("arrows", lost(husk, src.arrow(arrow, p), 5) / shot, 1.3);
            be("REFLECT", "transcendent", 99); husk.setHealth(husk.getMaxHealth()); husk.damageCooldownTime = 0;
            float took = lost(p, src.mobAttack(husk), 10); check(took > 0, "the husk's blow missed"); about("blows given back", husk.getMaxHealth() - husk.getHealth(), took * .2);
            husk.setHealth(husk.getMaxHealth()); husk.damageCooldownTime = 0; lost(p, src.indirectMagic(husk, husk), 5); about("a spell is not given back", husk.getHealth(), husk.getMaxHealth());

            // Skills, added to rarity and never multiplied with it.
            be("HEAT", "transcendent", 100);
            var mana = Packages.owned(p).skills().stream().map(s -> Abilities.ALL.get(s.cast())).filter(a -> a.fuel() == Ability.Fuel.MANA).findFirst().orElseThrow();
            Might.begin(p, mana); double hit = Might.hit(src.indirectMagic(p, p), husk, true); Might.end();
            about("skill damage", hit, 1 + Scaling() + .15 + Might.soul(p) + Might.magika(p));

            // Level 100: an ability that can't evolve gets its Word's passive, and one that evolved keeps its buffs whole.
            be("PULL", "rare", 99); p.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.SLOWNESS, 200)); Passive.second(p); check(p.hasEffect(MobEffects.SLOWNESS), "the passive came before level 100");
            be("PULL", "rare", 100); p.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.SLOWNESS, 200)); Passive.second(p); check(!p.hasEffect(MobEffects.SLOWNESS), "no passive at level 100");
            var fire = Packages.byId("power_kindle"); Packages.choose(p, fire); PlayerPoints.journal(p).putInt("packageMastery", AbilityLevel.casts(100));
            var had = Buffs.of(p); check(Passive.of(p) == null && Packages.evolve(p) && Buffs.of(p).equals(had) && had.size() == 2 && Passive.of(p) == Passive.FIREPROOF, "evolving changed " + had + " to " + Buffs.of(p));
        } catch (Throwable t) { WRONG.add("stopped: " + t + " at " + Arrays.stream(t.getStackTrace()).limit(5).toList()); }
        finally { if (husk != null) husk.discard(); if (p != null) Mock.leave(p); if (other != null) Mock.leave(other); p = null; }
        return "ability buffs " + (WRONG.isEmpty() ? "OK: " + Buffs.WORDS.size() + " Words, " + Kind.values().length + " kinds" : "FAILED " + WRONG);
    }
    /** What abilities give beyond the fight. */
    private static void crafts(ServerLevel l) {
        var used = EnumSet.noneOf(Crafts.Kind.class);
        Buffs.WORDS.forEach((word, s) -> { check(s.craft() != null, word + " has nothing beyond the fight"); if (s.craft() != null) used.add(s.craft()); });
        check(used.equals(EnumSet.allOf(Crafts.Kind.class)), "never used beyond the fight: " + EnumSet.complementOf(used));
        for (var k : Crafts.Kind.values()) {
            String word = Buffs.WORDS.entrySet().stream().filter(e -> e.getValue().craft() == k && Packages.byId("path_" + e.getKey().toLowerCase(java.util.Locale.ROOT) + "_transcendent") != null).map(java.util.Map.Entry::getKey).findFirst().orElse(null);
            if (word == null) { check(false, "no Transcendent ability with " + k); continue; }
            var pack = be(word, "transcendent", 100);
            check(Crafts.of(p, k) == k.most, k + " gives " + Crafts.of(p, k) + ", not " + k.most); check(Buffs.preview(pack).contains(k.text(k.least).substring(0, 12)), k + " is not on the card");
            switch (k) {
                case FORGE -> { check(Crafts.smith(p) == 4, "smith ranks: " + Crafts.smith(p)); Crafts.heat(p, 1); check(Crafts.smith(p) == 9, "a hot forge gives " + Crafts.smith(p)); Crafts.forged(p); check(Crafts.smith(p) == 4, "the forge stays hot"); }
                case ORE -> {
                    var ore = net.minecraft.world.level.block.Blocks.DIAMOND_ORE.defaultBlockState();
                    check(Math.abs(extra(l, ore, net.minecraft.world.item.Items.DIAMOND) - .3) < .08, "ores give more too often or too rarely");
                    check(extra(l, ore, net.minecraft.world.item.Items.DIAMOND_ORE) == 0, "Silk Touch doubles ores");
                }
                case HARVEST -> {
                    var wheat = (net.minecraft.world.level.block.CropBlock) net.minecraft.world.level.block.Blocks.WHEAT;
                    check(Math.abs(extra(l, wheat.getStateForAge(7), net.minecraft.world.item.Items.WHEAT) - .5) < .08, "ripe crops give more too often or too rarely");
                    check(extra(l, wheat.getStateForAge(3), net.minecraft.world.item.Items.WHEAT_SEEDS) == 0, "unripe crops give more");
                }
                default -> { }
            }
        }
    }
    private static double extra(ServerLevel l, net.minecraft.world.level.block.state.BlockState s, net.minecraft.world.item.Item drop) {
        int more = 0, times = 1000;
        for (int i = 0; i < times; i++) {
            var drops = new ArrayList<>(List.of(new net.minecraft.world.entity.item.ItemEntity(l, p.getX(), p.getY(), p.getZ(), new net.minecraft.world.item.ItemStack(drop))));
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.level.BlockDropsEvent(l, p.blockPosition(), s, null, drops, p, net.minecraft.world.item.ItemStack.EMPTY));
            more += drops.size() - 1;
        }
        return more / (double) times;
    }
    private static double Scaling() { return eternia.power.Scaling.rarity(PowerRarity.TRANSCENDENT); }
}
