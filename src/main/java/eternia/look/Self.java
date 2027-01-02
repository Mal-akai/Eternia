package eternia.look;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import eternia.artisans.PlayerPoints;
import eternia.creation.Creation;
import eternia.creation.WhiteRoom;
import eternia.folk.Look;
import eternia.playtest.TestMenu;
import eternia.text.Voice;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.commands.Commands;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.CropBlock;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Who a player's character is to look at: a body like those of the city people ({@link Look}, or -1 for the player's own
 * Minecraft skin), a height, a name and two traits. Everybody sees it, it survives death, and a new soul starts again.
 * Rules: docs/ROLEPLAY.md.
 */
public record Self(int look, int height, String name, int traits, int genes, int rolls) {
    public static final int OWN_SKIN = -1, SHORT = 0, NORMAL = 1, TALL = 2, LONGEST = 24;
    public static final double[] HEIGHTS = {-.06, 0, .05};
    public static final Self NOBODY = new Self(OWN_SKIN, NORMAL, "", 0, 0, 0);
    /** How often genes may be rolled: once at birth and twice more for free. After that it costs God Coins. */
    public static final int FREE = 3, PRICE = 2;
    private static final Identifier HEIGHT = Identifier.fromNamespaceAndPath("eternia", "character_height");
    /** What people wear because of their office is not for sale. Everything else is. */
    private static final java.util.Set<String> UNIFORMS = java.util.Set.of("guard", "royalguard", "king", "regal", "riverwatch", "signal", "rescue", "waykeeper", "passwatch");
    /** The clothes and colours a player can choose, as places in {@link Look#SUITS} and {@link Look#DYES}. */
    public static final List<Integer> SUITS = java.util.stream.IntStream.range(0, Look.SUITS.length).filter(i -> !UNIFORMS.contains(Look.SUITS[i])).boxed().toList();
    public static final int DYES = 12;

