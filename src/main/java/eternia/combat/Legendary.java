package eternia.combat;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

/**
 * Apex creatures have a regenerating Tao Ward and a pressure-driven counterpulse.
 * A ward can absorb a hostile condition once every 20 seconds (12 seconds for a dragon in its own den).
 * Three successful player hits build counterpressure; a surge then fires at most once every four seconds.
 * The pulse chooses between a revealing resonance, a heavy shockwave, and a short displacement.
 * Loot rewards are unchanged.
 */
public final class Legendary {
    private Legendary() {}

    static final int WARD_RECHARGE = 400, DEN_RECHARGE = 240, PRESSURE = 3, GAP = 80;

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Legendary::effect);
        NeoForge.EVENT_BUS.addListener(Legendary::hurt);
        NeoForge.EVENT_BUS.addListener(Legendary::slain);
    }

    public static boolean is(LivingEntity e) {
        if (e instanceof eternia.creature.Beast b) return b.def.tier() >= 4;
        if (e instanceof eternia.dragonkind.InfernoDragon d) return d.growth() >= 3;
        if (e instanceof eternia.mythical.MythicalBeast) return true;
        return false;
    }

    static boolean home(LivingEntity e) {
        return e instanceof eternia.dragonkind.InfernoDragon d && d.inLair();
    }

    /** Has the creature rebuilt its Tao Ward? */
    public static int resistances(LivingEntity e) {
        return e.level().getGameTime() >= e.getPersistentData().getLongOr("eternia_tao_ward_ready", 0L) ? 1 : 0;
    }

    static void effect(MobEffectEvent.Applicable e) {
        LivingEntity t = e.getEntity();
        if (t.level().isClientSide() || !is(t)) return;
        MobEffectInstance m = e.getEffectInstance();
        if (m.getEffect().value().getCategory() != MobEffectCategory.HARMFUL || m.getDuration() < 40) return;
        int left = resistances(t);
        if (left <= 0) return;
        var d = t.getPersistentData();
        d.putLong("eternia_tao_ward_ready", t.level().getGameTime() + (home(t) ? DEN_RECHARGE : WARD_RECHARGE));
        e.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        if (t.level() instanceof ServerLevel w) {
            w.sendParticles(ParticleTypes.WAX_OFF, t.getX(), t.getY() + t.getBbHeight() * .6, t.getZ(), 24, t.getBbWidth() * .5, t.getBbHeight() * .3, t.getBbWidth() * .5, .05);
            w.playSound(null, t.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.HOSTILE, .5f, 1.6f);
            if (e.getEffectSource() instanceof ServerPlayer p)
                p.sendSystemMessage(Component.literal(t.getName().getString() + " absorbs the effect into its Tao Ward. Strike before the ward reforms."), true);
        }
    }

    static void hurt(LivingDamageEvent.Post e) {
        LivingEntity t = e.getEntity();
        if (!(t.level() instanceof ServerLevel w) || !is(t) || !t.isAlive() || !(e.getSource().getEntity() instanceof Player)) return;
        var d = t.getPersistentData();
        d.putInt("eternia_tao_pressure", Math.min(PRESSURE, d.getIntOr("eternia_tao_pressure", 0) + 1));
        act(w, t, false);
    }

    /**
     * Spoils of a legendary kill: a dungeon key, its rarity set by the creature's might. The mightiest (tier 5)
     * sometimes carry a fragment of a Legendary key.
     */
    static void slain(net.neoforged.neoforge.event.entity.living.LivingDeathEvent e) {
        LivingEntity t = e.getEntity();
        if (!(t.level() instanceof ServerLevel w) || !is(t) || !(e.getSource().getEntity() instanceof Player)) return;
        boolean mightiest = t instanceof eternia.creature.Beast b && b.def.tier() >= 5 || t instanceof eternia.dragonkind.InfernoDragon || t instanceof eternia.mythical.MythicalBeast;
        var rng = t.getRandom();
        java.util.List<net.minecraft.world.item.ItemStack> drops = new java.util.ArrayList<>();
        if (mightiest) drops.add(new net.minecraft.world.item.ItemStack(com.eternia.dungeons.DungeonItems.EPIC.get()));
        else if (rng.nextFloat() < .6f) drops.add(new net.minecraft.world.item.ItemStack(com.eternia.dungeons.DungeonItems.RARE.get()));
        if (mightiest && rng.nextFloat() < .35f) drops.add(com.eternia.dungeons.DungeonKeyFragmentItem.of(1 + rng.nextInt(3)));
        for (var s : drops) t.spawnAtLocation(w, s);
    }

    /** Unleashes a counterpulse when pressure and recovery allow it. Returns the pulse type or an empty string. */
    public static String act(ServerLevel w, LivingEntity t, boolean force) {
        var d = t.getPersistentData();
        long now = w.getGameTime();
        if (now < d.getLongOr("eternia_tao_pulse_ready", 0L)) return "";
        if (!force && d.getIntOr("eternia_tao_pressure", 0) < PRESSURE) return "";
        double reach = 2.5 + t.getBbWidth();
        var near = w.getEntitiesOfClass(LivingEntity.class, t.getBoundingBox().inflate(reach), x -> x != t && x.isAlive() && !(x instanceof Mob m && m.getTarget() != t && !(x instanceof Player)));
        var hidden = w.getEntitiesOfClass(Player.class, t.getBoundingBox().inflate(16), p -> p.isInvisible() || p.isShiftKeyDown());
        String did;
        if (!hidden.isEmpty()) {
            for (Player p : hidden) { p.removeEffect(MobEffects.INVISIBILITY); p.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0)); }
            w.playSound(null, t.blockPosition(), SoundEvents.WARDEN_SNIFF, SoundSource.HOSTILE, 1f, .7f);
            did = "resonance";
        } else if (near.size() >= 2) {
            for (LivingEntity x : near) {
                Vec3 away = x.position().subtract(t.position()).multiply(1, 0, 1);
                if (away.lengthSqr() < .01) away = new Vec3(1, 0, 0);
                x.hurtServer(w, t.damageSources().mobAttack(t), 4f);
                x.knockback(1.2, -away.x, -away.z, t.damageSources().mobAttack(t), 0f);
                x.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1));
            }
            w.sendParticles(ParticleTypes.SWEEP_ATTACK, t.getX(), t.getY() + .5, t.getZ(), 10, reach * .5, .2, reach * .5, 0);
            w.playSound(null, t.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 1.2f, .8f);
            did = "shockwave";
        } else if (!near.isEmpty()) {
            for (LivingEntity x : near) {
                Vec3 away = x.position().subtract(t.position()).multiply(1, 0, 1);
                if (away.lengthSqr() < .01) away = new Vec3(1, 0, 0);
                x.knockback(.8, -away.x, -away.z, t.damageSources().mobAttack(t), 0f);
            }
            w.sendParticles(ParticleTypes.POOF, t.getX(), t.getY() + .3, t.getZ(), 12, reach * .4, .1, reach * .4, .02);
            did = "displace";
        } else return "";
        d.putInt("eternia_tao_pressure", 0);
        d.putLong("eternia_tao_pulse_ready", now + GAP);
        return did;
    }

    /** CI: Delta Maw absorbs one harmful effect; later effects land until its ward reforms. Its surge has a recovery time. */
    public static String test(ServerLevel w, ServerPlayer player) {
        var b = eternia.creature.Creatures.BEASTS.get("delta_maw").get().create(w, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        var pig1 = net.minecraft.world.entity.EntityTypes.PIG.create(w, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        var pig2 = net.minecraft.world.entity.EntityTypes.PIG.create(w, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        if (b == null || pig1 == null || pig2 == null) return "legendary: could not spawn";
        Vec3 at = player.position().add(40, 0, 40);
        int y = w.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) at.x, (int) at.z);
        b.snapTo(at.x, y, at.z, 0, 0); pig1.snapTo(at.x + 1.2, y, at.z, 0, 0); pig2.snapTo(at.x - 1.2, y, at.z, 0, 0);
        w.addFreshEntity(b); w.addFreshEntity(pig1); w.addFreshEntity(pig2);
        pig1.setTarget(b); pig2.setTarget(b);
        StringBuilder took = new StringBuilder();
        for (int i = 0; i < 4; i++) { b.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 200, 0)); took.append(b.hasEffect(MobEffects.SLOWNESS) ? "Y" : "n"); b.removeEffect(MobEffects.SLOWNESS); }
        boolean helpful = b.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0));
        String a1 = act(w, b, true), a2 = act(w, b, true), a3 = act(w, b, true);
        String r = "legendary: delta_maw is legendary " + is(b) + ", effects taken " + took + " (ward absorbs first; later ones land), helpful effect allowed " + helpful
            + ", " + resistances(b) + " ward charges; successive pulses: " + a1 + " / " + a2 + " / " + (a3.isEmpty() ? "spent" : a3)
            + "; a pig is not legendary " + !is(pig1);
        b.discard(); pig1.discard(); pig2.discard();
        return r;
    }
}
