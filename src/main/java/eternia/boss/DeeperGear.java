package eternia.boss;

import eternia.power.Element;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** What the things left by the second wave of bosses of the deep do: Second Opinion, Soul Mate, Florence and Escargone. PROVISIONAL BALANCE. */
final class DeeperGear {
    private DeeperGear() {}
    private record Vow(LivingEntity to, int until) { }
    private static final Map<LivingEntity, Integer> WATCHED = new WeakHashMap<>(); private static final Map<LivingEntity, Vow> VOWS = new WeakHashMap<>(); private static boolean sharing;

    static void register() {
        NeoForge.EVENT_BUS.addListener((LivingIncomingDamageEvent e) -> {
            if (!(e.getEntity() instanceof ServerPlayer p) || WATCHED.getOrDefault(p, 0) <= DeepGear.clock() || e.getSource().getSourcePosition() == null || !behind(p, e.getSource().getSourcePosition())) return;
            e.setAmount(e.getAmount() * .4f); DeepGear.sound(p.level(), p, SoundEvents.PIGLIN_BRUTE_ANGRY, 1, 1.4f);
        });
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Post e) -> {
            Vow v = VOWS.get(e.getEntity()); if (sharing || v == null || !(e.getEntity() instanceof ServerPlayer p) || v.until <= DeepGear.clock() || !v.to.isAlive() || v.to.level() != p.level() || e.getHealthDamage() <= 0) return;
            sharing = true; try { int was = v.to.damageCooldownTime; v.to.damageCooldownTime = 0; if (!v.to.hurtServer(p.level(), p.damageSources().indirectMagic(p, p), e.getHealthDamage() * .5f)) v.to.damageCooldownTime = was; } finally { sharing = false; }
            p.level().sendParticles(ParticleTypes.DAMAGE_INDICATOR, v.to.getX(), v.to.getY() + 1, v.to.getZ(), 5, .2, .3, .2, .1);
        });
    }
    static boolean behind(LivingEntity e, Vec3 at) { return Vec3.directionFromRotation(0, e.getYHeadRot()).dot(at.subtract(e.position()).multiply(1, 0, 1).normalize()) < -.2; }

    // ---- Second Opinion ---------------------------------------------------------------------------------------
    /** Spare Head: it looks where you don't. */
    static boolean watch(ServerPlayer p, ServerLevel w, ItemStack stack) { WATCHED.put(p, DeepGear.clock() + 200); DeepGear.sound(w, p, SoundEvents.PIGLIN_BRUTE_AMBIENT, 1, 1.3f); DeepGear.during(200, () -> { if (DeepGear.clock() % 10 == 0) { Vec3 b = p.position().subtract(Vec3.directionFromRotation(0, p.getYRot()).scale(.5)); w.sendParticles(ParticleTypes.FLAME, b.x, b.y + 1.9, b.z, 1, .1, .1, .1, 0); } return p.isAlive() && p.level() == w; }, () -> DeepGear.tell(p, "The spare head has dozed off.")); return true; }
    /** Yea or Nay: a coin toss with every full hit. */
    static void toss(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) { if (full && p.getRandom().nextBoolean() && DeepGear.extra(p, w, foe, DeepestGear.part(p, .75), null)) { w.sendParticles(ParticleTypes.CRIT, foe.getX(), foe.getY() + 1.2, foe.getZ(), 14, .3, .4, .3, .3); DeepGear.sound(w, foe, SoundEvents.ANVIL_LAND, .5f, 1.6f); } }

    // ---- Soul Mate --------------------------------------------------------------------------------------------
    /** Till Death: whoever you look at takes half of what you take. */
    static boolean vow(ServerPlayer p, ServerLevel w, ItemStack stack) {
        LivingEntity to = BossItem.aim(p, 16); if (to == null) { DeepGear.tell(p, "Look at whoever you want to be bound to."); return false; }
        VOWS.put(p, new Vow(to, DeepGear.clock() + 160)); DeepGear.sound(w, p, SoundEvents.CHAIN_PLACE, 1.5f, .7f); DeepGear.sound(w, to, SoundEvents.SOUL_ESCAPE.value(), 2, .8f);
        DeepGear.during(160, () -> { if (!p.isAlive() || !to.isAlive() || to.level() != p.level()) return false; if (DeepGear.clock() % 4 == 0) { Vec3 a = p.position().add(0, 1, 0), d = to.position().add(0, 1, 0).subtract(a); for (double k = .8; k < d.length(); k += .8) { Vec3 q = a.add(d.normalize().scale(k)); w.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, q.x, q.y, q.z, 1, 0, 0, 0, 0); } } return true; }, () -> { });
        return true;
    }
    private static final Map<LivingEntity, Map<UUID, Integer>> MET = new WeakHashMap<>();
    /** Heartbreaker: the first blow hurts the most. */
    static void first(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        Integer last = MET.computeIfAbsent(foe, x -> new java.util.HashMap<>()).put(p.getUUID(), DeepGear.clock()); if (!full || last != null && DeepGear.clock() - last < 200) return;
        if (DeepGear.extra(p, w, foe, DeepestGear.part(p, .8), null)) { w.sendParticles(ParticleTypes.DAMAGE_INDICATOR, foe.getX(), foe.getY() + 1.4, foe.getZ(), 8, .2, .3, .2, .2); DeepGear.sound(w, foe, SoundEvents.GLASS_BREAK, 1, .8f); }
    }
    /** Runaway Veil: off you go. */
    static boolean flee(ServerPlayer p, ServerLevel w, ItemStack stack) { p.removeEffect(MobEffects.SLOWNESS); p.addEffect(new MobEffectInstance(MobEffects.SPEED, 100, 2, false, false)); DeepGear.sound(w, p, SoundEvents.PHANTOM_FLAP, 1.5f, 1.3f); w.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.getX(), p.getY() + .4, p.getZ(), 20, .3, .2, .3, .04); return true; }

    // ---- Florence Nightshade ----------------------------------------------------------------------------------
    /** Second Aid Kit: you, and everybody near who is not fighting you. */
    static boolean mend(ServerPlayer p, ServerLevel w, ItemStack stack) {
        for (LivingEntity e : w.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(8), e -> e == p || e instanceof ServerPlayer o && o.getLastHurtByMob() != p && p.getLastHurtByMob() != o || e instanceof OwnableEntity pet && pet.getOwner() == p)) { e.heal(6); e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0, false, true), p); w.sendParticles(ParticleTypes.HEART, e.getX(), e.getY() + e.getBbHeight(), e.getZ(), 4, .3, .2, .3, 0); }
        DeepGear.sound(w, p, SoundEvents.BOTTLE_FILL, 1.5f, .8f); return true;
    }
    /** Bedside Manner: poisons the healthy, and is worse for the sick. */
    static void nurse(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        if (!full) return; if (foe.hasEffect(MobEffects.POISON)) { if (DeepGear.extra(p, w, foe, DeepestGear.part(p, .5), Element.EARTH)) w.sendParticles(ParticleTypes.WITCH, foe.getX(), foe.getY() + 1.2, foe.getZ(), 10, .3, .4, .3, 0); } else foe.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0, false, true), p);
    }
    /** Placebo: it works because you think it does. */
    static boolean believe(ServerPlayer p, ServerLevel w, ItemStack stack) {
        var bad = p.getActiveEffects().stream().map(MobEffectInstance::getEffect).filter(e -> e.value().getCategory() == MobEffectCategory.HARMFUL).toList(); if (bad.isEmpty()) { DeepGear.tell(p, "There is nothing wrong with you."); return false; }
        bad.forEach(p::removeEffect); DeepGear.sound(w, p, SoundEvents.GENERIC_DRINK.value(), 1, 1.2f); w.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1, p.getZ(), 12, .4, .6, .4, 0); return true;
    }

    // ---- Escargone --------------------------------------------------------------------------------------------
    /** Snail Mail: what the other hand holds goes to your Ender Chest. */
    static boolean post(ServerPlayer p, ServerLevel w, ItemStack stack) {
        ItemStack hand = p.getOffhandItem() == stack ? p.getMainHandItem() : p.getOffhandItem(); if (hand.isEmpty()) { DeepGear.tell(p, "Put what you want to send in your other hand."); return false; }
        int had = hand.getCount(); ItemStack left = p.getEnderChestInventory().addItem(hand.copy()); if (left.getCount() == had) { DeepGear.tell(p, "Your Ender Chest is full."); return false; }
        hand.setCount(left.getCount()); DeepGear.tell(p, left.isEmpty() ? "Sent to your Ender Chest." : "Only some of it fit into your Ender Chest."); DeepGear.sound(w, p, SoundEvents.ENDER_CHEST_CLOSE, 1, 1.3f); w.sendParticles(ParticleTypes.PORTAL, p.getX(), p.getY() + 1, p.getZ(), 16, .3, .3, .3, .2); return true;
    }
    /** Lost and Found: everything that lies about comes to you. Not what somebody else has dropped for a friend. */
    static boolean find(ServerPlayer p, ServerLevel w, ItemStack stack) {
        int n = 0;
        for (ItemEntity i : w.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(24), i -> !i.hasPickUpDelay() && (i.getTarget() == null || i.getTarget().equals(p.getUUID())))) { w.sendParticles(ParticleTypes.PORTAL, i.getX(), i.getY() + .2, i.getZ(), 4, .1, .1, .1, .1); i.setDeltaMovement(Vec3.ZERO); i.teleportTo(p.getX(), p.getY() + .2, p.getZ()); n++; }
        for (ExperienceOrb o : w.getEntitiesOfClass(ExperienceOrb.class, p.getBoundingBox().inflate(24))) { o.teleportTo(p.getX(), p.getY() + .2, p.getZ()); n++; }
        DeepGear.tell(p, n == 0 ? "Nothing lies around here." : n + (n == 1 ? " thing found." : " things found.")); DeepGear.sound(w, p, SoundEvents.ENDERMAN_TELEPORT, .7f, 1.5f); return true;
    }
    /** Sticky Fingers: whoever it touches is in no hurry any more. */
    static void stick(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) { if (full) { foe.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1, false, true), p); w.sendParticles(ParticleTypes.ITEM_SLIME, foe.getX(), foe.getY() + .8, foe.getZ(), 8, .3, .4, .3, 0); } }
}
