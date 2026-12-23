package eternia.forage;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/** Draws the glowing pickable parts of the plant being foraged. Purely visual; the server judges every pick. */
final class ForageClient {
    private ForageClient() {}
    static ForageState state;

    static void install() {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(ForageClient::tick);
    }

    static void receive(ForageState s) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        ForageState old = state;
        if (old != null && old.pos() == s.pos()) {
            int fresh = s.picked() & ~old.picked();
            for (int i = 0; i < s.spots().length / 4; i++) if ((fresh & 1 << i) != 0) burst(mc, s, i);
        }
        if (!s.active()) {
            if (s.gathered() > 0) {
                BlockPos p = BlockPos.of(s.pos());
                for (int k = 0; k < 6; k++) mc.level.addParticle(ParticleTypes.HAPPY_VILLAGER, p.getX() + Math.random(), p.getY() + .3 + Math.random() * .6, p.getZ() + Math.random(), 0, .02, 0);
            }
            state = null;
            return;
        }
        state = s;
    }

    static Vec3 at(ForageState s, int i) {
        BlockPos p = BlockPos.of(s.pos());
        float[] f = s.spots();
        return new Vec3(p.getX() + f[i * 4], p.getY() + f[i * 4 + 1], p.getZ() + f[i * 4 + 2]);
    }

    static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        ForageState s = state;
        if (s == null || mc.level == null || mc.player == null) return;
        if (mc.player.tickCount % 2 != 0) return;
        long now = mc.level.getGameTime();
        Vec3 eye = mc.player.getEyePosition(), look = mc.player.getViewVector(1f);
        int aimed = -1; double best = Foraging.PICK_RADIUS;
        int n = s.spots().length / 4;
        for (int i = 0; i < n; i++) {
            if ((s.picked() & 1 << i) != 0) continue;
            Vec3 to = at(s, i).subtract(eye); double along = to.dot(look);
            double d = to.subtract(look.scale(Math.max(0, along))).length();
            if (along > 0 && d < best) { best = d; aimed = i; }
        }
        for (int i = 0; i < n; i++) {
            if ((s.picked() & 1 << i) != 0) continue;
            double ripe = Foraging.ripeness(s.spots()[i * 4 + 3], now);
            Vec3 c = at(s, i);
            float size = (float) (.35 + .5 * ripe) + (i == aimed ? .35f : 0);
            int rgb = ripe > .8 ? mix(s.glow(), 0xffffff, .45) : s.glow();
            mc.level.addParticle(new DustParticleOptions(rgb, size), c.x, c.y, c.z, 0, 0, 0);
            if (ripe > .8 && mc.player.tickCount % 6 == 0) mc.level.addParticle(ParticleTypes.END_ROD, c.x, c.y, c.z, 0, .01, 0);
            if (i == aimed && mc.player.tickCount % 4 == 0)
                for (int k = 0; k < 6; k++) {
                    double a = k * Math.PI / 3 + now * .2;
                    mc.level.addParticle(new DustParticleOptions(0xffffff, .25f), c.x + Math.cos(a) * .09, c.y + Math.sin(a) * .09, c.z, 0, 0, 0);
                }
        }
    }

    static void burst(Minecraft mc, ForageState s, int i) {
        Vec3 c = at(s, i);
        for (int k = 0; k < 8; k++)
            mc.level.addParticle(new DustParticleOptions(s.glow(), .6f), c.x, c.y, c.z, (Math.random() - .5) * .12, Math.random() * .1, (Math.random() - .5) * .12);
    }

    static int mix(int a, int b, double t) {
        int r = (int) ((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t), g = (int) ((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t), bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return r << 16 | g << 8 | bl;
    }
}
