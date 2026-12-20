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

    /**
     * A full cast: an aura flare at the caster, and at the target (what the caster looks at within 24 blocks, else
     * a spot in front) a beam, a burst, an expanding shockwave and a pillar. Lightning also draws a bolt from the sky.
     */
    public static void cast(ServerPlayer p, Theme theme, double power) {
        var level = (ServerLevel) p.level();
        Vec3 eye = p.getEyePosition();
        LivingEntity target = aimed(p, 24);
        Vec3 at = target != null ? target.position() : p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(4));
        double size = Math.max(1, Math.min(3, power));
        // Rendered effects (solid glowing geometry): a magic circle under the caster, a beam, and at the target an
        // energy sphere, a flash, a shockwave ring and a pillar.
        int rgb = color(theme); float sz = (float) size;
        eternia.vfx.SpellFx.spawn(level, p.position(), eternia.vfx.SpellFx.CIRCLE, rgb, 1.6f * sz, 24, null, 0);
        if (target != null) eternia.vfx.SpellFx.spawn(level, eye.add(0, -0.3, 0), eternia.vfx.SpellFx.BEAM, rgb, 0.22f * sz, 10,
            target.getBoundingBox().getCenter().subtract(eye.add(0, -0.3, 0)), (float) eye.distanceTo(target.getBoundingBox().getCenter()));
        eternia.vfx.SpellFx.spawn(level, at.add(0, 1, 0), eternia.vfx.SpellFx.SPHERE, rgb, 1.1f * sz, 14, null, 0);
        eternia.vfx.SpellFx.spawn(level, at.add(0, 1, 0), eternia.vfx.SpellFx.FLASH, rgb, 1.4f * sz, 8, null, 0);
        eternia.vfx.SpellFx.spawn(level, at, eternia.vfx.SpellFx.RING, rgb, 4.5f * sz, 14, null, 0);
        eternia.vfx.SpellFx.spawn(level, at, eternia.vfx.SpellFx.CIRCLE, rgb, 2.2f * sz, 20, null, 0);
        eternia.vfx.SpellFx.spawn(level, at, eternia.vfx.SpellFx.PILLAR, rgb, 0.7f * sz, 14, null, (float) (6 + 4 * size));
        if (theme == Theme.LIGHTNING) eternia.vfx.SpellFx.spawn(level, at, eternia.vfx.SpellFx.PILLAR, 0xd8e8ff, 0.35f, 6, null, 40);
        // Caster: a flare of the element around the body.
        level.sendParticles(theme.main, p.getX(), p.getY() + 1, p.getZ(), (int) (25 * size), 0.6, 0.8, 0.6, 0.06);
        add(new Shape(level, p.position(), theme, SPIRAL, 1.2 * size, 12, new int[1]));
        // Beam to the target.
        if (target != null) {
            Vec3 end = target.getBoundingBox().getCenter();
            int steps = (int) Math.min(48, eye.distanceTo(end) * 2.5);
            for (int i = 1; i <= steps; i++) {
                Vec3 q = eye.lerp(end, i / (double) steps);
                level.sendParticles(theme.main, q.x, q.y, q.z, 2, 0.05, 0.05, 0.05, 0.01);
                if (i % 3 == 0) level.sendParticles(theme.accent, q.x, q.y, q.z, 1, 0.1, 0.1, 0.1, 0.01);
            }
        }
        // Impact: burst, shockwave ring and a pillar of the element.
        level.sendParticles(theme.main, at.x, at.y + 1, at.z, (int) (45 * size), 0.5 * size, 0.7 * size, 0.5 * size, 0.18);
        level.sendParticles(theme.accent, at.x, at.y + 1, at.z, (int) (15 * size), 0.4 * size, 0.5 * size, 0.4 * size, 0.08);
        add(new Shape(level, at, theme, RING, 3.5 * size, 12, new int[1]));
        add(new Shape(level, at, theme, PILLAR, 3 + 2 * size, 10, new int[1]));
        if (theme == Theme.LIGHTNING) { // a jagged bolt from the sky onto the target, drawn in sparks
            var rnd = level.getRandom();
            double x = at.x, z = at.z, top = at.y + 14;
            for (double y = top; y > at.y; y -= 0.5) {
                x += (rnd.nextDouble() - 0.5) * 0.7; z += (rnd.nextDouble() - 0.5) * 0.7;
                double fx = at.x + (x - at.x) * (y - at.y) / 14, fz = at.z + (z - at.z) * (y - at.y) / 14;
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, fx, y, fz, 3, 0.05, 0.05, 0.05, 0);
                level.sendParticles(ParticleTypes.END_ROD, fx, y, fz, 1, 0, 0, 0, 0);
            }
        }
        if (theme == Theme.FIRE || theme == Theme.EARTH)
            level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 0.5, at.z, (int) size, 0.4, 0.2, 0.4, 0);
        level.playSound(null, at.x, at.y, at.z, theme.sound, SoundSource.PLAYERS, 0.9f, 0.9f + (float) (0.2 / size));
    }

    /** A cast on yourself (buffs and wards): a rising spiral and a ring at your feet. */
    public static void self(ServerPlayer p, Theme theme, double power) {
        var level = (ServerLevel) p.level();
        double size = Math.max(1, Math.min(3, power));
        level.sendParticles(theme.main, p.getX(), p.getY() + 1, p.getZ(), (int) (30 * size), 0.5, 0.9, 0.5, 0.05);
        int rgb = color(theme); float sz = (float) size;
        eternia.vfx.SpellFx.spawn(level, p.position(), eternia.vfx.SpellFx.CIRCLE, rgb, 2.2f * sz, 28, null, 0);
        eternia.vfx.SpellFx.spawn(level, p.position(), eternia.vfx.SpellFx.PILLAR, rgb, 0.9f * sz, 16, null, 5f * sz);
        eternia.vfx.SpellFx.spawn(level, p.position(), eternia.vfx.SpellFx.RING, rgb, 3.5f * sz, 12, null, 0);
        eternia.vfx.SpellFx.spawn(level, p.position().add(0, 1, 0), eternia.vfx.SpellFx.DOME, rgb, 1.6f * sz, 12, null, 0);
        add(new Shape(level, p.position(), theme, SPIRAL, 1.4 * size, 16, new int[1]));
        add(new Shape(level, p.position(), theme, RING, 2.5 * size, 10, new int[1]));
        level.playSound(null, p.blockPosition(), theme.sound, SoundSource.PLAYERS, 0.7f, 1.2f);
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