    private static final Codec<Self> SAVED = RecordCodecBuilder.create(i -> i.group(
        Codec.INT.optionalFieldOf("look", OWN_SKIN).forGetter(Self::look), Codec.INT.optionalFieldOf("height", NORMAL).forGetter(Self::height),
        Codec.STRING.optionalFieldOf("name", "").forGetter(Self::name), Codec.INT.optionalFieldOf("traits", 0).forGetter(Self::traits),
        Codec.INT.optionalFieldOf("genes", 0).forGetter(Self::genes), Codec.INT.optionalFieldOf("rolls", 0).forGetter(Self::rolls)).apply(i, Self::new));
    static final StreamCodec<RegistryFriendlyByteBuf, Self> SENT = StreamCodec.of((b, s) -> { b.writeInt(s.look); b.writeVarInt(s.height); b.writeUtf(s.name); b.writeVarInt(s.traits); b.writeInt(s.genes); b.writeVarInt(s.rolls); }, b -> new Self(b.readInt(), b.readVarInt(), b.readUtf(), b.readVarInt(), b.readInt(), b.readVarInt()));
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, "eternia");
    public static final Supplier<AttachmentType<Self>> TYPE = ATTACHMENTS.register("self", () -> AttachmentType.builder(() -> NOBODY).serialize(SAVED.fieldOf("self")).copyOnDeath().sync(SENT).build());

    /** Opens the mirror. {@code making}: the character is being made, and the wishes come after it. */
    public record Mirror(boolean making, int coins) implements CustomPacketPayload {
        public static final Type<Mirror> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "mirror"));
        @Override public Type<Mirror> type() { return TYPE; }
        static final StreamCodec<RegistryFriendlyByteBuf, Mirror> CODEC = StreamCodec.of((b, m) -> { b.writeBoolean(m.making); b.writeVarInt(m.coins); }, b -> new Mirror(b.readBoolean(), b.readVarInt()));
    }
    /** Asks for new genes. */
    public record Roll() implements CustomPacketPayload {
        public static final Type<Roll> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "mirror_roll"));
        @Override public Type<Roll> type() { return TYPE; }
        static final StreamCodec<RegistryFriendlyByteBuf, Roll> CODEC = StreamCodec.unit(new Roll());
    }
    /** What the player made of themselves. The server checks all of it. */
    public record Made(Self self, int style) implements CustomPacketPayload {
        public static final Type<Made> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "mirror_made"));
        @Override public Type<Made> type() { return TYPE; }
        static final StreamCodec<RegistryFriendlyByteBuf, Made> CODEC = StreamCodec.of((b, m) -> { SENT.encode(b, m.self); b.writeVarInt(m.style); }, b -> new Made(SENT.decode(b), b.readVarInt()));
    }

    public static void register(IEventBus bus) {
        ATTACHMENTS.register(bus);
        bus.addListener((RegisterPayloadHandlersEvent e) -> {
            var r = e.registrar("1");
            r.playToClient(Mirror.TYPE, Mirror.CODEC, (m, c) -> eternia.folk.client.MirrorScreen.receive(m));
            r.playToServer(Made.TYPE, Made.CODEC, (m, c) -> { if (c.player() instanceof ServerPlayer p) choose(p, m.self(), m.style()); });
            r.playToServer(Roll.TYPE, Roll.CODEC, (m, c) -> { if (c.player() instanceof ServerPlayer p) roll(p); });
        });
        var game = NeoForge.EVENT_BUS;
        game.addListener((RegisterCommandsEvent e) -> e.getDispatcher().register(Commands.literal("mirror").executes(c -> { var p = c.getSource().getPlayerOrException(); if (!Creation.pending(p)) open(p); return 1; })));
        game.addListener((PlayerEvent.PlayerRespawnEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) apply(p); });
        game.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (!(e.getEntity() instanceof ServerPlayer p)) return;
            apply(p);
            if (!of(p).made() && PlayerPoints.journal(p).getBooleanOr("created", false))
                Voice.SYSTEMUS.say("Who are you?", "**Roleplay:** choose your **face, clothes, name** and **two traits**. Later: **/mirror**.").button("LOOK", "/mirror").to(p);
        });
        game.addListener((BlockDropsEvent e) -> {
            if (e.getBreaker() instanceof ServerPlayer p && e.getState().getBlock() instanceof CropBlock c && c.isMaxAge(e.getState()) && Trait.has(p, Trait.GREEN_THUMB) && p.getRandom().nextInt(10) == 0)
                for (var drop : List.copyOf(e.getDrops())) e.getDrops().add(new net.minecraft.world.entity.item.ItemEntity(e.getLevel(), drop.getX(), drop.getY(), drop.getZ(), drop.getItem().copy()));
        });
        TestMenu.add("Me", "Look in the mirror", "Face, clothes, traits and name.", "mirror", TestMenu.CLOSE);
    }

    /** True once the traits are chosen. */
    public boolean made() { return Trait.valid(traits); }
    public static Self of(LivingEntity e) { var s = e.getExistingDataOrNull(TYPE); return s == null ? NOBODY : s; }
    /** What people call this player: the character's name, or the account's. */
    public static String name(Player p) { String n = of(p).name; return n.isEmpty() ? p.getGameProfile().name() : n; }
    /** Look and genes in one, or -1 for their own skin. */
    public long face() { return look < 0 ? -1 : look & 0xffffffffL | (long) genes << 32; }
    public static void open(ServerPlayer p) {
        if (of(p).rolls == 0) set(p, of(p).born(Gene.roll(p.getRandom())));
        PacketDistributor.sendToPlayer(p, new Mirror(Creation.pending(p), (int) Math.min(Integer.MAX_VALUE, com.eternia.glory.shop.Purse.total(p))));
    }
    private Self born(int genes) { return new Self(look, height, name, traits, genes, rolls + 1); }
    /** New genes instead of the old ones: free at first, then for God Coins. */
    static void roll(ServerPlayer p) {
        var was = of(p);
        if (!p.isAlive() || p.isSpectator() || was.rolls == 0) return;
        if (was.rolls >= FREE && !com.eternia.glory.shop.Purse.spend(p, PRICE)) { Voice.COIN.say("Not enough God Coins", "New genes cost **" + PRICE + " God Coins**.").to(p); return; }
        set(p, was.born(Gene.roll(p.getRandom())));
        var best = Gene.list(of(p).genes).stream().max(java.util.Comparator.comparing(g -> g.rarity));
        if (best.isPresent() && best.get().rarity.compareTo(eternia.progress.PowerRarity.LEGENDARY) >= 0) p.level().playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, net.minecraft.sounds.SoundSource.PLAYERS, .6f, 1.2f);
        open(p);
    }

    /** In the White Room: the mirror comes before the wishes, once. Returns true if it is open now. */
    public static boolean first(ServerPlayer p) { if (of(p).made()) return false; open(p); return true; }

    /** The wish of a player at the mirror, cut down to what is allowed. Traits are chosen once. */
    static void choose(ServerPlayer p, Self wish, int style) {
        var was = of(p);
        boolean making = Creation.pending(p);
        if (making && !WhiteRoom.in(p) || !p.isAlive()) return;   // a spectator may change their looks too
        int traits = was.made() ? was.traits : wish.traits;
        if (!Trait.valid(traits)) return;
        String name = clean(wish.name);
        if (taken(p, name)) { name = was.name; Voice.SYSTEMUS.say("That name is taken", "Another player is called that. {-Your name stays as it was.}").to(p); }
        set(p, new Self(allowed(wish.look), Math.clamp(wish.height, SHORT, TALL), name, traits, Gene.hide(was.genes, Gene.hides(wish.genes)), was.rolls));
        eternia.race.RaceLook.choose(p, style);
        if (making) Creation.open(p);
        else if (!was.made()) Voice.SYSTEMUS.say("So that is you, " + name(p), "You are {+" + Trait.names(traits).replace(", ", "} and {+") + "}. Your looks: **/mirror**. Marriage and children: **Codex > Roleplay**.").to(p);
    }
    public static void set(ServerPlayer p, Self s) { p.setData(TYPE, s); apply(p); }
    /** A soul that starts again is nobody yet. */
    public static void forget(ServerPlayer p) { set(p, NOBODY); }
    static void apply(ServerPlayer p) {
        var s = of(p);
        Trait.set(p, Attributes.SCALE, HEIGHT, HEIGHTS[Math.clamp(s.height, SHORT, TALL)], AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        Trait.apply(p, s.traits);
    }

    /** A look a player may have: no uniform, no house's colours or badge. Long ears come with the race, so they are not part of it. */
    public static int allowed(int look) {
        if (look < 0) return OWN_SKIN;
        var l = Look.of(look);
        if (l.skin() >= Look.SKINS.length || l.hair() >= Look.HAIR.length || l.colour() >= Look.COLOURS.length || l.eyes() >= Look.EYES.length || l.beard() >= Look.BEARDS.length) return OWN_SKIN;
        return new Look(l.skin(), l.hair(), l.colour(), l.eyes(), l.beard(), SUITS.contains(l.suit()) ? l.suit() : 0, l.dye() < DYES ? l.dye() : 0, false, 0).pack();
    }
    /** Letters, spaces, hyphens and apostrophes, or nothing. */
    public static String clean(String name) {
        String n = name.replaceAll("[^\\p{L} '-]", "").replaceAll("\\s+", " ").strip();
        if (n.length() > LONGEST) n = n.substring(0, LONGEST).strip();
        return n.codePointCount(0, n.length()) < 2 ? "" : n;
    }
    private static boolean taken(ServerPlayer p, String name) {
        return !name.isEmpty() && p.level().getServer().getPlayerList().getPlayers().stream().anyMatch(o -> o != p && (o.getGameProfile().name().equalsIgnoreCase(name) || of(o).name.equalsIgnoreCase(name)));
    }
}
