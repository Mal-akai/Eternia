package eternia.science;

import eternia.text.Voice;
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
        d.register(Commands.literal("standup").executes(c -> stand(c.getSource().getPlayerOrException())));
        d.register(Commands.literal("science").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(branch("grant", Research::grant)).then(branch("clear", Research::clear))
            .then(Commands.literal("void").then(Commands.literal("clear").executes(c -> {
                int n = Voids.close(c.getSource().getLevel());
                c.getSource().sendSuccess(() -> Component.literal(n == 0 ? "There is no Mana void in this world." : n + " Mana voids closed. The land has its Mana back, but stays as it is."), true);
                return n;
            }))));
    }
    /** What the button in a Soul Jar's offer runs. */
    private static int stand(ServerPlayer p) { String no = SoulJar.accept(p); if (no != null) Voice.SCIENCE.line(no).from("Soul Jar").to(p); return no == null ? 1 : 0; }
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
