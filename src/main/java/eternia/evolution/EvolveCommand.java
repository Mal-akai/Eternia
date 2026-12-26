package eternia.evolution;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import eternia.race.Physiology;
import eternia.race.Undeath;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.selector.EntitySelector;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Mob;

/** {@code /evolve <creatures>} takes undead straight to their next form, for testing without waiting days. {@code /evolve <players> human|ghoul|skeleton} changes a human player's form. */
final class EvolveCommand {
    private EvolveCommand() {}

    static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("evolve").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(creatures().executes(c -> {
                int n = 0;
                for (var e : EntityArgument.getEntities(c, "creatures")) {
                    if (!(e instanceof Mob m)) continue;
                    var s = Evolution.next(m);
                    if (s.isPresent() && Evolution.change(m, s.get()) != null) n++;
                }
                int changed = n;
                c.getSource().sendSuccess(() -> Component.literal(changed + " changed form"), true);
                return changed;
            }).then(race(Undeath.HUMAN)).then(race(Undeath.GHOUL)).then(race(Undeath.SKELETON))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, EntitySelector> creatures() { return Commands.argument("creatures", EntityArgument.entities()); }

    /** Only players born human can take these forms. */
    private static LiteralArgumentBuilder<CommandSourceStack> race(String race) {
        return Commands.literal(race).executes(c -> {
            int n = 0;
            for (var p : EntityArgument.getPlayers(c, "creatures")) if (Undeath.born(p).equals(Undeath.HUMAN) && !Physiology.race(p).equals(race)) { Undeath.become(p, race); n++; }
            int changed = n;
            c.getSource().sendSuccess(() -> Component.literal(changed + " changed form"), true);
            return changed;
        });
    }
}
