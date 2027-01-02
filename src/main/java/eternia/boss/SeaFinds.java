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

/** What the five high bosses of water and ice leave behind does. */
@EventBusSubscriber(modid = "eternia")
final class SeaFinds {
    private SeaFinds() {}
    static final double SNAP = 2, SPIKE = 7;
    /** Numbers of harm here are written as for a boss of level 1, and raised to the level of the boss they come from. */
    static double harm(String boss, double base) { return BossSpec.ALL.get(boss).gear(base); }
    private static Vec3 flat(ServerPlayer p) { return Vec3.directionFromRotation(0, p.getYRot()); }
    /** Foes within {@code wide} of a line. */
    private static java.util.List<LivingEntity> line(ServerPlayer p, Vec3 from, Vec3 dir, double length, double wide) {
        var out = foes(p, from.add(dir.scale(length / 2)), length / 2 + 2); out.removeIf(e -> { Vec3 to = middle(e).subtract(from); double a = to.dot(dir); return a < 0 || a > length + 1 || to.subtract(dir.scale(a)).length() > wide + Math.max(e.getBbWidth(), e.getBbHeight()) * .5; }); return out;
    }

    // ---- Old Beamer --------------------------------------------------------------------------------------------
    static final double BEAM = 3; static final int SHINES = 40;
    static boolean highBeam(ServerPlayer p, ServerLevel w, ItemStack s) {
        sound(p, p.position(), SoundEvents.BEACON_ACTIVATE, 1.5f, 1.6f);
        go(p, k -> {
            if (k > SHINES) return false; Vec3 eye = p.getEyePosition().add(0, -.25, 0), dir = p.getLookAngle(); var wall = w.clip(new net.minecraft.world.level.ClipContext(eye, eye.add(dir.scale(22)), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p)); double far = wall.getLocation().distanceTo(eye);
            if (k % 2 == 1) SpellFx.spawn(w, eye.add(dir.scale(.6)), SpellFx.BEAM, 0xfff0a0, .45f, 4, dir, (float) far, Vfx.Theme.LIGHT);
            if (k % 8 == 4) { sound(p, eye, SoundEvents.BEACON_AMBIENT, 1, 1.8f); for (LivingEntity e : line(p, eye, dir, far, .6)) if (hurt(p, e, harm("beamer", BEAM), Element.LIGHT)) e.igniteForSeconds(3); } return true;
        });
        return true;
    }
    static void knocker(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) { if (!full) return; sound(p, foe.position(), SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 1.4f, .6f); w.sendParticles(ParticleTypes.EXPLOSION, foe.getX(), foe.getY(.6), foe.getZ(), 2, .4, .3, .4, 0); for (LivingEntity e : foes(p, middle(foe), 3)) Boss.shove(e, e.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(.9).add(0, .35, 0)); }
    static boolean fog(ServerPlayer p, ServerLevel w, ItemStack s) {
        Vec3 at = p.position(); sound(p, at, SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(3).value(), .8f, .5f);
        go(p, k -> {
            if (k % 2 == 0) w.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y + .6, at.z, 6, 2.2, .5, 2.2, .003);
            if (k % 10 == 1) { if (p.distanceToSqr(at) < 25) p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 15, 0, false, false)); for (LivingEntity e : foes(p, at, 5)) { e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0)); e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 1)); if (e instanceof net.minecraft.world.entity.Mob m && !(m instanceof Boss)) m.setTarget(null); } } return k < 120;
        });
        return true;
    }

    // ---- Aurora and Boris --------------------------------------------------------------------------------------
    static final double FOX = 6, DUSK = 3, FIRE = 5;
    static boolean lights(ServerPlayer p, ServerLevel w, ItemStack s) {
        Vec3 at = aim(p, 16), d = flat(p), side = new Vec3(-d.z, 0, d.x); sound(p, p.position(), SoundEvents.FOX_SCREECH, 1, 1.2f); sound(p, at, SoundEvents.AMETHYST_BLOCK_CHIME, 2, .7f); SpellFx.spawn(w, at.add(side.scale(-8)).add(0, .3, 0), SpellFx.BEAM, 0x48f0a0, .3f, 9, side, 16, Vfx.Theme.LIGHT); var hit = java.util.List.of(new HashSet<UUID>(), new HashSet<UUID>());
        go(p, k -> {
            if (k < 8) return true; double u = -8 + (k - 8) * 1.3; if (u > 8) return false;
            for (int i = 0; i < 2; i++) { Vec3 q = at.add(side.scale(i == 0 ? u : -u)).add(0, .9, 0); w.sendParticles(i == 0 ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.WITCH, q.x, q.y, q.z, 14, .4, .4, .4, .02); w.sendParticles(ParticleTypes.END_ROD, q.x, q.y, q.z, 4, .3, .3, .3, .01); for (LivingEntity e : foes(p, q, 1.9)) if (hit.get(i).add(e.getUUID())) { e.damageCooldownTime = 0; if (hurt(p, e, harm("aurora", FOX), Element.LIGHT)) sound(p, q, SoundEvents.FOX_BITE, 1.4f, .9f); } } return true;
        });
        return true;
    }
    static void dusk(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) { if (full) go(p, k -> { if (k < 4) return true; if (foe.isAlive()) { foe.damageCooldownTime = 0; hurt(p, foe, harm("aurora", DUSK), Element.LIGHT); w.sendParticles(ParticleTypes.END_ROD, foe.getX(), foe.getY(.6), foe.getZ(), 10, .3, .4, .3, .06); } return false; }); }
    static boolean foxfire(ServerPlayer p, ServerLevel w, ItemStack s) {
        Vec3 at = aim(p, 20); sound(p, at, SoundEvents.FOX_AMBIENT, 1.6f, 1.3f);
        go(p, k -> {
            double a = k * .25; w.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x + Math.cos(a) * .5, at.y + 1 + Math.sin(k * .1) * .3, at.z + Math.sin(a) * .5, 3, .05, .1, .05, .01); w.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.x, at.y + 1, at.z, 1, .3, .3, .3, 0);
            if (k % 5 == 1 && k < 98) for (var m : w.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(at, at).inflate(10), m -> BossItem.foe(p, m) && !(m instanceof Boss))) { m.setTarget(null); m.getNavigation().moveTo(at.x, at.y, at.z, 1.2); } if (k < 100) return true;
            SpellFx.spawn(w, at.add(0, 1, 0), SpellFx.FLASH, 0x80ffc0, 3, 10, null, 0, Vfx.Theme.FIRE); sound(p, at, SoundEvents.FIREWORK_ROCKET_BLAST, 1.6f, .8f); w.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y + .8, at.z, 60, .3, .3, .3, .18); for (LivingEntity e : foes(p, at.add(0, .5, 0), 3.2)) hurt(p, e, harm("aurora", FIRE), Element.LIGHT); return false;
        });
        return true;
    }

    // ---- Woolworth ---------------------------------------------------------------------------------------------
    static boolean coldSnap(ServerPlayer p, ServerLevel w, ItemStack s) {
        sound(p, p.position(), SoundEvents.RAVAGER_ROAR, .9f, .7f);
        go(p, k -> {
            for (int i = 0; i < 8; i++) { double a = k * .3 + i * .785, r = 1 + (k * 5 + i * 31) % 70 / 10.0; w.sendParticles(ParticleTypes.SNOWFLAKE, p.getX() + Math.cos(a) * r, p.getY() + .3 + (i * 7 + k) % 24 / 10.0, p.getZ() + Math.sin(a) * r, 0, -Math.sin(a), .03, Math.cos(a), .4); }
            if (k % 20 == 1) { sound(p, p.position(), SoundEvents.ELYTRA_FLYING, .3f, 1.4f); for (LivingEntity e : foes(p, p.position(), 8)) { hurt(p, e, harm("woolworth", SNAP), Element.ICE); e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1)); } } return k < 120;
        });
        return true;
    }
    static void tusk(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) { if (!full) return; foe.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 2)); foe.setDeltaMovement(Vec3.ZERO); foe.setTicksFrozen(160); w.sendParticles(bits(Blocks.PACKED_ICE), foe.getX(), foe.getY(.5), foe.getZ(), 30, .4, .5, .4, .1); sound(p, foe.position(), SoundEvents.GLASS_BREAK, 1.2f, .7f); }
    static boolean pillar(ServerPlayer p, ServerLevel w, ItemStack s) {
        Vec3 at = aim(p, 16); SpellFx.spawn(w, at.add(0, .1, 0), SpellFx.ZONE, 0x70d0ff, 2, 10, null, 0, Vfx.Theme.ICE); var ice = bits(Blocks.PACKED_ICE);
        go(p, k -> {
            if (k < 10) return true; double up = Math.min(4, (k - 9) * 1.4); if (k == 10) { sound(p, at, SoundEvents.GLASS_BREAK, 1.8f, .5f); sound(p, at, SoundEvents.MACE_SMASH_GROUND, 1, 1); for (LivingEntity e : foes(p, at.add(0, .5, 0), 2.2)) if (hurt(p, e, harm("woolworth", SPIKE), Element.ICE)) Boss.shove(e, new Vec3(0, .9, 0)); }
            for (double y = 0; y < up; y += .5) w.sendParticles(ice, at.x, at.y + y, at.z, 4, .35, .1, .35, .01); return k < 26;
        });
        return true;
    }

    // ---- Jormungarry -------------------------------------------------------------------------------------------
    static final double CRUSH = 9, LASH = 4, WAVE = 5;
    static boolean fullCircle(ServerPlayer p, ServerLevel w, ItemStack s) {
        Vec3 at = aim(p, 18); sound(p, at, SoundEvents.ELDER_GUARDIAN_AMBIENT, 1, .7f); SpellFx.spawn(w, at.add(0, .1, 0), SpellFx.ZONE, 0x50f0b0, 2, 40, null, 0, Vfx.Theme.LIGHT);
        go(p, k -> {
            double r = 7 - Math.min(40, k) * .14; for (int i = 0; i < 14; i++) { double a = k * .22 + i * .449; w.sendParticles(i % 2 == 0 ? ParticleTypes.SPLASH : ParticleTypes.BUBBLE_POP, at.x + Math.cos(a) * r, at.y + .5 + i % 3 * .5, at.z + Math.sin(a) * r, 2, .1, .2, .1, 0); }
            if (k < 40) { if (k % 2 == 0) for (LivingEntity e : foes(p, at, 7)) { Vec3 off = at.subtract(e.position()).multiply(1, 0, 1); if (off.length() > 1) Boss.shove(e, off.normalize().scale(.12)); } return true; }
            sound(p, at, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 2, .5f); w.sendParticles(ParticleTypes.SPLASH, at.x, at.y + 1, at.z, 160, 1, 1, 1, .4); for (LivingEntity e : foes(p, at.add(0, .5, 0), 3)) hurt(p, e, harm("jormungarry", CRUSH), Element.WATER); return false;
        });
        return true;
    }
    static void whip(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) { if (!full) return; sound(p, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1.4f, .6f); for (int i = 0; i < 24; i++) { double a = i * .262; w.sendParticles(ParticleTypes.SPLASH, p.getX() + Math.cos(a) * 3.4, p.getY() + 1, p.getZ() + Math.sin(a) * 3.4, 3, .1, .1, .1, 0); } for (LivingEntity e : foes(p, p.position().add(0, 1, 0), 4)) if (e != foe) hurt(p, e, harm("jormungarry", LASH), Element.WATER); }
    static boolean tide(ServerPlayer p, ServerLevel w, ItemStack s) {
        Vec3 from = p.position(), dir = flat(p), side = new Vec3(-dir.z, 0, dir.x); Set<UUID> hit = new HashSet<>(); sound(p, from, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.6f, .7f);
        go(p, k -> {
            double u = k * .8; if (u > 14) return false; Vec3 c = from.add(dir.scale(u)); for (int i = -4; i <= 4; i++) { Vec3 q = c.add(side.scale(i * .55)); w.sendParticles(ParticleTypes.SPLASH, q.x, q.y + .9 - Math.abs(i) * .12, q.z, 4, .15, .4, .15, .1); w.sendParticles(ParticleTypes.BUBBLE_POP, q.x, q.y + .5, q.z, 2, .15, .3, .15, .02); }
            for (LivingEntity e : foes(p, c.add(0, .8, 0), 2.4)) { if (hit.add(e.getUUID())) hurt(p, e, harm("jormungarry", WAVE), Element.WATER); Boss.shove(e, dir.scale(.3).add(0, .03, 0)); } return true;
        });
        return true;
    }

    // ---- Kraig -------------------------------------------------------------------------------------------------
    static final double ARM = 6, DRAG = 3, HANDS = 6;
    static boolean seventhArm(ServerPlayer p, ServerLevel w, ItemStack s) {
        Vec3 at = aim(p, 16); Minion m = Minion.put(w, SeaBosses.KRAKARM.get(), null, at, 170); if (m == null) return false; sound(p, at, SoundEvents.ELDER_GUARDIAN_FLOP, 2, .6f); w.sendParticles(ParticleTypes.POOF, at.x, at.y + .3, at.z, 30, .6, .2, .6, .05); int[] slam = {0}; Vec3[] dir = {Vec3.ZERO};
        go(p, k -> {
            if (m.isRemoved()) return false; m.setDeltaMovement(0, m.getDeltaMovement().y, 0);
            if (slam[0] == 0) { if (k > 8) foes(p, m.position(), 7).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(m))).ifPresent(e -> { dir[0] = e.position().subtract(m.position()).multiply(1, 0, 1).normalize(); m.look(dir[0]); m.pose(1); slam[0] = 1; }); return true; }
            slam[0]++; if (slam[0] == 20) { sound(p, m.position(), SoundEvents.MACE_SMASH_GROUND, 1.2f, .8f); for (LivingEntity e : foes(p, m.position(), 7.5)) { Vec3 to = e.position().subtract(m.position()); double a = to.dot(dir[0]); if (a > -.6 && a < 6.5 && to.subtract(dir[0].scale(a)).horizontalDistance() < 1.3 + e.getBbWidth() * .5) hurt(p, e, harm("kraig", ARM), Element.WATER); } }
            if (slam[0] == 28) m.pose(0); if (slam[0] >= 36) slam[0] = 0; return true;
        });
        return true;
    }
    static void wrecker(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) { if (!full) return; sound(p, foe.position(), SoundEvents.CHAIN_BREAK, 1.6f, .5f); for (LivingEntity e : foes(p, middle(foe), 5)) if (e != foe) { hurt(p, e, harm("kraig", DRAG), Element.WATER); Boss.shove(e, foe.position().subtract(e.position()).scale(.28).add(0, .2, 0)); } }
    static boolean bottle(ServerPlayer p, ServerLevel w, ItemStack s) {
        Vec3 from = p.getEyePosition(), at = aim(p, 20); sound(p, from, SoundEvents.SPLASH_POTION_THROW, 1, .6f);
        go(p, k -> {
            if (k < 9) { double u = k / 9.0; Vec3 q = from.lerp(at, u).add(0, Math.sin(u * Math.PI) * 1.8, 0); w.sendParticles(ParticleTypes.SQUID_INK, q.x, q.y, q.z, 2, .05, .05, .05, 0); return true; }
            if (k == 9) { sound(p, at, SoundEvents.GLASS_BREAK, 1.4f, .8f); sound(p, at, SoundEvents.SQUID_HURT, 2, .5f); for (LivingEntity e : foes(p, at.add(0, .5, 0), 4)) { hurt(p, e, harm("kraig", HANDS), Element.WATER); e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 6)); e.setDeltaMovement(Vec3.ZERO); } }
            for (int i = 0; i < 6; i++) { double a = i * 1.047; for (double y = 0; y < Math.min(2.4, (k - 8) * .4); y += .4) w.sendParticles(ParticleTypes.SQUID_INK, at.x + Math.cos(a + y * .4) * (3.2 - y * .5), at.y + y, at.z + Math.sin(a + y * .4) * (3.2 - y * .5), 1, .04, .04, .04, 0); } return k < 39;
        });
        return true;
    }

    // ---- worn --------------------------------------------------------------------------------------------------
    @SubscribeEvent static void blow(LivingIncomingDamageEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (p.getItemBySlot(EquipmentSlot.CHEST).is(SeaBosses.LIFE_RING.get()) && p.isInWater()) e.setAmount(e.getAmount() * .85f); if (p.getItemBySlot(EquipmentSlot.HEAD).is(SeaBosses.WOOLLY_HAT.get()) && e.getSource().is(net.minecraft.tags.DamageTypeTags.IS_FREEZING)) e.setCanceled(true);
    }
    @SubscribeEvent static void tick(PlayerTickEvent.Post e) { if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 10 == 0 && !p.isSpectator()) worn(p, p.level()); }
    static void worn(ServerPlayer p, ServerLevel w) {
        if (p.getItemBySlot(EquipmentSlot.CHEST).is(SeaBosses.LIFE_RING.get()) && p.isInWater()) { p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 25, 0, false, false)); p.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 25, 0, false, false)); }
        if (p.getItemBySlot(EquipmentSlot.HEAD).is(SeaBosses.WOOLLY_HAT.get())) { p.setTicksFrozen(0); if (w.getBiome(p.blockPosition()).value().coldEnoughToSnow(p.blockPosition(), w.getSeaLevel())) p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 25, 0, false, false)); }
        if (p.getItemBySlot(EquipmentSlot.CHEST).is(SeaBosses.TWO_SCARF.get())) { p.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 25, 1, false, false)); if (!w.isBrightOutside()) p.addEffect(new MobEffectInstance(MobEffects.SPEED, 25, 1, false, false)); }
        if (p.getItemBySlot(EquipmentSlot.HEAD).is(SeaBosses.KEEPERS_CAP.get())) { p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, false, false)); for (LivingEntity f : foes(p, p.position(), 12)) f.addEffect(new MobEffectInstance(MobEffects.GLOWING, 25, 0, false, false)); }
    }
}
