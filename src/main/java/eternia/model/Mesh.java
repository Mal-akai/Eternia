package eternia.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Geometry baked once per model: every cube face as a textured quad, grouped by bone.
 *
 * Built in Bedrock space with Blockbench's face conventions (as the files are authored), then mirrored on X
 * into Minecraft's axes, the same conversion GeckoLib applies. Positions are in blocks in the bone's rest
 * frame; at draw time each vertex goes through its bone's {@link Rig} matrix. UVs are normalised 0..1.
 * Pure Java: built and tested without the game.
 *
 * VERIFY IN GAME: face orientation and the "down" face's texture direction follow Blockbench's documented
 * layout; the debug texture on the rig test creature labels every face so mismatches are easy to report.
 */
public final class Mesh {
    /** Quads per bone: for bone b, quads [start[b], start[b+1]). Each quad: 4 vertices × (x, y, z, u, v) + normal (3). */
    public final int[] start;
    public final float[] data;
    public static final int QUAD = 4 * 5 + 3;

    private Mesh(int[] start, float[] data) { this.start = start; this.data = data; }

    public int quads() { return data.length / QUAD; }

    /** How far the model reaches from its feet at rest, sideways and up, in blocks. */
    public float reach() {
        float far = 0;
        for (int p = 0; p < data.length; p += QUAD) for (int v = p; v < p + 20; v += 5)
            far = Math.max(far, data[v] * data[v] + data[v + 1] * data[v + 1] + data[v + 2] * data[v + 2]);
        return (float) Math.sqrt(far);
    }

    /** Only the quads {@code keep} accepts, given where each one's four corners are in the texture: u, v, u, v... */
    public Mesh only(java.util.function.Predicate<float[]> keep) {
        int n = start.length - 1, kept = 0;
        int[] starts = new int[n + 1];
        float[] out = new float[data.length], uv = new float[8];
        for (int b = 0; b < n; b++) {
            starts[b] = kept;
            for (int q = start[b]; q < start[b + 1]; q++) {
                for (int k = 0; k < 4; k++) { uv[k * 2] = data[q * QUAD + k * 5 + 3]; uv[k * 2 + 1] = data[q * QUAD + k * 5 + 4]; }
                if (keep.test(uv)) System.arraycopy(data, q * QUAD, out, kept++ * QUAD, QUAD);
            }
        }
        starts[n] = kept;
        return new Mesh(starts, java.util.Arrays.copyOf(out, kept * QUAD));
    }

    public static Mesh bake(GeoModel model) {
        var quads = new ArrayList<float[]>();
        int n = model.bones.size();
        int[] start = new int[n + 1];
        for (int b = 0; b < n; b++) {
            start[b] = quads.size();
            for (GeoModel.Cube c : model.bones.get(b).cubes()) cube(c, model.textureWidth, model.textureHeight, quads);
        }
        start[n] = quads.size();
        float[] data = new float[quads.size() * QUAD];
        for (int i = 0; i < quads.size(); i++) System.arraycopy(quads.get(i), 0, data, i * QUAD, QUAD);
        return new Mesh(start, data);
    }

    // Corner selectors for each face, top-left, top-right, bottom-right, bottom-left as seen from outside
    // (Blockbench convention). Each corner = {x: 0 min / 1 max, y, z} in Bedrock space.
    private static final int[][][] CORNERS = {
        {{1,1,0},{0,1,0},{0,0,0},{1,0,0}},   // north (-Z): east (+X) on the viewer's left
        {{1,1,1},{1,1,0},{1,0,0},{1,0,1}},   // east  (+X): south (+Z) on the left
        {{0,1,1},{1,1,1},{1,0,1},{0,0,1}},   // south (+Z): west (-X) on the left
        {{0,1,0},{0,1,1},{0,0,1},{0,0,0}},   // west  (-X): north (-Z) on the left
        {{0,1,0},{1,1,0},{1,1,1},{0,1,1}},   // up    (+Y): texture top = north
        {{0,0,1},{1,0,1},{1,0,0},{0,0,0}},   // down  (-Y): texture top = south
    };
    private static final float[][] NORMALS = {{0,0,-1},{1,0,0},{0,0,1},{-1,0,0},{0,1,0},{0,-1,0}};

