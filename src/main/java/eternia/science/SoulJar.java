package eternia.science;

import eternia.death.Fallen;
import eternia.text.Emphasis;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/**
 * The Soul Jar. Arcana keeps the exact shape a soul gave it for as long as a field that keeps flipping holds it. So a
 * friend who died can be carried to where they are needed, body and all, if they want to come.
 */
public final class SoulJar extends Item {
    static final double WATTS = 500;
    SoulJar(Properties p) { super(p); }

    static Soul held(ItemStack s) {
        var t = s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        String id = t.getStringOr("eterniaSoul", "");
        return id.isEmpty() ? null : new Soul(UUID.fromString(id), t.getStringOr("eterniaName", "?"), t.getIntOr("eterniaBody", 0));
    }
    record Soul(UUID who, String name, int body) {}

    /** A jar is held to a friend's body. True when it was one, whatever came of it. */
    public static boolean fill(ServerPlayer by, ItemStack s, ServerPlayer friend, int body) {
        if (!(s.getItem() instanceof SoulJar) || by == friend) return false;
        if (held(s) != null) { say(by, "{-There is a soul in it already.}"); return true; }
        if (!Packs.draw(by.level(), by, WATTS)) { say(by, "{-No power.} Carry a charged **Mana Battery**."); return true; }
        CustomData.update(DataComponents.CUSTOM_DATA, s, t -> { t.putString("eterniaSoul", friend.getStringUUID()); t.putString("eterniaName", friend.getScoreboardName()); t.putInt("eterniaBody", body); });
        by.level().playSound(null, by.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 2, .8f);
        say(by, "You hold **" + friend.getScoreboardName() + "**'s soul. **Right-click** where they should stand up. {-It is gone when the power is.}");
        return true;
    }
    static void empty(ItemStack s) { CustomData.update(DataComponents.CUSTOM_DATA, s, t -> { t.remove("eterniaSoul"); t.remove("eterniaName"); t.remove("eterniaBody"); }); }
    private static void say(ServerPlayer p, String text) { p.sendSystemMessage(Emphasis.CHAT.of(text)); }

    /** Once a second for each player: a trap for something that wants to get out needs power all the time. */
    static void second(ServerPlayer p) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            var s = p.getInventory().getItem(i);
            if (!(s.getItem() instanceof SoulJar)) continue;
            var soul = held(s);
            if (soul == null || Packs.draw(p.level(), p, WATTS)) continue;
            empty(s);
            p.level().sendParticles(ParticleTypes.SOUL, p.getX(), p.getY() + 1.4, p.getZ(), 12, .2, .3, .2, .05);
            say(p, "{-The jar lost its power.} **" + soul.name + "**'s soul slipped out and went back to its body.");
        }
    }

    // ---- coming back ----

    private record Offer(UUID by, long until) {}
    private static final Map<UUID, Offer> OFFERS = new HashMap<>();

    @Override public InteractionResult use(Level level, Player p, InteractionHand hand) {
        if (!(p instanceof ServerPlayer by)) return InteractionResult.SUCCESS;
        var soul = held(p.getItemInHand(hand));
        if (soul == null) { say(by, "The jar is empty. **Use it on the body of a friend** who died."); return InteractionResult.FAIL; }
        var friend = by.level().getServer().getPlayerList().getPlayer(soul.who);
        if (friend == null) { say(by, "**" + soul.name + "** is not here right now."); return InteractionResult.FAIL; }
        OFFERS.put(friend.getUUID(), new Offer(by.getUUID(), level.getGameTime() + 600));
        friend.sendSystemMessage(Emphasis.CHAT.of("**" + by.getScoreboardName() + "** holds your soul and can bring you back beside them, {+with everything you carried}. ")
            .append(Component.literal("[STAND UP]").withStyle(x -> x.withColor(0x7ff0e0).withBold(true).withClickEvent(new ClickEvent.RunCommand("/standup")))));
        say(by, "**" + soul.name + "** has **30 seconds** to say yes.");
        return InteractionResult.SUCCESS;
    }
    /** The friend says yes. Null when it worked, or why not. */
    static String accept(ServerPlayer friend) {
        var offer = OFFERS.remove(friend.getUUID());
        var by = offer == null ? null : friend.level().getServer().getPlayerList().getPlayer(offer.by);
        if (by == null || !by.isAlive() || by.level().getServer().overworld().getGameTime() > offer.until) return "Nobody is holding your soul right now.";
        for (int i = 0; i < by.getInventory().getContainerSize(); i++) {
            var s = by.getInventory().getItem(i);
            var soul = s.getItem() instanceof SoulJar ? held(s) : null;
            if (soul == null || !soul.who.equals(friend.getUUID())) continue;
            String no = Fallen.bring(friend, soul.body, by.level(), by.position(), "**" + by.getScoreboardName() + "** carried your soul here!");
            if (no != null) return no;
            empty(s);
            by.level().playSound(null, by.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1, 1.2f);
            return null;
        }
        return "Your soul is not in the jar any more.";
    }
    @Override public boolean isFoil(ItemStack s) { return held(s) != null; }
    @Override public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) {
        var soul = held(s);
        for (String line : soul != null ? List.of("Holds **" + soul.name + "**. {+Right-click} where they should stand up.", "Takes **500 W** from the **Mana Battery** you carry.")
            : List.of("Use it on **the body of a friend** who died, and carry them where they are needed.", "Takes **500 W** from a **Mana Battery** you carry: 5 minutes each.")) out.accept(Emphasis.CHAT.of(line));
    }
}
