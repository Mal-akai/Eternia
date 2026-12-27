package eternia.race;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import eternia.text.Emphasis;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** Asks another player for a yes or no, with two words to click in chat. One question per asker; it lapses after 20 seconds. */
final class Consent {
    private Consent() {}
    private record Question(UUID to, Consumer<ServerPlayer> yes, int number, long until) {}
    private static final Map<UUID, Question> OPEN = new HashMap<>();
    static final int WAIT = 400;
    private static int sequence;

    static void ask(ServerPlayer by, ServerPlayer to, String text, Consumer<ServerPlayer> yes) {
        int id = ++sequence;
        OPEN.put(by.getUUID(), new Question(to.getUUID(), yes, id, to.level().getGameTime() + WAIT));
        to.sendSystemMessage(Emphasis.CHAT.of(text).append("\n").append(button("[ACCEPT]", "/eterniasoul accept " + id, ChatFormatting.GREEN)).append("  ")
            .append(button("[DECLINE]", "/eterniasoul decline " + id, ChatFormatting.RED)));
        by.sendSystemMessage(Emphasis.CHAT.of("You asked **" + to.getScoreboardName() + "**. They have 20 seconds to answer."), true);
    }

    private static Component button(String text, String command, ChatFormatting color) {
        return Component.literal(text).withStyle(s -> s.withBold(true).withColor(color).withClickEvent(new ClickEvent.RunCommand(command)));
    }

    static void register(RegisterCommandsEvent e) {
        var root = Commands.literal("eterniasoul");
        for (String word : new String[] {"accept", "decline"}) root.then(Commands.literal(word).then(Commands.argument("number", IntegerArgumentType.integer(1))
            .executes(c -> answer(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "number"), word.equals("accept")))));
        root.then(Commands.literal("expel").executes(c -> Possession.dismiss(c.getSource().getPlayerOrException())));
        e.getDispatcher().register(root);
    }

    static int answer(ServerPlayer to, int number, boolean yes) {
        for (var it = OPEN.entrySet().iterator(); it.hasNext();) {
            var x = it.next();
            var q = x.getValue();
            if (q.number != number || !q.to.equals(to.getUUID())) continue;
            it.remove();
            var by = to.level().getServer().getPlayerList().getPlayer(x.getKey());
            if (to.level().getGameTime() > q.until || by == null || !by.isAlive() || by.level() != to.level() || by.distanceToSqr(to) > 24 * 24) break;
            if (yes) q.yes.accept(by); else by.sendSystemMessage(Emphasis.CHAT.of("{-" + to.getScoreboardName() + " said no.}"));
            return 1;
        }
        to.sendSystemMessage(Component.literal("That offer is over.").withStyle(ChatFormatting.GRAY));
        return 0;
    }
    /** Launch test only: the number of the last question. */
    static int last() { return sequence; }
}
