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
        // Playback speed: changing speed mid-animation never jumps the pose, and time keeps moving forward.
        try (var r = new FileReader(assets.resolve("geo").toFile().listFiles()[0])) {
            GeoModel model = GeoModel.read(r);
            String file = model.id.replace("geometry.eternia.", "");
            Map<String, GeoAnimation> lib;
            Path ap = Files.list(assets.resolve("animations")).findFirst().orElseThrow();
            try (var r2 = new FileReader(ap.toFile())) { lib = GeoAnimation.read(r2); }
            String loopName = lib.values().stream().filter(a -> a.loop).findFirst().orElseThrow().name;
            var an = new Animator(model, lib); var layer = an.layer("body", 0); layer.play(loopName, 0);
            Pose a = new Pose(model), b = new Pose(model);
            an.pose(a, 17f); layer.speed(2.5f, 17f); an.pose(b, 17f);
            for (int i = 0; i < a.rot.length; i++) assert Math.abs(a.rot[i] - b.rot[i]) < 1e-5f : "speed change jumped the pose";
            layer.speed(0f, 20f); an.pose(a, 20f); an.pose(b, 60f);
            for (int i = 0; i < a.rot.length; i++) assert Math.abs(a.rot[i] - b.rot[i]) < 1e-5f : "speed 0 must freeze";
        }
        System.out.println("StrikeTest OK (" + species + " species, playback speed rebasing)");
    }
}
