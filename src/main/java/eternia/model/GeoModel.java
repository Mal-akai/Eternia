package eternia.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.Reader;
import java.util.*;

/**
 * Eternia's own loader for Bedrock-format geometry (format 1.12.0), replacing GeckoLib for Dragonkind.
 * Pure data: no Minecraft classes, so it can be unit-tested outside the game.
 *
 * Convention: values are kept exactly as authored in the file (pixels, degrees, Bedrock axes).
 * Conversion to the game's render space happens once, in {@link Baked}, so procedural code and
 * animation sampling never have to guess which space a number is in.
 */
public final class GeoModel {
    public final String id;
    public final int textureWidth, textureHeight;
    public final List<Bone> bones;              // parents always precede their children
    private final Map<String, Integer> index;

    public record Face(float u, float v, float w, float h) {}
    /** One authored box. {@code faces} holds north, east, south, west, up, down (null = not drawn). */
    public record Cube(float[] origin, float[] size, float[] pivot, float[] rotation, float inflate, boolean mirror, Face[] faces) {}
    public record Bone(String name, String parent, float[] pivot, float[] rotation, List<Cube> cubes) {}

    public static final String[] FACE_NAMES = {"north", "east", "south", "west", "up", "down"};

    private GeoModel(String id, int tw, int th, List<Bone> bones) {
        this.id = id; this.textureWidth = tw; this.textureHeight = th; this.bones = List.copyOf(bones);
        var m = new HashMap<String, Integer>();
        for (int i = 0; i < this.bones.size(); i++) m.put(this.bones.get(i).name(), i);
        this.index = Map.copyOf(m);
    }

    public int indexOf(String bone) { Integer i = index.get(bone); return i == null ? -1 : i; }
    public int parentOf(int bone) { var p = bones.get(bone).parent(); return p == null ? -1 : indexOf(p); }

    public static GeoModel read(Reader in) {
        JsonObject root = JsonParser.parseReader(in).getAsJsonObject();
        JsonObject geo = root.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
        JsonObject desc = geo.getAsJsonObject("description");
        String id = desc.get("identifier").getAsString();
        int tw = desc.get("texture_width").getAsInt(), th = desc.get("texture_height").getAsInt();
        var raw = new ArrayList<Bone>();
        for (JsonElement e : geo.getAsJsonArray("bones")) {
            JsonObject b = e.getAsJsonObject();
            var cubes = new ArrayList<Cube>();
            if (b.has("cubes")) for (JsonElement c : b.getAsJsonArray("cubes")) cubes.add(cube(c.getAsJsonObject(), tw, th));
            raw.add(new Bone(b.get("name").getAsString(), b.has("parent") ? b.get("parent").getAsString() : null,
                vec(b, "pivot"), vec(b, "rotation"), List.copyOf(cubes)));
        }
        return new GeoModel(id, tw, th, topological(raw));
    }

    private static Cube cube(JsonObject c, int tw, int th) {
        float[] size = vec(c, "size");
        boolean mirror = c.has("mirror") && c.get("mirror").getAsBoolean();
        Face[] faces = new Face[6];
        JsonElement uv = c.get("uv");
        if (uv.isJsonArray()) {
            // Classic box UV: the standard unfolded-box layout starting at (u, v).
            float u = uv.getAsJsonArray().get(0).getAsFloat(), v = uv.getAsJsonArray().get(1).getAsFloat();
            float x = size[0], y = size[1], z = size[2];
            faces[0] = new Face(u + z, v + z, x, y);              // north
            faces[1] = new Face(u, v + z, z, y);                  // east
            faces[2] = new Face(u + z + x + z, v + z, x, y);      // south
            faces[3] = new Face(u + z + x, v + z, z, y);          // west
            faces[4] = new Face(u + z, v, x, z);                  // up
            faces[5] = new Face(u + z + x, v + z, x, -z);         // down (flipped, as in Bedrock)
        } else {
            JsonObject per = uv.getAsJsonObject();
            for (int i = 0; i < 6; i++) {
                if (!per.has(FACE_NAMES[i])) continue;
                JsonObject f = per.getAsJsonObject(FACE_NAMES[i]);
                JsonArray at = f.getAsJsonArray("uv"), sz = f.getAsJsonArray("uv_size");
                faces[i] = new Face(at.get(0).getAsFloat(), at.get(1).getAsFloat(), sz.get(0).getAsFloat(), sz.get(1).getAsFloat());
            }
        }
        return new Cube(vec(c, "origin"), size, vec(c, "pivot"), vec(c, "rotation"),
            c.has("inflate") ? c.get("inflate").getAsFloat() : 0f, mirror, faces);
    }

    private static float[] vec(JsonObject o, String key) {
        if (!o.has(key)) return new float[3];
        JsonArray a = o.getAsJsonArray(key);
        return new float[]{a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()};
    }

    /** Reorders bones so every parent comes before its children; rejects missing parents and cycles. */
    private static List<Bone> topological(List<Bone> raw) {
        var byName = new LinkedHashMap<String, Bone>();
        for (Bone b : raw) if (byName.put(b.name(), b) != null) throw new IllegalArgumentException("duplicate bone " + b.name());
        var out = new ArrayList<Bone>(raw.size());
        var state = new HashMap<String, Integer>(); // 1 = visiting, 2 = done
        for (Bone b : raw) visit(b, byName, state, out);
        return out;
    }

    private static void visit(Bone b, Map<String, Bone> byName, Map<String, Integer> state, List<Bone> out) {
        Integer s = state.get(b.name());
        if (s != null) { if (s == 1) throw new IllegalArgumentException("bone cycle at " + b.name()); return; }
        state.put(b.name(), 1);
        if (b.parent() != null) {
            Bone p = byName.get(b.parent());
            if (p == null) throw new IllegalArgumentException("bone " + b.name() + " has missing parent " + b.parent());
            visit(p, byName, state, out);
        }
        state.put(b.name(), 2);
        out.add(b);
    }
}
