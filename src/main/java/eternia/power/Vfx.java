package eternia.power;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Big, flashy cast effects for every skill (Noxys, 20 Dec 2026: "anime style, big and flashy"). Server-side particle
 * shapes that play out over several ticks: expanding shockwave rings, pillars, spirals, beams and bursts, themed by
 * element, with sound. Shared by Arts, gifts and Word powers. Budgeted so a cast stays a few hundred particles.
 */
public final class Vfx {
    private Vfx() {}

    /** The look of a cast. */
    public enum Theme {
        FIRE(ParticleTypes.FLAME, ParticleTypes.LAVA, SoundEvents.FIRECHARGE_USE),
        ICE(ParticleTypes.SNOWFLAKE, ParticleTypes.CLOUD, SoundEvents.GLASS_BREAK),
        LIGHTNING(ParticleTypes.ELECTRIC_SPARK, ParticleTypes.END_ROD, SoundEvents.LIGHTNING_BOLT_THUNDER),
        WATER(ParticleTypes.SPLASH, ParticleTypes.BUBBLE, SoundEvents.GENERIC_SPLASH),
        EARTH(ParticleTypes.CRIT, ParticleTypes.POOF, SoundEvents.DEEPSLATE_BREAK),
        WIND(ParticleTypes.GUST, ParticleTypes.CLOUD, SoundEvents.ENDER_DRAGON_FLAP),
        LIGHT(ParticleTypes.END_ROD, ParticleTypes.WAX_ON, SoundEvents.BEACON_ACTIVATE),
        DARK(ParticleTypes.SOUL_FIRE_FLAME, ParticleTypes.SMOKE, SoundEvents.WITHER_SHOOT),
        SOUND(ParticleTypes.NOTE, ParticleTypes.SONIC_BOOM, SoundEvents.WARDEN_SONIC_BOOM),
        TAO(ParticleTypes.END_ROD, ParticleTypes.SOUL_FIRE_FLAME, SoundEvents.AMETHYST_BLOCK_CHIME),
        PHYSICAL(ParticleTypes.CRIT, ParticleTypes.SWEEP_ATTACK, SoundEvents.PLAYER_ATTACK_SWEEP),
        NATURE(ParticleTypes.HAPPY_VILLAGER, ParticleTypes.SPORE_BLOSSOM_AIR, SoundEvents.AMETHYST_BLOCK_CHIME);
        final SimpleParticleType main, accent; final SoundEvent sound;
        Theme(SimpleParticleType main, SimpleParticleType accent, SoundEvent sound) { this.main = main; this.accent = accent; this.sound = sound; }
    }

    /** One shape playing out over time. */
    private record Shape(ServerLevel level, Vec3 at, Theme theme, int kind, double size, int length, int[] age) {}
    private static final List<Shape> ACTIVE = new ArrayList<>();
    private static final int RING = 0, PILLAR = 1, SPIRAL = 2;

    public static net.minecraft.core.particles.SimpleParticleType particle(Theme t) { return t.main; }

    /** Each element's glow colour for rendered effects. */
    public static int color(Theme t) {
        return switch (t) {
            case FIRE -> 0xff6a1a; case ICE -> 0x8fe3ff; case LIGHTNING -> 0xb48cff; case WATER -> 0x2f8cff; case EARTH -> 0xd09a4a;
            case WIND -> 0x9fffd0; case LIGHT -> 0xfff1a8; case DARK -> 0x9b3dff; case SOUND -> 0xff7ad9; case TAO -> 0x7ad0ff;
            case PHYSICAL -> 0xffffff; case NATURE -> 0x7dff6a;
        };
    }

