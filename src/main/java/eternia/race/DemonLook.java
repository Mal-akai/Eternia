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
 * What clients need to know about a demon: their tier (0 for everyone else), what they were born as, whether they pass
 * through walls right now, and the creature they are wearing (its entity id, or -1). Worked out from saved data, so it
 * is never saved itself.
 */
public record DemonLook(int tier, String kind, boolean phasing, int host) {
    /** Client only: the entity id of the body this computer's own player wears, or -1. */
    public static int wornHere = -1;
    public static final DemonLook NONE = new DemonLook(0, "", false, -1);
    private static final StreamCodec<RegistryFriendlyByteBuf, DemonLook> CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, DemonLook::tier, ByteBufCodecs.STRING_UTF8, DemonLook::kind, ByteBufCodecs.BOOL, DemonLook::phasing, ByteBufCodecs.INT, DemonLook::host, DemonLook::new);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, "eternia");
    public static final Supplier<AttachmentType<DemonLook>> TYPE = ATTACHMENTS.register("demon_look",
        () -> AttachmentType.builder(() -> NONE).sync(CODEC).build());

    public static void register(IEventBus bus) { ATTACHMENTS.register(bus); }

    /** Sends the look only when it changed. */
    static void update(ServerPlayer p) {
        DemonLook now = NONE;
        if (Demon.is(p)) {
            var host = Possession.worn(p);
            now = new DemonLook(Demon.tier(p), Demon.kind(p).id(), Physiology.ghost(p) && host == null && Demon.tier(p) >= Demon.CONSTABLE, host == null ? -1 : host.getId());
        }
        if (!now.equals(p.getData(TYPE))) p.setData(TYPE, now);
    }
}
