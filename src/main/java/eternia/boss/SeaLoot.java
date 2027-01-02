package eternia.boss;

import static eternia.boss.SeaGear.aim;
import static eternia.boss.SeaGear.bits;
import static eternia.boss.SeaGear.foes;
import static eternia.boss.SeaGear.go;
import static eternia.boss.SeaGear.hurt;
import static eternia.boss.SeaGear.middle;
import static eternia.boss.SeaGear.open;
import static eternia.boss.SeaGear.say;
import static eternia.boss.SeaGear.sound;
import static eternia.boss.SeaGear.spot;

import eternia.power.Element;
import eternia.vfx.SpellFx;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import eternia.power.Vfx;

/** What the third five bosses of water and ice leave behind does. */
@EventBusSubscriber(modid = "eternia")
final class SeaLoot {
    private SeaLoot() {}

    // ---- Buster ------------------------------------------------------------------------------------------------
    static final int PUFF = 60; static final double POP = 12; private static final java.util.Map<UUID, Long> PUFFED = new java.util.HashMap<>();
    static boolean puffed(Player p) { Long until = PUFFED.get(p.getUUID()); return until != null && p.level().getGameTime() < until; }
    /** Three seconds of being very round, then not. */
    static boolean puffPiece(ServerPlayer p, ServerLevel w, ItemStack s) {
        PUFFED.put(p.getUUID(), w.getGameTime() + PUFF + 2); sound(p, p.position(), SoundEvents.PUFFER_FISH_BLOW_UP, 1.5f, .7f);
        go(p, k -> {
            double r = .6 + k * .02; if (k % 2 == 0) for (int i = 0; i < 10; i++) { double a = i * Math.PI / 5 + k * .1; w.sendParticles(ParticleTypes.CRIT, p.getX() + Math.cos(a) * r, p.getY() + 1 + Math.sin(a * 2 + k) * .5, p.getZ() + Math.sin(a) * r, 1, 0, 0, 0, 0); }
            if (k % 15 == 14) sound(p, p.position(), SoundEvents.PUFFER_FISH_BLOW_UP, 1, .7f + k * .012f);
            if (k < PUFF) return true;
            PUFFED.remove(p.getUUID()); Vec3 at = middle(p); w.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 4, .8, .5, .8, 0); w.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 80, .4, .4, .4, 1.1); sound(p, at, SoundEvents.PUFFER_FISH_BLOW_OUT, 2, .8f); sound(p, at, SoundEvents.GENERIC_EXPLODE.value(), .8f, 1.3f);
            for (LivingEntity e : foes(p, at, 5)) if (hurt(p, e, POP, Element.WATER)) Boss.shove(e, e.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(1).add(0, .35, 0));
            return false;
        });
        return true;
    }
    static void mace(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) { if (!full) return; for (LivingEntity e : foes(p, middle(foe), 2.6)) if (e != foe) hurt(p, e, 4, Element.WATER); w.sendParticles(ParticleTypes.CRIT, foe.getX(), foe.getY(.6), foe.getZ(), 20, .3, .3, .3, .6); }
    static boolean prickleBomb(ServerPlayer p, ServerLevel w, ItemStack s) {
        Vec3 at = aim(p, 20); sound(p, p.position(), SoundEvents.SPLASH_POTION_THROW, 1, .7f);
        go(p, k -> {
            if (k < 8) return true;
            if (k == 8) { sound(p, at, SoundEvents.PUFFER_FISH_STING, 1.6f, .7f); SpellFx.spawn(w, at.add(0, .1, 0), SpellFx.ZONE, 0xffc040, 3, 100, null, 0, Vfx.Theme.PHYSICAL); }
            if (k % 4 == 0) w.sendParticles(ParticleTypes.CRIT, at.x, at.y + .2, at.z, 10, 1.4, .05, 1.4, .02);
            if (k % 20 == 8) for (LivingEntity e : foes(p, at, 3)) { hurt(p, e, 3, Element.WATER); e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 1)); }
            return k < 108;
        });
        return true;
    }

    // ---- Atoll -------------------------------------------------------------------------------------------------
    /** Everybody else takes it easy for a while. */
    static boolean islandTime(ServerPlayer p, ServerLevel w, ItemStack s) {
        Vec3 at = p.position(); sound(p, at, SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), 1.5f, .8f); sound(p, at, SoundEvents.NOTE_BLOCK_GUITAR.value(), 1.5f, .8f); SpellFx.spawn(w, at.add(0, .1, 0), SpellFx.ZONE, 0xffe090, 9, 40, null, 0, Vfx.Theme.SOUND);
        for (LivingEntity e : foes(p, at, 9)) { e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100, 2)); e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0)); w.sendParticles(ParticleTypes.NOTE, e.getX(), e.getY(1.1), e.getZ(), 5, .3, .1, .3, 1); }
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1)); return true;
    }
    static void palm(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) { if (!full) return; Boss.shove(foe, new Vec3(0, .55, 0)); sound(p, foe.position(), SoundEvents.BAMBOO_WOOD_BREAK, 1.2f, .7f); }
    static boolean coconut(ServerPlayer p, ServerLevel w, ItemStack s) {
        Vec3 from = p.getEyePosition(), at = aim(p, 24); var bit = bits(Blocks.COCOA); sound(p, from, SoundEvents.SNOWBALL_THROW, 1, .6f); int t = 12;
        go(p, k -> {
            if (k < t) { double u = k / (double) t; Vec3 q = from.lerp(at, u).add(0, Math.sin(u * Math.PI) * 2.4, 0); w.sendParticles(bit, q.x, q.y, q.z, 5, .1, .1, .1, 0); return true; }
            sound(p, at, SoundEvents.WOOD_BREAK, 1.6f, .7f); sound(p, at, SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), 1.5f, .5f); w.sendParticles(bit, at.x, at.y + .4, at.z, 50, .5, .3, .5, .15);
            for (LivingEntity e : foes(p, at, 2.4)) { hurt(p, e, 9, Element.EARTH); e.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 80, 0)); e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 3)); } return false;
        });
        return true;
    }

    // ---- Sir Tuskwell ------------------------------------------------------------------------------------------
    static final double LANCE = 13; static final int RIDE = 14;
    static boolean fullTilt(ServerPlayer p, ServerLevel w, ItemStack s) {
        Vec3 dir = Vec3.directionFromRotation(0, p.getYRot()); Set<UUID> hit = new HashSet<>(); sound(p, p.position(), SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(0).value(), 1, 1.3f); p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, RIDE, 1, false, false));
        go(p, k -> {
            if (k > RIDE || p.horizontalCollision && k > 2) return false;
            p.setDeltaMovement(dir.x * .95, Math.min(.1, p.getDeltaMovement().y), dir.z * .95); Boss.shove(p, Vec3.ZERO); w.sendParticles(ParticleTypes.SNOWFLAKE, p.getX(), p.getY() + .8, p.getZ(), 6, .3, .3, .3, .03); Vec3 tip = p.position().add(dir.scale(2)).add(0, 1, 0); w.sendParticles(ParticleTypes.CRIT, tip.x, tip.y, tip.z, 4, .1, .1, .1, .1);
            for (LivingEntity e : foes(p, p.position().add(dir.scale(1.2)).add(0, 1, 0), 2)) if (hit.add(e.getUUID()) && hurt(p, e, LANCE, Element.ICE)) { Boss.shove(e, dir.scale(1.1).add(0, .45, 0)); sound(p, e.position(), SoundEvents.TRIDENT_HIT, 1.5f, .7f); }
            return true;
        });
        return true;
    }
    static void lance(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) { if (full && foe.isAlive()) foe.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 1)); }
    /** Nobody refuses a duel. */
    static boolean gauntlet(ServerPlayer p, ServerLevel w, ItemStack s) {
        LivingEntity foe = null; double best = .9; for (LivingEntity e : w.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(20), e -> BossItem.foe(p, e))) { Vec3 to = middle(e).subtract(p.getEyePosition()); double dot = to.normalize().dot(p.getLookAngle()); if (to.length() < 20 && dot > best && open(p, p.getEyePosition(), middle(e))) { best = dot; foe = e; } }
        if (foe == null) { say(p, "Look at a **foe** within **20 blocks**."); return false; }
        LivingEntity it = foe; sound(p, it.position(), SoundEvents.ARMOR_EQUIP_IRON.value(), 2, .7f); hurt(p, it, 2, Element.EARTH); it.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0)); it.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0)); p.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 200, 0));
        for (var m : w.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(24), m -> m.getTarget() == p && m != it && !(m instanceof Boss))) m.setTarget(null); return true;
    }

    // ---- Thermidor ---------------------------------------------------------------------------------------------
    /** One plate for you and everybody on your side. */
    static boolean chefsKiss(ServerPlayer p, ServerLevel w, ItemStack s) {
        sound(p, p.position(), SoundEvents.VILLAGER_WORK_BUTCHER, 1.4f, .8f); sound(p, p.position(), SoundEvents.PLAYER_BURP, 1, 1);
        for (Player e : w.getEntitiesOfClass(Player.class, p.getBoundingBox().inflate(8), e -> e == p || e.isAlive() && !e.isSpectator() && !BossItem.foe(p, e))) {
            e.getFoodData().eat(6, .8f); e.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 300, 0)); e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1)); w.sendParticles(ParticleTypes.HEART, e.getX(), e.getY() + 2, e.getZ(), 4, .3, .2, .3, 0);
        }
        return true;
    }
    static void cracker(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) { if (full) { foe.igniteForSeconds(3); w.sendParticles(ParticleTypes.FLAME, foe.getX(), foe.getY(.6), foe.getZ(), 10, .3, .3, .3, .03); } }
    static boolean soup(ServerPlayer p, ServerLevel w, ItemStack s) {
        Vec3 at = aim(p, 18); var bit = bits(Blocks.ACACIA_PLANKS); sound(p, p.position(), SoundEvents.BUCKET_EMPTY_LAVA, 1, 1.2f);
        go(p, k -> {
            if (k < 8) return true; if (k == 8) { w.sendParticles(bit, at.x, at.y + .4, at.z, 70, 1, .2, 1, .1); sound(p, at, SoundEvents.LAVA_EXTINGUISH, 1, 1.1f); for (LivingEntity e : foes(p, at, 2.8)) { hurt(p, e, 7, Element.FIRE); e.igniteForSeconds(5); } }
            if (k % 5 == 0) w.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y + .2, at.z, 2, .9, .05, .9, .01); return k < 30;
        });
        return true;
    }

    // ---- Plie --------------------------------------------------------------------------------------------------
    static final int SHOW = 200; static final double STAGE = 4;
    static boolean spotlight(ServerPlayer p, ServerLevel w, ItemStack s) {
        Vec3 at = aim(p, 16); sound(p, at, SoundEvents.BEACON_ACTIVATE, 1.2f, 1.6f); SpellFx.spawn(w, at.add(0, .12, 0), SpellFx.ZONE, 0xffe9a0, (float) STAGE, SHOW, null, 0, Vfx.Theme.LIGHT);
        go(p, k -> {
            if (k % 3 == 0) for (int i = 0; i < 8; i++) { double a = (i + k * .02) * Math.PI / 4; w.sendParticles(ParticleTypes.END_ROD, at.x + Math.cos(a) * STAGE, at.y + .2 + w.getRandom().nextDouble() * 2.5, at.z + Math.sin(a) * STAGE, 1, 0, 0, 0, 0); }
            if (k % 10 == 0) for (LivingEntity e : w.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(STAGE, 3, STAGE), e -> e.position().subtract(at).horizontalDistance() < STAGE)) {
                if (BossItem.foe(p, e)) { e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 30, 0)); e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 30, 1)); }
                else if (e instanceof Player) { e.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 30, 0)); e.addEffect(new MobEffectInstance(MobEffects.SPEED, 30, 1)); }
            }
            return k < SHOW;
        });
        return true;
    }
    static void fencer(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) { if (full) { p.addEffect(new MobEffectInstance(MobEffects.SPEED, 40, 1)); w.sendParticles(ParticleTypes.CHERRY_LEAVES, foe.getX(), foe.getY(.6), foe.getZ(), 12, .4, .4, .4, .1); } }
    /** A gust. Everybody in front of you leaves. */
    static boolean fan(ServerPlayer p, ServerLevel w, ItemStack s) {
        Vec3 dir = Vec3.directionFromRotation(0, p.getYRot()), from = p.position().add(0, 1, 0); sound(p, from, SoundEvents.BREEZE_SHOOT, 1.4f, .9f); for (int i = 1; i < 9; i++) { Vec3 q = from.add(dir.scale(i)); w.sendParticles(ParticleTypes.CHERRY_LEAVES, q.x, q.y, q.z, 8, i * .2, .4, i * .2, .1); w.sendParticles(ParticleTypes.GUST, q.x, q.y, q.z, i % 4 == 0 ? 1 : 0, 0, 0, 0, 0); }
        for (LivingEntity e : foes(p, from.add(dir.scale(4)), 5.5)) { Vec3 to = e.position().subtract(p.position()).multiply(1, 0, 1); if (to.normalize().dot(dir) < .5) continue; hurt(p, e, 3, Element.WIND); Boss.shove(e, dir.scale(1.5).add(0, .5, 0)); } return true;
    }

    // ---- worn, and being very round ----------------------------------------------------------------------------
    @SubscribeEvent static void blow(LivingIncomingDamageEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (puffed(p)) { e.setAmount(e.getAmount() * .4f); if (e.getSource().getDirectEntity() instanceof LivingEntity by && by != p && BossItem.foe(p, by)) hurt(p, by, 2, Element.WATER); }
        // A shell on the back is only good for the back.
        if (p.getItemBySlot(EquipmentSlot.CHEST).is(SeaBosses.SHELLBACK.get()) && e.getSource().getSourcePosition() instanceof Vec3 at && at.subtract(p.position()).multiply(1, 0, 1).normalize().dot(Vec3.directionFromRotation(0, p.getYRot())) < -.2) e.setAmount(e.getAmount() * .6f);
        if (p.getItemBySlot(EquipmentSlot.FEET).is(SeaBosses.SLIPPERS.get()) && e.getSource().is(net.minecraft.tags.DamageTypeTags.IS_FALL)) e.setAmount(e.getAmount() * .3f);
    }
    @SubscribeEvent static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.tickCount % 10 != 0 || p.isSpectator()) return;
        if (p.isSprinting() && p.getItemBySlot(EquipmentSlot.HEAD).is(SeaBosses.PLUMED_HELM.get())) p.addEffect(new MobEffectInstance(MobEffects.SPEED, 25, 1, false, false));
        if (p.getItemBySlot(EquipmentSlot.FEET).is(SeaBosses.SLIPPERS.get())) p.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 25, 1, false, false));
    }
}
