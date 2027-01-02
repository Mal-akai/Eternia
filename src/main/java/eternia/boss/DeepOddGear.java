package eternia.boss;

import eternia.power.Element;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/** What the things left by Minor Inconvenience, Knock Knock, Magnetic Personality, Wax Poetic and Loophole do. Extra harm is a share of a hit, see {@link DeepestGear#part}. PROVISIONAL BALANCE. */
final class DeepOddGear {
    private DeepOddGear() {}
    private static final Map<Player, Integer> SHUT = new WeakHashMap<>(); private static final Map<Player, LivingEntity> WITNESS = new WeakHashMap<>();

    static void register() {
        // Torches are a weapon against one boss.
        NeoForge.EVENT_BUS.addListener((BlockEvent.EntityPlaceEvent e) -> {
            if (e.isCanceled() || !(e.getEntity() instanceof ServerPlayer p) || !(e.getLevel() instanceof ServerLevel w) || e.getPlacedBlock().getLightEmission(w, e.getPos()) < 10) return;
            for (Minor m : w.getEntitiesOfClass(Minor.class, new AABB(e.getPos()).inflate(12))) m.lit(w, e.getPos(), p);
        });
        NeoForge.EVENT_BUS.addListener((LivingIncomingDamageEvent e) -> {
            if (!(e.getEntity() instanceof ServerPlayer p) || SHUT.getOrDefault(p, 0) <= DeepGear.clock() || !(e.getSource().getEntity() instanceof LivingEntity by) || by == p) return; e.setAmount(e.getAmount() * .4f); DeepGear.sound(p.level(), p, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, .8f, 1.2f);
            if (e.getSource().isDirect() && !Bosses.is(by)) Boss.shove(by, by.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(.6).add(0, .15, 0));
        });
    }

