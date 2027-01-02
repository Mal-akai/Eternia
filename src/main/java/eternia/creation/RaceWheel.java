package eternia.creation;

import eternia.client.PaintedChoices;
import eternia.race.Lineage.Slice;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/**
 * The race wheel: one spin, from the first push to the landing. It takes any number of parts and only shows what the
 * server already decided. Everything is drawn in pixels of two, like the rest of the art.
 */
final class RaceWheel {
    private static final int SPIN_MS = 5600, TURNS = 6, PEGS = 24, PARTY_MS = 1600, RARE = 2;
    private static final int DARK = 0xff2a1d18, INK = 0xff152737, GOLD = 0xffffda8b, TEAL = 0xff123f45;

    private final List<Slice> parts;
    final Slice won;
    /** Where it stops, from 0 to 1. The server chose the part; the place inside it is even chance and only for show. */
    private final double stop;
    private long started;
    private int lastPeg;
    private boolean landed;

    RaceWheel(List<Slice> parts, Slice won) {
        this.parts = parts; this.won = won;
        stop = (won.from() + won.percent() * (.03 + .94 * Math.random())) / 100;
        started = System.currentTimeMillis();
        if (parts.size() < 2) skip();   // nothing to spin for
    }

    boolean turning() { return !landed; }
    private long age() { return System.currentTimeMillis() - started; }
    private double eased() { double left = 1 - Math.clamp(age() / (double) SPIN_MS, 0, 1); return 1 - left * left * left * left; }
    /** How far it has gone, in turns: fast at first, then slower and slower up to its stop. */
    private double turned() { return (TURNS + stop) * eased(); }
    void skip() { started = Math.min(started, System.currentTimeMillis() - SPIN_MS); }

