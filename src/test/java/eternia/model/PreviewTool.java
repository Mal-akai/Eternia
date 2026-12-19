package eternia.model;

import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileReader;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * Offline preview: draws a model through Eternia's own engine (mesh, animator, rig) from the side, front and
 * top, optionally at several moments of an animation. Textured per face with simple lighting.
 * Usage: java ... PreviewTool <geo.json> <animation.json|-> <texture.png> <out.png> [animation] [frames]
 */
public final class PreviewTool {
    public static void main(String[] args) throws Exception {
        GeoModel model;
        try (var r = new FileReader(args[0])) { model = GeoModel.read(r); }
        Map<String, GeoAnimation> lib = args[1].equals("-") ? Map.of() : GeoAnimation.read(new FileReader(args[1]));
        BufferedImage tex = ImageIO.read(new File(args[2]));
        String clip = args.length > 4 ? args[4] : null;
        int frames = args.length > 5 ? Integer.parseInt(args[5]) : 1;
        Mesh mesh = Mesh.bake(model);
        int cell = 300, views = 3;
        BufferedImage out = new BufferedImage(cell * views, cell * frames, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(34, 36, 42)); g.fillRect(0, 0, out.getWidth(), out.getHeight());
        Animator an = new Animator(model, lib);
        Animator.Layer body = an.layer("body", 0);
        if (clip != null) body.play(clip, 0);
        Pose pose = new Pose(model); Rig rig = new Rig(model);
        float length = clip == null ? 0 : lib.get(clip).length;
        for (int f = 0; f < frames; f++) {
            float ticks = frames == 1 ? 0 : length * 20f * f / (frames - 1);
            an.pose(pose, ticks); rig.solve(pose);
            for (int v = 0; v < views; v++) draw(g, mesh, rig, model, tex, v, v * cell, f * cell, cell);
            g.setColor(Color.LIGHT_GRAY); g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
            if (clip != null) g.drawString(clip + "  t=" + String.format("%.2fs", ticks / 20f), 6, f * cell + 14);
        }
        g.setColor(Color.GRAY);
        String[] names = {"side", "front", "top"};
        for (int v = 0; v < views; v++) g.drawString(names[v], v * cell + 6, out.getHeight() - 6);
        ImageIO.write(out, "png", new File(args[3]));
    }

    private record Tri(Path2D shape, double depth, Color color) {}

    private static void draw(Graphics2D g, Mesh mesh, Rig rig, GeoModel model, BufferedImage tex, int view, int ox, int oy, int cell) {
        List<Tri> polys = new ArrayList<>();
        float[] m = new float[12];
        double scale = cell / 5.5;
        double cx = ox + cell / 2.0, cy = oy + cell * (view == 2 ? 0.5 : 0.82);
        for (int b = 0; b + 1 < mesh.start.length; b++) {
            rig.matrix(b, m, 0);
            for (int q = mesh.start[b]; q < mesh.start[b + 1]; q++) {
                int p = q * Mesh.QUAD;
                float[] d = mesh.data;
                Path2D path = new Path2D.Double();
                double depth = 0, uSum = 0, vSum = 0;
                for (int k = 0; k < 4; k++) {
                    int o = p + k * 5;
                    float x = d[o], y = d[o + 1], z = d[o + 2];
                    double wx = m[0] * x + m[1] * y + m[2] * z + m[3], wy = m[4] * x + m[5] * y + m[6] * z + m[7], wz = m[8] * x + m[9] * y + m[10] * z + m[11];
                    double sx, sy, dep;
                    if (view == 0) { sx = -wz; sy = -wy; dep = -wx; }       // side: viewer on +X looking toward -X
                    else if (view == 1) { sx = wx; sy = -wy; dep = wz; }    // front: viewer at -Z (the model faces -Z)
                    else { sx = wx; sy = wz; dep = -wy; }                  // top: viewer above, looking down
                    sx = cx + sx * scale; sy = cy + sy * scale;
                    if (k == 0) path.moveTo(sx, sy); else path.lineTo(sx, sy);
                    depth += dep; uSum += d[o + 3]; vSum += d[o + 4];
                }
                path.closePath();
                float nx = d[p + 20], ny = d[p + 21], nz = d[p + 22];
                double tnx = m[0] * nx + m[1] * ny + m[2] * nz, tny = m[4] * nx + m[5] * ny + m[6] * nz, tnz = m[8] * nx + m[9] * ny + m[10] * nz;
                double len = Math.sqrt(tnx * tnx + tny * tny + tnz * tnz) + 1e-9;
                double light = 0.45 + 0.55 * Math.max(0, (0.4 * tnx + 0.8 * tny - 0.45 * tnz) / len);
                int tx = Math.min(tex.getWidth() - 1, Math.max(0, (int) (uSum / 4 * tex.getWidth())));
                int ty = Math.min(tex.getHeight() - 1, Math.max(0, (int) (vSum / 4 * tex.getHeight())));
                int argb = tex.getRGB(tx, ty);
                if ((argb >>> 24) < 16) continue;
                Color c = new Color(clamp(((argb >> 16) & 255) * light), clamp(((argb >> 8) & 255) * light), clamp((argb & 255) * light));
                polys.add(new Tri(path, depth / 4, c));
            }
        }
        polys.sort(Comparator.comparingDouble(Tri::depth).reversed());
        Shape clip = g.getClip();
        g.setClip(ox, oy, cell, cell);
        for (Tri t : polys) { g.setColor(t.color); g.fill(t.shape); g.setColor(t.color.darker()); g.draw(t.shape); }
        g.setClip(clip);
    }

    private static int clamp(double v) { return (int) Math.max(0, Math.min(255, v)); }
}