    // ---- Minor Inconvenience ----------------------------------------------------------------------------------
    /** Who Turned Off the Lights: for everybody but you. */
    static boolean dark(ServerPlayer p, ServerLevel w, ItemStack stack) {
        DeepGear.sound(w, p, SoundEvents.CANDLE_EXTINGUISH, 2, .6f); w.sendParticles(ParticleTypes.LARGE_SMOKE, p.getX(), p.getY() + 1, p.getZ(), 80, 3, .8, 3, .02); p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 600, 0, false, true));
        for (LivingEntity e : BossItem.foes(p, 8)) { e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, e instanceof Player ? 40 : 80, 0, false, true), p); e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0, false, true), p); } return true;
    }
    /** Small Claims: what is yours in the dark is yours. */
    static void claim(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) { if (full && w.getMaxLocalRawBrightness(foe.blockPosition()) < 8 && DeepGear.extra(p, w, foe, DeepestGear.part(p, .3), null)) { w.sendParticles(ParticleTypes.CRIT, foe.getX(), foe.getY() + 1, foe.getZ(), 10, .3, .4, .3, .2); DeepGear.sound(w, foe, SoundEvents.FOX_BITE, .9f, .8f); } }
    /** Lightbulb Moment: now you see them. */
    static boolean idea(ServerPlayer p, ServerLevel w, ItemStack stack) {
        p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 2400, 0, false, true)); for (LivingEntity e : BossItem.foes(p, 16)) e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0, false, false), p); w.sendParticles(ParticleTypes.FLAME, p.getX(), p.getY() + 2.3, p.getZ(), 12, .1, .1, .1, .02); DeepGear.sound(w, p, SoundEvents.FLINTANDSTEEL_USE, 1, 1.3f); return true;
    }

    // ---- Knock Knock ------------------------------------------------------------------------------------------
    /** Not Today: for three seconds nobody is home. */
    static boolean shut(ServerPlayer p, ServerLevel w, ItemStack stack) { SHUT.put(p, DeepGear.clock() + 60); DeepGear.sound(w, p, SoundEvents.WOODEN_DOOR_CLOSE, 1.5f, .6f); w.sendParticles(ParticleTypes.CRIT, p.getX(), p.getY() + 1, p.getZ(), 30, .6, .7, .6, .1); return true; }
    /** Door Prize: knock, knock, and then. */
    static void prize(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        if (!full) return; var kept = p.getPersistentData(); int n = (kept.getIntOr("eternia_knocks", 0) + 1) % 3; kept.putInt("eternia_knocks", n); DeepGear.sound(w, foe, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, .5f, 1 + n * .2f);
        if (n == 0 && DeepGear.extra(p, w, foe, DeepestGear.part(p, .75), null)) { if (!Bosses.is(foe)) Boss.shove(foe, foe.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(.6).add(0, .2, 0)); w.sendParticles(ParticleTypes.EXPLOSION, foe.getX(), foe.getY() + 1, foe.getZ(), 1, 0, 0, 0, 0); DeepGear.sound(w, foe, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, .8f, 1); }
    }
    /** Back Door: through the wall before you, if there is room behind it. */
    static boolean back(ServerPlayer p, ServerLevel w, ItemStack stack) {
        Vec3 way = Vec3.directionFromRotation(0, p.getYRot()); boolean wall = false; var size = p.getBoundingBox();
        for (double d = .5; d <= 9; d += .25) {
            Vec3 by = way.scale(d); if (!w.noCollision(p, size.move(by))) { wall = true; continue; } if (!wall) { if (d > 3) break; continue; }
            Vec3 at = p.position().add(by); if (!w.getFluidState(net.minecraft.core.BlockPos.containing(at)).isEmpty() || w.noCollision(p, size.move(by.add(0, -2.5, 0))) || !eternia.world.Loaded.at(w, net.minecraft.core.BlockPos.containing(at))) continue;
            DeepGear.sound(w, p, SoundEvents.WOODEN_DOOR_OPEN, 1.5f, .8f); p.stopRiding(); p.teleportTo(at.x, at.y, at.z); p.resetFallDistance(); DeepGear.sound(w, p, SoundEvents.WOODEN_DOOR_CLOSE, 1.5f, .8f); return true;
        }
        DeepGear.tell(p, "Stand close to a wall with room behind it, 8 blocks at most."); return false;
    }

    // ---- Magnetic Personality ---------------------------------------------------------------------------------
    /** Animal Magnetism: everybody is drawn to you. */
    static boolean draw(ServerPlayer p, ServerLevel w, ItemStack stack) {
        var all = BossItem.foes(p, 10); DeepGear.sound(w, p, SoundEvents.BEACON_ACTIVATE, 1.2f, .7f); for (LivingEntity e : all) e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, e instanceof Player ? 30 : 60, 1, false, true), p);
        DeepGear.during(12, () -> { if (!p.isAlive() || p.level() != w) return false; for (LivingEntity e : all) if (e.isAlive() && e.level() == w && !Bosses.is(e) && !(e instanceof Prop)) { Vec3 d = p.position().subtract(e.position()); if (d.length() > 2) Boss.shove(e, d.normalize().scale(e instanceof Player ? .09 : .16)); w.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), e.getY() + 1, e.getZ(), 2, .3, .4, .3, .05); } return true; }, () -> { }); return true;
    }
    /** Pole Position: in, and out. */
    static void poles(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        if (!full) return; var kept = p.getPersistentData(); boolean out = !kept.getBooleanOr("eternia_pole", true); kept.putBoolean("eternia_pole", out); Vec3 d = foe.position().subtract(p.position()).multiply(1, 0, 1).normalize();
        if (out && !DeepGear.extra(p, w, foe, DeepestGear.part(p, .6), null)) return; if (!Bosses.is(foe)) Boss.shove(foe, d.scale(out ? .7 : -.4).add(0, .12, 0)); w.sendParticles(new net.minecraft.core.particles.DustParticleOptions(out ? 0xff5838 : 0x38a0ff, 1.2f), foe.getX(), foe.getY() + 1, foe.getZ(), 16, .3, .5, .3, 0); DeepGear.sound(w, foe, SoundEvents.ANVIL_LAND, .5f, out ? 1.1f : 1.7f);
    }

    // ---- Wax Poetic -------------------------------------------------------------------------------------------
    /** Wax On, Wax Off: on them, and off you. */
    static boolean wax(ServerPlayer p, ServerLevel w, ItemStack stack) {
        p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 400, 0, false, true)); p.clearFire(); DeepGear.sound(w, p, SoundEvents.HONEY_BLOCK_PLACE, 1.5f, .6f); w.sendParticles(ParticleTypes.WAX_ON, p.getX(), p.getY() + .4, p.getZ(), 90, 3, .3, 3, 1);
        for (LivingEntity e : BossItem.foes(p, 6)) { boolean player = e instanceof Player; e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, player ? 30 : 80, player ? 2 : 4, false, true), p); } return true;
    }
    /** Purple Prose: every fourth line goes to the whole room. */
    static void prose(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        if (!full) return; var kept = p.getPersistentData(); int n = (kept.getIntOr("eternia_lines", 0) + 1) % 4; kept.putInt("eternia_lines", n); if (n != 0) return; Vec3 look = Vec3.directionFromRotation(0, p.getYRot());
        w.sendParticles(ParticleTypes.FLAME, p.getX() + look.x * 2, p.getY() + 1, p.getZ() + look.z * 2, 50, 1, .4, 1, .05); DeepGear.sound(w, p, SoundEvents.BLAZE_SHOOT, .9f, 1.1f);
        for (LivingEntity e : BossItem.foes(p, 5)) if (!(e instanceof Prop) && (e == foe || e.position().subtract(p.position()).multiply(1, 0, 1).normalize().dot(look) > .5) && DeepGear.extra(p, w, e, DeepestGear.part(p, .9), Element.FIRE)) e.igniteForSeconds(3);
    }
    /** Midnight Oil: you can sleep when it is out. */
    static boolean oil(ServerPlayer p, ServerLevel w, ItemStack stack) { p.addEffect(new MobEffectInstance(MobEffects.SPEED, 400, 1, false, true)); p.addEffect(new MobEffectInstance(MobEffects.HASTE, 400, 1, false, true)); w.sendParticles(ParticleTypes.FLAME, p.getX(), p.getY() + 1, p.getZ(), 20, .4, .6, .4, .02); DeepGear.sound(w, p, SoundEvents.FIRECHARGE_USE, .8f, 1.4f); return true; }

    // ---- Loophole ---------------------------------------------------------------------------------------------
    /** On a Technicality: the floor under them is somewhere else. */
    static boolean technicality(ServerPlayer p, ServerLevel w, ItemStack stack) {
        LivingEntity to = BossItem.aim(p, 18); if (to == null) { DeepGear.tell(p, "Look at whoever should fall through."); return false; } Vec3 was = to.position(); w.sendParticles(ParticleTypes.REVERSE_PORTAL, was.x, was.y + .2, was.z, 50, .6, .1, .6, .05); DeepGear.sound(w, to, SoundEvents.ENDERMAN_TELEPORT, 1.2f, .6f);
        double up = 0; if (!Bosses.is(to)) { for (double d = 1; d <= 7 && w.noCollision(to, to.getBoundingBox().move(0, d, 0)); d++) up = d; if (up > 0) { to.teleportTo(was.x, was.y + up, was.z); Boss.shove(to, new Vec3(0, -.9, 0)); } }
        DeepGear.during(up > 3 ? 9 : 5, () -> to.isAlive() && p.isAlive() && to.level() == w && p.level() == w, () -> { to.resetFallDistance(); DeepGear.extra(p, w, to, DeepestGear.part(p, 1.4), Element.SPACE); w.sendParticles(ParticleTypes.POOF, was.x, was.y + .2, was.z, 30, .7, .1, .7, .06); DeepGear.sound(w, to, SoundEvents.MACE_SMASH_GROUND, 1.2f, .7f); }); return true;
    }
    /** Cross-Examination: the last one hears about it too. */
    static void cross(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full) {
        if (!full) return; LivingEntity last = WITNESS.get(p); if (last != foe) kept(p, foe, last); int id = p.getPersistentData().getIntOr("eternia_witness", -1);
        if (!(w.getEntity(id) instanceof LivingEntity two) || two == foe || !two.isAlive() || two.distanceTo(p) > 24 || !BossItem.foe(p, two) || two instanceof Prop || !DeepGear.extra(p, w, two, DeepestGear.part(p, .45), null)) return;
        for (int i = 1; i < 10; i++) { Vec3 q = foe.position().add(0, 1, 0).lerp(two.position().add(0, 1, 0), i / 10.); w.sendParticles(ParticleTypes.WITCH, q.x, q.y, q.z, 1, 0, 0, 0, 0); } DeepGear.sound(w, two, SoundEvents.BOOK_PAGE_TURN, 1, .6f);
    }
    /** Whoever was hit before becomes the witness. */
    private static void kept(ServerPlayer p, LivingEntity now, LivingEntity before) { WITNESS.put(p, now); p.getPersistentData().putInt("eternia_witness", before == null ? -1 : before.getId()); }
    /** Escape Clause: you were never here. */
    static boolean escape(ServerPlayer p, ServerLevel w, ItemStack stack) {
        Vec3 way = Vec3.directionFromRotation(0, p.getYRot()).scale(-1); double far = 0; for (double d = .5; d <= 8 && w.noCollision(p, p.getBoundingBox().move(way.scale(d))); d += .5) if (!w.noCollision(p, p.getBoundingBox().move(way.scale(d)).expandTowards(0, -3, 0))) far = d;
        if (far < 1) { DeepGear.tell(p, "There is no room behind you."); return false; } w.sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX(), p.getY() + 1, p.getZ(), 40, .4, .6, .4, .1); Vec3 at = p.position().add(way.scale(far)); p.stopRiding(); p.teleportTo(at.x, at.y, at.z); p.resetFallDistance();
        p.removeEffect(MobEffects.SLOWNESS); p.removeEffect(MobEffects.BLINDNESS); p.removeEffect(MobEffects.WEAKNESS); p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 80, 0, false, true)); DeepGear.sound(w, p, SoundEvents.ENDERMAN_TELEPORT, 1, 1.3f); return true;
    }
}
