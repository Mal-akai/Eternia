package eternia.unique;

import static eternia.unique.Cataclysms.*;
import static eternia.unique.LastLaws.*;

import eternia.power.Element;
import eternia.power.Hit;
import eternia.power.Status;
import eternia.power.Vfx.Theme;
import eternia.vfx.SpellFx;
import eternia.world.Seasons;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import eternia.power.Vfx;

/** Rust in Peace (armour never lasts against you), Sea of Acid (armour counts for nobody) and Fault Line (the crack goes on). */
final class Rusts {
    private Rusts() {}
    static final String TIDE = "path_corrode_mythic", ACID = "path_corrode_transcendent", FAULT = "path_split_mythic";
    private static final int RUST = 0xc9743a, GREEN = 0x8cff1a, ROCK = 0xd8a45a;

    static void skills(Map<String, Uniques.Skill> out) {
        put(out, TIDE, Theme.ACID, Rusts::bucket, Rusts::sandpaper, Rusts::bestBefore, Rusts::boringBits, Rusts::tide);
        put(out, ACID, Theme.ACID, Rusts::rain, Rusts::naked, Rusts::reflux, Rusts::stains, Rusts::sea);
        put(out, FAULT, Theme.EARTH, Rusts::crack, Rusts::divide, Rusts::cleave, Rusts::broken, Rusts::fault);
    }

    /** Takes a further part of someone's armour away, up to a limit. */
    private static void rust(LivingEntity e, String name, double part, double most, int ticks) {
        double now = Math.min(most, -Rule.lent(e, Attributes.ARMOR, name) + part);
        Rule.part(e, Attributes.ARMOR, name, -now, ticks); Rule.part(e, Attributes.ARMOR_TOUGHNESS, name, -now, ticks);
        Laws.puff(e, ParticleTypes.WAX_OFF, 4);
    }

    // ---- Erosion Tide ----