    public static void register() { NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> tick()); }

    /** Abilities never create sigils. Physical effects are neutral white/gray. */
    public static void cast(ServerPlayer p, Theme theme, double power) { cast(p, theme, power, false); }

    /** Where the player is looking: the first block hit within {@code range}, else that far along the look. */
    public static Vec3 lookPoint(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition(), end = eye.add(p.getLookAngle().scale(range));
        var hit = p.level().clip(new net.minecraft.world.level.ClipContext(eye, end, net.minecraft.world.level.ClipContext.Block.COLLIDER,
            net.minecraft.world.level.ClipContext.Fluid.NONE, p));
        return hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? end : hit.getLocation();
    }
    public static void self(ServerPlayer p, Theme theme, double power) { self(p, theme, power, false); }

    /** Spell-only entry points. Cost/fuel is not a spell classification. */
    public static void spellCast(ServerPlayer p, Theme theme, double power) { cast(p, theme, power, true); }
    public static void spellSelf(ServerPlayer p, Theme theme, double power) { self(p, theme, power, true); }

    private static void cast(ServerPlayer p, Theme theme, double power, boolean spell) {
        var level = (ServerLevel) p.level();
        Vec3 eye = p.getEyePosition();
        LivingEntity target = aimed(p, 24);
        float size = (float)Math.clamp(power, 1, 3);
        int rgb = color(theme);
        // Locks onto a creature you look at; otherwise it goes where you look (a tree, the ground, the sky).
        Vec3 at = target != null ? target.getBoundingBox().getCenter() : lookPoint(p, 24);
        if (spell) eternia.vfx.SpellFx.spawn(level, p.position(), eternia.vfx.SpellFx.CIRCLE, rgb, 1.6f * size, 22, null, 0);
        if (theme == Theme.LIGHTNING)
            eternia.vfx.SpellFx.spawn(level, at, eternia.vfx.SpellFx.PILLAR, rgb, .22f * size, 12, null, 12);
        else if (theme == Theme.PHYSICAL)
            eternia.vfx.SpellFx.spawn(level, at.add(0,-.5,0), eternia.vfx.SpellFx.RING, 0xe3e3e3, 2.1f * size, 12, null, 0);
        else {
            Vec3 from = eye.add(0,-.3,0), dir = at.subtract(from);
            eternia.vfx.SpellFx.spawn(level, from, eternia.vfx.SpellFx.BEAM, rgb, .16f * size, 12, dir, (float)dir.length());
            if (target == null) eternia.vfx.SpellFx.spawn(level, at, eternia.vfx.SpellFx.FLASH, rgb, size, 12, null, 0);
        }
        level.playSound(null, at.x, at.y, at.z, theme.sound, SoundSource.PLAYERS, .65f, 1.1f);
    }

    private static void self(ServerPlayer p, Theme theme, double power, boolean spell) {
        var level = (ServerLevel) p.level();
        float size = (float)Math.clamp(power, 1, 3);
        int rgb = color(theme);
        if (spell) eternia.vfx.SpellFx.spawn(level, p.position(), eternia.vfx.SpellFx.CIRCLE, rgb, 1.8f * size, 24, null, 0);
        else if (theme == Theme.PHYSICAL) eternia.vfx.SpellFx.spawn(level, p.position(), eternia.vfx.SpellFx.RING, 0xe3e3e3, 2f * size, 14, null, 0);
        else eternia.vfx.SpellFx.spawn(level, p.position().add(0,1,0), eternia.vfx.SpellFx.SPHERE, rgb, .7f * size, 16, null, 0);
        level.playSound(null, p.blockPosition(), theme.sound, SoundSource.PLAYERS, .6f, 1.2f);
    }

    private static void add(Shape s) { synchronized (ACTIVE) { if (ACTIVE.size() < 96) ACTIVE.add(s); } }

    private static void tick() {
        synchronized (ACTIVE) {
            ACTIVE.removeIf(s -> ++s.age()[0] > s.length());
            for (var s : ACTIVE) {
                double t = s.age()[0] / (double) s.length();
                var l = s.level(); var c = s.at();
                switch (s.kind()) {
                    case RING -> { // a widening shockwave on the ground
                        double r = 0.5 + s.size() * t;
                        int n = (int) (10 + r * 9);
                        for (int i = 0; i < n; i++) {
                            double a = i * 2 * Math.PI / n;
                            l.sendParticles(i % 4 == 0 ? s.theme().accent : s.theme().main, c.x + Math.cos(a) * r, c.y + 0.15, c.z + Math.sin(a) * r, 1, 0, 0.02, 0, 0.01);
                        }
                    }
                    case PILLAR -> { // a column rising out of the impact
                        double h = s.size() * t;
                        for (int i = 0; i < 6; i++) {
                            double a = i * Math.PI / 3 + t * 4;
                            l.sendParticles(s.theme().main, c.x + Math.cos(a) * 0.45, c.y + h, c.z + Math.sin(a) * 0.45, 1, 0.02, 0.05, 0.02, 0.01);
                        }
                    }
                    default -> { // a spiral winding up around the caster
                        for (int k = 0; k < 2; k++) {
                            double a = t * 12 + k * Math.PI;
                            l.sendParticles(s.theme().main, c.x + Math.cos(a) * s.size(), c.y + t * 2.4, c.z + Math.sin(a) * s.size(), 1, 0, 0, 0, 0);
                        }
                    }
                }
            }
        }
    }

    /** Picks a theme from an ability or Word id and, for Word powers, the Word's affinity. */
    public static Theme theme(String id, String affinity) {
        String s = (id + " " + affinity).toLowerCase(java.util.Locale.ROOT);
        if (s.matches(".*(fire|ember|kindle|heat|ignite|flame|temper).*")) return Theme.FIRE;
        if (s.matches(".*(ice|frost|rime|freeze|cool|chill).*")) return Theme.ICE;
        if (s.matches(".*(lightning|arc|thunder|storm).*")) return Theme.LIGHTNING;
        if (s.matches(".*(water|flow|tide|mend|purify|absorb|corrode).*")) return Theme.WATER;
        if (s.matches(".*(earth|shard|stone|guard|fortify|shape|endure|seal).*")) return Theme.EARTH;
        if (s.matches(".*(wind|gale|air|push|pull|lift|hasten|gather|release|shrink|disperse|guide).*")) return Theme.WIND;
        if (s.matches(".*(dark|shadow|hide|wither|death|doom).*")) return Theme.DARK;
        if (s.matches(".*(light|dawn|lamp|emit|reveal|reflect|sense|mark|ward|radian).*")) return Theme.LIGHT;
        if (s.matches(".*(sound|resonate|echo|silence|disrupt|chord).*")) return Theme.SOUND;
        if (s.matches(".*(grow|bloom|verdant).*")) return Theme.NATURE;
        if (s.matches(".*(tao|soul|sanctum|pulse|sight).*")) return Theme.TAO;
        return Theme.PHYSICAL;
    }

    public static LivingEntity aimed(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition(), end = eye.add(p.getLookAngle().scale(range));
        var block = p.level().clip(new net.minecraft.world.level.ClipContext(eye, end, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
        end = block.getLocation();
        LivingEntity best = null; double bestDist = Double.MAX_VALUE;
        for (var e : p.level().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(eye, end).inflate(1), e -> e != p && e.isAlive() && !e.isSpectator())) {
            var hit = e.getBoundingBox().inflate(0.3).clip(eye, end);
            if (hit.isPresent() && eye.distanceToSqr(hit.get()) < bestDist) { bestDist = eye.distanceToSqr(hit.get()); best = e; }
        }
        return best;
    }
}
