package eternia.dragonkind;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.MobEffects;

final class WingWrap {
    static boolean held(Player p){
        return p.isShiftKeyDown()&&p.isAlive()&&!p.isSpectator()&&!p.isPassenger()
            &&!p.isInWater()&&(DragonWings.equipped(p)||eternia.race.NaturalWings.guard(p));
    }
    static void stop(Player p){
        if(p.isFallFlying())p.stopFallFlying();
        if(p.getAbilities().flying){
            p.getAbilities().flying=false;
            if(p instanceof ServerPlayer server)server.onUpdateAbilities();
        }
    }
    static void drop(Player p){
        stop(p);
        if(p.onGround()||p.isInLava()||p.onClimbable()||p.hasEffect(MobEffects.LEVITATION))return;
        var v=p instanceof ServerPlayer server?server.getKnownMovement():p.getDeltaMovement();
        if(!Double.isFinite(v.lengthSqr()))return;
        p.setDeltaMovement(WrapPhysics.drift(v.x),WrapPhysics.descent(v.y),WrapPhysics.drift(v.z));
        if(p instanceof ServerPlayer)p.needsSync=true;
    }
}
