package eternia.dev;

import com.google.gson.JsonObject;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import eternia.artisans.PlayerPoints;
import eternia.life.SoulView;
import eternia.life.Souls;
import eternia.power.Vfx;
import eternia.progress.Abilities;
import eternia.vfx.SpellFx;
import eternia.word.SpecPowers;
import eternia.word.WordPower;
import eternia.word.WordPowers;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import static net.minecraft.commands.Commands.*;

/**
 * Server-authorized historical-character playtest profiles. These are NOT ordinary Word grants or saved characters.
 * Each command checks the existing gamemaster permission. Sessions are self-only, in memory and end on logout.
 * All named skills are first-pass playable interpretations, not declarations of new canon.
 */
public final class LegendaryProfiles {
    private LegendaryProfiles() {}
    private record Move(String id, String name, String profile, JsonObject data, WordPower.Cast cast) {}
    private record Group(String id, String name, List<Move> moves) {}
    private record Profile(String id, String name, String word, String canon, List<Group> groups) {}
    private static final Map<String, Profile> PROFILES = new LinkedHashMap<>();
    private static final Map<String, Move> MOVES = new LinkedHashMap<>();
    private static final Map<UUID, String> SESSION = new LinkedHashMap<>();
    private static final Map<UUID, Long> LAST_CAST = new LinkedHashMap<>();
    private static final String ONE = "the_one";

