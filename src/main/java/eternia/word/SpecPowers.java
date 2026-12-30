package eternia.word;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import eternia.power.Element;
import eternia.power.Hit;
import eternia.power.Vfx;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/**
 * Data-driven powers: Word kits ({@code eternia/registry/word_kits.json}) and Universal Skills
 * ({@code eternia/registry/universal_skills.json}) written as small step lists instead of Java, so content can be
 * added without code. PROVISIONAL BALANCE.
 *
 * <p>An ability: {@code target} (self | aimed | area | cone | allies | aimed_area | line), {@code range}, {@code radius},
 * {@code theme} (a {@link Vfx.Theme}), and {@code do}: steps such as {@code ["damage",6,"FIRE"]},
 * {@code ["effect","minecraft:slowness",4,1]} (seconds, level), {@code ["self","minecraft:speed",10,0]},
 * {@code ["push",1.5,0.4]} (negative pulls), {@code ["fire",4]}, {@code ["heal",6]}, {@code ["selfheal",6]},
 * {@code ["dash",1.8,0.3]}, {@code ["blink",12]}, {@code ["stamina",40]}, {@code ["cleanse"]}, {@code ["shield",8]},
 * {@code ["forget",16]}, {@code ["gather",8]}, {@code ["lift",0.8]}, {@code ["freeze",3]}, {@code ["checkup"]}.
 * Once a Word is Attuned its abilities hit half again as hard, last longer and reach further.
 */
public final class SpecPowers {
    private SpecPowers() {}
    /** Words whose Systemus gifts are physical (paid with Stamina), from the data. */
    public static final Set<String> PHYSICAL = new HashSet<>();
    /** Aristotle's files first, then Claude's generated ones (a Word or skill id already loaded keeps the first). */
    static final String[] KIT_FILES = {"/eternia/registry/word_kits.json", "/eternia/registry/word_kits_claude.json"};
    static final String[] SKILL_FILES = {"/eternia/registry/universal_skills.json", "/eternia/registry/universal_skills_claude.json", "/eternia/registry/first_breath.json", "/eternia/registry/race_skills.json", "/eternia/registry/evolved_skills.json", "/eternia/registry/spells.json"};

    public static JsonObject readPublic(String path) { return read(path); }

    /** Magika circuit multipliers for the cast in progress (set around a Mana skill's cast; 1 otherwise). */
    static double DURATION = 1, SUPPORT = 1;
    public static void begin(ServerPlayer p, boolean magical) {
        DURATION = magical ? eternia.artisans.PlayerPoints.circuitDuration(p) : 1;
        SUPPORT = magical ? eternia.artisans.PlayerPoints.circuitSupport(p) : 1;
    }
    public static void end() { DURATION = 1; SUPPORT = 1; }

    static JsonObject read(String path) {
        try (var in = SpecPowers.class.getResourceAsStream(path)) {
            if (in == null) return new JsonObject();
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) { throw new IllegalStateException("Bad " + path + ": " + e.getMessage(), e); }
    }

    /** Adds every data Word kit to {@link WordPowers#ALL}; a Word already written in Java keeps its Java kit. */
    static void load() {
        for (String file : KIT_FILES) for (var entry : read(file).entrySet()) {
            String word = entry.getKey();
            if (WordPowers.ALL.containsKey(word)) continue;
            var kit = entry.getValue().getAsJsonObject();
            if (kit.has("fuel") && kit.get("fuel").getAsString().equalsIgnoreCase("stamina")) PHYSICAL.add(word);
            var k = WordPowers.kit(word);
            int visualIndex = 0;
            for (var el : kit.getAsJsonArray("abilities")) {
                var a = el.getAsJsonObject();
                k.ex(a.get("name").getAsString(), SkillText.with(a.get("desc").getAsString(), a), str(a, "en", ""), a.has("stage") ? a.get("stage").getAsInt() : 1,
                    a.get("cost").getAsInt(), a.get("cd").getAsInt(), cast(a, true, "word:" + word + ":" + visualIndex++, PHYSICAL.contains(word)));
            }
        }
    }

    /** Builds a cast from one data ability. */
    public static WordPower.Cast cast(JsonObject a) { return cast(a, true); }

