package eternia.unique;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/** Figures that look like a player: shadow decoys and split bodies. Their gear is a picture of the player's, so it never drops. */
final class Doubles {
    private Doubles() {}
    private static final String TAG = "eternia_double";
    /** Each figure and what happens when it falls. */
    private record Figure(ServerPlayer owner, Runnable falls) {}
    private static final Map<UUID, Figure> ALL = new HashMap<>();

    static Mannequin make(ServerPlayer p, Vec3 at, double maxHealth, double health, Runnable falls) {
        var m = EntityTypes.MANNEQUIN.create(p.level(), EntitySpawnReason.COMMAND);
        var look = new CompoundTag();
        look.putBoolean("hide_description", true);
        m.load(TagValueInput.create(ProblemReporter.DISCARDING, p.registryAccess(), look));
        m.setUUID(UUID.randomUUID());
        m.setComponent(DataComponents.PROFILE, ResolvableProfile.createResolved(p.getGameProfile()));
        m.setMainArm(p.getMainArm());
        m.setCustomName(p.getName()); m.setCustomNameVisible(true);
        m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(Math.max(1, maxHealth));
        m.getAttribute(Attributes.ARMOR).setBaseValue(p.getArmorValue());
        m.setHealth((float) Math.max(1, health));
        m.snapTo(at.x, at.y, at.z, p.getYRot(), 0); m.setYHeadRot(p.getYRot());
        dress(m, p);
        eternia.race.RaceLook.copy(p, m);
        m.addTag(TAG);
        ALL.put(m.getUUID(), new Figure(p, falls));
        p.level().addFreshEntity(m);
        return m;
    }
    static void dress(Mannequin m, ServerPlayer p) {
        for (var s : EquipmentSlot.values()) if (s.getType() != EquipmentSlot.Type.ANIMAL_ARMOR && s != EquipmentSlot.SADDLE && s != EquipmentSlot.BODY) {
            var worn = p.getItemBySlot(s).copy();
            // Armour counts once, through the armour the figure was given; the picture adds none.
            if (s.isArmor() && !worn.isEmpty()) worn.set(DataComponents.ATTRIBUTE_MODIFIERS, net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY);
            m.setItemSlot(s, worn);
        }
    }

    static boolean is(LivingEntity e) { return ALL.containsKey(e.getUUID()); }
    static ServerPlayer owner(LivingEntity e) { var f = ALL.get(e.getUUID()); return f == null ? null : f.owner; }
    static void remove(LivingEntity m) {
        ALL.remove(m.getUUID());
        if (m.level() instanceof net.minecraft.server.level.ServerLevel l) l.sendParticles(ParticleTypes.SMOKE, m.getX(), m.getY() + 1, m.getZ(), 20, 0.3, 0.6, 0.3, 0.02);
        m.discard();
    }
    /** A figure never dies like a creature: no drops, no experience, it is just gone. */
    static boolean dies(LivingDeathEvent e) {
        var f = ALL.get(e.getEntity().getUUID());
        if (f == null) return false;
        e.setCanceled(true); remove(e.getEntity()); f.falls.run();
        return true;
    }
    /** One left in a saved chunk by a crash belongs to nobody. */
    static void joins(EntityJoinLevelEvent e) { if (e.getEntity() instanceof Mannequin m && m.entityTags().contains(TAG) && !is(m)) e.setCanceled(true); }
}
