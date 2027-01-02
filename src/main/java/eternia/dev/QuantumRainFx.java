package eternia.dev;

import eternia.vfx.ImpactFrame;
import eternia.vfx.SpellFx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Quantum Rain's look as an ultimate (GOD, 21 Dec, with two anime references): during the charge the sky over the
 * target fills with big, vivid four-point stars; when it breaks, five stacked magic circles open overhead and every
 * wave drops a storm of light lances, each falling through two halo rings and blasting a small crater where it lands.
 * Damage stays in {@link EventHorizon}; this adds the spectacle and the terrain damage. PROVISIONAL numbers.
 */
final class QuantumRainFx {
    private QuantumRainFx() {}
    static final int[] VIVID = {0xff3df5, 0xfff35a, 0x3dffc8, 0x9b6bff, 0xffffff, 0x5ad1ff, 0xff7a3d};
    static final float HEIGHT = 26f;
    /** Blocks broken per cast at most, and per lance; nothing unbreakable, very hard or holding contents. */
    static final int MAX_BLOCKS = 260, PER_LANCE = 14;

    record Lance(ServerLevel level, ServerPlayer caster, Vec3 at, int color, long lands, int[] budget) {}
    static final List<Lance> FALLING = new ArrayList<>();
    static boolean registered;

    static void register() {
        if (registered) return;
        registered = true;
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> tick());
    }

    /** Each tick of the charge: stars gather above the target, more and brighter as it nears release. */
    static void charge(ServerLevel level, Vec3 center, float radius, long left, long total) {
        register();
        float done = 1f - (float) left / total;
        int count = done > 0.7f ? 3 : done > 0.35f ? 2 : 1;
        var rnd = level.getRandom();
        for (int i = 0; i < count; i++) {
            double a = rnd.nextDouble() * Math.PI * 2, d = radius * Math.sqrt(rnd.nextDouble());
            Vec3 at = center.add(Math.cos(a) * d, 7 + rnd.nextDouble() * 15, Math.sin(a) * d);
            float size = 0.8f + rnd.nextFloat() * (1.5f + 2.5f * done);
            SpellFx.spawn(level, at, SpellFx.RAIN_SPARKLE, VIVID[rnd.nextInt(VIVID.length)], size, 18 + rnd.nextInt(26), null, 0, eternia.power.Vfx.Theme.LIGHT);
        }
        if (left % 10 == 0) {
            SpellFx.spawn(level, center.add(0, 0.1, 0), SpellFx.CIRCLE, 0xff6af0, radius * (0.6f + 0.4f * done), 14, null, 0, eternia.power.Vfx.Theme.LIGHT);
            level.sendParticles(ParticleTypes.END_ROD, center.x, center.y + 10, center.z, 20, radius * 0.5, 6, radius * 0.5, 0.02);
        }
    }

    /** The release: five stacked sigils overhead, one per element of the spectrum, and a ground circle. */
    static void open(ServerLevel level, Vec3 center, float radius, int[] colors) {
        register();
        for (int i = 0; i < colors.length; i++)
            SpellFx.spawn(level, center.add(0, HEIGHT - 6 + i * 2.2, 0), SpellFx.CIRCLE, colors[i], radius * (1.0f - i * 0.12f), 70, null, 0, eternia.power.Vfx.Theme.LIGHT);
        SpellFx.spawn(level, center.add(0, 0.15, 0), SpellFx.CIRCLE, 0xffffff, radius * 1.1f, 70, null, 0, eternia.power.Vfx.Theme.LIGHT);
        SpellFx.spawn(level, center.add(0, HEIGHT, 0), SpellFx.FLASH, 0xffffff, 6f, 16, null, 0, eternia.power.Vfx.Theme.LIGHT);
        level.playSound(null, BlockPos.containing(center), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 2f, 0.6f);
    }

    /** One wave: a storm of lances in the wave's colour, landing a few ticks later across the area. */
    static void wave(ServerLevel level, ServerPlayer caster, Vec3 center, float radius, int color, int charges, int[] budget) {
        register();
        var rnd = level.getRandom();
        int lances = 6 + charges;
        for (int i = 0; i < lances; i++) {
            double a = rnd.nextDouble() * Math.PI * 2, d = radius * Math.sqrt(rnd.nextDouble());
            double x = center.x + Math.cos(a) * d, z = center.z + Math.sin(a) * d;
            int top = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
            double y = Math.min(top, center.y + 12);
            if (y < center.y - 12) y = center.y;
            Vec3 ground = new Vec3(x, y, z);
            int c = rnd.nextInt(3) == 0 ? VIVID[rnd.nextInt(VIVID.length)] : color;
            SpellFx.spawn(level, ground, SpellFx.RAIN_LANCE, c, 0.45f + rnd.nextFloat() * 0.35f, 26, null, HEIGHT, eternia.power.Vfx.Theme.LIGHT);
            FALLING.add(new Lance(level, caster, ground, c, level.getGameTime() + 6 + rnd.nextInt(3), budget));
        }
        level.playSound(null, BlockPos.containing(center), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 1.2f, 1.6f);
    }

    static void tick() {
        if (FALLING.isEmpty()) return;
        var it = FALLING.iterator();
        while (it.hasNext()) {
            var l = it.next();
            if (l.level().getGameTime() < l.lands()) continue;
            it.remove();
            land(l);
        }
    }

    static void land(Lance l) {
        var level = l.level();
        Vec3 at = l.at();
        SpellFx.spawn(level, at.add(0, 0.6, 0), SpellFx.FLASH, l.color(), 1.6f, 8, null, 0, eternia.power.Vfx.Theme.LIGHT);
        SpellFx.spawn(level, at.add(0, 0.05, 0), SpellFx.RING, l.color(), 3.5f, 12, null, 0, eternia.power.Vfx.Theme.LIGHT);
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 0.3, at.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 0.5, at.z, 10, 0.5, 0.5, 0.5, 0.15);
        crater(level, BlockPos.containing(at.x, at.y - 0.5, at.z), l.budget());
        if (level.getRandom().nextInt(4) == 0) level.playSound(null, BlockPos.containing(at), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.6f, 1.5f);
        if (l.caster() != null && l.caster().distanceToSqr(at) < 20 * 20 && level.getRandom().nextInt(6) == 0) ImpactFrame.play(l.caster(), at, 1, l.color());
    }

    /** A small crater: breaks ordinary blocks in a ball around the landing point (no drops, nothing with contents). */
    static void crater(ServerLevel level, BlockPos c, int[] budget) {
        int broken = 0;
        for (int dx = -2; dx <= 2; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -2; dz <= 2; dz++) {
            if (budget[0] <= 0 || broken >= PER_LANCE) return;
            if (dx * dx + dy * dy * 2 + dz * dz > 4) continue;
            var pos = c.offset(dx, dy, dz);
            var state = level.getBlockState(pos);
            if (state.isAir() || level.getBlockEntity(pos) != null) continue;
            float hard = state.getDestroySpeed(level, pos);
            if (hard < 0 || hard >= 40) continue;          // bedrock, obsidian and the like survive
            if (level.destroyBlock(pos, false)) { broken++; budget[0]--; }
        }
    }
}