    public static void install() {
        NeoForge.EVENT_BUS.addListener(LegendaryProfiles::commands);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStartingEvent e) -> registerKeyable());
        EventHorizon.install();
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent e) -> { SESSION.clear(); LAST_CAST.clear(); });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                EventHorizon.clear(p);
                SESSION.remove(p.getUUID());
                LAST_CAST.remove(p.getUUID());
            }
        });
    }

    /** Lazy load after registries are available. Historical casts never enter ordinary Skills/Word roll registries. */
    private static void load() {
        if (!PROFILES.isEmpty()) return;
        var root = SpecPowers.readPublic("/eternia/registry/legendary_profiles.json").getAsJsonObject("profiles");
        if (root == null) return;
        for (var entry : root.entrySet()) {
            String id = entry.getKey();
            var data = entry.getValue().getAsJsonObject();
            var groups = new ArrayList<Group>();
            for (var pe : data.getAsJsonArray("packages")) {
                var pack = pe.getAsJsonObject();
                var moves = new ArrayList<Move>();
                for (var se : pack.getAsJsonArray("skills")) {
                    var skill = se.getAsJsonObject();
                    String sid = skill.get("id").getAsString();
                    var move = new Move(sid, skill.get("name").getAsString(), id, skill,
                        skill.has("native") ? null : SpecPowers.cast(skill, !eternia.vfx.PowerVisuals.authored(sid)));
                    if (MOVES.putIfAbsent(sid, move) != null) throw new IllegalStateException("Duplicate legendary skill: " + sid);
                    moves.add(move);
                }
                groups.add(new Group(pack.get("id").getAsString(), pack.get("name").getAsString(), List.copyOf(moves)));
            }
            PROFILES.put(id, new Profile(id, data.get("displayName").getAsString(),
                data.get("sourceWord").getAsString(), data.get("canon").getAsString(), List.copyOf(groups)));
        }
    }

    private static void commands(RegisterCommandsEvent event) {
        // Convenience alias for GOD: one command enters the same permission-checked session.
        event.getDispatcher().register(literal("theone")
            .requires(src -> src.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
            .executes(ctx -> enter(ctx.getSource(), ONE))
            .then(literal("off").executes(ctx -> exit(ctx.getSource())))
            .then(literal("keys").executes(ctx -> keys(ctx.getSource()))));
        event.getDispatcher().register(literal("eternia_profile")
            .requires(src -> src.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
            .then(literal("list").executes(c -> list(c.getSource())))
            .then(literal("enter").then(argument("profile", StringArgumentType.word())
                .suggests((c,b) -> { load(); suggest(b, PROFILES.keySet()); return b.buildFuture(); })
                .executes(c -> enter(c.getSource(), StringArgumentType.getString(c,"profile")))))
            .then(literal("exit").executes(c -> exit(c.getSource())))
            .then(literal("status").executes(c -> status(c.getSource())))
            .then(literal("skills").executes(c -> skills(c.getSource(), null))
                .then(argument("profile", StringArgumentType.word())
                    .suggests((c,b) -> { load(); suggest(b, PROFILES.keySet()); return b.buildFuture(); })
                    .executes(c -> skills(c.getSource(), StringArgumentType.getString(c,"profile")))))
            .then(literal("cast").then(argument("skill", StringArgumentType.word())
                .suggests((c,b) -> {
                    load();
                    if (c.getSource().getEntity() instanceof ServerPlayer p) suggest(b, accessibleIds(p));
                    return b.buildFuture();
                })
                .executes(c -> cast(c.getSource(), StringArgumentType.getString(c,"skill")))))
            .then(literal("create").then(argument("item", StringArgumentType.greedyString())
                .suggests((c,b) -> {
                    if (c.getSource().getEntity() instanceof ServerPlayer p && ONE.equals(SESSION.get(p.getUUID())))
                        for (var key : BuiltInRegistries.ITEM.keySet()) if (key.toString().startsWith(b.getRemainingLowerCase())) b.suggest(key.toString());
                    return b.buildFuture();
                })
                .executes(c -> create(c.getSource(), StringArgumentType.getString(c,"item")))))
            .then(literal("authority").then(argument("id", StringArgumentType.greedyString())
                .suggests((c,b) -> { suggest(b, eternia.progress.PowerAuthority.ids()); return b.buildFuture(); })
                .executes(c -> {
                    String id=StringArgumentType.getString(c,"id");
                    var entry=eternia.progress.PowerAuthority.inspect(id);
                    if(entry==null)return fail(c.getSource(),"No authority metadata for "+id);
                    tell(c.getSource(),id+" • "+entry.operation()+" • source dependency: "+entry.dependency());
                    if(!entry.word().isEmpty())tell(c.getSource(),"Source Word (operator only): "+entry.word());
                    if(!entry.scope().isEmpty())tell(c.getSource(),entry.scope());
                    if(!entry.applications().isEmpty())tell(c.getSource(),"Technique applications: "+String.join(", ",entry.applications()));
                    if(!entry.specializes().isEmpty())tell(c.getSource(),"Specializes (design relation, not unlock): "+entry.specializes());
                    tell(c.getSource(),"Status: "+entry.status()+" • "+entry.review());
                    if(!entry.generation().equals("NOT_ESTABLISHED"))tell(c.getSource(),"Generation authority: "+entry.generation());
                    return 1;
                })))
            .then(literal("rarity").then(argument("id", StringArgumentType.greedyString()).executes(c -> {
                String id=StringArgumentType.getString(c,"id");
                var rank=eternia.progress.PowerRarity.ability(id);
                if(rank==null)rank=eternia.progress.PowerRarity.skill(id);
                tell(c.getSource(),id+" • Rarity: "+eternia.progress.PowerRarity.label(rank));return rank==null?0:1;
            })))
            .then(literal("vfx").then(argument("skill", StringArgumentType.greedyString())
                .suggests((c,b) -> { suggest(b, eternia.vfx.PowerVisuals.previewIds()); return b.buildFuture(); })
                .executes(c -> {
                    var player=c.getSource().getPlayerOrException();
                    String id=StringArgumentType.getString(c,"skill");
                    int result=eternia.vfx.PowerVisuals.preview(player,id);
                    if(result==0) return fail(c.getSource(),"No preview available; try a spell or use its bespoke character test.");
                    tell(c.getSource(),"Visual preview only: "+id); return result;
                })))
            .then(literal("charge_test").then(argument("charges", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1,12))
                .executes(c -> EventHorizon.testCharges(c.getSource().getPlayerOrException(), com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c,"charges")))))
            .then(literal("keys").executes(c -> keys(c.getSource())))
            .then(literal("prepare_resources").then(literal("confirm").executes(c -> prepareResources(c.getSource()))))
            .then(literal("break_connection").then(literal("confirm").executes(c -> breakConnection(c.getSource()))))
        );
    }

    private static void suggest(SuggestionsBuilder b, Iterable<String> ids) {
        for (String id : ids) if (id.toLowerCase(Locale.ROOT).startsWith(b.getRemainingLowerCase())) b.suggest(id);
    }
    private static void tell(CommandSourceStack s, String msg) { s.sendSuccess(() -> Component.literal(msg), false); }
    private static int fail(CommandSourceStack s, String msg) { s.sendFailure(Component.literal(msg)); return 0; }
    private static String session(ServerPlayer p) { return SESSION.get(p.getUUID()); }

    /** The active profile's own moves, in order (empty outside a session; The One gets every profile's ultimates
     * through the command instead, as there are too many for five keys). */
    public static java.util.List<String> sessionMoves(ServerPlayer p) {
        String active = session(p);
        var out = new java.util.ArrayList<String>();
        if (active == null) return out;
        load();
        for (var m : MOVES.values()) if (m.profile().equals(active)) out.add(m.id());
        return out;
    }

    /** Puts every playtest move on the skill bar as a keyable ability (cost-free; the move's own rules still apply). */
    private static boolean keyable;
    public static void registerKeyable() {
        if (keyable) return;
        keyable = true;
        load();
        for (var m : MOVES.values()) {
            if (eternia.progress.Abilities.ALL.containsKey(m.id())) continue;
            String desc = m.data().has("desc") ? m.data().get("desc").getAsString() : "";
            int cd = m.data().has("native") && m.data().get("native").getAsString().equals("horizon_rain") ? 100 : 10;
            eternia.progress.Abilities.ALL.put(m.id(), new eternia.progress.Ability(m.id(), m.name(), "Playtest • " + desc,
                eternia.progress.Ability.Fuel.TAO, 0, cd, pl -> {
                    String err = castMove(pl, m.id());
                    if (err != null) pl.sendOverlayMessage(Component.literal(err).withColor(0xffd47f7f));
                    return true;   // the move reported its own problem; never "nothing to use it on"
                }));
        }
    }
    static boolean hasMahoAccess(ServerPlayer p) { return ONE.equals(session(p)) || "maho".equals(session(p)); }

    private static int list(CommandSourceStack src) {
        load();
        for (var p : PROFILES.values()) tell(src, p.id() + " — " + p.name() + " (" + p.word() + ")");
        return PROFILES.size();
    }
    private static int enter(CommandSourceStack src, String id) throws CommandSyntaxException {
        load();
        ServerPlayer p = src.getPlayerOrException();
        var profile = PROFILES.get(id);
        if (profile == null) return fail(src, "Unknown profile. Use /eternia_profile list");
        EventHorizon.clear(p);
        SESSION.put(p.getUUID(), id);
        LAST_CAST.remove(p.getUUID());
        src.sendSuccess(() -> Component.literal("ETERNIA PLAYTEST • " + p.getGameProfile().name() + " entered " + profile.name() + ". Operator session only."), true);
        tell(src, "Word: " + profile.word() + " • " + profile.canon());
        tell(src, "Use /eternia_profile skills and /eternia_profile cast <skill>. Your saved character was not replaced.");
        registerKeyable();
        var moves = sessionMoves(p);
        if (!moves.isEmpty()) {
            // Loadout 3 becomes this profile's bar, ultimates first, so the moves are on keys straight away.
            var bar = new java.util.ArrayList<String>();
            for (var m : moves) if (m.contains("quantum_rain") || m.contains("break_strike")) bar.add(m);
            for (var m : moves) if (!bar.contains(m)) bar.add(m);
            eternia.progress.Progress.loadProfileBar(p, bar);
            tell(src, "Skill keys: loadout 3 now holds " + String.join(", ", bar.subList(0, Math.min(5, bar.size())).stream().map(m -> MOVES.get(m).name()).toList()) + " (R G V H N). Rebind them on the Skills page.");
        }
        if (ONE.equals(id)) tell(src, "MASTER TEST ACCESS: all registered abilities and Word expressions, /eternia_profile create <item>, /eternia_profile keys; optional persistent Tao setup: /eternia_profile prepare_resources confirm.");
        return 1;
    }
    private static int exit(CommandSourceStack src) throws CommandSyntaxException {
        var p = src.getPlayerOrException();
        EventHorizon.clear(p);
        SESSION.remove(p.getUUID());
        LAST_CAST.remove(p.getUUID());
        tell(src, "Legendary test access closed. Your normal character is unchanged by profile selection; actual cast/item effects remain.");
        return 1;
    }
    private static int status(CommandSourceStack src) throws CommandSyntaxException {
        load();
        var p = src.getPlayerOrException();
        var profile = PROFILES.get(session(p));
        if (profile == null) return fail(src, "No active legendary test session.");
        tell(src, profile.name() + " • " + profile.word() + " • operator test session (ends on exit/logout)");
        if (hasMahoAccess(p)) tell(src, EventHorizon.status(p));
        return 1;
    }
    private static int skills(CommandSourceStack src, String requested) throws CommandSyntaxException {
        load();
        var p = src.getPlayerOrException();
        String active = session(p);
        if (active == null) return fail(src, "Enter a profile first.");
        String id = requested == null ? active : requested;
        if (!ONE.equals(active) && !active.equals(id)) return fail(src, "This profile cannot access another profile's skills.");
        var profile = PROFILES.get(id);
        if (profile == null) return fail(src, "Unknown profile.");
        for (var group : profile.groups()) {
            tell(src, "• " + group.name() + " [" + eternia.progress.PowerRarity.label(eternia.progress.PowerRarity.ability(group.id())) + "]");
            for (var move : group.moves()) tell(src, "  " + move.name() + " [" + eternia.progress.PowerRarity.label(eternia.progress.PowerRarity.skill(move.id())) + "] — " + move.id());
        }
        if (ONE.equals(active)) tell(src, "The One can also cast every registered normal skill, and word_<verb>_<index> (zero-based). Tab-complete /eternia_profile cast.");
        return 1;
    }

    private static List<String> accessibleIds(ServerPlayer p) {
        var out = new ArrayList<String>();
        String active = session(p);
        if (active == null) return out;
        for (var move : MOVES.values()) if (ONE.equals(active) || move.profile().equals(active)) out.add(move.id());
        if (ONE.equals(active)) {
            out.addAll(Abilities.ALL.keySet());
            for (var word : WordPowers.ALL.values()) for (int i = 0; i < word.expressions().size(); i++)
                out.add("word_" + word.word().toLowerCase(Locale.ROOT) + "_" + i);
        }
        return out;
    }

    private static int cast(CommandSourceStack src, String id) throws CommandSyntaxException {
        String err = castMove(src.getPlayerOrException(), id);
        return err == null ? 1 : fail(src, err);
    }

    /** Casts a playtest move for {@code p}; null on success, otherwise why not. Used by the command and the skill keys. */
    public static String castMove(ServerPlayer p, String id) {
        load();
        String active = session(p);
        if (active == null) return "Enter a legendary profile first.";
        if (!p.isAlive() || p.isSpectator()) return "The caster must be alive and not spectating.";
        long now = p.level().getGameTime();
        if (now - LAST_CAST.getOrDefault(p.getUUID(), now - 5L) < 5) return "Wait a moment before another playtest cast.";
        eternia.vfx.PowerVisuals.consume(p);
        var move = MOVES.get(id);
        boolean ok;
        String title;
        if (move != null && (ONE.equals(active) || move.profile().equals(active))) {
            JsonObject d = move.data();
            var target = d.get("target").getAsString().equals("aimed") ? Vfx.aimed(p, d.get("range").getAsDouble()) : null;
            Vec3 destination = target == null ? null : target.getBoundingBox().getCenter();
            Vec3 source = p.position();
            Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
            String nat = d.has("native") ? d.get("native").getAsString() : "";
            eternia.vfx.CastPose.play(p, nat.equals("ketsu_punch") ? eternia.vfx.CastPose.PUNCH : nat.equals("horizon_rain") ? eternia.vfx.CastPose.SPREAD
                : eternia.vfx.CastPose.pick(d.get("target").getAsString(), "PHYSICAL".equals(d.has("visualClass") ? d.get("visualClass").getAsString() : ""), target != null));
            ok = move.cast() != null ? move.cast().apply(p, false) : nativeCast(p, target, d);
            if (ok && !eternia.vfx.PowerVisuals.consume(p)) visuals(p, d, source, eye, look, destination);
            title = move.name();
        } else if (ONE.equals(active)) {
            var ability = Abilities.ALL.get(id);
            if (ability != null) {
                var visual = eternia.vfx.PowerVisuals.hardcoded(p, ability.id());
                ok = ability.cast().apply(p);
                if (ok && visual != null) eternia.vfx.PowerVisuals.play(p, visual);
                title = ability.name();
                if (ok) eternia.progress.Progress.playCastVisual(p, ability);
            } else if (id.startsWith("word_")) {
                var x = wordExpression(id);
                if (x == null) return "Unknown Word expression.";
                ok = x.cast().apply(p, true);
                title = x.name();
                if (ok && !eternia.vfx.PowerVisuals.consume(p)) genericVisual(p, id, title, "");
            } else return "Unknown test skill.";
        } else return "That skill is not available to this profile.";
        if (!ok) return "No eligible target or source for " + title + ".";
        LAST_CAST.put(p.getUUID(), now);
        if (move == null || !move.data().has("native") || !move.data().get("native").getAsString().startsWith("horizon_"))
            p.sendOverlayMessage(Component.literal("PLAYTEST • " + title).withColor(0xffce71));
        return null;
    }
    private static WordPower.Expression wordExpression(String id) {
        int split = id.lastIndexOf('_');
        if (split <= 5 || split == id.length() - 1) return null;
        try {
            var power = WordPowers.ALL.get(id.substring(5, split).toUpperCase(Locale.ROOT));
            int i = Integer.parseInt(id.substring(split + 1));
            return power == null || i < 0 || i >= power.expressions().size() ? null : power.expressions().get(i);
        } catch (NumberFormatException ignored) { return null; }
    }
    private static void genericVisual(ServerPlayer p, String id, String title, String affinity) {
        var theme = Vfx.theme(id + " " + title, affinity);
        if (Vfx.aimed(p,24) != null) Vfx.cast(p,theme,1.5); else Vfx.self(p,theme,1.5);
    }

    /** Standalone sandbox-only hooks. No PvP soul theft, no automatic Monarch destruction, no resource duplication. */
    private static boolean nativeCast(ServerPlayer p, LivingEntity target, JsonObject d) {
        String op = d.get("native").getAsString();
        if (op.startsWith("horizon_")) return EventHorizon.cast(p, op);
        if (op.equals("ketsu_punch")) return KetsuPunch.cast(p, target);
        if (target == null || !target.isAlive()) return false;
        int amount = d.has("amount") ? d.get("amount").getAsInt() : 0;
        if (op.equals("appraise")) {
            SoulView v = Souls.of(target);
            p.sendSystemMessage(Component.literal(target.getName().getString() + " • Tao " + v.current() + "/" + v.capacity() + " • potential " + v.potential()));
            return true;
        }
        if (target instanceof ServerPlayer) return false;
        return switch (op) {
            case "tao_in" -> transferTao(target, p, amount) > 0;
            case "tao_out" -> transferTao(p, target, amount) > 0;
            case "health_in" -> transferHealth(target, p, amount) > 0;
            case "health_out" -> transferHealth(p, target, amount) > 0;
            case "break_barrier" -> {
                if (target.getAbsorptionAmount() <= 0) yield false;
                target.setAbsorptionAmount(0);
                yield true;
            }
            case "break_effects" -> {
                var effects = new ArrayList<Holder<MobEffect>>();
                for (var effect : target.getActiveEffects())
                    if (effect.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL) effects.add(effect.getEffect());
                effects.forEach(target::removeEffect);
                yield !effects.isEmpty();
            }
            case "fire_extend", "fire_intensify" -> {
                int old = target.getRemainingFireTicks();
                if (old <= 0 || amount <= 0 || old >= 600) yield false;
                target.setRemainingFireTicks(Math.min(600, old + amount));
                yield true;
            }
            case "fire_spread" -> spreadFire(p, target, amount);
            case "fire_quench" -> {
                if (target.getRemainingFireTicks() <= 0) yield false;
                target.setRemainingFireTicks(0); yield true;
            }
            default -> false;
        };
    }
    /** Redirect an existing fire budget rather than generate fire. No player targets. */
    private static boolean spreadFire(ServerPlayer p, LivingEntity source, int maximum) {
        int ticks = source.getRemainingFireTicks();
        if (ticks < 4 || maximum <= 0) return false;
        int moved = 0, count = 0;
        for (var target : p.level().getEntitiesOfClass(LivingEntity.class, source.getBoundingBox().inflate(5),
                e -> e != source && e != p && e.isAlive() && !(e instanceof ServerPlayer) && e.getRemainingFireTicks() <= 0)) {
            if (count >= maximum || ticks - moved <= 1) break;
            int part = Math.min(60, Math.max(1, (ticks - moved) / 2));
            target.setRemainingFireTicks(part);
            moved += part; count++;
        }
        if (moved == 0) return false;
        source.setRemainingFireTicks(ticks - moved);
        return true;
    }
    private static int transferTao(LivingEntity from, LivingEntity to, int limit) {
        SoulView src = Souls.of(from), dst = Souls.of(to);
        // No over-saturation handling or capacity creation in this prototype; preserve the source ledger.
        if (src.current() > src.capacity()) return 0;
        int amount = Math.max(0, Math.min(limit, Math.min(src.current(), dst.capacity() - dst.current())));
        if (amount == 0) return 0;
        int removed = src.drain(amount);
        int accepted = dst.receive(removed, false);
        if (accepted < removed) src.receive(removed - accepted, false);
        return accepted;
    }
    private static float transferHealth(LivingEntity from, LivingEntity to, int limit) {
        float n = Math.max(0, Math.min(limit, Math.min(from.getHealth() - 1, to.getMaxHealth() - to.getHealth())));
        if (n <= 0) return 0;
        from.setHealth(from.getHealth() - n);
        to.setHealth(to.getHealth() + n);
        return n;
    }

    /** Original character-specific geometry using the existing renderer. No client-authorized packets or permanent entities. */
    private static void visuals(ServerPlayer p, JsonObject skill, Vec3 source, Vec3 eye, Vec3 look, Vec3 target) {
        ServerLevel level = (ServerLevel)p.level();
        for (var e : skill.getAsJsonArray("visuals")) {
            var v = e.getAsJsonObject();
            String kind = v.get("kind").getAsString(), anchor = v.get("anchor").getAsString();
            int type = switch (kind) {
                case "CIRCLE" -> SpellFx.CIRCLE; case "SPHERE" -> SpellFx.SPHERE; case "RING" -> SpellFx.RING;
                case "PILLAR" -> SpellFx.PILLAR; case "BEAM" -> SpellFx.BEAM; case "FLASH" -> SpellFx.FLASH;
                case "DOME" -> SpellFx.DOME; case "SKY" -> SpellFx.SKY; case "MIRROR" -> SpellFx.MIRROR;
                case "WHITE_SKY" -> SpellFx.WHITE_SKY; case "WHITE_MIRROR" -> SpellFx.WHITE_MIRROR;
                case "WHITE_RING" -> SpellFx.WHITE_RING; case "THE_ONE" -> SpellFx.THE_ONE; default -> -1;
            };
            if (type < 0 || (type == SpellFx.CIRCLE && (!skill.has("visualClass") || !skill.get("visualClass").getAsString().equals("SPELL")))) continue;
            int rgb = Integer.parseInt(v.get("color").getAsString().substring(1),16);
            float size = Math.clamp(v.get("size").getAsFloat(), .1f, 32f);
            int life = Math.clamp(v.get("life").getAsInt(), 5, 80);
            float length = Math.clamp(v.get("length").getAsFloat(), 0f, 48f);
            Vec3 at = source, dir = null;
            if (type == SpellFx.BEAM) {
                if (anchor.equals("reverse_beam") && target != null) { at = target; dir = eye.subtract(target); }
                else { at = eye; dir = target == null ? look.scale(Math.max(1, skill.get("range").getAsDouble())) : target.subtract(eye); }
                length = (float)Math.min(48, dir.length());
                if (length < .1f) continue;
            } else {
                boolean grounded = type == SpellFx.RING || type == SpellFx.CIRCLE || type == SpellFx.MIRROR || type == SpellFx.WHITE_RING || type == SpellFx.WHITE_MIRROR;
                if (anchor.equals("ahead")) {
                    Vec3 horizontal = new Vec3(look.x, 0, look.z);
                    if (horizontal.lengthSqr() < .0001) horizontal = new Vec3(0,0,1);
                    at = source.add(horizontal.normalize().scale(10));
                } else if (anchor.equals("target") && target != null) at = grounded ? target.add(0,-.8,0) : target;
                else if (!grounded) at = source.add(0, type == SpellFx.WHITE_SKY ? 8 : 1, 0);
            }
            SpellFx.spawn(level,at,type,rgb,size,life,dir,length, eternia.power.Vfx.Theme.LIGHT);
        }
    }

    /** CREATE is an explicit bounded dev tool: access registry items, not console permission or arbitrary command execution. */
    private static int create(CommandSourceStack src, String input) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        if (!ONE.equals(session(p))) return fail(src, "Enter The One's test profile first.");
        try {
            var id = Identifier.tryParse(input.trim());
            if (id == null) return fail(src, "Invalid item identifier.");
            var item = BuiltInRegistries.ITEM.getOptional(id);
            if (item.isEmpty()) return fail(src, "Unknown registered item: " + id);
            var stack = new ItemStack(item.get());
            if (stack.isEmpty() || !p.getInventory().add(stack)) return fail(src, "No room for the created item.");
            tell(src, "I create " + id + ".");
            return 1;
        } catch (IllegalArgumentException ex) { return fail(src, "Invalid item identifier."); }
    }
    /** Replenish every currently registered dungeon key tier; not an all-lock item or a permanent access override. */
    private static int keys(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        if (!ONE.equals(session(p))) return fail(src, "Enter The One's test profile first.");
        int given = 0;
        for (var item : List.of(com.eternia.dungeons.DungeonItems.COMMON.get(), com.eternia.dungeons.DungeonItems.UNCOMMON.get(),
                com.eternia.dungeons.DungeonItems.RARE.get(), com.eternia.dungeons.DungeonItems.EPIC.get(),
                com.eternia.dungeons.DungeonItems.LEGENDARY.get())) {
            if (p.getInventory().add(new ItemStack(item))) given++;
        }
        tell(src, "Master test access • created " + given + "/5 dungeon key tiers (clear inventory space if not all fit).");
        return given;
    }
    /** Explicit opt-in persistent Tao test setup, only for the master session. */
    private static int prepareResources(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        if (!ONE.equals(session(p))) return fail(src, "Enter The One first.");
        if (PlayerPoints.sealed(p)) src.getServer().getCommands().performPrefixedCommand(src, "eternia admin unseal @s");
        src.getServer().getCommands().performPrefixedCommand(src, "eternia admin tao @s 10000 5000");
        var soul = Souls.of(p);
        if (PlayerPoints.sealed(p) || soul.capacity() < 10000 || soul.current() < 5000)
            return fail(src, "Could not set the requested test reserve. Check the existing admin commands.");
        tell(src, "PLAYTEST • 5000/10000 Tao reserve ready. This explicitly changed your saved progression.");
        return 1;
    }
    /** Explicit, intentional test of Ketsu's break of the existing Monarch connection; only oneself. */
    private static int breakConnection(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        String active = session(p);
        if (!ONE.equals(active) && !"origin_ketsu".equals(active)) return fail(src, "Enter Origin Ketsu or The One first.");
        if (!PlayerPoints.monarch(p)) return fail(src, "No attached Monarch to sever.");
        // Reuse the existing authorization and loss/reconciliation path. No user-supplied command text.
        src.getServer().getCommands().performPrefixedCommand(src, "eternia systemus sever @s");
        if (PlayerPoints.monarch(p)) return fail(src, "The existing Monarch sever operation did not succeed.");
        SpellFx.spawn((ServerLevel)p.level(),p.position(),SpellFx.RING,0xe34849,5f,24,null,0, eternia.power.Vfx.Theme.LIGHT);
        tell(src, "Connection broken. This was a real progression change.");
        return 1;
    }
}
