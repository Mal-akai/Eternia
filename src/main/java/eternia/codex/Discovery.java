package eternia.codex;

import com.mojang.serialization.Codec;
import eternia.creation.Creation;
import eternia.dragonkind.InfernoDragon;
import eternia.dragonkind.TaoAffinity;
import eternia.text.Emphasis;
import eternia.text.Voice;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Which creatures a player has met (GOD/Noxys, 1 Jan 2027: every mob "blacked out until the player discovers it"). A
 * creature is discovered by looking at it from close by, or by defeating it. The Library's Discovery page draws it.
 * Everything {@link Bestiary} lists can be discovered, so new creatures need nothing here.
 */
public final class Discovery {
    private Discovery() {}

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, "eternia");
    /** Creature id to how many of them the player has defeated. Kept on death; only its owner is told. */
    private static final Supplier<AttachmentType<Map<String, Integer>>> DATA = ATTACHMENTS.register("discovered",
        () -> AttachmentType.<Map<String, Integer>>builder(() -> new HashMap<>()).serialize(Codec.unboundedMap(Codec.STRING, Codec.INT).<Map<String, Integer>>xmap(HashMap::new, m -> m).fieldOf("met")).copyOnDeath()
            .sync((holder, to) -> holder == to, ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_INT)).build());
    /** How often a player's eyes are followed (ticks), how far they reach at least and at most, and how near the middle of the view it must be (cosine). */
    private static final int EVERY = 10;
    static final double NEAR = 16, FAR = 48, VIEW = .6;
    /** Players whose numbers changed since they were last told. */
    private static final java.util.Set<java.util.UUID> STALE = new java.util.HashSet<>();

    public static void register(IEventBus bus) {
        ATTACHMENTS.register(bus);
        if (net.neoforged.fml.loading.FMLEnvironment.getDist().isClient()) Portrait.register(bus);
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> { if (e.getEntity() instanceof ServerPlayer p && (p.tickCount + p.getId()) % EVERY == 0) { look(p); if (p.tickCount % 40 < EVERY && STALE.remove(p.getUUID())) p.syncData(DATA); } });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (LivingDeathEvent e) -> { if (e.getSource().getEntity() instanceof ServerPlayer p) slain(p, e.getEntity()); });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) -> STALE.remove(e.getEntity().getUUID()));
    }

    private static final Map<EntityType<?>, String> IDS = new java.util.concurrent.ConcurrentHashMap<>();
    /** The id of a creature's page, or "" for one that has none. Dragons share a type, and have a page for each element. */
    public static String id(LivingEntity e) {
        if (e instanceof InfernoDragon) { var a = TaoAffinity.of(e); return a == null ? "" : dragon(a.key()); }
        return IDS.computeIfAbsent(e.getType(), t -> { var k = BuiltInRegistries.ENTITY_TYPE.getKey(t).getPath(); return Bestiary.BY_ID.containsKey(k) ? k : ""; });
    }
    static String dragon(String element) { return "dragon_" + element; }

    private static Map<String, Integer> met(Player p) { return p.getExistingData(DATA).orElse(Map.of()); }
    public static boolean knows(Player p, String id) { return met(p).containsKey(id); }
    public static int defeated(Player p, String id) { return met(p).getOrDefault(id, 0); }
    /** How many of these pages the player has found. */
    static int found(Player p, List<Bestiary.Entry> pages) { int n = 0; var met = met(p); for (var e : pages) if (met.containsKey(e.id())) n++; return n; }

    /** Everything in front of the player that they can see and have not met. */
    static void look(ServerPlayer p) {
        if (p.isSpectator() || !p.isAlive() || Creation.pending(p)) return;
        var met = met(p); var eye = p.getEyePosition(); var view = p.getViewVector(1);
        List<String> found = null;
        for (var e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(FAR), e -> e != p && e.isAlive())) {
            String id = id(e);
            if (id.isEmpty() || met.containsKey(id) || found != null && found.contains(id) || !shows(e, p)) continue;
            // A big creature can be made out from further away.
            var to = e.getBoundingBox().getCenter().subtract(eye); double far = to.length();
            if (far > Math.min(FAR, NEAR + 4 * Math.max(e.getBbWidth(), e.getBbHeight())) || far > 2 && to.dot(view) < far * VIEW || !p.hasLineOfSight(e)) continue;
            if (found == null) found = new ArrayList<>();
            found.add(id);
        }
        if (found != null) discover(p, found);
    }
    /** Not while it hides: that would give it away. */
    private static boolean shows(LivingEntity e, Player p) {
        return !e.isInvisibleTo(p) && !(e instanceof eternia.mimic.Mimic m && m.hides()) && !(e instanceof eternia.model.Animated a && a.veil(1) > .7f);
    }

    static void slain(ServerPlayer p, LivingEntity foe) {
        String id = id(foe);
        if (id.isEmpty()) return;
        if (!knows(p, id)) discover(p, List.of(id));
        p.getData(DATA).merge(id, 1, Integer::sum);
        STALE.add(p.getUUID());   // told within two seconds, so that a monster farm does not send the list with every kill
    }

    /** Opens the pages with these ids. Returns how many were new. */
    public static int discover(ServerPlayer p, List<String> ids) {
        var met = p.getData(DATA); boolean first = met.isEmpty(); String name = null; int n = 0;
        for (String id : ids) {
            var page = Bestiary.BY_ID.get(id);
            if (page == null || met.putIfAbsent(id, 0) != null) continue;
            if (n++ == 0) name = page.title();
        }
        if (n == 0) return 0;
        p.setData(DATA, met);
        // A line over the hotbar that fades by itself: there are a lot of creatures, and little room on a screen.
        p.sendOverlayMessage(Emphasis.CHAT.of("{+New in your Codex:} **" + name + "**" + (n > 1 ? " and **" + (n - 1) + " more**" : "")));
        p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, .7f, 1.2f);
        if (first) Voice.STORY.say("You discovered: " + name, "**Look at a creature from close by** and it gets a page in your Codex. Press <key.eternia.character>, click **Library**, then **Discovery**.").from("Traveller's guide").to(p);
        return n;
    }
    /** For testers: opens every page. */
    public static int all(ServerPlayer p) { return discover(p, List.copyOf(Bestiary.BY_ID.keySet())); }
    public static void forget(ServerPlayer p) { p.setData(DATA, new HashMap<>()); }
}
