package eternia.science;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.function.ToIntBiFunction;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** {@code /science grant|clear <players> <technology|all>}, for testing. */
final class ScienceCommand {
    private ScienceCommand() {}
    static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("science").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(branch("grant", Research::grant)).then(branch("clear", Research::clear)));
    }
    private static LiteralArgumentBuilder<CommandSourceStack> branch(String name, ToIntBiFunction<ServerPlayer, String> act) {
        return Commands.literal(name).then(Commands.argument("players", EntityArgument.players()).then(Commands.argument("technology", StringArgumentType.word())
            .suggests((c, b) -> SharedSuggestionProvider.suggest(Stream.concat(Stream.of("all"), Tech.ALL.values().stream().filter(Tech::ready).map(Tech::id)), b))
            .executes(c -> {
                String id = StringArgumentType.getString(c, "technology");
                if (!id.equals("all") && !Tech.ALL.containsKey(id)) { c.getSource().sendFailure(Component.literal("No technology " + id)); return 0; }
                int n = 0;
                for (var p : EntityArgument.getPlayers(c, "players")) n += act.applyAsInt(p, id);
                int done = n;
                c.getSource().sendSuccess(() -> Component.literal(name + ": " + done + " technologies changed"), true);
                return done;
            })));
    }
}
