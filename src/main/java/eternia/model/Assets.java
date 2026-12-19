package eternia.model;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Loads models and animations packaged in the mod JAR, on server and client alike (the server needs them
 * for animation-driven hits). Cached for the lifetime of the game; packaged data never changes at runtime.
 * Paths: assets/<namespace>/geo/<name>.geo.json and assets/<namespace>/animations/<name>.animation.json.
 */
public final class Assets {
    private Assets() {}
    private static final Map<String, GeoModel> MODELS = new ConcurrentHashMap<>();
    private static final Map<String, Map<String, GeoAnimation>> ANIMATIONS = new ConcurrentHashMap<>();
    private static final Map<String, Mesh> MESHES = new ConcurrentHashMap<>();

    public static GeoModel model(String namespace, String name) {
        return MODELS.computeIfAbsent(namespace + ":" + name, k -> {
            try (var r = reader("assets/" + namespace + "/geo/" + name + ".geo.json")) { return GeoModel.read(r); }
            catch (Exception e) { throw new IllegalStateException("Eternia: cannot load model " + k, e); }
        });
    }

    public static Map<String, GeoAnimation> animations(String namespace, String name) {
        return ANIMATIONS.computeIfAbsent(namespace + ":" + name, k -> {
            try (var r = reader("assets/" + namespace + "/animations/" + name + ".animation.json")) { return GeoAnimation.read(r); }
            catch (Exception e) { throw new IllegalStateException("Eternia: cannot load animations " + k, e); }
        });
    }

    public static Mesh mesh(String namespace, String name) {
        return MESHES.computeIfAbsent(namespace + ":" + name, k -> Mesh.bake(model(namespace, name)));
    }

    private static InputStreamReader reader(String path) {
        InputStream in = Assets.class.getClassLoader().getResourceAsStream(path);
        if (in == null) throw new IllegalStateException("missing resource " + path);
        return new InputStreamReader(in, StandardCharsets.UTF_8);
    }
}
