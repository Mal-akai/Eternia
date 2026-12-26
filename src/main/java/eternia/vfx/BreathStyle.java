package eternia.vfx;

import java.util.Locale;

/**
 * How each element's breath looks: five hard cartoon tones (ink line, deep, mid, bright, hot) and what it is made of.
 * The colours follow docs/EFFECT_RULES.md. The same tones paint the sheets in tools/generate_breath_fx.py, so change both.
 */
public enum BreathStyle {
    //        dragon power  ink       deep      mid       bright    hot        wide  sides lump  twist ribbons rings bolts licks chunks puffs signs
    FIRE     ("fire",      0x5a0f1c, 0xd4200f, 0xff6a12, 0xffc22e, 0xfffbe0,  1f,    16, .22f,  .10f,  2,     0,    0,    40,   14,    12,   0),
    ICE      ("frost",     0x12305e, 0x2f8fdc, 0x7fd8ff, 0xd2f8ff, 0xffffff,  .92f,   7, .16f,  .03f,  0,     0,    0,    8,    40,    8,    8),
    LIGHT    ("radiance",  0xa5620f, 0xffb52e, 0xffe27a, 0xfff6c8, 0xffffff,  .62f,  16, .04f,  .02f,  2,     5,    0,    4,    26,    0,    4),
    DARKNESS ("decay",     0xd6d2de, 0x5a5566, 0x262230, 0x100d16, 0x000000,  1f,    16, .26f,  .16f,  3,     0,    0,    22,   14,    20,   0),
    AIR      ("gust",      0x6f93a8, 0xa9ccd8, 0xd9eef2, 0xf4ffff, 0xffffff,  1f,    16, .10f,  .30f,  5,     2,    0,    0,    24,    12,   0),
    EARTH    ("quake",     0x2e1a10, 0x6d4322, 0xb07a3a, 0xe8b860, 0xfff0c4,  .95f,   9, .24f,  .05f,  0,     0,    0,    0,    44,    26,   0),
    WATER    ("water",     0x0a1f5c, 0x1450c8, 0x2f93f0, 0x8fe0ff, 0xffffff,  .9f,   16, .12f,  .26f,  4,     0,    0,    8,    34,    14,   8),
    LIGHTNING("lightning", 0x4a2a90, 0xf0a000, 0xffd52e, 0xfff39a, 0xffffff,  .6f,   10, .30f,  .06f,  0,     0,    6,    0,    20,    0,    6),
    THUNDER  ("thunder",   0x063a44, 0x0f8a92, 0x2cc9c9, 0x9ffbf2, 0xffffff,  .72f,  16, .05f,  .0f,   0,     9,    0,    0,    12,    8,    0),
    ACID     ("acid",      0x23400a, 0x5fae0a, 0x9cf01a, 0xe0ff7a, 0xfbffe0,  .85f,  14, .32f,  .06f,  0,     0,    0,    8,    44,    8,    0),
    PSYCHIC  ("psychic",   0x5a1060, 0xd42aa8, 0xff6fd0, 0xffc0ec, 0xffffff,  .7f,   16, .06f,  .20f,  2,     6,    0,    0,    20,    0,    8),
    POISON   ("poison",    0x1c0830, 0x4b1670, 0x8232b4, 0xc585ec, 0xf6e4ff,  1f,    14, .30f,  .08f,  0,     0,    0,    4,    20,    30,   7);

    public final String power;
    public final int ink, deep, mid, bright, hot;
    /** wide: thickness of the solid stream against the real reach of the breath. sides: few sides look like crystal or rock. */
    final float wide, lump, twist;
    final int sides, ribbons, rings, bolts, licks, chunks, puffs, signs;

    BreathStyle(String power, int ink, int deep, int mid, int bright, int hot, float wide, int sides, float lump, float twist,
                int ribbons, int rings, int bolts, int licks, int chunks, int puffs, int signs) {
        this.power = power; this.ink = ink; this.deep = deep; this.mid = mid; this.bright = bright; this.hot = hot;
        this.wide = wide; this.sides = sides; this.lump = lump; this.twist = twist;
        this.ribbons = ribbons; this.rings = rings; this.bolts = bolts; this.licks = licks; this.chunks = chunks; this.puffs = puffs; this.signs = signs;
    }

    public String key() { return name().toLowerCase(Locale.ROOT); }

    int tone(int i) { return switch (i) { case 0 -> ink; case 1 -> deep; case 2 -> mid; case 3 -> bright; default -> hot; }; }

    /** By dragon power ("frost") or element name ("ice"); fire when neither is known. */
    public static BreathStyle of(String name) {
        for (var s : values()) if (s.power.equalsIgnoreCase(name) || s.name().equalsIgnoreCase(name)) return s;
        return FIRE;
    }
    /** The style with this main colour. */
    public static BreathStyle ofColor(int mid, BreathStyle otherwise) {
        for (var s : values()) if (s.mid == mid) return s;
        return otherwise;
    }
}
