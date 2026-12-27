package eternia.race;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.Arrays;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;

/** {@code /demonkind <players> <tier 1-5> [kind]} makes demons for testing; {@code cambion} is the plain kind. */
final class DemonCommand {
    private DemonCommand() {}

    static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("demonkind").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(Commands.argument("players", EntityArgument.players()).then(Commands.argument("tier", IntegerArgumentType.integer(1, 5))
                .executes(c -> make(c, null))
                .then(Commands.argument("kind", StringArgumentType.word())
                    .suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(DemonKind.values()).map(k -> k.name().toLowerCase(java.util.Locale.ROOT)), b))
                    .executes(c -> make(c, StringArgumentType.getString(c, "kind")))))));
    }

    private static int make(com.mojang.brigadier.context.CommandContext<CommandSourceStack> c, String kind) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        int tier = IntegerArgumentType.getInteger(c, "tier"), n = 0;
        for (var p : EntityArgument.getPlayers(c, "players")) {
            Demon.set(p, tier, kind == null ? Demon.kind(p) : DemonKind.of(kind.toLowerCase(java.util.Locale.ROOT)));
            for (String id : Demon.skills(p)) if (Demon.needs(p, id) <= tier) eternia.artisans.PlayerPoints.learn(p, id);
            eternia.artisans.PlayerPoints.fill(p);
            eternia.progress.Progress.sync(p);
            n++;
        }
        int made = n;
        c.getSource().sendSuccess(() -> Component.literal(made + " made " + Demon.NAMES[tier]), true);
        return made;
    }
}
