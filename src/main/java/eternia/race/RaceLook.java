package eternia.race;

import java.util.function.Supplier;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** The race other players see on a body: "ghoul", "skeleton", "elf", "vampire" or nothing. Worked out from the player's race, never saved itself. */
public final class RaceLook {
    private RaceLook() {}
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, "eternia");
    public static final Supplier<AttachmentType<String>> TYPE = ATTACHMENTS.register("race_look",
        () -> AttachmentType.builder(() -> "").sync(ByteBufCodecs.STRING_UTF8).build());

    public static void register(IEventBus bus) { ATTACHMENTS.register(bus); }

    /** Sends the look only when it changed. */
    static void update(ServerPlayer p, String race) {
        String now = Undeath.undead(race) || race.equals(Birth.ELF) || race.equals(Vampire.VAMPIRE) ? race : "";
        if (!now.equals(p.getData(TYPE))) p.setData(TYPE, now);
    }
}
