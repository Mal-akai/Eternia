package eternia.race;

import java.util.function.Supplier;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * The face a polymorph has borrowed. It is never saved: it ends with death, with logging out, and after five minutes.
 * The list of players keeps their real name, so nobody can hide from an operator.
 *
 * @param who  the player whose Minecraft skin it is, or nothing for the people of a city
 * @param look the look they chose at the mirror, see {@link eternia.look.Self#face}, or -1
 * @param race what {@link RaceLook} shows on them
 */
public record Face(String who, String name, long look, String race, int style, long until) {
    public static final Face NONE = new Face("", "", -1, "", 0, 0);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, "eternia");
    static final StreamCodec<RegistryFriendlyByteBuf, Face> SENT = StreamCodec.of((b, f) -> { b.writeUtf(f.who); b.writeUtf(f.name); b.writeLong(f.look); b.writeUtf(f.race); b.writeVarInt(f.style); b.writeLong(f.until); },
        b -> new Face(b.readUtf(), b.readUtf(), b.readLong(), b.readUtf(), b.readVarInt(), b.readLong()));
    public static final Supplier<AttachmentType<Face>> TYPE = ATTACHMENTS.register("borrowed_face", () -> AttachmentType.builder(() -> NONE).sync(SENT).build());
    public static void register(IEventBus bus) { ATTACHMENTS.register(bus); }
    /** The face this body shows instead of its own, or null. */
    public static Face on(LivingEntity who) { var f = who.getExistingDataOrNull(TYPE); return f == null || f.name.isEmpty() ? null : f; }
}
