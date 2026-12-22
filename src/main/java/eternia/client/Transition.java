package eternia.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Eternia's own menu intro and outro (Noxys, 21 Dec 2026: menus should animate in and out to match the animated
 * main menu he plays with). A menu grows from slightly small and settles with a soft overshoot as it opens, and
 * sinks and shrinks as it closes. Original code; nothing borrowed from other mods.
 */
public final class Transition {
    public static final long IN_MS = 260, OUT_MS = 170;
    private final long opened = System.currentTimeMillis();
    private long closing = -1;

    /** 0..1 progress of the opening. */
    public float in() { return Math.min(1f, (System.currentTimeMillis() - opened) / (float) IN_MS); }
    /** 0..1 progress of the closing (0 while open). */
    public float out() { return closing < 0 ? 0f : Math.min(1f, (System.currentTimeMillis() - closing) / (float) OUT_MS); }
    public boolean closing() { return closing >= 0; }
    public boolean closed() { return closing >= 0 && out() >= 1f; }
    /** True while the menu is still moving, so clicks are ignored until it settles. */
    public boolean busy() { return in() < 1f || closing(); }
    public void close() { if (closing < 0) closing = System.currentTimeMillis(); }

    /** Backdrop darkness multiplier, 0..1. */
    public float fade() { float a = easeOut(in()); return a * (1f - easeIn(out())); }

    /** Pushes the menu transform; pair with g.pose().popMatrix(). */
    public void push(GuiGraphicsExtractor g, int width, int height) {
        float t = in(), o = out();
        // Ease-out-back for a gentle settle, then a quick sink on close.
        float s = 0.9f + 0.1f * backOut(t) - 0.06f * easeIn(o);
        float dy = (1f - easeOut(t)) * 14f + easeIn(o) * 18f;
        g.pose().pushMatrix();
        g.pose().translate(width / 2f, height / 2f + dy);
        g.pose().scale(s, s);
        g.pose().translate(-width / 2f, -height / 2f);
    }

    /** Darkening colour for the backdrop with the current fade (argb in, argb out). */
    public int shade(int argb) {
        int a = (argb >>> 24) & 0xff;
        return ((int) (a * fade()) << 24) | (argb & 0xffffff);
    }

    static float easeOut(float t) { return 1f - (1f - t) * (1f - t) * (1f - t); }
    static float easeIn(float t) { return t * t * t; }
    static float backOut(float t) { float c = 1.4f, u = t - 1f; return 1f + (c + 1f) * u * u * u + c * u * u; }
}