    /** Profile/ability callers with bespoke visuals can suppress the fallback effect. */
    public static WordPower.Cast cast(JsonObject a, boolean fallbackVisuals) {
        return cast(a, fallbackVisuals, str(a, "id", ""), str(a, "fuel", "").equalsIgnoreCase("stamina") || str(a, "visualClass", "").equals("PHYSICAL"));
    }
    public static WordPower.Cast cast(JsonObject a, boolean fallbackVisuals, String visualKey, boolean physical) {
        String target = str(a, "target", "self");
        double range = num(a, "range", 16), radius = num(a, "radius", 5);
        Vfx.Theme theme = Vfx.Theme.valueOf(str(a, "theme", "TAO").toUpperCase(Locale.ROOT));
        JsonArray steps = a.getAsJsonArray("do");
        return (p, en) -> {
            double m = en ? 1.5 : 1.0, reach = en ? 1.4 : 1.0;
            LivingEntity focus = target.equals("aimed") || target.equals("aimed_area") ? WordPowers.aimed(p, range * reach) : null;
            List<LivingEntity> targets = switch (target) {
                case "aimed" -> WordPowers.one(focus);
                case "area" -> WordPowers.near(p, radius * reach);
                case "cone" -> cone(p, radius * reach);
                case "allies" -> WordPowers.allies(p, radius * reach);
                case "line" -> {
                    Vec3 eye = p.getEyePosition(), end = Vfx.lookPoint(p, range * reach);
                    yield WordPowers.near(p, range * reach + radius).stream().filter(x -> {
                        var box = x.getBoundingBox().inflate(radius);
                        return box.contains(eye) || box.clip(eye, end).isPresent();
                    }).toList();
                }
                case "aimed_area" -> {
                    // Centred on the creature you look at, or on the spot you look at (Noxys: no target needed).
                    var c = focus != null ? focus.position() : Vfx.lookPoint(p, range * reach);
                    double rr = radius * reach;
                    var out = new ArrayList<LivingEntity>();
                    for (var e : p.level().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(c, c).inflate(rr),
                            x -> x != p && x.isAlive() && !(x instanceof net.minecraft.world.entity.player.Player)))
                        if (e.distanceToSqr(c) <= rr * rr) out.add(e);
                    yield out;
                }
                default -> List.of(p);
            };
            // Nobody in reach still casts: the move goes off where you look so you can see it (and hit a tree).
            var visual = fallbackVisuals ? eternia.vfx.PowerVisuals.capture(p, a, visualKey, physical, target, range * reach, radius * reach, focus, targets) : null;
            for (JsonElement s : steps) step(p, s.getAsJsonArray(), targets, m);
            if (visual != null) { eternia.vfx.PowerVisuals.play(p, visual); eternia.world.SkillWeather.cast(p, visual); }
            return true;
        };
    }

    private static void step(ServerPlayer p, JsonArray s, List<LivingEntity> targets, double m) {
        String op = s.get(0).getAsString();
        var level = WordPowers.level(p);
        switch (op) {
            case "damage" -> {
                float amount = (float) (s.get(1).getAsDouble() * m + (s.size() > 3 && s.get(3).getAsString().equals("attack") ? eternia.progress.Might.blade(p) : 0));
                Element el = s.size() > 2 ? Element.valueOf(s.get(2).getAsString()) : Element.NONE;
                for (var e : targets) {
                    if (e == p) continue;
                    var src = el == Element.NONE ? p.damageSources().playerAttack(p) : p.damageSources().indirectMagic(p, p);
                    if (el != Element.NONE) Hit.of(src).element(el);
                    e.hurtServer(level, src, amount);
                }
            }
            case "effect" -> { var h = effect(s.get(1).getAsString()); if (h != null) for (var e : targets) if (e != p || targets.size() == 1) e.addEffect(new MobEffectInstance(h, (int) (s.get(2).getAsDouble() * 20 * m * DURATION), s.size() > 3 ? s.get(3).getAsInt() : 0), p); }
            case "self" -> { var h = effect(s.get(1).getAsString()); if (h != null) p.addEffect(new MobEffectInstance(h, (int) (s.get(2).getAsDouble() * 20 * m * DURATION), s.size() > 3 ? s.get(3).getAsInt() : 0)); }
            case "push" -> { for (var e : targets) if (e != p) WordPowers.push(e, p.position(), s.get(1).getAsDouble() * Math.sqrt(m), s.size() > 2 ? s.get(2).getAsDouble() : 0.2); }
            case "lift" -> { for (var e : targets) if (e != p) { e.setDeltaMovement(e.getDeltaMovement().add(0, s.get(1).getAsDouble() * Math.sqrt(m), 0)); e.needsSync = true; } }
            case "fire" -> { for (var e : targets) if (e != p) e.setRemainingFireTicks(Math.max(e.getRemainingFireTicks(), (int) (s.get(1).getAsDouble() * 20 * m))); }
            case "freeze" -> { for (var e : targets) if (e != p) e.setTicksFrozen(Math.max(e.getTicksFrozen(), e.getTicksRequiredToFreeze() + (int) (s.get(1).getAsDouble() * 20 * m))); }
            case "heal" -> { for (var e : targets) e.heal((float) (s.get(1).getAsDouble() * m * SUPPORT)); }
            case "selfheal" -> p.heal((float) (s.get(1).getAsDouble() * m * SUPPORT));
            case "shield" -> shield(p, s.get(1).getAsDouble() * m * SUPPORT * eternia.progress.Might.shield());
            case "cleanse" -> { for (var e : targets) WordPowers.cleanse(e); }
            case "stamina" -> eternia.artisans.PlayerPoints.restoreStamina(p, (int) (s.get(1).getAsDouble() * m));
            case "forget" -> WordPowers.forget(p, s.get(1).getAsDouble());
            case "gather" -> WordPowers.gather(p, s.get(1).getAsDouble() * m);
            case "dash" -> {
                Vec3 look = p.getLookAngle().multiply(1, 0, 1);
                if (look.lengthSqr() < 1e-4) return;
                look = look.normalize().scale(s.get(1).getAsDouble() * Math.sqrt(m));
                p.setDeltaMovement(look.x, Math.max(s.size() > 2 ? s.get(2).getAsDouble() : 0.2, p.getDeltaMovement().y), look.z);
                WordPowers.launch(p);
            }
            case "blink" -> {
                Vec3 eye = p.getEyePosition(), end = eye.add(p.getLookAngle().scale(s.get(1).getAsDouble() * m));
                var hit = p.level().clip(new net.minecraft.world.level.ClipContext(eye, end, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    net.minecraft.world.level.ClipContext.Fluid.NONE, p));
                Vec3 to = hit.getLocation().subtract(p.getLookAngle().scale(0.8));
                level.sendParticles(ParticleTypes.PORTAL, p.getX(), p.getY() + 1, p.getZ(), 30, 0.4, 0.8, 0.4, 0.2);
                p.teleportTo(to.x, Math.max(to.y - 1.5, p.level().getMinY()), to.z);
                p.fallDistance = 0;
            }
            case "checkup" -> eternia.magic.Colonoscopy.examine(p, targets, s.size() > 1);
            case "race" -> eternia.race.Physiology.act(p, s.get(1).getAsString());
            default -> { }
        }
    }

    /** Launch test. */
    public static void testShield(ServerPlayer p, double amount) { shield(p, amount); }
    /** How long a shield holds, in ticks, if nothing breaks it. */
    static final int SHIELD = 600;
    /** Extra health in front of the player's own. Minecraft only allows it while an effect makes room for it. */
    static void shield(ServerPlayer p, double amount) {
        float had = p.getAbsorptionAmount();
        p.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.ABSORPTION, SHIELD, Math.clamp((int) Math.ceil(amount / 4) - 1, 0, 255)));
        p.setAbsorptionAmount((float) Math.max(had, amount));
    }

    /** Foes within {@code r} in front of the player (120 degrees). */
    static List<LivingEntity> cone(ServerPlayer p, double r) {
        Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize();
        var out = new ArrayList<LivingEntity>();
        for (var e : WordPowers.near(p, r)) {
            Vec3 d = e.position().subtract(p.position()).multiply(1, 0, 1);
            if (d.lengthSqr() < 1e-4 || d.normalize().dot(look) >= 0.5) out.add(e);
        }
        return out;
    }

    static Holder<MobEffect> effect(String id) {
        return BuiltInRegistries.MOB_EFFECT.getOptional(Identifier.parse(id)).map(BuiltInRegistries.MOB_EFFECT::wrapAsHolder).orElse(null);
    }

    static String str(JsonObject o, String k, String def) { return o.has(k) ? o.get(k).getAsString() : def; }
    static double num(JsonObject o, String k, double def) { return o.has(k) ? o.get(k).getAsDouble() : def; }

    /** Every data Universal Skill as (id, json). */
    public static List<JsonObject> universal() {
        var out = new ArrayList<JsonObject>();
        var seen = new HashSet<String>();
        for (String file : SKILL_FILES) {
            var root = read(file);
            if (root.has("skills")) for (var el : root.getAsJsonArray("skills"))
                if (seen.add(el.getAsJsonObject().get("id").getAsString())) out.add(el.getAsJsonObject());
        }
        return out;
    }

    /** What is wrong with one data ability (unknown theme, effect or element); empty if it is fine. */
    public static List<String> problems(JsonObject a) {
        var bad = new ArrayList<String>();
        try { Vfx.Theme.valueOf(str(a, "theme", "TAO")); } catch (Exception ex) { bad.add(a.get("name").getAsString() + ": theme"); }
        if (a.has("magic")) try { eternia.magic.Magic.valueOf(str(a, "magic", "")); } catch (Exception ex) { bad.add(a.get("name").getAsString() + ": magic"); }
        if (a.has("do")) for (var s : a.getAsJsonArray("do")) {
            var st = s.getAsJsonArray();
            String op = st.get(0).getAsString();
            if ((op.equals("effect") || op.equals("self")) && effect(st.get(1).getAsString()) == null) bad.add(a.get("name").getAsString() + ": " + st.get(1).getAsString());
            if (op.equals("damage") && st.size() > 2) try { Element.valueOf(st.get(2).getAsString()); } catch (Exception ex) { bad.add(a.get("name").getAsString() + ": element"); }
        }
        return bad;
    }

    /** Self-check for the launch test: every data effect id resolves, every theme exists. */
    public static String test() {
        int abilities = 0; var bad = new ArrayList<String>();
        var all = new ArrayList<JsonObject>(universal());
        for (String file : KIT_FILES) for (var e : read(file).entrySet())
            for (var a : e.getValue().getAsJsonObject().getAsJsonArray("abilities")) all.add(a.getAsJsonObject());
        for (var a : all) {
            abilities++;
            bad.addAll(problems(a));
        }
        return "data powers: " + abilities + " abilities checked, problems " + bad;
    }
}
