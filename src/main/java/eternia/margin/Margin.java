package eternia.margin;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import eternia.artisans.PlayerPoints;
import eternia.city.Capital;
import eternia.creation.Creation;
import eternia.creation.WhiteRoom;
import eternia.economy.Money;
import eternia.hunt.Bounties;
import eternia.maker.Things;
import eternia.rewards.Rewards;
import eternia.text.Voice;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Notes in the margin: small things the world answers to, for whoever finds them. What they are is not written here, on
 * purpose. Each note in registry/margin.json is found by the hash of what sets it off and can only be read with that same
 * key, so neither this code nor the file gives one away.
 *
 * <p>A note can do what {@link #act} lists and nothing else: it never runs a command, never changes permissions, and never
 * asks who the player is. Everyone who finds one gets the same, once in each life.
 */
public final class Margin {
    private Margin() {}
    private static final String MARK = "eternia_margin";   // forgotten when a player is reborn, like all that begins with eternia_
    private static final Map<String, String> NOTES = new HashMap<>();
    static {
        try (var in = new InputStreamReader(Margin.class.getResourceAsStream("/eternia/registry/margin.json"), StandardCharsets.UTF_8)) {
            for (var e : JsonParser.parseReader(in).getAsJsonObject().entrySet()) NOTES.put(e.getKey(), e.getValue().getAsString());
        } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
    }

    // ---- reading ----

    private static byte[] hash(String s) {
        try { return MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)); }
        catch (java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
    static String name(String key) { return HexFormat.of().formatHex(hash("name/" + key), 0, 12); }
    static byte[] mix(String key, byte[] data) {
        var out = data.clone();
        for (int i = 0; i < out.length; i += 32) { var pad = hash("text/" + key + "/" + i / 32); for (int j = i; j < Math.min(out.length, i + 32); j++) out[j] ^= pad[j - i]; }
        return out;
    }
    /** The note this key opens, or null. */
    static JsonObject read(String key) {
        String held = NOTES.get(name(key));
        return held == null ? null : JsonParser.parseString(new String(mix(key, Base64.getDecoder().decode(held)), StandardCharsets.UTF_8)).getAsJsonObject();
    }
    static void put(String key, String note) { NOTES.put(name(key), Base64.getEncoder().encodeToString(mix(key, note.getBytes(StandardCharsets.UTF_8)))); }
    static void drop(String key) { NOTES.remove(name(key)); }

    private static int number(JsonObject o, String k, int otherwise) { return o.has(k) ? o.get(k).getAsInt() : otherwise; }
    private static String text(JsonObject o, String k) { return o.has(k) ? o.get(k).getAsString() : ""; }
    private static boolean yes(JsonObject o, String k) { return o.has(k) && o.get(k).getAsBoolean(); }

    /** A place in Veyr as the notes know it: counted from the city's floor. Null elsewhere. */
    private static String place(ServerLevel l, BlockPos p) {
        if (l.dimension() != Level.OVERWORLD || !Capital.ready(l) || !Capital.modern(l)) return null;
        return p.getX() + "," + (p.getY() - Capital.street(l)) + "," + p.getZ();
    }

    // ---- what a player has found ----

    private static CompoundTag marks(ServerPlayer p) { return p.getPersistentData().getCompoundOrEmpty(Player.PERSISTED_NBT_TAG).getCompoundOrEmpty(MARK); }
    private static boolean marked(ServerPlayer p, String id) { return marks(p).getBooleanOr(name(id), false); }
    private static void mark(ServerPlayer p, String id) {
        var kept = p.getPersistentData().getCompoundOrEmpty(Player.PERSISTED_NBT_TAG).copy(); var all = marks(p).copy();
        all.putBoolean(name(id), true); kept.put(MARK, all); p.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
    }

    // ---- what sets them off ----

    private static final class Count { String id = ""; int n; long last; final List<Integer> beat = new ArrayList<>(); }
    private static final Map<UUID, Count> COUNTS = new HashMap<>();
    private static final Map<UUID, Boolean> DOWN = new HashMap<>();
    private record Tossed(ItemEntity item, ServerPlayer by, long until) {}
    private static final List<Tossed> TOSSED = new ArrayList<>();

    public static void register() {
        var game = NeoForge.EVENT_BUS;
        game.addListener((PlayerInteractEvent.LeftClickBlock e) -> {
            if (e.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START || !(e.getEntity() instanceof ServerPlayer p) || p.isSpectator()) return;
            String at = place(p.level(), e.getPos()); var note = at == null ? null : read("hit|" + at);
            if (note == null) return;
            if (p.isCreative() && p.getMainHandItem().isEmpty()) e.setCanceled(true);   // or a bare creative hand takes the block away
            count(p, note, note.getAsJsonObject("do").has("open") && Hollow.in(p.level(), p.blockPosition(), text(note.getAsJsonObject("do").getAsJsonObject("open"), "id")));   // from inside one is enough
        });
        game.addListener((PlayerInteractEvent.RightClickBlock e) -> {
            if (e.getHand() != InteractionHand.MAIN_HAND || !(e.getEntity() instanceof ServerPlayer p) || p.isSpectator()) return;
            String at = place(p.level(), e.getPos()); var note = at == null ? null : read("use|" + at);
            if (note == null) return;
            e.setCanceled(true); e.setCancellationResult(InteractionResult.SUCCESS);
            found(p, note);
        });
        game.addListener((PlayerTickEvent.Post e) -> {
            if (!(e.getEntity() instanceof ServerPlayer p)) return;
            boolean down = p.isShiftKeyDown(); Boolean was = DOWN.put(p.getUUID(), down);
            if (!down || was == null || was || p.isSpectator()) return;
            String at = place(p.level(), p.blockPosition());
            var note = read("bow|" + p.level().dimension().identifier());
            if (note == null && at != null) note = read("bow|" + at);
            if (note != null && faces(p, note)) count(p, note, false);
        });
        game.addListener((ItemTossEvent e) -> { if (e.getPlayer() instanceof ServerPlayer p && place(p.level(), p.blockPosition()) != null && TOSSED.size() < 256) TOSSED.add(new Tossed(e.getEntity(), p, p.level().getGameTime() + 80)); });
        game.addListener((ServerTickEvent.Post e) -> { tossed(); Hollow.tick(e.getServer().overworld()); Tricks.tick(e.getServer(), false); });
        game.addListener((net.neoforged.neoforge.event.server.ServerStoppingEvent e) -> { Tricks.tick(e.getServer(), true); COUNTS.clear(); DOWN.clear(); TOSSED.clear(); });
        game.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> { COUNTS.remove(e.getEntity().getUUID()); DOWN.remove(e.getEntity().getUUID()); MET.remove(e.getEntity().getUUID()); });
        game.addListener(Tricks::broken);
    }

    /** Whether the player has their back to the point "away" names, if the note names one. */
    private static boolean faces(ServerPlayer p, JsonObject note) {
        if (!note.has("away")) return true;
        var a = note.getAsJsonArray("away"); double x = a.get(0).getAsDouble() - p.getX(), z = a.get(1).getAsDouble() - p.getZ(), d = Math.hypot(x, z); var look = p.getLookAngle();
        return d > .1 && (look.x * x + look.z * z) / d < -.5;
    }

    /** One more knock or bow. The note opens after "n" of them, or after groups of them with pauses between ("beat"). */
    private static void count(ServerPlayer p, JsonObject note, boolean inside) { if (counted(COUNTS.computeIfAbsent(p.getUUID(), x -> new Count()), note, p.level().getServer().getTickCount(), inside)) found(p, note); }
    private static boolean counted(Count c, JsonObject note, long now, boolean inside) {
        if (!c.id.equals(text(note, "id")) || now - c.last > number(note, "within", 200)) { c.id = text(note, "id"); c.n = 0; c.beat.clear(); }
        boolean pause = now - c.last >= 16; c.last = now; c.n++;
        if (c.beat.isEmpty() || pause) c.beat.add(1); else c.beat.set(c.beat.size() - 1, c.beat.getLast() + 1);
        boolean open;
        if (note.has("beat")) {
            var want = note.getAsJsonArray("beat").asList().stream().map(x -> x.getAsInt()).toList();
            int from = c.beat.size() - want.size();
            open = from >= 0 && c.beat.subList(from, c.beat.size()).equals(want);
        } else open = inside || c.n >= number(note, "n", 1);
        if (open) { c.n = 0; c.beat.clear(); c.id = ""; }
        return open;
    }

    private static void tossed() {
        for (var it = TOSSED.iterator(); it.hasNext(); ) {
            var t = it.next(); var i = t.item;
            if (i.isRemoved() || t.by.isRemoved() || i.level().getGameTime() > t.until) { it.remove(); continue; }
            if (!(i.level() instanceof ServerLevel l) || !i.isInWater()) continue;
            String at = place(l, i.blockPosition()); var note = at == null ? null : read("toss|" + id(i.getItem()) + "|" + at);
            if (note == null) continue;
            it.remove();
            if (found(t.by, note)) { var s = i.getItem().copy(); s.shrink(1); if (s.isEmpty()) i.discard(); else i.setItem(s); }
        }
    }
    private static String id(ItemStack s) { return BuiltInRegistries.ITEM.getKey(s.getItem()).toString(); }

    // ---- talking ----

    /** Something a player can say to somebody, if they have what it takes with them. {@code pages} are the answers. */
    public record Ask(String label, String hint, List<String> pages, JsonObject note, String item) {}
    /** Whom a player met for the first time in the talk they are having. */
    private static final Map<UUID, String> MET = new HashMap<>();

    /** A talk begins. Remembers the first one with whoever it matters for. */
    public static void meets(ServerPlayer p, String who) {
        MET.remove(p.getUUID());
        if (NOTES.containsKey(name("knows|" + who)) && !marked(p, "knows|" + who)) { mark(p, "knows|" + who); MET.put(p.getUUID(), who); }
    }
    public static Ask ask(ServerPlayer p, String who) {
        var seen = new java.util.HashSet<String>();
        for (int i = 0; i < 36; i++) {
            var s = p.getInventory().getItem(i);
            if (s.isEmpty() || !seen.add(id(s))) continue;
            var note = read("bring|" + who + "|" + id(s));
            if (note == null || marked(p, text(note, "id")) || yes(note, "hand") && !id(p.getMainHandItem()).equals(id(s))) continue;
            if (note.has("later") && !who.equals(MET.get(p.getUUID()))) note = note.getAsJsonObject("later");
            return new Ask(text(note, "label"), text(note, "hint"), note.getAsJsonArray("pages").asList().stream().map(x -> x.getAsString()).toList(), note, id(s));
        }
        return null;
    }
    /** The last word is said: they take the thing and give theirs. */
    public static void answered(ServerPlayer p, Ask a) {
        for (int i = 0; i < 36; i++) { var s = p.getInventory().getItem(i); if (id(s).equals(a.item)) { s.shrink(number(a.note, "takes", 0)); p.getInventory().setChanged(); break; } }
        found(p, a.note);
    }

    // ---- what they do ----

    private static boolean found(ServerPlayer p, JsonObject note) {
        String id = text(note, "id");
        if (yes(note, "unmade") && !Creation.pending(p)) return false;
        if (!yes(note, "again")) {
            if (marked(p, id)) { if (note.has("empty")) say(p, note.getAsJsonObject("empty")); return false; }
            mark(p, id);
        }
        act(p, note.getAsJsonObject("do"));
        return true;
    }

    /** All that a note can do. */
    private static void act(ServerPlayer p, JsonObject d) {
        var l = p.level();
        if (d.has("coins")) Money.reward(p, d.get("coins").getAsInt());
        if (d.has("rank")) Bounties.esteem(p, Math.max(0, d.get("rank").getAsInt() - Bounties.esteem(p)));
        if (d.has("points")) PlayerPoints.award(p, d.get("points").getAsInt());
        if (d.has("story")) eternia.story.Story.skip(p);
        if (d.has("rolls") && Creation.pending(p)) { var j = PlayerPoints.journal(p); j.putInt("creationRerolls", j.getIntOr("creationRerolls", 0) - d.get("rolls").getAsInt()); PlayerPoints.save(p); }
        if (d.has("satchel")) Rewards.give(p, Rewards.satchel(Rewards.Tier.valueOf(text(d, "satchel"))));
        if (d.has("items")) for (var x : d.getAsJsonArray("items")) { var s = item(x.getAsJsonObject()); if (!s.isEmpty()) Rewards.give(p, s); }
        if (d.has("skill") && PlayerPoints.learn(p, text(d, "skill"))) { eternia.progress.Progress.autoSlot(p, text(d, "skill")); eternia.progress.Progress.sync(p); }
        if (d.has("effects")) for (var x : d.getAsJsonArray("effects")) { var o = x.getAsJsonObject(); BuiltInRegistries.MOB_EFFECT.get(Identifier.parse(text(o, "id"))).ifPresent(f -> p.addEffect(new MobEffectInstance(f, number(o, "ticks", 200), number(o, "level", 0)))); }
        if (d.has("open")) Hollow.open(l, d.getAsJsonObject("open"));
        if (d.has("sound")) BuiltInRegistries.SOUND_EVENT.getOptional(Identifier.parse(text(d, "sound"))).ifPresent(s -> l.playSound(null, p.blockPosition(), s, SoundSource.BLOCKS, 1, d.has("pitch") ? d.get("pitch").getAsFloat() : 1));
        if (yes(d, "glitter")) l.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 30, .6, .8, .6, .04);
        if (d.has("say")) say(p, d.getAsJsonObject("say"));
    }
    private static void say(ServerPlayer p, JsonObject o) { var s = Voice.valueOf(text(o, "voice")).say(text(o, "title"), text(o, "text")); (o.has("from") ? s.from(text(o, "from")) : s).to(p); }

    private static ItemStack item(JsonObject o) {
        var kind = BuiltInRegistries.ITEM.getOptional(Identifier.parse(text(o, "item"))).orElse(null); if (kind == null) return ItemStack.EMPTY;
        var s = new ItemStack(kind, number(o, "count", 1)); if (!o.has("name")) return s;
        var t = new CompoundTag(); for (String k : List.of("name", "lore")) t.putString(k, text(o, k));
        t.putInt("color", number(o, "color", 2)); t.putBoolean("tough", yes(o, "tough"));
        var powers = new CompoundTag(); if (o.has("powers")) for (var x : o.getAsJsonObject("powers").entrySet()) powers.putInt(x.getKey(), x.getValue().getAsInt()); t.put("powers", powers);
        return Things.dress(s, t, "margin_" + name(text(o, "name")));
    }

    static BlockState block(String s) {
        try { return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, s, false).blockState(); }
        catch (CommandSyntaxException e) { throw new IllegalStateException("No such block: " + s, e); }
    }
    static BlockPos pos(ServerLevel l, JsonArray a) { return new BlockPos(a.get(0).getAsInt(), Capital.street(l) + a.get(1).getAsInt(), a.get(2).getAsInt()); }

    /** Launch test, with a note of its own. What the real ones are, it does not say either. */
    public static String test() {
        try {
            put("test|a", "{\"id\":\"t\",\"n\":3}"); put("test|b", "{\"id\":\"u\",\"beat\":[2,1]}");
            var a = read("test|a"); var b = read("test|b");
            boolean ok = a != null && number(a, "n", 0) == 3 && read("test|c") == null && read("skill|1") != null;
            var c = new Count(); ok &= !counted(c, a, 1000, false) && !counted(c, a, 1005, false) && counted(c, a, 1010, false);
            ok &= !counted(c, a, 1012, false) && !counted(c, a, 1900, false) && !counted(c, a, 1905, false) && counted(c, a, 1910, false) && counted(c, a, 1911, true);
            ok &= !counted(c, b, 2000, false) && !counted(c, b, 2005, false) && counted(c, b, 2030, false);
            ok &= !counted(c, b, 3000, false) && !counted(c, b, 3005, false) && !counted(c, b, 3010, false) && !counted(c, b, 3040, false);
            return ok ? "margin OK, " + (NOTES.size() - 2) : "margin FAILED";
        } finally { drop("test|a"); drop("test|b"); }
    }
    /** Whether this block belongs to a place of theirs. Those are as safe as the city. */
    public static boolean keeps(ServerLevel l, BlockPos p) { return Hollow.in(l, p); }
    static JsonObject skill(int n) { return read("skill|" + n); }
}
