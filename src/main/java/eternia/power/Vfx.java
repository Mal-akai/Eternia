package eternia.power;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Big, flashy cast effects for every skill (Noxys, 20 Dec 2026: "anime style, big and flashy"). Server-side particle
 * shapes that play out over several ticks: expanding shockwave rings, pillars, spirals, beams and bursts, themed by
 * element, with sound. Shared by Arts, gifts and Word powers. Budgeted so a cast stays a few hundred particles.
 */
public final class Vfx {
    private Vfx() {}

    /** The look of a cast. */
    /**
     * Every element's visual signature (GOD/Noxys's universal effect rules, 22 Dec). An effect never picks its own
     * colour: it takes it from its element. See docs/EFFECT_RULES.md for which entries are canon and which provisional.
     * TAO and NATURE are not colours: they resolve to the caster's affinity / the real element first (see resolve).
     */
    public enum Theme {
        FIRE(ParticleTypes.FLAME, ParticleTypes.LAVA, SoundEvents.FIRECHARGE_USE, 0xff5a14, 0xffd36a, "fire"),
        ICE(ParticleTypes.SNOWFLAKE, ParticleTypes.WHITE_ASH, SoundEvents.GLASS_BREAK, 0xa8ecff, 0xffffff, "ice"),
        /** Lightning shifts with heat: purple when cold, blue, yellow, then white at its hottest (see shade). */
        LIGHTNING(ParticleTypes.ELECTRIC_SPARK, ParticleTypes.END_ROD, SoundEvents.LIGHTNING_BOLT_THUNDER, 0x3f8cff, 0xd6ecff, "lightning"),
        WATER(ParticleTypes.SPLASH, ParticleTypes.BUBBLE, SoundEvents.GENERIC_SPLASH, 0x1f6fe0, 0x8fd0ff, "water"),
        EARTH(ParticleTypes.CRIT, ParticleTypes.POOF, SoundEvents.DEEPSLATE_BREAK, 0x9a6a36, 0xe0b97a, "earth"),
        /** Air. */
        WIND(ParticleTypes.GUST, ParticleTypes.CLOUD, SoundEvents.ENDER_DRAGON_FLAP, 0xdfe8ee, 0xffffff, "air"),
        LIGHT(ParticleTypes.END_ROD, ParticleTypes.WAX_ON, SoundEvents.BEACON_ACTIVATE, 0xfff1c2, 0xffffff, "light"),
        /** Darkness: smoke and void, never violet (dark purple is Poison). */
        DARK(ParticleTypes.SQUID_INK, ParticleTypes.SMOKE, SoundEvents.WITHER_SHOOT, 0x2a2733, 0x6e6880, "darkness"),
        /** Sound and Thunder: sculk teal like the Warden, or white. */
        SOUND(ParticleTypes.SCULK_CHARGE_POP, ParticleTypes.SCULK_SOUL, SoundEvents.WARDEN_SONIC_BOOM, 0x0f8a92, 0x4ff4ea, "sound"),
        /** Tao is an energy, not a colour: resolve() gives the caster's affinity. This is only the last fallback. */
        TAO(ParticleTypes.END_ROD, ParticleTypes.WAX_ON, SoundEvents.AMETHYST_BLOCK_CHIME, 0xfff1c2, 0xffffff, "light"),
        PHYSICAL(ParticleTypes.CRIT, ParticleTypes.SWEEP_ATTACK, SoundEvents.PLAYER_ATTACK_SWEEP, 0x9a9a9a, 0xd8d8d8, "physical"),
        /** Legacy data label; resolve() turns it into Poison, Healing or Earth. */
        NATURE(ParticleTypes.HAPPY_VILLAGER, ParticleTypes.SPORE_BLOSSOM_AIR, SoundEvents.AMETHYST_BLOCK_CHIME, 0x9a6a36, 0xe0b97a, "earth"),
        ACID(ParticleTypes.ITEM_SLIME, ParticleTypes.SNEEZE, SoundEvents.BUCKET_EMPTY_LAVA, 0x8cff1a, 0xe6ff9a, "acid"),
        PSYCHIC(ParticleTypes.ENCHANT, ParticleTypes.END_ROD, SoundEvents.AMETHYST_CLUSTER_BREAK, 0xff6fd0, 0xffd1f0, "psychic"),
        /** Dark purple. */
        POISON(ParticleTypes.WITCH, ParticleTypes.SMOKE, SoundEvents.BREWING_STAND_BREW, 0x4b1670, 0x8a3fbf, "poison"),
        /** Space is above gravity. */
        SPACE(ParticleTypes.REVERSE_PORTAL, ParticleTypes.END_ROD, SoundEvents.ENDERMAN_TELEPORT, 0x1b2350, 0xb9c8ff, "space"),
        /** Light purple: a pushing and pulling force. */
        GRAVITY(ParticleTypes.PORTAL, ParticleTypes.REVERSE_PORTAL, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), 0xc7a8ff, 0xf0e6ff, "gravity"),
        /** Very light green. */
        HEALING(ParticleTypes.HAPPY_VILLAGER, ParticleTypes.COMPOSTER, SoundEvents.AMETHYST_BLOCK_RESONATE, 0xbfffc8, 0xf2fff4, "healing");
        final SimpleParticleType main, accent; final SoundEvent sound;
        public final int core, glow; public final String barrier;
        Theme(SimpleParticleType main, SimpleParticleType accent, SoundEvent sound, int core, int glow, String barrier) {
            this.main = main; this.accent = accent; this.sound = sound; this.core = core; this.glow = glow; this.barrier = barrier;
        }
        /** The colour glowing effects draw with: dark elements (darkness, poison, space) glow with their edge so they stay visible. */
        public int shown() {
            int r = core >> 16 & 255, g = core >> 8 & 255, b = core & 255;
            if (r * .3 + g * .59 + b * .11 > 70) return core;
            return (((r + (glow >> 16 & 255)) / 2) << 16) | (((g + (glow >> 8 & 255)) / 2) << 8) | ((b + (glow & 255)) / 2);
        }
    }

    /** One shape playing out over time. */
    private record Shape(ServerLevel level, Vec3 at, Theme theme, int kind, double size, int length, int[] age) {}
    private static final List<Shape> ACTIVE = new ArrayList<>();
    private static final int RING = 0, PILLAR = 1, SPIRAL = 2;

    public static net.minecraft.core.particles.SimpleParticleType particle(Theme t) { return t.main; }

    /** Each element's colour for rendered effects: always its signature, never chosen per skill. */
    public static int color(Theme t) { return t.shown(); }

    /** Theme for a Tao affinity (canon list in TaoAffinity). Thunder is Sound. */
    public static Theme of(eternia.dragonkind.TaoAffinity a) {
        if (a == null) return Theme.TAO;
        return switch (a) {
            case LIGHT -> Theme.LIGHT; case DARKNESS -> Theme.DARK; case FIRE -> Theme.FIRE; case AIR -> Theme.WIND;
            case EARTH -> Theme.EARTH; case LIGHTNING -> Theme.LIGHTNING; case WATER -> Theme.WATER; case ICE -> Theme.ICE;
            case THUNDER -> Theme.SOUND; case ACID -> Theme.ACID; case PSYCHIC -> Theme.PSYCHIC; case POISON -> Theme.POISON;
        };
    }

    /**
     * The universal rule: the element an effect really shows. Words in the power's own name and description refine a
     * coarse label (gravity is not darkness, poison is not "nature", thunder is sound); healing is always healing
     * green; Tao takes the caster's affinity; lightning turns divine yellow at Legendary rarity and above.
     */
    public static Theme resolve(Theme t, String text, String motif, String id, LivingEntity caster) {
        String s = text == null ? "" : text.toLowerCase(java.util.Locale.ROOT);
        String m = motif == null ? "" : motif;
        if (t == Theme.PHYSICAL) return Theme.PHYSICAL;
        boolean broad = t == Theme.NATURE || t == Theme.LIGHT || t == Theme.DARK || t == Theme.TAO;   // labels that say little; fire, water, wind, ice, stone and lightning stay what they are
        // really healing someone: not "absorption health", not a blow that also feeds its owner
        if (m.startsWith("MEND") || t != Theme.DARK && s.matches(".*\\b(heal|heals|healed|healing|healer|mend|mends|mending|regenerate|regenerates|regeneration|restore \\d* ?health|cure|cures)\\b.*") && !s.matches(".*\\b(damage|steal|drain|lower)\\w*.*")) return Theme.HEALING;
        if (s.matches(".*\\b(acid|caustic" + (t == Theme.EARTH ? "" : "|corro|dissolv") + ")\\w*.*")) return Theme.ACID;
        if (s.matches(".*\\b(poison|venom|toxi|blight|miasma)\\w*.*")) return Theme.POISON;
        if (broad && s.matches(".*\\b(psychic|mind|telepath|thought|mental|psi)\\w*.*")) return Theme.PSYCHIC;
        if (s.matches(".*\\bgravit\\w*.*") || (broad || t == Theme.EARTH) && s.matches(".*\\b(weight|crush|compress)\\w*.*") || t == Theme.DARK && m.equals("VORTEX")) return Theme.GRAVITY;
        if (broad && s.matches(".*\\b(space|spatial|warp|rift|portal|dimension|teleport)\\w*.*")) return Theme.SPACE;
        if (t != Theme.LIGHTNING && s.matches(".*\\b(thunder|roar|boom|sonic)\\w*.*")) return Theme.SOUND;
        if (t == Theme.NATURE) return Theme.EARTH;
        if (t == Theme.TAO) {
            var a = caster == null ? null : eternia.dragonkind.TaoAffinity.of(caster);
            Theme own = of(a);
            t = own == Theme.TAO ? Theme.TAO : own;
        }
        return t;
    }

    /**
     * How hot (strong) a power burns, 0..1: its rarity, nudged by its own words ("frost lightning" runs cold, "white
     * flame" or "plasma" runs hot). Powers with no rarity sit at ordinary heat.
     */
    public static double heat(String id, String text) {
        double h = .3;
        if (id != null) {
            var r = eternia.progress.PowerRarity.skill(id);
            if (r == null) r = eternia.progress.PowerRarity.ability(id);
            if (r != null) h = r.rarity().ordinal() / (double) (eternia.progress.PowerRarity.values().length - 1);
        }
        String s = text == null ? "" : text.toLowerCase(java.util.Locale.ROOT);
        if (s.matches(".*\\b(frost|cold|chill|dim|faint)\\w*.*")) h -= .3;
        if (s.matches(".*\\b(white|plasma|blazing|searing|solar|divine|holy)\\w*.*")) h += .3;
        if (s.matches(".*\\b(blue flame|azure|sapphire)\\w*.*")) h = Math.max(h, .6);
        return Math.clamp(h, 0, 1);
    }

    /**
     * The colour an element shows at a given heat. Fire: orange, then blue, then white. Lightning: purple when cold,
     * blue, yellow, then white. Colours step between stages (no muddy blends). Every other element has one colour.
     */
    public static int shade(Theme t, double heat) {
        if (t == Theme.FIRE) return heat < .25 ? 0xff4a10 : heat < .55 ? 0xff8a1a : heat < .85 ? 0x4a7dff : 0xfafcff;
        if (t == Theme.LIGHTNING) return heat < .25 ? 0x8a5cff : heat < .55 ? 0x3f8cff : heat < .85 ? 0xffd92e : 0xf4f6ff;
        return t.shown();
    }

    /** Launch check for the universal rules: known powers resolve to the right element, and every element looks distinct. */
    public static String rulesTest() {
        StringBuilder b = new StringBuilder("effect rules:");
        String[][] cases = {{"ICE", "spell ice lance", "LANCE", "ICE"}, {"DARK", "spell gravity", "VORTEX", "GRAVITY"},
            {"NATURE", "spell poison cloud", "CLOUD", "POISON"}, {"LIGHT", "spell dawn mend", "MEND", "HEALING"},
            {"LIGHTNING", "thunder clap", "WAVE", "SOUND"}, {"WATER", "corrosive spray", "JET", "ACID"},
            {"TAO", "mind spike", "DART", "PSYCHIC"}, {"DARK", "spatial rift", "BLINK", "SPACE"}};
        // Heat shifts: cold lightning purple, ordinary blue, hottest white; fire orange to blue to white.
        if (shade(Theme.LIGHTNING, heat(null, "frost lightning")) != 0x8a5cff) b.append(" [cold lightning not purple]");
        if (shade(Theme.LIGHTNING, heat(null, "lightning")) != 0x3f8cff) b.append(" [lightning not blue]");
        if (shade(Theme.LIGHTNING, 1) != 0xf4f6ff || shade(Theme.FIRE, 1) != 0xfafcff) b.append(" [hottest not white]");
        if (shade(Theme.FIRE, .7) != 0x4a7dff) b.append(" [hot fire not blue]");
        int ok = 0;
        for (String[] c : cases) {
            Theme got = resolve(Theme.valueOf(c[0]), c[1], c[2], null, null);
            if (got.name().equals(c[3])) ok++; else b.append(" [").append(c[1]).append(" -> ").append(got).append(", wanted ").append(c[3]).append(']');
        }
        b.append(' ').append(ok).append('/').append(cases.length).append(" resolved");
        var seen = new java.util.HashMap<Integer, Theme>();
        for (Theme t : Theme.values()) {
            if (t == Theme.TAO || t == Theme.NATURE) continue;
            Theme o = seen.put(t.core, t);
            if (o != null) b.append(" [").append(t).append(" shares a colour with ").append(o).append(']');
        }
        return b.append("; ").append(seen.size()).append(" distinct element colours").toString();
    }

    public static void register() { NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> tick()); }

    /** Abilities never create sigils. Physical effects are neutral white/gray. */
    public static void cast(ServerPlayer p, Theme theme, double power) { cast(p, theme, power, false); }

    /** Where the player is looking: the first block hit within {@code range}, else that far along the look. */
    public static Vec3 lookPoint(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition(), end = eye.add(p.getLookAngle().scale(range));
        var hit = p.level().clip(new net.minecraft.world.level.ClipContext(eye, end, net.minecraft.world.level.ClipContext.Block.COLLIDER,
            net.minecraft.world.level.ClipContext.Fluid.NONE, p));
        return hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? end : hit.getLocation();
    }
    public static void self(ServerPlayer p, Theme theme, double power) { self(p, theme, power, false); }

    /** Spell-only entry points. Cost/fuel is not a spell classification. */
    public static void spellCast(ServerPlayer p, Theme theme, double power) { cast(p, theme, power, true); }
    public static void spellSelf(ServerPlayer p, Theme theme, double power) { self(p, theme, power, true); }

    private static void cast(ServerPlayer p, Theme theme, double power, boolean spell) {
        var level = (ServerLevel) p.level();
        Vec3 eye = p.getEyePosition();
        LivingEntity target = aimed(p, 24);
        float size = (float)Math.clamp(power, 1, 3);
        int rgb = color(theme);
        // Locks onto a creature you look at; otherwise it goes where you look (a tree, the ground, the sky).
        Vec3 at = target != null ? target.getBoundingBox().getCenter() : lookPoint(p, 24);
        if (spell) eternia.vfx.SpellFx.spawn(level, p.position(), eternia.vfx.SpellFx.CIRCLE, rgb, 1.6f * size, 22, null, 0, theme);
        if (theme == Theme.LIGHTNING)
            eternia.vfx.SpellFx.spawn(level, at, eternia.vfx.SpellFx.PILLAR, rgb, .22f * size, 12, null, 12, theme);
        else if (theme == Theme.PHYSICAL)
            eternia.vfx.SpellFx.spawn(level, at.add(0,-.5,0), eternia.vfx.SpellFx.RING, Theme.PHYSICAL.core, 2.1f * size, 12, null, 0, theme);
        else {
            Vec3 from = eye.add(0,-.3,0), dir = at.subtract(from);
            eternia.vfx.SpellFx.spawn(level, from, eternia.vfx.SpellFx.BEAM, rgb, .16f * size, 12, dir, (float)dir.length(), theme.ordinal());
            if (target == null) eternia.vfx.SpellFx.spawn(level, at, eternia.vfx.SpellFx.FLASH, rgb, size, 12, null, 0, theme);
        }
        level.playSound(null, at.x, at.y, at.z, theme.sound, SoundSource.PLAYERS, .65f, 1.1f);
    }

    private static void self(ServerPlayer p, Theme theme, double power, boolean spell) {
        var level = (ServerLevel) p.level();
        float size = (float)Math.clamp(power, 1, 3);
        int rgb = color(theme);
        if (spell) eternia.vfx.SpellFx.spawn(level, p.position(), eternia.vfx.SpellFx.CIRCLE, rgb, 1.8f * size, 24, null, 0, theme);
        else if (theme == Theme.PHYSICAL) eternia.vfx.SpellFx.spawn(level, p.position(), eternia.vfx.SpellFx.RING, Theme.PHYSICAL.core, 2f * size, 14, null, 0, theme);
        else eternia.vfx.SpellFx.spawn(level, p.position().add(0,1,0), eternia.vfx.SpellFx.SPHERE, rgb, .7f * size, 16, null, 0, theme.ordinal());
        level.playSound(null, p.blockPosition(), theme.sound, SoundSource.PLAYERS, .6f, 1.2f);
    }

    private static void add(Shape s) { synchronized (ACTIVE) { if (ACTIVE.size() < 96) ACTIVE.add(s); } }

    private static void tick() {
        synchronized (ACTIVE) {
            ACTIVE.removeIf(s -> ++s.age()[0] > s.length());
            for (var s : ACTIVE) {
                double t = s.age()[0] / (double) s.length();
                var l = s.level(); var c = s.at();
                switch (s.kind()) {
                    case RING -> { // a widening shockwave on the ground
                        double r = 0.5 + s.size() * t;
                        int n = (int) (10 + r * 9);
                        for (int i = 0; i < n; i++) {
                            double a = i * 2 * Math.PI / n;
                            l.sendParticles(i % 4 == 0 ? s.theme().accent : s.theme().main, c.x + Math.cos(a) * r, c.y + 0.15, c.z + Math.sin(a) * r, 1, 0, 0.02, 0, 0.01);
                        }
                    }
                    case PILLAR -> { // a column rising out of the impact
                        double h = s.size() * t;
                        for (int i = 0; i < 6; i++) {
                            double a = i * Math.PI / 3 + t * 4;
                            l.sendParticles(s.theme().main, c.x + Math.cos(a) * 0.45, c.y + h, c.z + Math.sin(a) * 0.45, 1, 0.02, 0.05, 0.02, 0.01);
                        }
                    }
                    default -> { // a spiral winding up around the caster
                        for (int k = 0; k < 2; k++) {
                            double a = t * 12 + k * Math.PI;
                            l.sendParticles(s.theme().main, c.x + Math.cos(a) * s.size(), c.y + t * 2.4, c.z + Math.sin(a) * s.size(), 1, 0, 0, 0, 0);
                        }
                    }
                }
            }
        }
    }

    /** Picks a theme from an ability or Word id and, for Word powers, the Word's affinity. */
    public static Theme theme(String id, String affinity) {
        String s = (id + " " + affinity).toLowerCase(java.util.Locale.ROOT);
        if (s.matches(".*(poison|venom|toxi|blight).*")) return Theme.POISON;
        if (s.matches(".*(acid|corrode|corrosi|dissolv|caustic).*")) return Theme.ACID;
        if (s.matches(".*(psychic|mind|telepath|thought).*")) return Theme.PSYCHIC;
        if (s.matches(".*(gravit|weight|crush|compress).*")) return Theme.GRAVITY;
        if (s.matches(".*(space|spatial|warp|rift|portal|dimension).*")) return Theme.SPACE;
        if (s.matches(".*(heal|mend|regenerat|renew|cure).*")) return Theme.HEALING;
        if (s.matches(".*(thunder|sound|resonate|echo|silence|chord|sonic).*")) return Theme.SOUND;
        if (s.matches(".*(fire|ember|kindle|heat|ignite|flame|temper|inferno).*")) return Theme.FIRE;
        if (s.matches(".*(ice|frost|rime|freeze|cool|chill|glacial).*")) return Theme.ICE;
        if (s.matches(".*(lightning|arc|storm|spark).*")) return Theme.LIGHTNING;
        if (s.matches(".*(water|flow|tide|purify|absorb).*")) return Theme.WATER;
        if (s.matches(".*(earth|shard|stone|guard|fortify|shape|endure|seal|grow|bloom|verdant).*")) return Theme.EARTH;
        if (s.matches(".*(wind|gale|air|tempest|push|pull|lift|hasten|gather|release|shrink|disperse|guide).*")) return Theme.WIND;
        if (s.matches(".*(dark|shadow|hide|wither|death|doom).*")) return Theme.DARK;
        if (s.matches(".*(light|dawn|lamp|emit|reveal|reflect|sense|mark|ward|radian).*")) return Theme.LIGHT;
        if (s.matches(".*(tao|soul|sanctum|pulse|sight).*")) return Theme.TAO;
        return Theme.PHYSICAL;
    }

    public static LivingEntity aimed(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition(), end = eye.add(p.getLookAngle().scale(range));
        var block = p.level().clip(new net.minecraft.world.level.ClipContext(eye, end, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
        end = block.getLocation();
        LivingEntity best = null; double bestDist = Double.MAX_VALUE;
        for (var e : p.level().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(eye, end).inflate(1), e -> e != p && e.isAlive() && !e.isSpectator())) {
            var hit = e.getBoundingBox().inflate(0.3).clip(eye, end);
            if (hit.isPresent() && eye.distanceToSqr(hit.get()) < bestDist) { bestDist = eye.distanceToSqr(hit.get()); best = e; }
        }
        return best;
    }
}
