package eternia.progress;

import com.eternia.dungeons.DungeonClearLedger;
import com.eternia.dungeons.DungeonRarity;
import eternia.artisans.PlayerPoints;
import eternia.dragonkind.InfernoDragon;
import eternia.mythical.MythicalBeast;
import eternia.power.Scaling;
import eternia.text.Emphasis;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * How a player outgrows Systemus (GOD/Noxys, 29 Dec 2026: "once players get past that they lose access to it they will be
 * reset", and the soul has to "allow them to scale super high"). Canon: Systemus acts when somebody can change the whole
 * world and does, never because of a big number or one dead boss. So it takes trained ranks <em>and</em> great deeds, and
 * no single deed is needed. Canon also has Systemus force it; here the player chooses the moment, because every rank and
 * point is lost. What they turn into, and how a free soul grows, is in {@link Scaling}. PROVISIONAL: deeds and numbers.
 */
public final class Ascension {
    private Ascension() {}

    /** Things only somebody who changes the world has done. Saved by name; any {@link Scaling#ASCEND_DEEDS} count. */
    public enum Deed {
        DUNGEON("Beat a Rare dungeon"), LABYRINTH("Beat the Labyrinth"),
        WITHER("Slay the Wither"), ENDER("Slay the Ender Dragon"),
        DRAGON("Slay a dragon of Eternia"), MYTH("Slay a mythical beast"),
        SOVEREIGN("Slay a Sovereign monster"), EVOLVE("Evolve your ability"),
        RAID("Save a village from a raid"), SCIENCE("Learn " + TECHS + " technologies");
        public final String text;
        Deed(String text) { this.text = text; }
    }
    static final int TECHS = 12;
    /** Everybody this near a fallen giant shares the deed. */
    private static final double SHARE = 64;

    /** Server to client: trained ranks, the deeds done as bits of {@link Deed}, and whether Systemus rules here and still holds this soul. */
    public record State(int ranks, int deeds, boolean systemus, boolean ascended) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "ascension"));
        static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, State::ranks, ByteBufCodecs.VAR_INT, State::deeds,
            ByteBufCodecs.BOOL, State::systemus, ByteBufCodecs.BOOL, State::ascended, State::new);
        @Override public Type<State> type() { return TYPE; }
        public boolean did(Deed d) { return (deeds & 1 << d.ordinal()) != 0; }
        public int count() { return Integer.bitCount(deeds); }
        public boolean ready() { return systemus && !ascended && ranks >= Scaling.ASCEND_RANKS && count() >= Scaling.ASCEND_DEEDS; }
    }
    /** On the client: the last state the server told. */
    public static State shown = new State(0, 0, true, false);
    private static final Map<ServerPlayer, State> SENT = new WeakHashMap<>();

    static void register(IEventBus bus) {
        bus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").playToClient(State.TYPE, State.CODEC, (m, c) -> shown = m));
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> { if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 40 == 0) look(p); });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) look(p); });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (LivingDeathEvent e) -> slain(e.getEntity(), e.getSource().getEntity()));
    }

    public static State state(ServerPlayer p) {
        int bits = 0;
        for (var d : deeds(p)) bits |= 1 << d.ordinal();
        return new State(PlayerPoints.trained(p), bits, PlayerPoints.systemus(p), PlayerPoints.ascended(p));
    }
    static Set<Deed> deeds(ServerPlayer p) {
        var out = EnumSet.noneOf(Deed.class);
        String saved = "," + PlayerPoints.journal(p).getStringOr("deeds", "") + ",";
        for (var d : Deed.values()) if (saved.contains("," + d.name() + ",")) out.add(d);
        return out;
    }

    /** Remembers a deed, and says so the first time. */
    static void deed(ServerPlayer p, Deed d) {
        if (p.isSpectator() || p.isCreative()) return;
        var done = deeds(p);
        if (!done.add(d)) return;
        save(p, done);
        int n = done.size();
        if (PlayerPoints.systemus(p) && !PlayerPoints.ascended(p) && n <= Scaling.ASCEND_DEEDS) {
            p.sendSystemMessage(Emphasis.CHAT.of("SYSTEMUS • {+Great deed " + n + " of " + Scaling.ASCEND_DEEDS + ":} " + d.text + "."));
            p.level().playSound(null, p.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 1f, 1.2f);
        }
    }
    private static void save(ServerPlayer p, Set<Deed> done) {
        PlayerPoints.journal(p).putString("deeds", String.join(",", done.stream().map(Deed::name).toList()));
        PlayerPoints.save(p);
    }

    /** A dungeon run that counted as a win. */
    public static void dungeon(ServerPlayer p, DungeonRarity key) {
        if (key.ordinal() >= DungeonRarity.RARE.ordinal()) deed(p, Deed.DUNGEON);
        if (key == DungeonRarity.LEGENDARY) deed(p, Deed.LABYRINTH);
    }

    private static Deed fall(LivingEntity e) {
        if (e instanceof OwnableEntity o && o.getOwner() != null) return null;   // somebody's own creature is no foe
        return e instanceof WitherBoss ? Deed.WITHER : e instanceof EnderDragon ? Deed.ENDER : e instanceof InfernoDragon ? Deed.DRAGON
            : e instanceof MythicalBeast ? Deed.MYTH : e instanceof Mob m && Awakened.rank(m) == Awakened.RANKS.size() - 1 ? Deed.SOVEREIGN : null;
    }
    static void slain(LivingEntity fallen, Entity by) {
        var d = fall(fallen);
        if (d == null) return;
        var slayer = by instanceof ServerPlayer p ? p : fallen.getKillCredit() instanceof ServerPlayer p ? p : null;
        if (slayer == null) return;
        deed(slayer, d);
        for (var other : slayer.level().players()) if (other.isAlive() && other.distanceTo(fallen) <= SHARE) deed(other, d);
    }

    /** Characters from before deeds were counted: whatever the game still knows about them. */
    private static void remember(ServerPlayer p) {
        var j = PlayerPoints.journal(p);
        int raids = p.getStats().getValue(Stats.CUSTOM.get(Stats.RAID_WIN));
        if (!j.contains("deeds")) {
            var done = EnumSet.noneOf(Deed.class);
            if (DungeonClearLedger.clears(p.level().getServer(), p.getUUID(), DungeonRarity.RARE.ordinal()) > 0) done.add(Deed.DUNGEON);
            if (DungeonClearLedger.clears(p.level().getServer(), p.getUUID(), DungeonRarity.LEGENDARY.ordinal()) > 0) done.add(Deed.LABYRINTH);
            if (killed(p, net.minecraft.world.entity.EntityTypes.WITHER)) done.add(Deed.WITHER);
            if (killed(p, net.minecraft.world.entity.EntityTypes.ENDER_DRAGON)) done.add(Deed.ENDER);
            if (killed(p, eternia.dragonkind.Dragonkind.INFERNO.get())) done.add(Deed.DRAGON);
            if (killed(p, eternia.mythical.Mythical.AURELITH.get()) || killed(p, eternia.mythical.Mythical.OHMEN.get()) || killed(p, eternia.mythical.Mythical.CINDERVOW.get()) || killed(p, eternia.mythical.Mythical.NACREVEIL.get())) done.add(Deed.MYTH);
            if (raids > 0) done.add(Deed.RAID);
            save(p, done);
        }
        if (!j.contains("raidsBefore")) { j.putInt("raidsBefore", raids); PlayerPoints.save(p); }
        else if (raids > j.getIntOr("raidsBefore", 0)) deed(p, Deed.RAID);
    }
    private static boolean killed(ServerPlayer p, EntityType<?> type) { return p.getStats().getValue(Stats.ENTITY_KILLED.get(type)) > 0; }

    /** Every two seconds: deeds that show in what the player is or knows, and what the client should draw. */
    static void look(ServerPlayer p) {
        if (eternia.creation.Creation.pending(p)) { send(p, state(p)); return; }
        remember(p);
        var j = PlayerPoints.journal(p);
        var pack = Packages.owned(p);
        if (pack != null && pack.id().contains("@")) deed(p, Deed.EVOLVE);
        if (j.getStringOr("sciKnown", "").split(",").length >= TECHS) deed(p, Deed.SCIENCE);
        var now = state(p);
        if (now.ready() && !j.getBooleanOr("ascendTold", false)) {
            j.putBoolean("ascendTold", true); PlayerPoints.save(p);
            p.sendSystemMessage(Emphasis.CHAT.of("SYSTEMUS • **You have outgrown me.** Your soul can carry you now. Open **Soul > Ascension** in your Codex ("
                ).append(Component.keybind("key.eternia.character")).append(")."));
            p.level().playSound(null, p.blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, .5f, 1.4f);
        }
        send(p, now);
    }
    private static void send(ServerPlayer p, State now) { if (!now.equals(SENT.put(p, now))) PacketDistributor.sendToPlayer(p, now); }

    /** The player let go of Systemus. The server checks everything again. */
    static boolean ascend(ServerPlayer p) {
        if (!p.isAlive() || p.isSpectator() || eternia.creation.Creation.pending(p)) return false;
        if (!state(p).ready()) { Progress.refuse(p, Component.literal("Systemus still holds your soul")); return false; }
        rise(p);
        return true;
    }
    /** Operators: ascend whatever the player has done so far. */
    public static boolean force(ServerPlayer p) {
        if (PlayerPoints.ascended(p)) return false;
        rise(p);
        return true;
    }
    /** Operators: everything it takes, so the page and the button can be tried. */
    public static int prepare(ServerPlayer p) {
        if (PlayerPoints.ascended(p)) return 0;
        int missing = Scaling.ASCEND_RANKS - PlayerPoints.trained(p);
        if (missing > 0) PlayerPoints.grant(p, missing * 50);
        var done = deeds(p);
        for (var d : Deed.values()) if (done.size() < Scaling.ASCEND_DEEDS) done.add(d);
        save(p, done);
        look(p);
        return 1;
    }

    private static void rise(ServerPlayer p) {
        int ranks = PlayerPoints.trained(p), tao = PlayerPoints.ascend(p);
        p.setHealth(p.getMaxHealth());
        send(p, state(p));
        var l = p.level();
        for (int i = 0; i < 60; i++) l.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + i * .4, p.getZ(), 4, .35, .2, .35, .01);
        l.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.getX(), p.getY() + 1, p.getZ(), 120, .6, 1, .6, .12);
        l.playSound(null, p.blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 1f, 1f);
        l.playSound(null, p.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, .7f, .7f);
        p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 70, 20));
        p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("Your soul carries you now").withColor(0xeee6cd)));
        p.connection.send(new ClientboundSetTitleTextPacket(Component.literal("ASCENDED").withColor(0xffce71)));
        p.sendSystemMessage(Emphasis.CHAT.of("SYSTEMUS • The seal is broken. Your **" + ranks + " ranks** became {+" + tao + " Tao}. **More Tao makes everything about you stronger.** Slay, fight, mine and cast to grow it."));
        p.sendSystemMessage(Emphasis.CHAT.of("Your **Soul Tree** is open: {+" + PlayerPoints.soulPointsFor(tao) + " soul points} to spend."));
        l.getServer().getPlayerList().broadcastSystemMessage(Component.literal(p.getScoreboardName() + " has outgrown Systemus. A free soul walks the world.").withColor(0xffce71), false);
    }
}
