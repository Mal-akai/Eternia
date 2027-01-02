package eternia.boss;

import static eternia.boss.SeaFinds.harm;
import static eternia.boss.SeaGear.aim;
import static eternia.boss.SeaGear.foes;
import static eternia.boss.SeaGear.go;
import static eternia.boss.SeaGear.hurt;
import static eternia.boss.SeaGear.middle;
import static eternia.boss.SeaGear.say;
import static eternia.boss.SeaGear.sound;

import eternia.power.Element;
import eternia.vfx.SpellFx;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import eternia.power.Vfx;

/** What the last four bosses of water and ice leave behind does. Harm is written as for level 1, see {@link SeaFinds#harm}. */
@EventBusSubscriber(modid = "eternia")
final class SeaRelics {
    private SeaRelics() {}
    private static Vec3 flat(ServerPlayer p) { return Vec3.directionFromRotation(0, p.getYRot()); }

    // ---- Crocodial ---------------------------------------------------------------------------------------------
    static final double ECHO = 3, RINGS = 5; static final int BACK = 6; static final float MOST = .4f;
    /** Where somebody with the watch was, and how healthy, twice a second for the last few seconds. */
    private record Past(ResourceKey<Level> where, Vec3 at, float health) { }
    private static final Map<UUID, ArrayDeque<Past>> PAST = new HashMap<>(); private static final Map<UUID, Integer> SHAPE = new HashMap<>();
    @SubscribeEvent static void stopped(ServerStoppedEvent e) { PAST.clear(); SHAPE.clear(); }
    static void remember(ServerPlayer p) {
        if (!p.isAlive() || !p.getInventory().contains(s -> s.is(SeaBosses.SECOND_THOUGHTS.get()))) { PAST.remove(p.getUUID()); return; }
        var q = PAST.computeIfAbsent(p.getUUID(), u -> new ArrayDeque<>()); q.addLast(new Past(p.level().dimension(), p.position(), p.getHealth())); while (q.size() > BACK * 2 + 1) q.removeFirst();
    }
    static boolean secondThoughts(ServerPlayer p, ServerLevel w, ItemStack s) {
        var q = PAST.get(p.getUUID()); Past then = q == null || q.isEmpty() ? null : q.getFirst(); if (then == null || then.where() != w.dimension() || then.at().distanceToSqr(p.position()) > 64 * 64) { say(p, "It needs a **few seconds** to remember."); return false; }
        for (Past i : q) w.sendParticles(ParticleTypes.REVERSE_PORTAL, i.at().x, i.at().y + 1, i.at().z, 14, .2, .5, .2, .02); sound(p, p.position(), SoundEvents.BELL_RESONATE, 1, 1.4f);
        p.teleportTo(then.at().x, then.at().y, then.at().z); p.setDeltaMovement(Vec3.ZERO); p.resetFallDistance(); p.clearFire(); if (then.health() > p.getHealth()) p.setHealth(Math.min(then.health(), p.getHealth() + p.getMaxHealth() * MOST));
        sound(p, then.at(), SoundEvents.NOTE_BLOCK_BELL.value(), 1.4f, 1.6f); SpellFx.spawn(w, then.at().add(0, 1, 0), SpellFx.FLASH, 0x68ecf0, 2, 10, null, 0, Vfx.Theme.LIGHT); q.clear(); return true;
    }
    static void minute(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) { if (full) go(p, k -> { if (k < 20) return true; if (foe.isAlive()) { foe.damageCooldownTime = 0; hurt(p, foe, harm("crocodial", ECHO), Element.SPACE); w.sendParticles(ParticleTypes.REVERSE_PORTAL, foe.getX(), foe.getY(.6), foe.getZ(), 24, .3, .4, .3, .05); sound(p, foe.position(), SoundEvents.NOTE_BLOCK_HAT.value(), 1.4f, 1.2f); } return false; }); }
    static boolean eggTimer(ServerPlayer p, ServerLevel w, ItemStack s) {
        Vec3 from = p.getEyePosition(), at = aim(p, 16); sound(p, from, SoundEvents.EGG_THROW, 1, .7f); SpellFx.spawn(w, at.add(0, .1, 0), SpellFx.ZONE, 0x68ecf0, 4, 40, null, 0, Vfx.Theme.LIGHT);
        go(p, k -> {
            if (k < 8) { double u = k / 8.0; Vec3 q = from.lerp(at, u).add(0, Math.sin(u * Math.PI) * 1.6, 0); w.sendParticles(ParticleTypes.WAX_ON, q.x, q.y, q.z, 3, .05, .05, .05, 0); return true; }
            if (k < 40) { if (k % 5 == 0) { sound(p, at, SoundEvents.NOTE_BLOCK_HAT.value(), 1.4f, .8f + k * .03f); w.sendParticles(ParticleTypes.WAX_ON, at.x, at.y + .5, at.z, 4, .2, .2, .2, 0); } return true; }
            sound(p, at, SoundEvents.BELL_BLOCK, 2, 1.8f); w.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y + .8, at.z, 140, 1.8, .6, 1.8, .1); SpellFx.spawn(w, at.add(0, 1, 0), SpellFx.FLASH, 0x68ecf0, 4, 10, null, 0, Vfx.Theme.LIGHT);
            for (LivingEntity e : foes(p, at.add(0, .5, 0), 4)) { hurt(p, e, harm("crocodial", RINGS), Element.SPACE); e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 5)); e.setDeltaMovement(Vec3.ZERO); } return false;
        });
        return true;
    }

    // ---- The Mothership ----------------------------------------------------------------------------------------
    static final double NIP = 1.2; static final int MOTHS = 6, BITES = 2;
    static boolean plusSix(ServerPlayer p, ServerLevel w, ItemStack s) {
        Vec3[] at = new Vec3[MOTHS]; int[] left = new int[MOTHS], rest = new int[MOTHS]; for (int i = 0; i < MOTHS; i++) { at[i] = p.getEyePosition(); left[i] = BITES; rest[i] = 6 + i * 3; } sound(p, p.position(), SoundEvents.PHANTOM_FLAP, 1.6f, 1.6f);
        go(p, k -> {
            boolean any = false; List<LivingEntity> near = foes(p, p.position(), 18);
            for (int i = 0; i < MOTHS; i++) {
                if (left[i] <= 0) continue; any = true; final int n = i; if (rest[i] > 0) rest[i]--; LivingEntity e = near.stream().filter(LivingEntity::isAlive).min(Comparator.comparingDouble(f -> f.position().distanceToSqr(at[n]))).orElse(null);
                double a = k * .3 + i * 1.047; Vec3 to = e == null || rest[i] > 0 ? p.position().add(Math.cos(a) * 1.8, 1.6 + Math.sin(k * .2 + i) * .4, Math.sin(a) * 1.8) : middle(e); if (e != null && rest[i] > 0 && left[i] < BITES) to = middle(e).add(Math.cos(a) * 1.6, .8, Math.sin(a) * 1.6);
                Vec3 d = to.subtract(at[i]); at[i] = d.length() < .6 ? to : at[i].add(d.normalize().scale(.6)); w.sendParticles(ParticleTypes.SNOWFLAKE, at[i].x, at[i].y, at[i].z, 2, .08, .08, .08, .005); w.sendParticles(ParticleTypes.END_ROD, at[i].x, at[i].y, at[i].z, 1, 0, 0, 0, 0);
                if (e != null && rest[i] <= 0 && at[i].distanceTo(middle(e)) < 1 + e.getBbWidth() * .5) { left[i]--; rest[i] = 20; e.damageCooldownTime = 0; hurt(p, e, harm("mothership", NIP), Element.ICE); e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 0)); sound(p, at[i], SoundEvents.PHANTOM_BITE, .7f, 1.9f); }
            }
            return any && k < 160;
        });
        return true;
    }
    static void cutter(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) { if (!full) return; if (foe.hasEffect(MobEffects.SLOWNESS)) { p.heal(2); w.sendParticles(ParticleTypes.HEART, p.getX(), p.getY() + 2, p.getZ(), 1, .2, .1, .2, 0); } foe.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1)); foe.setTicksFrozen(100); w.sendParticles(ParticleTypes.SNOWFLAKE, foe.getX(), foe.getY(.6), foe.getZ(), 16, .3, .4, .3, .03); }
    static boolean mothball(ServerPlayer p, ServerLevel w, ItemStack s) {
        sound(p, p.position(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 1, 1.5f); w.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 1, p.getZ(), 60, 2.4, .6, 2.4, .05); w.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 30, 2.4, .8, 2.4, .03);
        for (ServerPlayer o : w.players()) if ((o == p || !BossItem.foe(p, o)) && o.distanceTo(p) < 6) { for (var e : List.copyOf(o.getActiveEffects())) if (e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) o.removeEffect(e.getEffect()); o.clearFire(); o.setTicksFrozen(0); } return true;
    }

    // ---- The Unsinkable III ------------------------------------------------------------------------------------
    static final double GUNS = 6, LOOT = 2, ROLLS = 7;
    private static void blast(ServerPlayer p, ServerLevel w, Vec3 at, float volume) { w.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + .6, at.z, 3, .6, .3, .6, 0); w.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y + .6, at.z, 30, .3, .3, .3, .14); sound(p, at, SoundEvents.GENERIC_EXPLODE.value(), volume, 1.1f); }
    static boolean broadside(ServerPlayer p, ServerLevel w, ItemStack s) {
        Vec3 c = aim(p, 18), d = flat(p), side = new Vec3(-d.z, 0, d.x); Set<UUID> hit = new HashSet<>(); sound(p, p.position(), SoundEvents.TNT_PRIMED, 1.4f, .7f); for (int i = -2; i <= 2; i++) SpellFx.spawn(w, c.add(side.scale(i * 2.6)).add(0, .1, 0), SpellFx.ZONE, 0x40e8a8, 1.7f, 12 + (i + 2) * 3, null, 0, Vfx.Theme.LIGHT);
        go(p, k -> { if (k < 12) return true; if ((k - 12) % 3 == 0) { Vec3 at = c.add(side.scale(((k - 12) / 3 - 2) * 2.6)); blast(p, w, at, 1.4f); for (LivingEntity e : foes(p, at.add(0, .6, 0), 2.1)) if (hit.add(e.getUUID()) && hurt(p, e, harm("unsinkable", GUNS), Element.FIRE)) Boss.shove(e, e.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(.5).add(0, .35, 0)); } return k < 24; }); return true;
    }
    static void cutlass(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        if (!full) return; for (var e : List.copyOf(foe.getActiveEffects())) if (e.getEffect().value().isBeneficial()) { foe.removeEffect(e.getEffect()); p.addEffect(new MobEffectInstance(e.getEffect(), Math.min(600, e.isInfiniteDuration() ? 600 : e.getDuration()), Math.min(1, e.getAmplifier()))); say(p, "You **stole** something good."); sound(p, p.position(), SoundEvents.BUNDLE_INSERT, 1.4f, .8f); return; }
        go(p, k -> { if (k < 3) return true; if (foe.isAlive()) { foe.damageCooldownTime = 0; hurt(p, foe, harm("unsinkable", LOOT), Element.DARKNESS); } return false; });
    }
    static boolean cannonball(ServerPlayer p, ServerLevel w, ItemStack s) {
        Minion m = Minion.put(w, SeaBosses.BOMBSHELL.get(), null, p.position().add(flat(p)).add(0, .1, 0), 60); if (m == null) return false; m.heading = flat(p); m.pose(1); sound(p, p.position(), SoundEvents.ANVIL_LAND, .7f, 1.7f);
        go(p, k -> { if (m.isRemoved()) return false; m.run(.9); boolean there = m.horizontalCollision && k > 2 || k >= 22; for (LivingEntity e : foes(p, middle(m), 1.3)) there = true; if (!there) return true; Vec3 at = m.position(); m.discard(); blast(p, w, at, 1.6f); for (LivingEntity e : foes(p, at.add(0, .5, 0), 3)) hurt(p, e, harm("unsinkable", ROLLS), Element.FIRE); return false; }); return true;
    }

    // ---- Proteus -----------------------------------------------------------------------------------------------
    static final double CLAWS = 8, TEETH = 7, SPARKS = 6, TIDE = 4;
    static boolean shapeUp(ServerPlayer p, ServerLevel w, ItemStack s) {
        int n = SHAPE.merge(p.getUUID(), 1, Integer::sum) % 3; Vec3 d = flat(p), from = p.position(); w.sendParticles(ParticleTypes.SPLASH, p.getX(), p.getY() + 1, p.getZ(), 80, .5, .8, .5, .3); sound(p, from, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.2f, 1);
        if (n == 1) { // a crab: both claws, all round
            say(p, "**Crab!** Next: shark"); go(p, k -> { if (k < 5) return true; for (int i = 0; i < 40; i++) { double a = i * .157; w.sendParticles(ParticleTypes.SPLASH, p.getX() + Math.cos(a) * 4, p.getY() + .6, p.getZ() + Math.sin(a) * 4, 3, .2, .3, .2, .1); } sound(p, p.position(), SoundEvents.ANVIL_LAND, 1, .6f); for (LivingEntity e : foes(p, p.position().add(0, 1, 0), 4.5)) if (hurt(p, e, harm("proteus", CLAWS), Element.WATER)) Boss.shove(e, e.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(.7).add(0, .3, 0)); return false; });
        } else if (n == 2) { // a shark: straight through them
            say(p, "**Shark!** Next: eel"); Set<UUID> hit = new HashSet<>(); go(p, k -> { Boss.shove(p, d.scale(1.25).subtract(p.getDeltaMovement().multiply(1, 0, 1))); p.resetFallDistance(); w.sendParticles(ParticleTypes.SPLASH, p.getX(), p.getY() + .8, p.getZ(), 24, .5, .5, .5, .2); for (LivingEntity e : foes(p, middle(p), 2.2)) if (hit.add(e.getUUID())) { hurt(p, e, harm("proteus", TEETH), Element.WATER); sound(p, e.position(), SoundEvents.EVOKER_FANGS_ATTACK, 1, .8f); } return k < 9; });
        } else { // an eel: three of them at once
            say(p, "**Eel!** Next: crab"); var all = new ArrayList<>(foes(p, from, 14)); all.sort(Comparator.comparingDouble(e -> e.distanceToSqr(p))); Vec3 a = from.add(0, 1.4, 0); for (LivingEntity e : all.subList(0, Math.min(3, all.size()))) { Vec3 b = middle(e); SpellFx.spawn(w, a, SpellFx.ARC, 0xffe860, .5f, 9, b.subtract(a).normalize(), (float) a.distanceTo(b), Vfx.Theme.LIGHTNING); w.sendParticles(ParticleTypes.ELECTRIC_SPARK, b.x, b.y, b.z, 30, .3, .4, .3, .3); hurt(p, e, harm("proteus", SPARKS), Element.LIGHTNING); } sound(p, from, SoundEvents.TRIDENT_THUNDER.value(), .6f, 1.8f);
        }
        return true;
    }
    static void fork(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        if (!full) return; Vec3 d = flat(p), from = p.position(); Set<UUID> hit = new HashSet<>(Set.of(foe.getUUID())); sound(p, from, SoundEvents.TRIDENT_RIPTIDE_1.value(), 1, .8f);
        go(p, k -> { Vec3 c = from.add(d.scale(k * .9)); w.sendParticles(ParticleTypes.SPLASH, c.x, c.y + .6, c.z, 20, .6, .5, .6, .15); w.sendParticles(ParticleTypes.BUBBLE_POP, c.x, c.y + .6, c.z, 8, .6, .4, .6, .02); for (LivingEntity e : foes(p, c.add(0, .8, 0), 1.9)) if (hit.add(e.getUUID())) hurt(p, e, harm("proteus", TIDE), Element.WATER); return k < 10; });
    }
    static boolean jar(ServerPlayer p, ServerLevel w, ItemStack s) {
        int n = p.getRandom().nextInt(4); var what = List.of(MobEffects.STRENGTH, MobEffects.SPEED, MobEffects.RESISTANCE, MobEffects.REGENERATION).get(n); p.addEffect(new MobEffectInstance(what, n == 3 ? 200 : 600, 1)); say(p, "You feel like **" + List.of("a crab: strong", "a shark: fast", "a turtle: tough", "a starfish: it grows back").get(n) + "**."); sound(p, p.position(), SoundEvents.GENERIC_DRINK.value(), 1, 1); w.sendParticles(ParticleTypes.WITCH, p.getX(), p.getY() + 1, p.getZ(), 30, .4, .7, .4, .1); return true;
    }

    // ---- worn --------------------------------------------------------------------------------------------------
    @SubscribeEvent static void tick(PlayerTickEvent.Post e) { if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 10 == 0 && !p.isSpectator()) { remember(p); worn(p, p.level()); } }
    private static void quiet(ServerPlayer p, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> what, int strength) { p.addEffect(new MobEffectInstance(what, 25, strength, false, false)); }
    static void worn(ServerPlayer p, ServerLevel w) {
        if (p.getItemBySlot(EquipmentSlot.FEET).is(SeaBosses.PUNCTUAL_BOOTS.get())) quiet(p, MobEffects.SPEED, p.getHealth() > p.getMaxHealth() * .9f ? 1 : 0);
        if (p.getItemBySlot(EquipmentSlot.CHEST).is(SeaBosses.SILK_CLOAK.get())) { p.setTicksFrozen(0); if (p.isShiftKeyDown() && !p.onGround()) quiet(p, MobEffects.SLOW_FALLING, 0); }
        if (p.getItemBySlot(EquipmentSlot.CHEST).is(SeaBosses.ADMIRALS_COAT.get()) && p.isInWaterOrRain()) { quiet(p, MobEffects.RESISTANCE, 0); quiet(p, MobEffects.STRENGTH, 0); }
        if (p.getItemBySlot(EquipmentSlot.HEAD).is(SeaBosses.CROWN_OF_TIDES.get())) { quiet(p, MobEffects.WATER_BREATHING, 0); if (p.isInWaterOrRain()) quiet(p, MobEffects.CONDUIT_POWER, 0); }
    }
}
