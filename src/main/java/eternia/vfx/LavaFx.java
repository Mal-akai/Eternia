package eternia.vfx;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Arrays;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;

/**
 * Molten ground ({@link SpellFx#MOLTEN}): a skin of lava over the tops of the real blocks, and down their sides, that
 * spreads from the middle and cools from the rim. It is only drawn. The lie of the land is read once, when it appears.
 */
final class LavaFx {
    private LavaFx() {}
    private static final Identifier MOLTEN = SpellFxRenderer.tex("molten");
    private static final float LIFT = .035f;
    /** For each block of ground: its corner from the middle, its height, how far out it is, and the height of the ground north, south, west and east of it. */
    static final int STRIDE = 8;

    static float[] survey(SpellFx e) {
        Level w = e.level(); double r = e.size(); int n = (int) Math.ceil(r) + 1, cx = (int) Math.floor(e.getX()), cz = (int) Math.floor(e.getZ()), up = r > 6 ? 8 : 3, side = 2 * n + 3;
        float[] top = new float[side * side]; Arrays.fill(top, Float.NaN);
        var p = new BlockPos.MutableBlockPos();
        for (int i = 0; i < side; i++) for (int j = 0; j < side; j++) {
            int y = (int) Math.floor(e.getY()) + up; p.set(cx + i - n - 1, y, cz + j - n - 1);
            for (; y >= e.getY() - up - 1; y--) {
                var s = w.getBlockState(p.setY(y));
                if (!s.getFluidState().isEmpty()) break;
                var shape = s.getCollisionShape(w, p);
                if (!shape.isEmpty()) { if (y < Math.floor(e.getY()) + up) top[i * side + j] = (float) (y + shape.max(Direction.Axis.Y) - e.getY()); break; }
            }
        }
        float[] out = new float[(2 * n + 1) * (2 * n + 1) * STRIDE]; int k = 0;
        for (int i = 1; i < side - 1; i++) for (int j = 1; j < side - 1; j++) {
            float h = top[i * side + j]; int x = cx + i - n - 1, z = cz + j - n - 1; double d = Math.hypot(x + .5 - e.getX(), z + .5 - e.getZ());
            double ragged = d + (((x * 73856093 ^ z * 19349663) >> 5 & 7) / 7. - .5) * Math.min(1.8, r * .5);
            if (Float.isNaN(h) || ragged > r) continue;
            out[k] = (float) (x - e.getX()); out[k + 1] = (float) (z - e.getZ()); out[k + 2] = h; out[k + 3] = (float) Math.max(0, ragged);
            out[k + 4] = top[i * side + j - 1]; out[k + 5] = top[i * side + j + 1]; out[k + 6] = top[(i - 1) * side + j]; out[k + 7] = top[(i + 1) * side + j]; k += STRIDE;
        }
        return Arrays.copyOf(out, k);
    }

    static void draw(SubmitNodeCollector out, PoseStack pose, SpellFxRenderer.State s) {
        float[] at = s.ground; if (at == null) return;
        float t = s.t, reach = s.size * Math.min(1, t / Math.min(12f, s.life * .3f)), left = s.life - t, slide = t * .0016f;
        float ox = (float) (s.x - Math.floor(s.x / 8) * 8), oz = (float) (s.z - Math.floor(s.z / 8) * 8);
        out.submitCustomGeometry(pose, RenderTypes.eyes(MOLTEN), (p, b) -> {
            for (int i = 0; i < at.length; i += STRIDE) {
                float d = at[i + 3]; if (d > reach) continue;
                float a = Math.min(1, Math.min((reach - d) * .7f + .3f, (left - d / s.size * 8) / 10f)); if (a <= .02f) continue;
                float x = at[i], z = at[i + 1], y = at[i + 2] + LIFT, u = (x + ox) / 8 + slide, v = (z + oz) / 8 + slide * .6f; int c = SpellFxRenderer.argb(0xffffff, a * .94f);
                SpellFxRenderer.v(b, p, x, y, z, u, v, c); SpellFxRenderer.v(b, p, x, y, z + 1, u, v + .125f, c); SpellFxRenderer.v(b, p, x + 1, y, z + 1, u + .125f, v + .125f, c); SpellFxRenderer.v(b, p, x + 1, y, z, u + .125f, v, c);
                for (int k = 0; k < 4; k++) {          // running down the step
                    float low = at[i + 4 + k]; if (!(low < at[i + 2] - .1f)) continue;
                    float x0 = k == 3 ? x + 1 + LIFT : k == 2 ? x - LIFT : x, x1 = k < 2 ? x + 1 : x0, z0 = k == 1 ? z + 1 + LIFT : k == 0 ? z - LIFT : z, z1 = k < 2 ? z0 : z + 1, drop = Math.min(3, at[i + 2] - low), w0 = v - slide * 6, w1 = w0 + drop / 8;
                    SpellFxRenderer.v(b, p, x0, y, z0, u, w0, c); SpellFxRenderer.v(b, p, x0, y - drop, z0, u, w1, c); SpellFxRenderer.v(b, p, x1, y - drop, z1, u + .125f, w1, c); SpellFxRenderer.v(b, p, x1, y, z1, u + .125f, w0, c);
                    SpellFxRenderer.v(b, p, x1, y, z1, u + .125f, w0, c); SpellFxRenderer.v(b, p, x1, y - drop, z1, u + .125f, w1, c); SpellFxRenderer.v(b, p, x0, y - drop, z0, u, w1, c); SpellFxRenderer.v(b, p, x0, y, z0, u, w0, c);
                }
            }
        });
    }
}
