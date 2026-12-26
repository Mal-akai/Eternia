package eternia.dragonkind;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Launch test: light wings heal friends and never foes; psychic wings push foes away and send their shots back. */
public final class WingAuraTest {
    private WingAuraTest() {}

    public static String test(ServerPlayer p) {
        var wrong = new ArrayList<String>();
        var made = new ArrayList<Entity>();
        var mode = p.gameMode.getGameModeForPlayer();
        var level = p.level();
        Vec3 back = p.position();
        float health = p.getHealth(), yaw = p.getYRot(), pitch = p.getXRot();
        try {
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            // High above everything else, so only these creatures are in reach and in sight.
            p.teleportTo(level, back.x, Math.min(level.getMaxY() - 10, back.y + 90), back.z, java.util.Set.of(), 0, 0, false);
            p.setHealth(1);
            p.setLastHurtByMob(null);
            var cow = add(made, p, EntityTypes.COW, 3, 0);
            var enemy = add(made, p, EntityTypes.COW, -3, 0);
            enemy.setLastHurtByMob(p);
            var husk = add(made, p, EntityTypes.HUSK, 0, 4);
            for (var e : List.of(cow, enemy, husk)) e.setHealth(1);
            p.getPersistentData().remove("DragonkindWingAbilityUntil");
            WingAbilities.dawn(p);
            if (p.getHealth() <= 1) wrong.add("light did not heal its wearer");
            if (cow.getHealth() <= 1) wrong.add("light did not heal a peaceful cow");
            if (husk.getHealth() > 1) wrong.add("light healed a husk");
            if (enemy.getHealth() > 1) wrong.add("light healed someone the wearer is fighting");

            husk.setPermanentlyInvulnerable(true);   // it has to live to be pushed
            husk.setDeltaMovement(Vec3.ZERO);
            var arrow = new Arrow(level, husk, new ItemStack(Items.ARROW), null);
            arrow.setPos(p.getX() + 6, p.getEyeY(), p.getZ());
            arrow.setDeltaMovement(-1, 0, 0);
            level.addFreshEntity(arrow);
            made.add(arrow);
            WingAbilities.field(p);
            if (husk.getDeltaMovement().z < .3) wrong.add("psychic did not push a husk away");
            if (!husk.hasEffect(MobEffects.SLOWNESS)) wrong.add("psychic did not slow a husk");
            if (arrow.getDeltaMovement().x <= 0 || arrow.getOwner() != p) wrong.add("psychic did not send an arrow back");
            if (cow.hasEffect(MobEffects.SLOWNESS)) wrong.add("psychic gripped a peaceful cow");
        } catch (Throwable t) {
            wrong.add("the test stopped: " + t);
        } finally {
            made.forEach(Entity::discard);
            p.getPersistentData().remove("DragonkindWingAbilityUntil");
            p.setGameMode(mode);
            p.teleportTo(level, back.x, back.y, back.z, java.util.Set.of(), yaw, pitch, false);
            p.setHealth(health);
        }
        return "wing auras: " + (wrong.isEmpty() ? "passed" : "FAILED " + wrong);
    }

    private static <T extends LivingEntity> T add(List<Entity> made, ServerPlayer p, EntityType<T> type, double x, double z) {
        T e = type.create(p.level(), EntitySpawnReason.COMMAND);
        e.setNoGravity(true);
        e.snapTo(p.getX() + x, p.getY(), p.getZ() + z, 180, 0);
        p.level().addFreshEntity(e);
        made.add(e);
        return e;
    }
}
