package eternia.creation;

import eternia.artisans.PlayerPoints;
import eternia.artisans.PlayerWord;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Character creation in the White Room (#34; Noxys, 20 Dec 2026). When Systemus is active, a new soul is held in the
 * White Room until it makes three wishes: race (Human only for now), power (one of three abilities of its hidden Word,
 * as a weaker Systemus gift paid with Stamina; the Word is not named), and past (a background: what the person spent
 * their life getting good at). Two rerolls (three rolls in all); each reroll gives a different hidden Word.
 * Everything is decided and saved on the server; the client only shows the choices.
 */
public final class Creation {
    private Creation() {}
    public static final int REROLLS = 2;
    /** Backgrounds: id, the stat it trained (Body index), the skill book it brings ("" none). PROVISIONAL kits. */
    public record Background(String id, String name, String story, int stat, String book, List<String> items) {}
    public static final List<Background> BACKGROUNDS = List.of(
        new Background("warrior", "Avalon Guard", "You held the gates of Avalon.\n+0.5 melee damage\nDriving Blow skill book", 2, "technique_driving_blow",
            List.of("minecraft:iron_sword", "minecraft:shield", "minecraft:leather_helmet", "minecraft:leather_chestplate", "minecraft:leather_leggings", "minecraft:leather_boots", "minecraft:bread*8")),
        new Background("explorer", "Dragon Scout", "You mapped the flight paths of dragons.\n+5% speed and +0.5 evasion\nPassing Step skill book", 0, "dash",
            List.of("minecraft:cooked_beef*12", "minecraft:map", "minecraft:compass", "minecraft:oak_boat", "minecraft:torch*24", "minecraft:white_bed", "minecraft:spyglass")),
        new Background("crafter", "Avalon Mason", "You laid the first stones of Avalon.\n+5% mining speed", 5, "",
            List.of("minecraft:stone_pickaxe", "minecraft:stone_axe", "minecraft:stone_shovel", "minecraft:crafting_table", "minecraft:furnace", "minecraft:oak_log*32", "minecraft:iron_ingot*8", "minecraft:bread*6")),
        new Background("scholar", "Rune Scribe", "You traced the flow of Tao in ink.\n+1 Tao intake per second\nMagic Sense skill book", 6, "magic_sense",
            List.of("eternia_artisans:magic_ink*2", "minecraft:paper*16", "minecraft:writable_book", "minecraft:lantern", "minecraft:bread*8")),
        new Background("warden", "Sun Warden", "You stood watch beneath the artificial sun.\n+1 armor", 3, "",
            List.of("minecraft:shield", "minecraft:iron_chestplate", "minecraft:lantern", "minecraft:bread*8")),
        new Background("climber", "Wyrm Climber", "You scaled the cliffs beneath a dragon nest.\n+0.04 jump strength and +0.5 safe fall distance", 1, "",
            List.of("minecraft:water_bucket", "minecraft:ladder*32", "minecraft:leather_boots", "minecraft:bread*8")));

    private static final Set<UUID> OPEN = new HashSet<>();
    /** Players whose client said it is in control (arrival cutscene over). Others wait, at most a minute. */
    private static final Set<UUID> READY = new HashSet<>();

    public static void ready(ClientReady r, net.neoforged.neoforge.network.handling.IPayloadContext ctx) {
        if (ctx.player() instanceof ServerPlayer p) READY.add(p.getUUID());
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((LivingIncomingDamageEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && pending(p)) e.setCanceled(true); });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) -> {
            OPEN.remove(e.getEntity().getUUID()); READY.remove(e.getEntity().getUUID()); });
        WhiteRoom.register();
    }

    /** True while this player still has to make their wishes (only when Systemus is active). */
    public static boolean pending(ServerPlayer p) { return PlayerPoints.systemus(p) && !PlayerPoints.journal(p).getBooleanOr("created", false); }

    /**
     * Once a second: an uncreated soul is sent to the walkable White Room (the wishes open when it walks to the
     * figure). If the room cannot be reached, the wishes open once, in place. A made soul left in the room is sent back.
     * The wishes are opened once per visit, never re-sent on a timer (that reopened them after confirming).
     */
    public static void tick(ServerPlayer p) {
        if (!pending(p)) { if (WhiteRoom.in(p) && !WhiteRoom.VISITORS.contains(p.getUUID())) WhiteRoom.back(p); return; }
        if (WhiteRoom.in(p)) return;
        if (!READY.contains(p.getUUID()) && p.tickCount < 1200) return;   // let the arrival cutscene finish first
        if (!WhiteRoom.send(p) && OPEN.add(p.getUUID())) {
            p.addEffect(new MobEffectInstance(eternia.power.Status.PARALYSIS, 40, 0, false, false));
            open(p);
        }
    }

    public static void open(ServerPlayer p) {
        var names = new ArrayList<String>(); var desc = new ArrayList<String>();
        for (var pk : eternia.progress.Packages.offers(p)) { names.add(pk.name()); desc.add(eternia.progress.Packages.preview(pk)); }
        PacketDistributor.sendToPlayer(p, new CreationOpen(names, desc, rerollsLeft(p)));
    }

    static int rerollsLeft(ServerPlayer p) { return Math.max(0, REROLLS - PlayerPoints.journal(p).getIntOr("creationRerolls", 0)); }

    public static void choice(CreationChoice c, net.neoforged.neoforge.network.handling.IPayloadContext ctx) {
        if (!(ctx.player() instanceof ServerPlayer p) || !pending(p)) return;
        if (c.action() == CreationChoice.REROLL) { reroll(p); open(p); }
        else if (c.action() == CreationChoice.CONFIRM) complete(p, c.ability(), c.background());
    }

    /** Spends a reroll: a different hidden Word, so different power options. False if none are left. */
    public static boolean reroll(ServerPlayer p) {
        if (!pending(p) || rerollsLeft(p) <= 0) return false;
        var d = PlayerPoints.journal(p);
        d.putInt("creationRerolls", d.getIntOr("creationRerolls", 0) + 1);
        PlayerWord.reroll(p);
        PlayerPoints.save(p);
        return true;
    }

    /** Makes the character: validates the choices, saves them once, and gives the background's gifts. */
    public static boolean complete(ServerPlayer p, int ability, String backgroundId) {
        if (!pending(p)) return false;
        var offers = eternia.progress.Packages.offers(p);
        var bg = BACKGROUNDS.stream().filter(b -> b.id().equals(backgroundId)).findFirst().orElse(null);
        if (bg == null || ability < 0 || ability >= offers.size()) return false;
        var pack = offers.get(ability);
        var d = PlayerPoints.journal(p);
        String gift = pack.skills().get(0).cast();
        eternia.progress.Packages.choose(p, pack);
        d.putBoolean("created", true);
        d.putString("race", "human");
        d.putString("background", bg.id());
        d.putString("gift", gift);
        PlayerPoints.save(p);
        PlayerPoints.grantRank(p, bg.stat());
        for (String spec : bg.items()) give(p, spec);
        if (!bg.book().isEmpty()) p.getInventory().add(eternia.progress.Skills.book(bg.book()));
        eternia.progress.Progress.autoSlot(p, gift);
        p.removeEffect(eternia.power.Status.PARALYSIS);
        OPEN.remove(p.getUUID());
        if (WhiteRoom.in(p)) WhiteRoom.back(p);
        eternia.progress.Progress.sync(p);
        String power = pack.name() + " (starting with " + pack.skills().get(0).name() + "; its other skills unlock as you use it)";
        p.sendSystemMessage(Component.literal("SYSTEMUS • Your wishes are granted. Human, " + bg.name() + ", and the gift of " + power + ".").withColor(0xffce71));
        p.sendSystemMessage(Component.literal("Your gift sits on a key beside the hotbar. Press J for the Codex: its Guide explains how to grow.").withColor(0xff8a9aa6));
        return true;
    }

    private static void give(ServerPlayer p, String spec) {
        String[] parts = spec.split("\\*");
        var item = BuiltInRegistries.ITEM.getOptional(Identifier.parse(parts[0])).orElse(null);
        if (item == null) return;
        var stack = new ItemStack(item, parts.length > 1 ? Integer.parseInt(parts[1]) : 1);
        if (!p.getInventory().add(stack)) p.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
    }
}
