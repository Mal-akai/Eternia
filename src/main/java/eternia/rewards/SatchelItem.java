package eternia.rewards;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import java.util.List;

/**
 * A loot satchel. Right-click to open it: its loot table (eternia:satchels/&lt;tier&gt;) pours into your pack.
 * Sometimes the satchel <b>upgrades</b> to the next tier instead, and you open that one. Legendary and Mythic
 * pulls are announced to the whole server.
 */
public final class SatchelItem extends Item {
    final Rewards.Tier tier;
    final boolean starter;

    public SatchelItem(Properties p, Rewards.Tier tier, boolean starter) { super(p); this.tier = tier; this.starter = starter; }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        ItemStack stack = p.getItemInHand(hand);
        stack.shrink(1);
        open(p, tier, starter, true);
        eternia.fun.Coach.did(p, "satchel");
        if (starter) eternia.guide.Guide.mark(p, "satchel");
        p.getCooldowns().addCooldown(stack, 10);
        return InteractionResult.SUCCESS;
    }

    /** Opens one satchel for the player. {@code show} adds the sounds, sparkles and on-screen reveal. */
    /** Returns how many stacks it gave, or -1 when the satchel upgraded instead. */
    static int open(ServerPlayer p, Rewards.Tier tier, boolean starter, boolean show) {
        ServerLevel l = (ServerLevel) p.level();
        if (!starter && tier.upgrade > 0 && p.getRandom().nextFloat() < tier.upgrade) {
            Rewards.Tier up = tier.next();
            Rewards.give(p, Rewards.satchel(up));
            if (show) {
                l.playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1f, 1.4f);
                l.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.getX(), p.getY() + 1, p.getZ(), 40, .4, .6, .4, .3);
                title(p, Component.literal("UPGRADE!").withStyle(up.color, ChatFormatting.BOLD), Component.literal("Your satchel became " + article(up) + " " + up.title() + " Satchel").withStyle(up.color));
            }
            p.sendSystemMessage(Component.literal("✦ UPGRADE! Your " + tier.title() + " Satchel became " + article(up) + " " + up.title() + " Satchel. Open it!").withStyle(up.color, ChatFormatting.BOLD));
            return -1;
        }
        var table = l.getServer().reloadableRegistries().getLootTable(Rewards.table(starter ? "satchels/starter" : "satchels/" + tier.name().toLowerCase(java.util.Locale.ROOT)));
        LootParams params = new LootParams.Builder(l).withParameter(LootContextParams.ORIGIN, p.position()).withOptionalParameter(LootContextParams.THIS_ENTITY, p)
            .withLuck(p.getLuck()).create(LootContextParamSets.CHEST);
        List<ItemStack> loot = table.getRandomItems(params);
        MutableComponent list = Component.empty();
        int shown = 0;
        for (ItemStack s : loot) {
            if (s.isEmpty()) continue;
            if (shown++ > 0) list.append(Component.literal(", ").withStyle(ChatFormatting.GRAY));
            list.append(Component.literal((s.getCount() > 1 ? s.getCount() + "× " : "")).withStyle(ChatFormatting.GRAY)).append(s.getHoverName().copy().withStyle(s.getRarity().color()));
            Rewards.give(p, s);
        }
        String name = starter ? "Starter Satchel" : tier.title() + " Satchel";
        p.sendSystemMessage(Component.literal("You opened " + (starter ? "a" : article(tier)) + " " + name + ": ").withStyle(tier.color).append(list));
        if (show) {
            l.playSound(null, p.blockPosition(), SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.PLAYERS, 1f, 1f);
            l.playSound(null, p.blockPosition(), tier.ordinal() >= 3 ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, tier.ordinal() >= 3 ? .7f : 1f, 1f);
            l.sendParticles(tier.ordinal() >= 3 ? ParticleTypes.END_ROD : ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1, p.getZ(), 12 + tier.ordinal() * 8, .5, .6, .5, .05);
            if (tier.ordinal() >= 3) title(p, Component.literal(tier.title().toUpperCase(java.util.Locale.ROOT) + "!").withStyle(tier.color, ChatFormatting.BOLD), list);
        }
        if (tier.ordinal() >= 4 && !starter)
            l.getServer().getPlayerList().broadcastSystemMessage(Component.literal("★ " + p.getName().getString() + " opened " + article(tier) + " " + tier.title() + " Satchel! ").withStyle(tier.color, ChatFormatting.BOLD).append(list), false);
        return shown;
    }

    static String article(Rewards.Tier t) { return t == Rewards.Tier.UNCOMMON || t == Rewards.Tier.EPIC ? "an" : "a"; }

    public static void title(ServerPlayer p, Component main, Component sub) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(5, 40, 10));
        p.connection.send(new ClientboundSetSubtitleTextPacket(sub));
        p.connection.send(new ClientboundSetTitleTextPacket(main));
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.literal(starter ? "Everything a new adventurer needs" : "Right-click to open").withStyle(ChatFormatting.GRAY));
        if (!starter && tier.upgrade > 0) lines.accept(Component.literal(Math.round(tier.upgrade * 100) + "% chance to upgrade to " + tier.next().title()).withStyle(tier.next().color));
        super.appendHoverText(stack, context, display, lines, flag);
    }
}
