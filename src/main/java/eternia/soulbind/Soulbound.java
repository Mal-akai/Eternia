package eternia.soulbind;

import eternia.text.Emphasis;
import java.util.UUID;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * Things that belong to a soul (GOD/Noxys, 30 Dec 2026: "soulbound should be a ritual type thing and people should have
 * limited slots", "using an item for a long time and repairing it can give it a soul", "a ritual to fuse the souls").
 * {@link ItemSoul} is how an item gets its soul, {@link Rite} how it is bound, {@link Bonds} what the bond does.
 * Rules: docs/SOULBINDING.md.
 */
public final class Soulbound {
    private Soulbound() {}
    /** Bound to whoever carries it, without a slot: things that are no use to anybody else. */
    private static final TagKey<Item> ALWAYS = TagKey.create(Registries.ITEM, id("soulbound"));
    static Identifier id(String path) { return Identifier.fromNamespaceAndPath("eternia", path); }

    /** Whether this stays with its owner through death, so that nobody can loot it. */
    public static boolean is(ItemStack s) { return s.is(ALWAYS) || Bonds.id(s) != null; }

    /** For the picture tour: ticks until the two lights touch, NaN without a ritual. */
    public static double until(net.minecraft.server.level.ServerPlayer p) { return Rite.until(p); }

    public static void register() {
        ItemSoul.register();
        Bonds.register();
        Rite.register();
        NeoForge.EVENT_BUS.addListener(Soulbound::tooltip);
        NeoForge.EVENT_BUS.addListener(Soulbound::commands);
        eternia.playtest.TestMenu.add("Me", "Wake the soul of what I hold", "Then bind it at a soul campfire with 4 lit candles.", "soulbound admin wake", eternia.playtest.TestMenu.CLOSE);
        eternia.playtest.TestMenu.add("Me", "Soulbind what I hold", "Without the ritual. It takes a slot.", "soulbound admin bind", eternia.playtest.TestMenu.CLOSE);
        eternia.playtest.TestMenu.add("Me", "Build a soulbinding circle", "A soul campfire with 4 lit candles, in front of you.", "soulbound admin circle", eternia.playtest.TestMenu.CLOSE);
    }

    private static void tooltip(ItemTooltipEvent e) {
        var s = e.getItemStack();
        String[] lines = s.is(ALWAYS) ? new String[]{"**Soulbound.** {+It stays with you when you die.}"} : ItemSoul.lines(s);
        for (int i = 0; i < lines.length; i++) e.getToolTip().add(Math.min(1 + i, e.getToolTip().size()), Emphasis.CHAT.of(lines[i]));
    }

    private static void commands(RegisterCommandsEvent e) {
        var root = Commands.literal("soulbound").executes(c -> { Bonds.show(c.getSource().getPlayerOrException()); return 1; });
        root.then(Commands.literal("release").then(Commands.argument("id", net.minecraft.commands.arguments.UuidArgument.uuid())
            .executes(c -> Bonds.ask(c.getSource().getPlayerOrException(), net.minecraft.commands.arguments.UuidArgument.getUuid(c, "id")) ? 1 : 0)
            .then(Commands.literal("yes").executes(c -> Bonds.release(c.getSource().getPlayerOrException(), net.minecraft.commands.arguments.UuidArgument.getUuid(c, "id")) ? 1 : 0))));
        var admin = Commands.literal("admin").requires(c -> c.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER));
        admin.then(Commands.literal("wake").executes(c -> { var p = c.getSource().getPlayerOrException(); var s = p.getMainHandItem(); if (!ItemSoul.can(s)) { Bonds.tell(p, ItemSoul.CANT); return 0; } if (!ItemSoul.awake(s)) ItemSoul.wake(p, s); return 1; }));
        admin.then(Commands.literal("bind").executes(c -> { var p = c.getSource().getPlayerOrException(); var s = p.getMainHandItem(); if (!ItemSoul.can(s)) { Bonds.tell(p, ItemSoul.CANT); return 0; } if (!ItemSoul.awake(s)) ItemSoul.wake(p, s); return Bonds.bind(p, s) ? 1 : 0; }));
        admin.then(Commands.literal("circle").executes(c -> { Rite.build(c.getSource().getPlayerOrException()); return 1; }));
        e.getDispatcher().register(root.then(admin));
    }
}