    private static boolean bucket(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(15, power); fx(p, p.position(), SpellFx.IMBUE, RUST, 1.6, 40, 0, Vfx.Theme.ACID);
        Rule.start(new Rule(p, TIDE + "_1", 0, ticks) { @Override void dealt(LivingDamageEvent.Post e, LivingEntity who, LivingEntity from) { if (from == by && who != by) rust(who, "rust", .12, .6, 300); } });
        return true;
    }
    private static boolean sandpaper(ServerPlayer p, double power) {
        fx(p, p.position(), SpellFx.RING, RUST, 8, 16, 0, Vfx.Theme.ACID); sound(p, p.position(), SoundEvents.GRINDSTONE_USE, 1.4f, .7f);
        var hit = Rule.foes(p, p.position(), 8);
        for (var e : hit) {
            for (var x : List.of(MobEffects.ABSORPTION, MobEffects.RESISTANCE, Status.MAGIC_BARRIER, Status.PHYSICAL_BARRIER)) e.removeEffect(x);
            e.setAbsorptionAmount(0); blow(p, e, 9 * power, Element.NONE);
        }
        return !hit.isEmpty() || Uniques.refuse(p, "Nobody close enough to scrub");
    }
    private static boolean bestBefore(ServerPlayer p, double power) {
        var t = pick(p, 20);
        if (t == null) return nobody(p);
        int n = strip(t, true); fx(p, t.position(), SpellFx.FADE, RUST, 2, 40, 0, Vfx.Theme.ACID); sound(p, t.position(), SoundEvents.COMPOSTER_FILL, 1.2f, .6f);
        Rule.start(new Rule(p, TIDE + "_3", 0, 200) {
            @Override void tick() {
                if (!t.isAlive() || t.level() != level) { done = true; return; }
                if (beat(0, 20) && !quiet(t)) { blow(by, t, Math.min(5, t.getMaxHealth() * .03) * power, Element.NONE); Laws.puff(t, ParticleTypes.ASH, 8); }
            }
        });
        if (n > 0) say(p, s(n, "good effect", "good effects") + " past the date");
        return true;
    }
    /** Dull rock within 3 blocks of the face you look at falls to dust. Ores stay, and so does anything near something built. */
    private static boolean boringBits(ServerPlayer p, double power) {
        var l = p.level(); var eye = p.getEyePosition();
        var hit = l.clip(new net.minecraft.world.level.ClipContext(eye, eye.add(p.getLookAngle().scale(8)), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
        if (hit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK) return Uniques.refuse(p, "Look at rock within 8 blocks");
        BlockPos c = hit.getBlockPos().relative(hit.getDirection().getOpposite(), 2); int gone = 0, kept = 0;
        for (BlockPos q : BlockPos.betweenClosed(c.offset(-3, -3, -3), c.offset(3, 3, 3))) {
            if (q.distSqr(c) > 11 || !eternia.world.Loaded.at(l, q)) continue;
            var s = l.getBlockState(q);
            if (s.is(net.neoforged.neoforge.common.Tags.Blocks.ORES)) { kept++; continue; }
            if (!s.is(BlockTags.BASE_STONE_OVERWORLD) && !s.is(BlockTags.BASE_STONE_NETHER) || !p.mayBuild() || !l.mayInteract(p, q) || !Seasons.natural(l, q)) continue;
            if (NeoForge.EVENT_BUS.post(new BreakBlockEvent(l, q.immutable(), s, p)).isCanceled()) continue;
            l.setBlock(q, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL); gone++;
        }
        if (gone == 0) return Uniques.refuse(p, "Only wild stone goes away, and never near a building");
        l.sendParticles(ParticleTypes.POOF, c.getX() + .5, c.getY() + .5, c.getZ() + .5, 40, 1.5, 1.5, 1.5, .02); sound(p, Vec3.atCenterOf(c), SoundEvents.GRAVEL_BREAK, 1.6f, .5f);
        return say(p, kept == 0 ? "No ore in here" : s(kept, "ore block is", "ore blocks are") + " left standing");
    }
    private static boolean tide(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(10, power); fx(p, p.position(), SpellFx.WAVE, RUST, 9, 40, 0, Vfx.Theme.ACID); sound(p, p.position(), SoundEvents.TRIDENT_RIPTIDE_1.value(), 1.4f, .5f);
        Rule.start(new Rule(p, TIDE + "_5", 9, ticks) {
            { follows = true; }
            @Override void tick() {
                if (!beat(0, 20)) return;
                fx(by, at, SpellFx.WAVE, RUST, r, 20, 0, Vfx.Theme.ACID);
                for (var e : foes()) {
                    blow(by, e, 5 * power, Element.WATER); rust(e, "tide", .08, .6, 200);
                    double weak = Math.min(.4, -Rule.lent(e, Attributes.ATTACK_DAMAGE, "tide") + .05); Rule.part(e, Attributes.ATTACK_DAMAGE, "tide", -weak, 200); slow(e, 30, 0);
                }
            }
        });
        return true;
    }

    // ---- Sea of Acid ----

    private static boolean rain(ServerPlayer p, double power) {
        var c = spot(p, 28); fx(p, c.add(0, 7, 0), SpellFx.CLOUD, GREEN, 6, 120, 0, Vfx.Theme.ACID); fx(p, c, SpellFx.FIELD, GREEN, 6, 110, 0, Vfx.Theme.ACID); sound(p, c, SoundEvents.WEATHER_RAIN, 1.4f, .7f);
        repeat(p, 1, 10, 10, () -> {
            p.level().sendParticles(ParticleTypes.ITEM_SLIME, c.x, c.y + 5, c.z, 24, 2.6, .5, 2.6, .02);
            strike(p, c, 6, 3 * power, Element.NONE, e -> { effect(e, Status.CORRODED, 8, 2); Laws.puff(e, ParticleTypes.SNEEZE, 3); });
        });
        return true;
    }
    private static boolean naked(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(10, power); fx(p, p.position(), SpellFx.FIELD, GREEN, 12, ticks, 0, Vfx.Theme.ACID); sound(p, p.position(), SoundEvents.ARMOR_EQUIP_GENERIC.value(), 1.5f, .5f);
        Rule.start(new Rule(p, ACID + "_2", 12, ticks) {
            { tick(); }
            @Override void tick() { for (var e : everyone()) { Rule.part(e, Attributes.ARMOR, "naked", -1, 8); Rule.part(e, Attributes.ARMOR_TOUGHNESS, "naked", -1, 8); } }
        });
        Laws.tell(p.level(), p.position(), 14, "Nobody's armour counts here"); return true;
    }
    private static boolean reflux(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(10, power); fx(p, p.position(), SpellFx.FIELD, GREEN, 12, ticks, 0, Vfx.Theme.ACID);
        Rule.start(new Rule(p, ACID + "_3", 12, ticks) {
            @Override void tick() {
                if (!beat(0, 20)) return;
                for (var e : everyone()) {
                    int n = Math.min(4, effects(e, true).size());
                    if (n == 0) continue;
                    if (e == by) price(by, 1.5 * n); else if (foe(by, e)) blow(by, e, 2.5 * n * power, Element.NONE); else continue;
                    Laws.puff(e, ParticleTypes.SNEEZE, 3 * n);
                }
            }
        });
        Laws.tell(p.level(), p.position(), 14, "Every good effect burns its owner here"); return true;
    }
    private static boolean stains(ServerPlayer p, double power) {
        fx(p, p.position(), SpellFx.DISPEL, GREEN, 11, 24, 0, Vfx.Theme.ACID); sound(p, p.position(), SoundEvents.BUCKET_EMPTY, 1.6f, .7f); int n = 0;
        for (var e : Laws.around(p.level(), p.position(), 11)) {
            if (Rule.quiet(e)) continue;
            n += strip(e, true) + strip(e, false); e.setAbsorptionAmount(0);
            if (Rule.foe(p, e)) blow(p, e, 8 * power, Element.NONE);
        }
        return say(p, s(n, "effect", "effects") + " washed off");
    }
    private static boolean sea(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power); fx(p, p.position(), SpellFx.WAVE, GREEN, 14, ticks, 0, Vfx.Theme.ACID); fx(p, p.position(), SpellFx.FIELD, GREEN, 14, ticks, 0, Vfx.Theme.ACID); sound(p, p.position(), SoundEvents.BUCKET_EMPTY_LAVA, 2, .6f);
        Rule.start(new Rule(p, ACID + "_5", 14, ticks) {
            @Override void tick() {
                if (level.getGameTime() % 5 == 0) Laws.floor(level, at, r, ParticleTypes.ITEM_SLIME, 40);
                if (!beat(0, 20)) return;
                for (var e : everyone()) {
                    if (e.getY() > at.y + .9) continue;   // whoever stands higher than the sea stays dry
                    if (e == by) price(by, 2); else if (foe(by, e)) blow(by, e, 6 * power, Element.NONE); else continue;
                    rust(e, "sea", .1, .8, 200);
                }
            }
        });
        Laws.tell(p.level(), p.position(), 18, "The ground is acid. Get one block higher!"); return true;
    }

    // ---- Fault Line ----

    /** Somebody with a crack in them: the next blows go deeper, whoever strikes. */
    private static final class Cracks extends Rule {
        final Map<UUID, Integer> left = new HashMap<>();
        Cracks(ServerPlayer p, int ticks) { super(p, FAULT + "_1", 0, ticks); }
        @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) {
            Integer n = left.get(who.getUUID());
            if (n == null || from == null) return;
            e.setAmount(e.getAmount() * 1.3f); Laws.puff(who, ParticleTypes.CRIT, 8);
            if (n <= 1) left.remove(who.getUUID()); else left.put(who.getUUID(), n - 1);
        }
    }
    private static void crack(ServerPlayer p, LivingEntity e, double power) {
        var c = Rule.of(p, Cracks.class); if (c == null) c = Rule.start(new Cracks(p, Uniques.ticks(12, power)));
        c.left.put(e.getUUID(), 4); fx(p, middle(e), SpellFx.FRACTURE, ROCK, 1.4, 60, 0, Vfx.Theme.EARTH);
    }
    private static boolean crack(ServerPlayer p, double power) {
        var t = pick(p, 20);
        if (t == null) return nobody(p);
        sound(p, t.position(), SoundEvents.DEEPSLATE_BREAK, 1.4f, .6f); blow(p, t, 8 * power, Element.EARTH); Rule.stopSkill(p, FAULT + "_1"); if (t.isAlive()) crack(p, t, power); return true;
    }
    private static boolean divide(ServerPlayer p, double power) {
        Vec3 way = flat(p), side = new Vec3(-way.z, 0, way.x), from = p.position(); var done = new HashSet<UUID>();
        for (int i = 1; i <= 7; i++) {
            Vec3 at = from.add(way.scale(i * 2.4)); fx(p, at, SpellFx.FRACTURE, ROCK, 2.4, 60, 0, Vfx.Theme.EARTH);
            for (var e : Rule.foes(p, at, 3.5)) if (done.add(e.getUUID())) {
                blow(p, e, 11 * power, Element.EARTH); double s = e.position().subtract(from).dot(side) < 0 ? -1 : 1; if (e.isAlive()) { toss(e, side.x * 1.5 * s, .45, side.z * 1.5 * s); slow(e, 60, 1); }
            }
        }
        shake(p, from, 20, 1.2, 14); sound(p, from, SoundEvents.GENERIC_EXPLODE.value(), 1.2f, .6f); return true;
    }
    private static boolean cleave(ServerPlayer p, double power) {
        fx(p, p.position(), SpellFx.IMBUE, ROCK, 1.6, 40, 0, Vfx.Theme.EARTH);
        Rule.start(new Rule(p, FAULT + "_3", 0, Uniques.ticks(12, power)) {
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) {
                if (from != by || e.getSource().getDirectEntity() != by) return;
                Hit.of(e.getSource()).armourBypass(1); e.setAmount((float) (e.getAmount() * 1.5)); done = true;
                fx(by, middle(who), SpellFx.SLASH_FAN, ROCK, 2, 12, 2, Vfx.Theme.EARTH); sound(by, who.position(), SoundEvents.AXE_STRIP.value(), 1.4f, .5f);
            }
        });
        return say(p, "Your next strike goes through any armour");
    }
    private static boolean broken(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(8, power); var c = spot(p, 20); fx(p, c, SpellFx.FRACTURE, ROCK, 9, ticks, 0, Vfx.Theme.EARTH); shake(p, c, 24, 1, 16); sound(p, c, SoundEvents.DEEPSLATE_BREAK, 1.8f, .4f);
        var rule = new Rule(p, FAULT + "_4", 9, ticks) {
            @Override void tick() {
                if (!beat(0, 10)) return;
                for (var e : foes()) {
                    Rule.part(e, Attributes.JUMP_STRENGTH, "broken", -1, 20); Rule.part(e, Attributes.MOVEMENT_SPEED, "broken", -.4, 20);
                    if (age() % 20 < 10 && e.onGround()) blow(by, e, 3 * power, Element.EARTH);
                }
            }
        };
        rule.at = c; Rule.start(rule); return true;
    }
    private static boolean fault(ServerPlayer p, double power) {
        Vec3 way = flat(p), from = p.position(); var done = new HashSet<UUID>();
        shake(p, from, 48, 2, 40); sound(p, from, SoundEvents.GENERIC_EXPLODE.value(), 2, .4f);
        for (int i = 1; i <= 9; i++) { Vec3 at = from.add(way.scale(i * 2.4)); Laws.later(p, i * 2, () -> split(p, at, 3, 18 * power, 3, done, power)); }
        return true;
    }
    /** The crack runs on from everyone it finds. Nobody is found twice. */
    private static void split(ServerPlayer p, Vec3 at, double r, double damage, int more, HashSet<UUID> done, double power) {
        fx(p, at, SpellFx.FRACTURE, ROCK, r, 50, 0, Vfx.Theme.EARTH); p.level().sendParticles(ParticleTypes.POOF, at.x, at.y + .3, at.z, 8, r / 2, .1, r / 2, .02); sound(p, at, SoundEvents.DEEPSLATE_BREAK, 1.2f, .5f);
        for (var e : Rule.foes(p, at, r)) {
            if (!done.add(e.getUUID())) continue;
            blow(p, e, damage, Element.EARTH);
            if (e.isAlive()) { toss(e, 0, .5, 0); crack(p, e, power); }
            Vec3 next = e.position(); if (more > 0) Laws.later(p, 5, () -> split(p, next, 5, damage * .75, more - 1, done, power));
        }
    }
}
