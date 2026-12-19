package eternia.model;

import java.io.FileReader;
import java.nio.file.*;
import java.util.*;

/** Bone kinematics and animation-driven hit timing. Run: java -ea ... StrikeTest <assetsDir> */
public final class StrikeTest {
    public static void main(String[] args) throws Exception {
        Path assets = Path.of(args[0]);
        int species = 0;
        try (var s = Files.list(assets.resolve("animations"))) {
            for (Path ap : s.sorted().toList()) {
                String name = ap.getFileName().toString().replace(".animation.json", "");
                GeoModel model;
                Map<String, GeoAnimation> lib;
                try (var r = new FileReader(assets.resolve("geo/" + name + ".geo.json").toFile())) { model = GeoModel.read(r); }
                try (var r = new FileReader(ap.toFile())) { lib = GeoAnimation.read(r); }
                species++;

                // 1. Rest pose: a root bone's pivot lands exactly where it was authored (blocks, X negated).
                var pose = new Pose(model); var rig = new Rig(model); float[] p = new float[3];
                rig.solve(pose);
                int root = 0;
                float[] auth = model.bones.get(root).pivot();
                rig.pivotOf(root, p);
                assert Math.abs(p[0] + auth[0] / 16f) < 1e-4 && Math.abs(p[1] - auth[1] / 16f) < 1e-4 && Math.abs(p[2] - auth[2] / 16f) < 1e-4 : "rest pivot moved";

                // 2. Server and client compute identical hit spheres at every tick (determinism).
                String jaw = model.indexOf("lowerjaw") >= 0 ? "lowerjaw" : "head";
                float[] tip = model.bones.get(model.indexOf(jaw)).pivot().clone();
                int len = Math.round(lib.get("animation.dragon.bite").length * 20);
                int[] window = Strike.suggestWindow(model, lib, "animation.dragon.bite", jaw, tip, 3);
                var strike = new Strike("animation.dragon.bite", len, List.of(new Strike.Volume(jaw, tip, 1.0f, window[0], window[1])));
                Animator server = new Animator(model, lib), client = new Animator(model, lib);
                var sl = server.layer("body", 0); var cl = client.layer("body", 0);
                int start = 1000;
                sl.play(strike.animation, start); cl.play(strike.animation, start);
                Pose sp = new Pose(model), cp = new Pose(model); Rig sr = new Rig(model), cr = new Rig(model);
                float[] a = new float[16], b = new float[16];
                int liveTicks = 0;
                for (int t = start; t <= start + len; t++) {
                    int na = strike.liveSpheres(server, sl, sp, sr, start, t, a), nb = strike.liveSpheres(client, cl, cp, cr, start, t, b);
                    assert na == nb;
                    for (int i = 0; i < na * 4; i++) assert a[i] == b[i] : "server/client disagree";
                    liveTicks += na;
                }
                assert liveTicks == window[1] - window[0] + 1 : "window size";
                assert window[0] >= 0 && window[1] <= len;

                // 3. The bite actually moves the jaw (otherwise a hit window would be meaningless).
                var probe = new Animator(model, lib); probe.layer("b", 0).play("animation.dragon.bite", 0);
                float min = Float.MAX_VALUE, max = -Float.MAX_VALUE;
                for (int t = 0; t <= len; t++) {
                    probe.pose(pose, t); rig.solve(pose); rig.locate(model.indexOf(jaw), tip[0], tip[1], tip[2], p);
                    float reach = (float) Math.sqrt(p[0] * p[0] + p[2] * p[2]);
                    min = Math.min(min, reach); max = Math.max(max, reach);
                }
                System.out.printf("%-10s bite %2d ticks, %s reach %.2f-%.2f blocks, hit window ticks %d-%d%n", name, len, jaw, min, max, window[0], window[1]);
                assert max - min > 0.05f : "bite does not move the " + jaw;
            }
        }
        System.out.println("StrikeTest OK (" + species + " species)");
    }
}
