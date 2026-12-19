package eternia.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.Reader;
import java.util.*;

/**
 * Bedrock-format keyframe animation (as used by Dragonkind's .animation.json files), replacing GeckoLib.
 * Supports what the authored files use: timestamp -> [x, y, z] keyframes, linear interpolation,
 * rotation/position/scale channels, loop true or false (false holds the last frame).
 */
public final class GeoAnimation {
    public static final int ROTATION = 0, POSITION = 1, SCALE = 2;
    private static final String[] CHANNELS = {"rotation", "position", "scale"};

    public final String name;
    public final float length;   // seconds
    public final boolean loop;
    /** bone name -> channel index -> track (null when that channel is not animated). */
    final Map<String, Track[]> tracks;

    /** Sorted keyframe times (seconds) with one [x, y, z] value per time. */
    record Track(float[] times, float[][] values) {
        void sample(float t, float[] out) {
            int n = times.length;
            if (n == 1 || t <= times[0]) { copy(values[0], out); return; }
            if (t >= times[n - 1]) { copy(values[n - 1], out); return; }
            int hi = Arrays.binarySearch(times, t);
            if (hi >= 0) { copy(values[hi], out); return; }
            hi = -hi - 1;
            int lo = hi - 1;
            float f = (t - times[lo]) / (times[hi] - times[lo]);
            for (int i = 0; i < 3; i++) out[i] = values[lo][i] + (values[hi][i] - values[lo][i]) * f;
        }
        private static void copy(float[] v, float[] out) { out[0] = v[0]; out[1] = v[1]; out[2] = v[2]; }
    }

    private GeoAnimation(String name, float length, boolean loop, Map<String, Track[]> tracks) {
        this.name = name; this.length = length; this.loop = loop; this.tracks = Map.copyOf(tracks);
    }

    public Set<String> bones() { return tracks.keySet(); }

    /** Maps elapsed seconds onto the animation timeline (wraps when looping, otherwise holds the end). */
    public float localTime(float elapsed) {
        if (length <= 0) return 0;
        if (loop) { float t = elapsed % length; return t < 0 ? t + length : t; }
        return Math.min(Math.max(elapsed, 0), length);
    }

    public boolean finished(float elapsed) { return !loop && elapsed >= length; }

    /**
     * Writes this animation's value for one bone and channel into {@code out}.
     * Returns false (and leaves {@code out} untouched) when the animation does not drive that channel.
     */
    public boolean sample(String bone, int channel, float elapsed, float[] out) {
        Track[] t = tracks.get(bone);
        if (t == null || t[channel] == null) return false;
        t[channel].sample(localTime(elapsed), out);
        return true;
    }

    /** Reads every animation in a Bedrock animation file. */
    public static Map<String, GeoAnimation> read(Reader in) {
        JsonObject root = JsonParser.parseReader(in).getAsJsonObject().getAsJsonObject("animations");
        var out = new LinkedHashMap<String, GeoAnimation>();
        for (var e : root.entrySet()) {
            JsonObject a = e.getValue().getAsJsonObject();
            float length = a.has("animation_length") ? a.get("animation_length").getAsFloat() : 0f;
            boolean loop = a.has("loop") && a.get("loop").isJsonPrimitive() && a.get("loop").getAsJsonPrimitive().isBoolean()
                && a.get("loop").getAsBoolean();
            var tracks = new LinkedHashMap<String, Track[]>();
            if (a.has("bones")) for (var b : a.getAsJsonObject("bones").entrySet()) {
                Track[] ch = new Track[3];
                JsonObject bo = b.getValue().getAsJsonObject();
                for (int c = 0; c < 3; c++) if (bo.has(CHANNELS[c])) ch[c] = track(bo.get(CHANNELS[c]));
                tracks.put(b.getKey(), ch);
            }
            out.put(e.getKey(), new GeoAnimation(e.getKey(), length, loop, tracks));
        }
        return out;
    }

    private static Track track(JsonElement e) {
        if (e.isJsonArray()) return new Track(new float[]{0}, new float[][]{vec(e.getAsJsonArray())});
        var sorted = new TreeMap<Float, float[]>();
        for (var k : e.getAsJsonObject().entrySet()) {
            JsonElement v = k.getValue();
            // Bedrock also allows {"post": [x,y,z]} / {"pre": .., "post": ..}; take "post" for a linear track.
            JsonArray arr = v.isJsonArray() ? v.getAsJsonArray()
                : v.getAsJsonObject().has("post") ? v.getAsJsonObject().getAsJsonArray("post") : v.getAsJsonObject().getAsJsonArray("pre");
            sorted.put(Float.parseFloat(k.getKey()), vec(arr));
        }
        float[] times = new float[sorted.size()];
        float[][] values = new float[sorted.size()][];
        int i = 0;
        for (var k : sorted.entrySet()) { times[i] = k.getKey(); values[i++] = k.getValue(); }
        return new Track(times, values);
    }

    private static float[] vec(JsonArray a) {
        if (a.size() == 1) { float s = a.get(0).getAsFloat(); return new float[]{s, s, s}; }
        return new float[]{a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()};
    }
}
