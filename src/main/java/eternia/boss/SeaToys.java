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

/** What the second five bosses of water and ice leave behind does. */
@EventBusSubscriber(modid = "eternia")
final class SeaToys {
    private SeaToys() {}

    // ---- Waddlesworth ------------------------------------------------------------------------------------------
    static final double GUARD = 9; static final int SLIDES = 22;
    /** Three penguins slide off in front of you and through whoever is in the way. */
    static boolean decree(ServerPlayer p, ServerLevel w, ItemStack s) {
        sound(p, p.position(), SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(1).value(), 1.2f, 1.6f); Set<UUID> hit = new HashSet<>();
        for (int i = -1; i <= 1; i++) {
            Vec3 dir = Vec3.directionFromRotation(0, p.getYRot() + i * 16), at = p.position().add(dir.scale(1.1)).add(0, .2, 0); Minion m = Minion.put(w, SeaBosses.PENGUARD.get(), null, at, SLIDES + 2); if (m == null) continue;
            m.heading = dir; m.pose(2); m.look(dir);
            go(p, k -> {
                if (m.isRemoved() || k > SLIDES) return false;
                m.run(.75); w.sendParticles(ParticleTypes.SNOWFLAKE, m.getX(), m.getY() + .2, m.getZ(), 3, .2, .1, .2, .02);
                for (LivingEntity e : foes(p, middle(m), 1.6)) if (hit.add(e.getUUID()) && hurt(p, e, GUARD, Element.ICE)) Boss.shove(e, dir.scale(.6).add(0, .3, 0));
                return true;
            });
        }
        return true;
    }
    static void sceptre(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) { if (!full) return; Boss.shove(foe, p.getLookAngle().multiply(.9, 0, .9).add(0, .25, 0)); sound(p, foe.position(), SoundEvents.SALMON_FLOP, 1.4f, .8f); }

