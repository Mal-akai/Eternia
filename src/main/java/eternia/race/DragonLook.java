package eternia.race;

import java.util.function.Supplier;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * What other players see of a half-dragon: the Tao affinity that colours their wings, tail and scales, and whether
 * their wings are unfolded, and what they were born as ({@link DragonKind}). Race and skills live on the server, so this small summary is sent to every client that can
 * see the player. It is worked out again from the player's saved data, so it is never saved itself.
 */
public record DragonLook(String affinity, boolean open, int stage, String kind) {
    /** How far the dragon shows: patches of scales, a lizardfolk's hide, or horns, wings and all. */
    public static final int SCALES = 1, HIDE = 2, FULL = 3;
    public DragonLook(String affinity, boolean open) { this(affinity, open, FULL, ""); }
    public static final DragonLook NONE = new DragonLook("", false, 0, "");
    private static final StreamCodec<RegistryFriendlyByteBuf, DragonLook> CODEC = StreamCodec.composite(
        ByteBufCodecs.STRING_UTF8, DragonLook::affinity, ByteBufCodecs.BOOL, DragonLook::open, ByteBufCodecs.VAR_INT, DragonLook::stage, ByteBufCodecs.STRING_UTF8, DragonLook::kind, DragonLook::new);

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, "eternia");
    public static final Supplier<AttachmentType<DragonLook>> TYPE = ATTACHMENTS.register("dragon_look",
        () -> AttachmentType.builder(() -> NONE).sync(CODEC).build());

    public static void register(IEventBus bus) { ATTACHMENTS.register(bus); }

    public boolean winged() { return DragonKind.of(kind).wings; }
    public boolean dragon() { return !affinity.isEmpty(); }

    /** Brings the shown look up to date; sends it only when something changed. */
    static void update(ServerPlayer p, String race) {
        DragonLook now = NONE;
        int stage = race.equals("dragon") ? FULL : DragonBlood.look(p, race);
        if (stage > 0) {
            var a = DragonBlood.affinity(p);
            now = new DragonLook((a == null ? eternia.dragonkind.TaoAffinity.FIRE : a).key(), Physiology.wings(p), stage, DragonKind.of(p).id());
        }
        if (!now.equals(p.getData(TYPE))) p.setData(TYPE, now);
    }
}
