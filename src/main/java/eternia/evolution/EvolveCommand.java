package eternia.evolution;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Mob;

/** {@code /evolve <creatures>}: takes undead straight to their next form, for testing without waiting days. */
final class EvolveCommand {
    private EvolveCommand() {}

    static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("evolve").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(Commands.argument("creatures", EntityArgument.entities()).executes(c -> {
                int n = 0;
                for (var e : EntityArgument.getEntities(c, "creatures")) {
                    if (!(e instanceof Mob m)) continue;
                    var s = Evolution.next(m);
                    if (s.isPresent() && Evolution.change(m, s.get()) != null) n++;
                }
                int changed = n;
                c.getSource().sendSuccess(() -> Component.literal(changed + " changed form"), true);
                return changed;
            })));
    }
}