    // ---- Octavian ----------------------------------------------------------------------------------------------
    static final int HANDS = 120; static final double SLAP = 5;
    /** Ghostly arms strike whoever comes near, while your own two hands are free. */
    static boolean extraHands(ServerPlayer p, ServerLevel w, ItemStack s) {
        sound(p, p.position(), SoundEvents.SQUID_AMBIENT, 1.5f, .6f);
        go(p, k -> {
            if (k % 3 == 0) for (int i = 0; i < 4; i++) { double a = Math.toRadians(p.getYRot()) + Math.PI / 4 + i * Math.PI / 2 + Math.sin(k * .15 + i) * .3; w.sendParticles(ParticleTypes.BUBBLE_POP, p.getX() + Math.cos(a) * 1.3, p.getY() + 1.3 + Math.sin(k * .2 + i) * .3, p.getZ() + Math.sin(a) * 1.3, 2, .08, .12, .08, 0); }
            if (k % 10 == 0) foes(p, p.position().add(0, 1, 0), 4.5).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(p))).ifPresent(e -> {
                Vec3 a = p.position().add(0, 1.3, 0), b = middle(e); for (int i = 1; i < 6; i++) { Vec3 q = a.lerp(b, i / 6.0); w.sendParticles(ParticleTypes.BUBBLE_POP, q.x, q.y, q.z, 3, .05, .05, .05, 0); }
                hurt(p, e, SLAP, Element.WATER); sound(p, b, SoundEvents.SLIME_ATTACK, 1, .9f);
            });
            return k < HANDS;
        });
        return true;
    }
    static void anchor(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) { if (!full) return; foe.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 2)); Boss.shove(foe, new Vec3(0, -.6, 0)); sound(p, foe.position(), SoundEvents.CHAIN_PLACE, 1.4f, .6f); }
    static boolean inkBomb(ServerPlayer p, ServerLevel w, ItemStack s) {
        Vec3 at = aim(p, 20); sound(p, p.position(), SoundEvents.SPLASH_POTION_THROW, 1, .7f);
        go(p, k -> {
            if (k < 8) return true;
            if (k == 8) { sound(p, at, SoundEvents.SQUID_SQUIRT, 1.6f, .7f); w.sendParticles(ParticleTypes.SQUID_INK, at.x, at.y + 1, at.z, 120, 1.6, .7, 1.6, .05); }
            if (k % 4 == 0) w.sendParticles(ParticleTypes.SQUID_INK, at.x, at.y + .8, at.z, 8, 1.6, .5, 1.6, .01);
            if (k % 20 == 8) for (LivingEntity e : foes(p, at, 3.5)) { hurt(p, e, 2, Element.WATER); e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0)); e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1)); e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0)); }
            return k < 100;
        });
        return true;
    }
    /** A rope with a sucker at the end. */
    static boolean grapple(ServerPlayer p, ServerLevel w, ItemStack s) {
        Vec3 eye = p.getEyePosition(), to = eye.add(p.getLookAngle().scale(24));
        var hit = w.clip(new net.minecraft.world.level.ClipContext(eye, to, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
        if (hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS) { say(p, "Look at something **solid** within **24 blocks**."); return false; }
        Vec3 at = hit.getLocation(); sound(p, at, SoundEvents.SLIME_ATTACK, 1.4f, .6f);
        go(p, k -> {
            Vec3 off = at.subtract(p.position().add(0, 1, 0)); double d = off.length(); p.resetFallDistance(); if (d < 1.8 || k > 30 || p.isShiftKeyDown()) return false;
            for (int i = 1; i < 8; i++) { Vec3 q = p.position().add(0, 1, 0).lerp(at, i / 8.0); w.sendParticles(ParticleTypes.BUBBLE_POP, q.x, q.y, q.z, 1, 0, 0, 0, 0); }
            p.setDeltaMovement(off.scale(1 / d).scale(Math.min(1.1, .35 + d * .08))); Boss.shove(p, Vec3.ZERO); return true;
        });
        return true;
    }

    // ---- Chip --------------------------------------------------------------------------------------------------
    static final double TREE = 16, LONG = 12;
    /** A tree that was never there falls the way you look. */
    static boolean timber(ServerPlayer p, ServerLevel w, ItemStack s) {
        Vec3 from = p.position(), dir = Vec3.directionFromRotation(0, p.getYRot()); SpellFx.spawn(w, from.add(0, .3, 0), SpellFx.PATH, 0xffc040, .4f, 14, dir, (float) LONG, Vfx.Theme.PHYSICAL); sound(p, from, SoundEvents.VILLAGER_YES, 1.2f, .6f); sound(p, from, SoundEvents.WOOD_BREAK, 1.5f, .5f);
        var log = bits(Blocks.SPRUCE_LOG); var leaf = bits(Blocks.SPRUCE_LEAVES);
        go(p, k -> {
            double up = Math.toRadians(90 * (1 - Math.pow(Math.min(1, k / 14.0), 2)));
            for (int i = 1; i <= LONG; i++) { Vec3 q = from.add(dir.scale(Math.cos(up) * i)).add(0, Math.sin(up) * i + .3, 0); w.sendParticles(i > 5 && k % 2 == 0 ? leaf : log, q.x, q.y, q.z, i > 5 ? 6 : 3, .15 + i * .03, .15, .15 + i * .03, 0); }
            if (k < 14) return true;
            sound(p, from.add(dir.scale(6)), SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 1.5f, .6f); sound(p, from.add(dir.scale(6)), SoundEvents.GENERIC_EXPLODE.value(), .7f, .8f);
            for (LivingEntity e : foes(p, from.add(dir.scale(LONG / 2)), LONG)) { Vec3 to = e.position().subtract(from); double a = to.dot(dir); if (a < 0 || a > LONG || Math.abs(to.y) > 3 || to.subtract(dir.scale(a)).horizontalDistance() > 1.5 + e.getBbWidth() * .5) continue; if (hurt(p, e, TREE, Element.EARTH)) e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 3)); }
            return false;
        });
        return true;
    }
    static void buckAxe(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) { if (!full || foe.getHealth() < foe.getMaxHealth() * .5f) return; w.sendParticles(bits(Blocks.SPRUCE_LOG), foe.getX(), foe.getY(.6), foe.getZ(), 14, .3, .3, .3, .1); }

    // ---- Meltdown ----------------------------------------------------------------------------------------------
    static final float MEND = .35f;
    static boolean pullTogether(ServerPlayer p, ServerLevel w, ItemStack s) {
        if (p.getHealth() >= p.getMaxHealth() && p.getRemainingFireTicks() <= 0) { say(p, "You are **in one piece** already."); return false; }
        float each = (p.getMaxHealth() - p.getHealth()) * MEND / 5; p.clearFire(); sound(p, p.position(), SoundEvents.SNOW_GOLEM_AMBIENT, 1.2f, .8f);
        go(p, k -> { if (k % 2 == 0) { double a = k * .5; w.sendParticles(ParticleTypes.SNOWFLAKE, p.getX() + Math.cos(a), p.getY() + 1, p.getZ() + Math.sin(a), 4, .1, .5, .1, 0); } if (k % 6 == 0) { p.heal(each); sound(p, p.position(), SoundEvents.SNOW_PLACE, 1, .8f + k * .02f); } return k < 30; });
        return true;
    }
    static boolean avalanche(ServerPlayer p, ServerLevel w, ItemStack s) {
        Vec3 at = aim(p, 24); SpellFx.spawn(w, at.add(0, .1, 0), SpellFx.ZONE, 0xbfe8ff, 3.2f, 16, null, 0, Vfx.Theme.ICE); sound(p, p.position(), SoundEvents.SNOW_GOLEM_SHOOT, 1.4f, .5f); var snow = bits(Blocks.SNOW_BLOCK);
        go(p, k -> {
            if (k < 16) { w.sendParticles(snow, at.x, at.y + (16 - k) * .7, at.z, 14, .5, .5, .5, 0); return true; }
            sound(p, at, SoundEvents.SNOW_BREAK, 2, .5f); sound(p, at, SoundEvents.GENERIC_EXPLODE.value(), .7f, 1.3f); w.sendParticles(snow, at.x, at.y + .5, at.z, 120, 1.6, .5, 1.6, .2);
            for (LivingEntity e : foes(p, at, 3.2)) { hurt(p, e, 11, Element.ICE); e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1)); } return false;
        });
        return true;
    }
    static void rapier(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) { if (full && foe.isAlive() && p.getRandom().nextInt(4) == 0) p.getFoodData().eat(1, .2f); }

    // ---- Nightcap ----------------------------------------------------------------------------------------------
    static final double LAMP = 8;
    /** A flash for everybody who looks your way. */
    static boolean nightLight(ServerPlayer p, ServerLevel w, ItemStack s) {
        Vec3 at = p.getEyePosition(); SpellFx.spawn(w, at.add(0, .6, 0), SpellFx.FLASH, 0xffe488, 5, 12, null, 0, Vfx.Theme.LIGHT); sound(p, at, SoundEvents.FIREWORK_ROCKET_TWINKLE, 1.5f, .8f); sound(p, at, SoundEvents.BEACON_ACTIVATE, 1, 1.8f);
        for (LivingEntity e : foes(p, p.position(), 11)) {
            if (!open(p, at, e.getEyePosition()) || e.getLookAngle().dot(at.subtract(e.getEyePosition()).normalize()) < .2) continue;
            hurt(p, e, LAMP, Element.LIGHT); e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0)); e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 3)); e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1)); e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0));
        }
        return true;
    }
    static boolean glowJar(ServerPlayer p, ServerLevel w, ItemStack s) {
        Vec3 at = p.position(); sound(p, at, SoundEvents.GLOW_INK_SAC_USE, 1.5f, .8f); w.sendParticles(ParticleTypes.GLOW, at.x, at.y + 1, at.z, 80, 3, 1.5, 3, .2);
        for (LivingEntity e : w.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(28), e -> BossItem.foe(p, e))) e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 300, 0)); p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1200, 0)); return true;
    }
    static final float DARKER = .3f;

    // ---- worn, and in the hand ---------------------------------------------------------------------------------
    @SubscribeEvent static void blow(LivingIncomingDamageEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer p) || e.getSource().getDirectEntity() != p) return; var hand = p.getMainHandItem(); LivingEntity foe = e.getEntity();
        if (Spoils.like(hand, SeaBosses.NEEDLE) && p.level().getMaxLocalRawBrightness(BlockPos.containing(p.getEyePosition())) < 8) e.setAmount(e.getAmount() * (1 + DARKER));
        if (Spoils.like(hand, SeaBosses.BUCK_AXE) && foe.getHealth() >= foe.getMaxHealth() * .5f) e.setAmount(e.getAmount() * 1.25f);
    }
    @SubscribeEvent static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.tickCount % 10 != 0 || p.isSpectator()) return;
        if (p.isInWater() && p.getItemBySlot(EquipmentSlot.CHEST).is(SeaBosses.TUXEDO.get())) p.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 30, 0, false, false));
        if (p.getItemBySlot(EquipmentSlot.HEAD).is(SeaBosses.HEADLAMP.get()) && p.level().getMaxLocalRawBrightness(BlockPos.containing(p.getEyePosition())) < 8) p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, false, false));
    }
}