    /** Every game tick. Returns true on the one tick that it lands. */
    boolean tick() {
        if (landed) return false;
        int peg = (int) (turned() * PEGS);
        if (peg != lastPeg) { lastPeg = peg; sound(SoundEvents.UI_BUTTON_CLICK.value(), (float) (1.9 - .7 * eased())); }
        if (age() < SPIN_MS) return false;
        landed = true;
        sound(rare() ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.PLAYER_LEVELUP, 1);
        return true;
    }
    private boolean rare() { return won.percent() <= RARE; }
    private static void sound(SoundEvent sound, float pitch) { Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch)); }

    private static double part(double at) { return (at - Math.floor(at)) * 100; }
    /** What lies at this place of the wheel. */
    private Slice at(double turns) {
        double place = part(turns);
        for (var s : parts) if (place < s.from() + s.percent()) return s;
        return parts.getLast();
    }
    /** Race colours come from many hands; a little brown makes them belong to the same wood. */
    private static int paint(Slice s) { return 0xff000000 | WhiteRoomScreen.mix(s.color() & 0xffffff, 0x6a4a30, 34); }

    // ---- the wheel ----

    void draw(GuiGraphicsExtractor g, int x0, int y0, int w, int h) {
        int cx = x0 + w / 2, cy = y0 + h / 2 + 4, r = (Math.min(w, h - 8) / 2 - 8) / 2 * 2;
        double at = turned();
        double party = landed ? Math.clamp((age() - SPIN_MS) / (double) PARTY_MS, 0, 1) : 0;
        if (landed && parts.size() > 1) rays(g, x0 + 2, y0 + 2, w - 4, h - 4, cx, cy, r, party);
        for (int y = -r; y < r; y += 2) {
            int from = -r, color = 0;
            for (int x = -r; x <= r; x += 2) {
                int c = x == r ? 0 : pixel(x + 1, y + 1, r, at);
                if (c == color) continue;
                if (color != 0) g.fill(cx + from, cy + y, cx + x, cy + y + 2, color);
                from = x; color = c;
            }
        }
        studs(g, cx, cy, r, at);
        pointer(g, cx, cy - r, at);
        if (landed && parts.size() > 1 && party < 1) sparks(g, x0, y0, w, h, cx, cy - r + 10, party);
    }

    private int pixel(int x, int y, int r, double at) {
        double d = Math.sqrt(x * x + y * y);
        if (d > r) return 0;
        double light = (-x - y) / (d + 1);   // from the top left
        if (d > r - 2) return DARK;
        if (d > r - 9) return d > r - 4 ? light > .2 ? 0xff9a6a3c : 0xff6e4727 : light > .2 ? 0xff7d5330 : 0xff573820;   // a wooden rim
        if (d > r - 11) return DARK;
        if (d < 14) {   // the hub: gold around a gem
            if (d > 12) return DARK;
            if (d > 7) return light > .5 ? 0xffffe29a : light > -.5 ? 0xffe0a94e : 0xffa8743a;
            if (d > 5) return DARK;
            return x < 0 && y < 0 ? 0xffa9f0e0 : light > -.6 ? 0xff3fa79b : 0xff1f6a68;
        }
        double turns = at + Math.atan2(x, -y) / (Math.PI * 2);
        var s = at(turns);
        double into = (part(turns) - s.from()) / 100 * Math.PI * 2 * d, left = (s.from() + s.percent() - part(turns)) / 100 * Math.PI * 2 * d;
        int c = paint(s) & 0xffffff;
        boolean wide = parts.size() > 1 && s.percent() > RARE;
        if (wide && into < 2) return DARK;
        if (wide && into < 4) c = WhiteRoomScreen.mix(c, 0xffffff, 50);
        else if (wide && left < 2) c = WhiteRoomScreen.mix(c, 0, 50);
        if (s.percent() <= RARE) c = WhiteRoomScreen.mix(c, 0xfff2b0, (int) (90 + 90 * Math.sin(age() / 110.0 + d / 6)));   // the rare ones glitter
        if (d > r - 15) c = WhiteRoomScreen.mix(c, 0, 60);
        else if (d < 20) c = WhiteRoomScreen.mix(c, 0, 40);
        if (landed && parts.size() > 1) c = s.equals(won) ? WhiteRoomScreen.mix(c, 0xffffff, (int) (38 + 30 * Math.sin(age() / 190.0))) : WhiteRoomScreen.mix(c, 0x1c1511, 120);
        return 0xff000000 | c;
    }

    /** Brass studs on the rim. They turn with the wheel and push the pointer aside. */
    private void studs(GuiGraphicsExtractor g, int cx, int cy, int r, double at) {
        for (int i = 0; i < PEGS; i++) {
            double a = (i / (double) PEGS - at) * Math.PI * 2;
            int x = cx + (int) Math.round(Math.sin(a) * (r - 6) / 2) * 2, y = cy - (int) Math.round(Math.cos(a) * (r - 6) / 2) * 2;
            boolean lit = landed ? (age() / 220 + i) % 2 == 0 : (age() / 130 + i) % 3 == 0;
            g.fill(x - 2, y - 2, x + 2, y + 2, lit ? 0xfffff0b8 : 0xffcf9a48);
            g.fill(x, y, x + 2, y + 2, lit ? 0xffe0a94e : 0xff8d5f2c);
        }
    }

    /** It stands still at the top. Each stud that passes bends its tip. */
    private void pointer(GuiGraphicsExtractor g, int cx, int top, double at) {
        double bend = landed ? 0 : (1 - (at * PEGS - Math.floor(at * PEGS))) * 6 * Math.min(1, (1 - eased()) * 8);
        for (int i = 0; i < 9; i++) {
            int half = 10 - i, y = top - 8 + i * 2, shift = -(int) Math.round(bend * i / 9 / 2) * 2;
            half = (half + 1) / 2 * 2;
            g.fill(cx - half - 2 + shift, y, cx + half + 2 + shift, y + 2, DARK);
            if (i == 0) continue;
            g.fill(cx - half + shift, y, cx + half + shift, y + 2, 0xffc08a3e);
            g.fill(cx - half + shift, y, cx + shift, y + 2, i < 3 ? 0xfffff0b8 : GOLD);
        }
        int tip = -(int) Math.round(bend / 2) * 2;
        g.fill(cx - 2 + tip, top + 10, cx + 2 + tip, top + 12, DARK);
        g.fill(cx - 12, top - 10, cx + 12, top - 8, DARK);
    }

    /** Light behind the wheel in the colour of what was won. */
    private void rays(GuiGraphicsExtractor g, int x0, int y0, int w, int h, int cx, int cy, int r, double party) {
        int rgb = WhiteRoomScreen.mix(won.color() & 0xffffff, 0xffe0a0, 120), strong = (int) (90 * Math.min(1, party * 5));
        double turn = age() / 5200.0;
        for (int y = y0; y < y0 + h; y += 4) {
            int from = x0, color = 0;
            for (int x = x0; x <= x0 + w; x += 4) {
                int c = 0;
                if (x < x0 + w) {
                    double dx = x + 2 - cx, dy = y + 2 - cy, d = Math.sqrt(dx * dx + dy * dy);
                    double ray = (Math.atan2(dy, dx) / (Math.PI * 2) + turn) * 12;
                    if (d > r - 4 && ray - Math.floor(ray) < .5) c = (int) (strong * Math.clamp(1.5 - d / r * .7, 0, 1)) / 8 * 8 << 24 | rgb;
                }
                if (c == color) continue;
                if (color >>> 24 != 0) g.fill(from, y, Math.min(x, x0 + w), Math.min(y + 4, y0 + h), color);
                from = x; color = c;
            }
        }
    }

    private void sparks(GuiGraphicsExtractor g, int x0, int y0, int w, int h, int cx, int cy, double party) {
        var random = new java.util.Random(Double.doubleToLongBits(stop));
        for (int i = 0; i < (rare() ? 90 : 42); i++) {
            double a = random.nextDouble() * Math.PI * 2, v = 30 + random.nextDouble() * 90, t = party * 1.5;
            int kind = random.nextInt(3), size = random.nextInt(3) == 0 ? 4 : 2;
            if (random.nextDouble() * .7 + .3 < party) continue;
            int x = cx + (int) (Math.cos(a) * v * t) / 2 * 2, y = cy + (int) (Math.sin(a) * v * t - 30 * t + 70 * t * t) / 2 * 2;
            if (x < x0 + 2 || y < y0 + 2 || x + size > x0 + w - 2 || y + size > y0 + h - 2) continue;
            g.fill(x, y, x + size, y + size, kind == 0 ? 0xfffff0b8 : kind == 1 ? 0xffffb84d : 0xff000000 | WhiteRoomScreen.mix(won.color() & 0xffffff, 0xffffff, 70));
        }
    }

    // ---- beside the wheel ----

    /** Words as large as fit, up to twice the usual size. Returns their height. */
    private static int big(GuiGraphicsExtractor g, Font font, String words, int x, int y, int w, int color, double grow) {
        var text = Component.literal(words).withStyle(s -> s.withBold(true));
        float size = (float) (Math.min(2, w / (double) font.width(text)) * grow);
        g.pose().pushMatrix(); g.pose().translate(x, y); g.pose().scale(size, size);
        g.text(font, text, 0, 0, color, false);
        g.pose().popMatrix();
        return 18;
    }
    private static int onPaper(Slice s) { return 0xff000000 | WhiteRoomScreen.mix(s.color() & 0xffffff, 0, 110); }

    /** What was won, popping up large. Returns the height it takes. */
    int title(GuiGraphicsExtractor g, Font font, String name, int x, int y, int w) {
        double t = Math.clamp((age() - SPIN_MS) / 260.0, 0, 1);
        g.text(font, rare() ? "Only a " + won.percent() + "% chance! You are" : "You are", x, y, rare() ? 0xff8a4b00 : INK, false);
        big(g, font, name, x, y + 11, w, onPaper(won), .6 + .4 * (1 - (1 - t) * (1 - t)));
        g.fill(x, y + 31, x + w, y + 32, 0xffbf9550);
        return 37;
    }

    /** What the pointer stands on now, large, above every part with its odds. Many parts get thinner rows, then two columns. */
    void legend(GuiGraphicsExtractor g, Font font, int x, int y, int w, int bottom) {
        var now = at(turned());
        big(g, font, now.name(), x, y, w, onPaper(now), 1);
        y += 23;
        int room = bottom - y, columns = room / parts.size() < 11 ? 2 : 1, lines = (parts.size() + columns - 1) / columns;
        int row = Math.clamp(room / lines, 9, 20), wide = (w - (columns - 1) * 6) / columns, i = 0;
        for (var s : parts.stream().sorted((a, b) -> b.percent() - a.percent()).toList()) {
            int rx = x + i / lines * (wide + 6), ry = y + i % lines * row, h = row - (row > 18 ? 2 : 1), pad = row > 18 ? 14 : 4, ty = ry + (h - 7) / 2;
            boolean on = s == now;
            if (row > 18) PaintedChoices.card(g, rx, ry, wide, h, true, on ? 2 : 0);
            else if (on) { g.fill(rx, ry, rx + wide, ry + h, 0xffbf9550); g.fill(rx + 1, ry + 1, rx + wide - 1, ry + h - 1, TEAL); }
            else g.fill(rx, ry + h, rx + wide, ry + h + 1, 0x40815324);
            g.fill(rx + pad, ty, rx + pad + 7, ty + 7, DARK);
            g.fill(rx + pad + 1, ty + 1, rx + pad + 6, ty + 6, paint(s));
            String odds = s.percent() + "%", name = s.name();
            int end = rx + wide - (row > 18 ? 24 : 4) - font.width(odds), space = end - rx - pad - 14;
            if (font.width(name) > space) name = font.plainSubstrByWidth(name, space - font.width("...")) + "...";
            g.text(font, name, rx + pad + 11, ty, on ? GOLD : INK, false);
            g.text(font, odds, end, ty, on ? GOLD : s.percent() <= RARE ? 0xff8a4b00 : INK, false);
            i++;
        }
    }
}
