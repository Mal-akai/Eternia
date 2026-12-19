package eternia.model;

import java.io.FileReader;
import java.nio.file.*;
import java.util.*;

/** Loads every Dragonkind model and animation through Eternia's engine. Run: java -ea ... ModelEngineTest <assetsDir> */
public final class ModelEngineTest {
    public static void main(String[] args) throws Exception {
        Path assets = Path.of(args[0]);
        var models = new TreeMap<String, GeoModel>();
        try (var s = Files.list(assets.resolve("geo"))) {
            for (Path p : s.sorted().toList()) try (var r = new FileReader(p.toFile())) { models.put(p.getFileName().toString(), GeoModel.read(r)); }
        }
        var anims = new TreeMap<String, Map<String, GeoAnimation>>();
        try (var s = Files.list(assets.resolve("animations"))) {
            for (Path p : s.sorted().toList()) try (var r = new FileReader(p.toFile())) { anims.put(p.getFileName().toString(), GeoAnimation.read(r)); }
        }
        int bones = 0, cubes = 0, badUv = 0;
        for (var m : models.values()) {
            bones += m.bones.size();
            for (int i = 0; i < m.bones.size(); i++) {
                int p = m.parentOf(i);
                assert p < i : "parent after child in " + m.id;
                for (var c : m.bones.get(i).cubes()) {
                    cubes++;
                    for (var f : c.faces()) if (f != null) {
                        float u0 = Math.min(f.u(), f.u() + f.w()), u1 = Math.max(f.u(), f.u() + f.w());
                        float v0 = Math.min(f.v(), f.v() + f.h()), v1 = Math.max(f.v(), f.v() + f.h());
                        if (u0 < 0 || v0 < 0 || u1 > m.textureWidth + 0.01f || v1 > m.textureHeight + 0.01f) badUv++;
                    }
                }
            }
        }
        System.out.printf("models %d, bones %d, cubes %d, faces outside texture %d%n", models.size(), bones, cubes, badUv);

        // Play every animation of each species on its base model; check finite values and blend continuity.
        int played = 0, missingBones = 0, samples = 0;
        var missing = new TreeSet<String>();
        for (var e : anims.entrySet()) {
            String species = e.getKey().replace(".animation.json", "");
            GeoModel model = models.get(species + ".geo.json");
            assert model != null : "no base model for " + species;
            for (var a : e.getValue().values()) for (String b : a.bones()) if (model.indexOf(b) < 0) { missingBones++; missing.add(species + ":" + b); }
            var animator = new Animator(model, e.getValue());
            var body = animator.layer("body", 5);
            var pose = new Pose(model);
            float t = 0;
            String prev = null;
            for (var a : e.getValue().values()) {
                // Pose just before the switch, then right at the switch: must be identical (blend starts from it).
                if (prev != null) {
                    animator.pose(pose, t);
                    float[] before = pose.rot.clone();
                    body.play(a.name, t);
                    animator.pose(pose, t);
                    for (int i = 0; i < before.length; i++) assert Math.abs(before[i] - pose.rot[i]) < 1e-4f : "blend pop in " + a.name;
                } else body.play(a.name, t);
                played++;
                for (int k = 0; k < 120; k++) {
                    t += 0.5f;
                    animator.pose(pose, t);
                    samples++;
                    for (float v : pose.rot) assert Float.isFinite(v);
                    for (float v : pose.pos) assert Float.isFinite(v);
                    for (float v : pose.scale) assert Float.isFinite(v);
                }
                prev = a.name;
            }
        }
        System.out.printf("animations played %d, frames sampled %d, animated bones absent from base model %d%n", played, samples, missingBones);
        if (!missing.isEmpty()) System.out.println("  e.g. " + missing.stream().limit(8).toList());
        // Timeline rules.
        var any = anims.values().iterator().next().values().stream().filter(a -> !a.loop && a.length > 0).findFirst().orElseThrow();
        assert any.localTime(any.length * 3) == any.length : "non-loop must hold last frame";
        var loop = anims.values().iterator().next().values().stream().filter(a -> a.loop && a.length > 0).findFirst().orElseThrow();
        assert Math.abs(loop.localTime(loop.length * 2.5f) - loop.length * 0.5f) < 1e-3f : "loop must wrap";
        System.out.println("ModelEngineTest OK");
    }
}