    private static void cube(GeoModel.Cube c, int tw, int th, List<float[]> out) {
        float g = c.inflate();
        float[] lo = {c.origin()[0] - g, c.origin()[1] - g, c.origin()[2] - g};
        float[] hi = {c.origin()[0] + c.size()[0] + g, c.origin()[1] + c.size()[1] + g, c.origin()[2] + c.size()[2] + g};
        // Cube rotation around its pivot, in the same converted convention as bones (radians, X and Y negated).
        float[] rot = c.rotation();
        boolean rotated = rot[0] != 0 || rot[1] != 0 || rot[2] != 0;
        float[] m = rotated ? rotation(Pose.rad(-rot[0]), Pose.rad(-rot[1]), Pose.rad(rot[2])) : null;
        float px = -c.pivot()[0] / 16f, py = c.pivot()[1] / 16f, pz = c.pivot()[2] / 16f;
        for (int f = 0; f < 6; f++) {
            GeoModel.Face face = c.faces()[f];
            if (face == null || face.w() == 0 && face.h() == 0) continue;
            float u0 = face.u(), v0 = face.v(), u1 = face.u() + face.w(), v1 = face.v() + face.h();
            if (c.mirror() && f != 4 && f != 5) { float t = u0; u0 = u1; u1 = t; }
            float[] us = {u0, u1, u1, u0}, vs = {v0, v0, v1, v1};
            float[] q = new float[QUAD];
            for (int k = 0; k < 4; k++) {
                int[] s = CORNERS[f][k];
                // Bedrock -> Minecraft axes: mirror X, pixels -> blocks.
                float x = -(s[0] == 1 ? hi[0] : lo[0]) / 16f, y = (s[1] == 1 ? hi[1] : lo[1]) / 16f, z = (s[2] == 1 ? hi[2] : lo[2]) / 16f;
                if (m != null) {
                    float dx = x - px, dy = y - py, dz = z - pz;
                    x = px + m[0] * dx + m[1] * dy + m[2] * dz;
                    y = py + m[3] * dx + m[4] * dy + m[5] * dz;
                    z = pz + m[6] * dx + m[7] * dy + m[8] * dz;
                }
                q[k * 5] = x; q[k * 5 + 1] = y; q[k * 5 + 2] = z;
                q[k * 5 + 3] = us[k] / tw; q[k * 5 + 4] = vs[k] / th;
            }
            // Blockbench's corner order is clockwise seen from outside; mirroring X turns it counter-clockwise,
            // which is the front-facing order the game expects. No reordering needed (checked by MeshTest).
            float nx = -NORMALS[f][0], ny = NORMALS[f][1], nz = NORMALS[f][2];
            if (m != null) { float ax = m[0] * nx + m[1] * ny + m[2] * nz, ay = m[3] * nx + m[4] * ny + m[5] * nz, az = m[6] * nx + m[7] * ny + m[8] * nz; nx = ax; ny = ay; nz = az; }
            q[20] = nx; q[21] = ny; q[22] = nz;
            out.add(q);
        }
    }

    /** R = Rz * Ry * Rx (row-major 3x3), matching {@link Rig}. */
    static float[] rotation(float rx, float ry, float rz) {
        float cx = (float) Math.cos(rx), sx = (float) Math.sin(rx), cy = (float) Math.cos(ry), sy = (float) Math.sin(ry);
        float cz = (float) Math.cos(rz), sz = (float) Math.sin(rz);
        return new float[]{
            cz * cy, cz * sy * sx - sz * cx, cz * sy * cx + sz * sx,
            sz * cy, sz * sy * sx + cz * cx, sz * sy * cx - cz * sx,
            -sy,     cy * sx,                cy * cx};
    }
}
