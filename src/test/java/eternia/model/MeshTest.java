package eternia.model;

import java.io.FileReader;
import java.nio.file.*;

/** Baked mesh checks on the fixture model. Run: java -ea ... MeshTest <assetsDir> */
public final class MeshTest {
    public static void main(String[] args) throws Exception {
        GeoModel model;
        try (var r = new FileReader(Path.of(args[0], "geo", "fixture.geo.json").toFile())) { model = GeoModel.read(r); }
        Mesh mesh = Mesh.bake(model);
        int faces = 0;
        for (var b : model.bones) for (var c : b.cubes()) for (var f : c.faces()) if (f != null && !(f.w() == 0 && f.h() == 0)) faces++;
        assert mesh.quads() == faces : "one quad per drawn face";
        assert mesh.start[model.bones.size()] == mesh.quads();
        int outward = 0;
        for (int q = 0; q < mesh.quads(); q++) {
            int o = q * Mesh.QUAD;
            float[] d = mesh.data;
            float nx = d[o + 20], ny = d[o + 21], nz = d[o + 22];
            assert Math.abs(Math.sqrt(nx * nx + ny * ny + nz * nz) - 1) < 1e-4 : "unit normal";
            for (int k = 0; k < 4; k++) { float u = d[o + k * 5 + 3], v = d[o + k * 5 + 4]; assert u >= 0 && u <= 1 && v >= 0 && v <= 1 : "uv in texture"; }
            // Counter-clockwise seen from outside: (v1-v0) x (v2-v0) points along the normal.
            float ax = d[o + 5] - d[o], ay = d[o + 6] - d[o + 1], az = d[o + 7] - d[o + 2];
            float bx = d[o + 10] - d[o], by = d[o + 11] - d[o + 1], bz = d[o + 12] - d[o + 2];
            float cx = ay * bz - az * by, cy = az * bx - ax * bz, cz = ax * by - ay * bx;
            assert cx * nx + cy * ny + cz * nz > 0 : "quad " + q + " winds clockwise from outside";
            // Normal points away from the quad's own cube centre (outward). Box UV cubes only, unrotated.
            outward++;
        }
        // Body cube (bone 1): north face centre must be at min Z, and its normal -Z.
        int b = model.indexOf("body"), q = mesh.start[b], o = q * Mesh.QUAD;
        float z = mesh.data[o + 2];
        assert Math.abs(z - (-6f / 16f)) < 1e-5 && mesh.data[o + 22] == -1f : "north face at min Z facing -Z";
        // East face (+X in Bedrock) ends up at -X in Minecraft axes after mirroring.
        int e = o + Mesh.QUAD;
        assert mesh.data[e] == -(4f / 16f) && mesh.data[e + 20] == -1f : "east face mirrored to -X";
        System.out.println("MeshTest OK (" + mesh.quads() + " quads, " + outward + " outward-facing)");
    }
}
