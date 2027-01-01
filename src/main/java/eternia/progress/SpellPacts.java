package eternia.progress;

import eternia.text.Voice;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import eternia.power.Vfx;
import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** One offer per caster, tied to the two live sessions. No persistent debts or offline effects. */
final class SpellPacts {
    static final String ID = "spell_mutual_aid";
    private record Offer(WeakReference<ServerPlayer> recipient, int slot, int cost, int number, long created) {}
    private static final Map<ServerPlayer, Offer> offers = new WeakHashMap<>();
    private static int sequence;
    private static final String TERMS = "Mutual Aid grants both parties Resistance II and Regeneration I for 10s. Only the caster pays. ";

    static void register(RegisterCommandsEvent event) {
        var root = Commands.literal("eterniapact");
        for (String action : new String[]{"accept", "decline"})
            root.then(Commands.literal(action).then(Commands.argument("offer", IntegerArgumentType.integer(1))
                .executes(c -> reply(c.getSource().getPlayerOrException(),
                    IntegerArgumentType.getInteger(c, "offer"), action.equals("accept")))));
        root.then(Commands.literal("cancel").executes(c -> {
            var p = c.getSource().getPlayerOrException();
            Offer old = offers.remove(p);
            if (old == null) return 0;
            var recipient = old.recipient.get();
            if (recipient != null) Voice.FOLK.say("", "Never mind. I take the offer back.").by(p).to(recipient);
            Voice.SOUL.say("You take your offer back", "").to(p);
            return 1;
        }));
        event.getDispatcher().register(root);
    }

    static boolean valid(ServerPlayer p, ServerPlayer other) {
        return other != null && p != other && other.isAlive() && !other.isSpectator()
            && p.level() == other.level() && p.distanceToSqr(other) <= 64 && Vfx.aimed(p, 8) == other;
    }

    static void offer(ServerPlayer p, int slot, int cost) {
        if (!(Vfx.aimed(p, 8) instanceof ServerPlayer other) || !valid(p, other)) {
            p.sendOverlayMessage(Component.literal("Aim at another player within 8 blocks."));
            return;
        }
        long now = p.level().getGameTime();
        Offer old = offers.get(p);
        if (old != null && now - old.created < 300) {
            p.sendOverlayMessage(Component.literal("Offer pending. Use /eterniapact cancel to withdraw."));
            return;
        }
        int id = sequence = sequence == Integer.MAX_VALUE ? 1 : sequence + 1;
        offers.put(p, new Offer(new WeakReference<>(other), slot, cost, id, now));
        Voice.SOUL.say("Your hand is held out", TERMS + "Offered to **" + other.getScoreboardName() + "** for **" + (p.isCreative() ? 0 : cost) + " Mana**. **Keep looking at them** for up to 15 seconds.").from("Mutual Aid").button("CANCEL", "/eterniapact cancel").to(p);
        Voice.FOLK.say("Make a pact with me", TERMS + "You have **15 seconds**.").by(p).button("ACCEPT", "/eterniapact accept " + id).button("DECLINE", "/eterniapact decline " + id).to(other);
    }

    private static int reply(ServerPlayer other, int id, boolean accept) {
        for (var it = offers.entrySet().iterator(); it.hasNext();) {
            var entry = it.next();
            var o = entry.getValue();
            if (o.number != id || o.recipient.get() != other) continue;
            var p = entry.getKey();
            it.remove(); // one use, even if the terms can no longer be met
            long age = other.level().getGameTime() - o.created;
            var a = Abilities.ALL.get(ID);
            if (age < 0 || age >= 300 || p.isRemoved() || !p.isAlive() || p.isSpectator()
                || !valid(p, other) || !ID.equals(Progress.slots(p).get(o.slot))
                || !Progress.owned(p).contains(ID) || eternia.magic.Magic.blocked(p, ID) != null
                || Progress.cost(p, a) != o.cost) break;
            if (!accept) {
                Voice.SOUL.say("You keep your magic to yourself", "").from("Mutual Aid").to(p);
                Voice.FOLK.say("", "No pact today.").by(p).to(other);
                return 1;
            }
            // Run the original slot through ownership, Mana and cooldown checks again.
            Progress.cast(p, o.slot, other);
            return 1;
        }
        Voice.SOUL.say("The moment has passed", "**No pact was made.**").from("Mutual Aid").to(other);
        return 0;
    }

    static boolean seal(ServerPlayer p, ServerPlayer other) {
        for (var party : new ServerPlayer[]{p, other}) {
            party.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 200, 1), p);
            party.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0), p);
            Voice.SOUL.say("Two magics, one thread", "{+Mutual Aid} holds for **10 seconds**.").from("Mutual Aid").to(party);
        }
        return true;
    }
}
