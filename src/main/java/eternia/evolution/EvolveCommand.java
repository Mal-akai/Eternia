package eternia.evolution;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import eternia.race.Birth;
import eternia.race.DragonBlood;
import eternia.race.Physiology;
import eternia.race.Undeath;
import eternia.race.Vampire;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.selector.EntitySelector;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Mob;

/** {@code /evolve <creatures>} takes undead straight to their next form, for testing without waiting days. {@code /evolve <players> human|elf|halfling|lizardfolk|dragon|vampire|lycan|ghoul|skeleton} changes the form of a player born to humankind. */
final class EvolveCommand {
    private EvolveCommand() {}

    static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("evolve").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(births(creatures().executes(c -> {
                int n = 0;
                for (var e : EntityArgument.getEntities(c, "creatures")) {
                    if (!(e instanceof Mob m)) continue;
                    var s = Evolution.next(m);
                    if (s.isPresent() && Evolution.change(m, s.get()) != null) n++;
                }
                int changed = n;
                c.getSource().sendSuccess(() -> Component.literal(changed + " changed form"), true);
                return changed;
            }).then(race(DragonBlood.LIZARDFOLK)).then(race("dragon")).then(race(Vampire.VAMPIRE)).then(race(eternia.race.Lycan.LYCAN)).then(race(Undeath.GHOUL)).then(race(Undeath.SKELETON)))));
    }
    /** Every birth of humankind is a word of its own. */
    private static RequiredArgumentBuilder<CommandSourceStack, EntitySelector> births(RequiredArgumentBuilder<CommandSourceStack, EntitySelector> to) { for (var k : eternia.race.HumanKind.values()) to.then(race(k.id())); return to; }

    private static RequiredArgumentBuilder<CommandSourceStack, EntitySelector> creatures() { return Commands.argument("creatures", EntityArgument.entities()); }

    /** Only players born to humankind can take these forms. */
    private static LiteralArgumentBuilder<CommandSourceStack> race(String race) {
        return Commands.literal(race).executes(c -> {
            int n = 0;
            for (var p : EntityArgument.getPlayers(c, "creatures")) if (Undeath.kind(p).equals(Undeath.HUMAN) && !Physiology.race(p).equals(race)) { if (Birth.humankind(race)) Birth.set(p, race); else if (race.equals(Vampire.VAMPIRE)) Vampire.force(p); else if (race.equals(eternia.race.Lycan.LYCAN)) eternia.race.Lycan.force(p); else if (!Undeath.undead(race)) DragonBlood.force(p, race); else Undeath.become(p, race); n++; }
            int changed = n;
            c.getSource().sendSuccess(() -> Component.literal(changed + " changed form"), true);
            return changed;
        });
    }
}
