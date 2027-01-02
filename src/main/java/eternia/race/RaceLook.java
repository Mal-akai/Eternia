package eternia.race;

import java.util.function.Supplier;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** The race other players see on a body: "ghoul", "skeleton", "elf", "vampire", "beast:catfolk" or nothing. Worked out from the player's race, never saved itself. */
public final class RaceLook {
    private RaceLook() {}
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, "eternia");
    public static final Supplier<AttachmentType<String>> TYPE = ATTACHMENTS.register("race_look",
        () -> AttachmentType.builder(() -> "").sync(ByteBufCodecs.STRING_UTF8).build());

    public static final Supplier<AttachmentType<Integer>> STYLE = ATTACHMENTS.register("appearance",
        () -> AttachmentType.builder(() -> 0).sync(ByteBufCodecs.VAR_INT).build());

    // Low bits are hair ornaments, upper bits are horn type. Bit 4 only reports race eligibility.
    public static void choose(ServerPlayer p, int style) {
        String r = Physiology.race(p);
        if (style < 0 || style > 15 || (style & 3) == 3 || (style >> 2) == 3 || (style >= 4 && !"demon".equals(r))) return;
        var journal = eternia.artisans.PlayerPoints.journal(p);
        journal.putInt("appearance",style);
        eternia.artisans.PlayerPoints.save(p);
        appearance(p,r);
    }
    static void appearance(ServerPlayer p, String r) {
        int saved = eternia.artisans.PlayerPoints.journal(p).getIntOr("appearance",0);
        int visible = "demon".equals(r) ? (saved & 15) | 16 : saved & 3;
        if (Demon.kind(p) == DemonKind.DIABLO && (visible & 12) == 0) visible |= 8;   // beasts have horns whether they chose them or not
        if (p.getData(STYLE) != visible) p.setData(STYLE,visible);
    }

    public static void register(IEventBus bus) { ATTACHMENTS.register(bus); Face.register(bus); }

    /** Sends the look only when it changed. */
    static void update(ServerPlayer p, String race) {
        String now = Undeath.undead(race) || race.equals(Birth.ELF) || race.equals(Vampire.VAMPIRE) ? race : Lycan.out(p) ? "beast:werewolf:form" : BeastKind.look(p);
        var face = Face.on(p);
        if (face != null) now = face.race();
        if (!now.equals(p.getData(TYPE))) p.setData(TYPE, now);
    }

    /** Gives a figure that looks like this player their body too: size, dragon parts, dead flesh, ears, horns and halo. */
    public static void copy(ServerPlayer from, net.minecraft.world.entity.LivingEntity to) {
        to.setData(TYPE, from.getData(TYPE));
        to.setData(STYLE, from.getData(STYLE));
        to.setData(eternia.look.Self.TYPE, eternia.look.Self.of(from));
        to.setData(DragonLook.TYPE, from.getData(DragonLook.TYPE));
        var demon = from.getData(DemonLook.TYPE);
        to.setData(DemonLook.TYPE, new DemonLook(demon.tier(), demon.kind(), false, -1));
        var size = to.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE);
        if (size != null) size.setBaseValue(from.getScale());
    }
}
