package eternia.fun;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Right-click: bang, confetti, and everyone close by hops and runs for ten seconds. */
final class PartyPopper extends Item {
    PartyPopper(Properties p) { super(p); }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        var l = (ServerLevel) p.level();
        var stack = p.getItemInHand(hand);
        p.getCooldowns().addCooldown(stack, 10);
        if (!p.hasInfiniteMaterials()) stack.shrink(1);
        var at = p.getEyePosition().add(p.getLookAngle().scale(1.8));
        Fun.confetti(l, at, 90);
        Fun.pop(l, at);
        for (var near : l.getEntitiesOfClass(Player.class, p.getBoundingBox().inflate(6), Player::isAlive)) {
            near.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 200, 1, false, false, true));
            near.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 0, false, false, true));
        }
        return InteractionResult.SUCCESS;
    }
}
