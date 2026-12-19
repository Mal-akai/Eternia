package eternia.model;

/**
 * Forward kinematics: turns a {@link Pose} into a transform for every bone, in model space.
 *
 * Runs identically on client and server (pure Java, deterministic, no allocation after construction).
 * The client uses it to draw; the server uses the same numbers for bone-based hit detection, so an
 * attack connects where the animation shows it, not where a fixed box says it should.
 *
 * Space: model space in blocks, Bedrock X negated (Minecraft's convention), origin at the entity's feet,
 * facing the model's authored forward direction. Callers apply the entity's position, yaw and scale.
 * Transform order per bone matches GeckoLib 4 so the old visuals line up: parent, then translate by
 * animated position, move to pivot, rotate Z then Y then X, scale, move back from pivot.
 * VERIFY IN GAME against the first rendered model; the order is from GeckoLib's documented behaviour.
 */
public final class Rig {
    private final GeoModel model;
    private final int[] parent;
    private final float[] pivot;     // per bone, blocks, X negated
    /** Per bone 3x4 affine matrix, row-major: [r00 r01 r02 tx, r10 r11 r12 ty, r20 r21 r22 tz]. */
    private final float[] m;
    private final float[] local = new float[12];

    public Rig(GeoModel model) {
        this.model = model;
        int n = model.bones.size();
        parent = new int[n];
        pivot = new float[n * 3];
        m = new float[n * 12];
        for (int i = 0; i < n; i++) {
            parent[i] = model.parentOf(i);
            float[] p = model.bones.get(i).pivot();
            pivot[i * 3] = -p[0] / 16f; pivot[i * 3 + 1] = p[1] / 16f; pivot[i * 3 + 2] = p[2] / 16f;
        }
    }

    public GeoModel model() { return model; }

    /** Recomputes every bone transform from {@code pose}. Parents precede children, so one pass is enough. */
    public void solve(Pose pose) {
        for (int b = 0; b < parent.length; b++) {
            int o = b * 3;
            float px = pivot[o], py = pivot[o + 1], pz = pivot[o + 2];
            float tx = pose.posX(b) / 16f, ty = pose.posY(b) / 16f, tz = pose.posZ(b) / 16f;
            // R = Rz * Ry * Rx, then scale columns.
            float cx = (float) Math.cos(pose.rotX(b)), sx = (float) Math.sin(pose.rotX(b));
            float cy = (float) Math.cos(pose.rotY(b)), sy = (float) Math.sin(pose.rotY(b));
            float cz = (float) Math.cos(pose.rotZ(b)), sz = (float) Math.sin(pose.rotZ(b));
            float r00 = cz * cy, r01 = cz * sy * sx - sz * cx, r02 = cz * sy * cx + sz * sx;
            float r10 = sz * cy, r11 = sz * sy * sx + cz * cx, r12 = sz * sy * cx - cz * sx;
            float r20 = -sy,     r21 = cy * sx,                r22 = cy * cx;
            float kx = pose.scaleX(b), ky = pose.scaleY(b), kz = pose.scaleZ(b);
            r00 *= kx; r10 *= kx; r20 *= kx;
            r01 *= ky; r11 *= ky; r21 *= ky;
            r02 *= kz; r12 *= kz; r22 *= kz;
            // local = T(t) * T(pivot) * R*S * T(-pivot)
            local[0] = r00; local[1] = r01; local[2] = r02;  local[3] = tx + px - (r00 * px + r01 * py + r02 * pz);
            local[4] = r10; local[5] = r11; local[6] = r12;  local[7] = ty + py - (r10 * px + r11 * py + r12 * pz);
            local[8] = r20; local[9] = r21; local[10] = r22; local[11] = tz + pz - (r20 * px + r21 * py + r22 * pz);
            int p = parent[b];
            if (p < 0) System.arraycopy(local, 0, m, b * 12, 12);
            else multiply(m, p * 12, local, m, b * 12);
        }
    }

    /** Model-space position (blocks) of a point given in the bone's rest-pose model space (pixels, as authored). */
    public void locate(int bone, float x, float y, float z, float[] out) {
        float bx = -x / 16f, by = y / 16f, bz = z / 16f;
        int o = bone * 12;
        out[0] = m[o] * bx + m[o + 1] * by + m[o + 2] * bz + m[o + 3];
        out[1] = m[o + 4] * bx + m[o + 5] * by + m[o + 6] * bz + m[o + 7];
        out[2] = m[o + 8] * bx + m[o + 9] * by + m[o + 10] * bz + m[o + 11];
    }

    /** Model-space position (blocks) of a bone's pivot. */
    public void pivotOf(int bone, float[] out) {
        float[] p = model.bones.get(bone).pivot();
        locate(bone, p[0], p[1], p[2], out);
    }

    /** Copies the bone's 3x4 matrix (row-major) into {@code out[off..off+11]} for the renderer. */
    public void matrix(int bone, float[] out, int off) { System.arraycopy(m, bone * 12, out, off, 12); }

    private static void multiply(float[] a, int ao, float[] b, float[] out, int oo) {
        float a00 = a[ao], a01 = a[ao + 1], a02 = a[ao + 2], a03 = a[ao + 3];
        float a10 = a[ao + 4], a11 = a[ao + 5], a12 = a[ao + 6], a13 = a[ao + 7];
        float a20 = a[ao + 8], a21 = a[ao + 9], a22 = a[ao + 10], a23 = a[ao + 11];
        for (int r = 0; r < 3; r++) {
            float x0 = r == 0 ? a00 : r == 1 ? a10 : a20, x1 = r == 0 ? a01 : r == 1 ? a11 : a21;
            float x2 = r == 0 ? a02 : r == 1 ? a12 : a22, x3 = r == 0 ? a03 : r == 1 ? a13 : a23;
            out[oo + r * 4]     = x0 * b[0] + x1 * b[4] + x2 * b[8];
            out[oo + r * 4 + 1] = x0 * b[1] + x1 * b[5] + x2 * b[9];
            out[oo + r * 4 + 2] = x0 * b[2] + x1 * b[6] + x2 * b[10];
            out[oo + r * 4 + 3] = x0 * b[3] + x1 * b[7] + x2 * b[11] + x3;
        }
    }
}
