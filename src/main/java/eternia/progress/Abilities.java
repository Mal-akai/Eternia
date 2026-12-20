package eternia.progress;

import eternia.power.Element;
import eternia.power.Hit;
import eternia.power.Status;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The ability registry. First set, all PROVISIONAL (costs, cooldowns and strength are playtest values):
 * three Force techniques (Stamina), two Magika spells (Mana, Monarch route) and two native expressions (Tao).
 */
public final class Abilities {
    private Abilities() {}
    public static final Map<String, Ability> ALL = new LinkedHashMap<>();

    private static void add(Ability a) { ALL.put(a.id(), a); }

    static {
        add(new Ability("dash", "Passing Step", "Burst forward a few blocks.", Ability.Fuel.STAMINA, 20, 60, p -> {
            Vec3 look = p.getLookAngle().multiply(1, 0, 1);
            if (look.lengthSqr() < 1e-4) return false;
            look = look.normalize().scale(1.6);
            p.setDeltaMovement(look.x, Math.max(0.25, p.getDeltaMovement().y), look.z);
            launch(p);
            sound(p, SoundEvents.ENDER_DRAGON_FLAP, 0.6f, 1.6f);
            burst(p, ParticleTypes.CLOUD, 10);
            return true;
        }));
        add(new Ability("ground_slam", "Fault Strike", "Strike the ground: damage and throw back nearby enemies.", Ability.Fuel.STAMINA, 35, 160, p -> {
            float damage = 4f + 0.5f * (float) p.getAttributeValue(Attributes.ATTACK_DAMAGE);
            int hit = 0;
            for (LivingEntity e : foes(p, 4.5)) {
                if (e.hurtServer(level(p), p.damageSources().playerAttack(p), damage)) hit++;
                push(e, p.position(), 0.9, 0.55);
            }
            level(p).playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.7f, 1.3f);
            burst(p, ParticleTypes.EXPLOSION, 3);
            return true;
        }));
        add(new Ability("iron_skin", "Rooted Stance", "Harden your body: physical damage taken is reduced for 8 seconds.", Ability.Fuel.STAMINA, 30, 400, p -> {
            p.addEffect(new MobEffectInstance(Status.PHYSICAL_BARRIER, 160, 1));
            sound(p, SoundEvents.ANVIL_LAND, 0.4f, 1.4f);
            return true;
        }));
        add(new Ability("ember_dart", "Ember Dart", "A quick bolt of fire at what you are looking at.", Ability.Fuel.MANA, 25, 40, p -> {
            LivingEntity target = aimed(p, 18);
            Vec3 eye = p.getEyePosition(), end = target != null ? target.getBoundingBox().getCenter() : eye.add(p.getLookAngle().scale(18));
            for (int i = 1; i <= 12; i++) {
                Vec3 q = eye.lerp(end, i / 12.0);
                level(p).sendParticles(ParticleTypes.FLAME, q.x, q.y, q.z, 2, 0.05, 0.05, 0.05, 0.01);
            }
            sound(p, SoundEvents.FIRECHARGE_USE, 0.7f, 1.2f);
            if (target == null) return true;
            var src = p.damageSources().playerAttack(p);
            Hit.of(src).element(Element.FIRE);
            if (target.hurtServer(level(p), src, 6f)) target.setRemainingFireTicks(Math.max(target.getRemainingFireTicks(), 60));
            return true;
        }));
        add(new Ability("frost_guard", "Frost Guard", "A shell of ice: magical damage taken is reduced for 8 seconds.", Ability.Fuel.MANA, 40, 400, p -> {
            p.addEffect(new MobEffectInstance(Status.MAGIC_BARRIER, 160, 1));
            burst(p, ParticleTypes.SNOWFLAKE, 20);
            sound(p, SoundEvents.GLASS_BREAK, 0.6f, 1.5f);
            return true;
        }));
        add(new Ability("tao_pulse", "Tao Pulse", "Release a wave of Tao that hurts and repels everything near you.", Ability.Fuel.TAO, 25, 200, p -> {
            for (LivingEntity e : foes(p, 5)) {
                var src = p.damageSources().magic();
                e.hurtServer(level(p), src, 3f);
                push(e, p.position(), 1.3, 0.3);
            }
            burst(p, ParticleTypes.END_ROD, 30);
            sound(p, SoundEvents.ENDER_DRAGON_FLAP, 0.8f, 0.7f);
            return true;
        }));
        add(new Ability("second_wind", "Second Wind", "Draw on your Tao to restore your Stamina at once.", Ability.Fuel.TAO, 15, 600, p -> {
            eternia.artisans.PlayerPoints.restoreStamina(p, eternia.artisans.PlayerPoints.staminaMax(p));
            burst(p, ParticleTypes.HAPPY_VILLAGER, 12);
            return true;
        }));
    }

    // Aristotle's batch (#26). Draft IDs are kept as ability ids so Aristotle's tables keep matching.
    static {
        add(new Ability("technique_driving_blow", "Driving Blow", "A heavy follow-through strike on the foe in front of you.", Ability.Fuel.STAMINA, 18, 60, p -> {
            LivingEntity t = target(p, p.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE));
            if (t == null) return false;
            t.hurtServer(level(p), p.damageSources().playerAttack(p), (float) p.getAttributeValue(Attributes.ATTACK_DAMAGE) + 2f);
            push(t, p.position(), 0.45, 0.1);
            sound(p, SoundEvents.ANVIL_LAND, 0.9f, 0.8f);
            return true;
        }));
        add(new Ability("technique_shoulder_drive", "Shoulder Drive", "Drive your shoulder into a close foe and stagger it.", Ability.Fuel.STAMINA, 20, 100, p -> {
            LivingEntity t = target(p, 3);
            if (t == null) return false;
            t.hurtServer(level(p), p.damageSources().playerAttack(p), 2f);
            push(t, p.position(), 0.9, 0.2);
            sound(p, SoundEvents.STONE_HIT, 0.9f, 0.9f);
            return true;
        }));
        add(new Ability("technique_sweeping_step", "Sweeping Step", "Step through and cut up to four foes in front of you. Needs a sword or axe.", Ability.Fuel.STAMINA, 30, 160, p -> {
            var held = p.getMainHandItem();
            if (!held.is(net.minecraft.tags.ItemTags.SWORDS) && !held.is(net.minecraft.tags.ItemTags.AXES)) return false;
            Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize();
            int hit = 0;
            for (LivingEntity e : foes(p, 2.5)) {
                Vec3 d = e.position().subtract(p.position()).multiply(1, 0, 1);
                if (d.lengthSqr() > 1e-4 && d.normalize().dot(look) < 0.5) continue; // front 120 degrees
                e.hurtServer(level(p), p.damageSources().playerAttack(p), 4f);
                push(e, p.position(), 0.3, 0.1);
                if (++hit >= 4) break;
            }
            level(p).sendParticles(ParticleTypes.SWEEP_ATTACK, p.getX() + look.x, p.getY() + 1, p.getZ() + look.z, 1, 0, 0, 0, 0);
            sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 1f, 1f);
            return true;
        }));
        add(new Ability("technique_falling_form", "Falling Form", "While falling, drop onto a foe within reach.", Ability.Fuel.STAMINA, 24, 140, p -> {
            if (p.onGround() || p.fallDistance < 1) return false;
            LivingEntity t = target(p, p.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE) + 1);
            if (t == null) return false;
            t.hurtServer(level(p), p.damageSources().playerAttack(p), 6f);
            push(t, p.position(), 0.3, -0.2);
            sound(p, SoundEvents.GENERIC_EXPLODE.value(), 0.8f, 1.1f);
            return true;
        }));
        add(new Ability("technique_measured_feint", "Measured Feint", "Feint to throw a close foe off balance (Weakness for 3 seconds).", Ability.Fuel.STAMINA, 15, 140, p -> {
            LivingEntity t = target(p, 3);
            if (t == null) return false;
            t.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, 60, 0), p);
            sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 0.9f, 1.3f);
            return true;
        }));
        add(bolt("spell_flowbind", "Flowbind", "A stream of water that slows its target.", 22, 100, 14, Element.WATER, 3f, ParticleTypes.SPLASH,
            SoundEvents.GENERIC_SPLASH, t -> t.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOWNESS, 60, 1))));
        add(bolt("spell_shard_rise", "Shard Rise", "A shard of stone flung at your target.", 28, 80, 12, Element.EARTH, 7f, ParticleTypes.CRIT,
            SoundEvents.DEEPSLATE_BREAK, t -> {}));
        add(bolt("spell_wind_shear", "Wind Shear", "A blade of compressed air that knocks its target back.", 25, 80, 16, Element.WIND, 5f, ParticleTypes.GUST,
            SoundEvents.ENDER_DRAGON_FLAP, null));
        add(bolt("spell_rime_pin", "Rime Pin", "A sliver of ice that chills its target.", 25, 120, 12, Element.ICE, 3f, ParticleTypes.SNOWFLAKE,
            SoundEvents.GLASS_BREAK, t -> t.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOWNESS, 80, 1))));
        add(bolt("spell_arc_needle", "Arc Needle", "A narrow bolt of lightning that paralyses for a moment.", 32, 100, 18, Element.LIGHTNING, 6f, ParticleTypes.ELECTRIC_SPARK,
            SoundEvents.TRIDENT_THUNDER.value(), t -> t.addEffect(new MobEffectInstance(Status.PARALYSIS, 20, 0))));
        add(bolt("spell_bitter_dart", "Bitter Dart", "A toxic sting that poisons its target for 4 seconds.", 30, 160, 12, null, 0f, ParticleTypes.SPORE_BLOSSOM_AIR,
            SoundEvents.WITHER_SHOOT, t -> t.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 80, 0))));
        add(bolt("spell_shadow_press", "Shadow Press", "A strike of darkness that blinds its target.", 30, 120, 14, Element.DARKNESS, 6f, ParticleTypes.SMOKE,
            SoundEvents.WITHER_SHOOT, t -> t.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.BLINDNESS, 40, 0))));
        add(new Ability("spell_dawn_mend", "Dawn Mend", "Mend your wounds: Regeneration for 6 seconds.", Ability.Fuel.MANA, 35, 240, p -> {
            if (p.getHealth() >= p.getMaxHealth()) return false;
            p.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 120, 0));
            burst(p, ParticleTypes.HAPPY_VILLAGER, 12);
            sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 1f, 1.2f);
            return true;
        }));
    }

    static { ExtraArts.register(ALL); }

    /**
     * A Magika bolt: the first foe in sight takes {@code damage} of {@code element} and, if the hit lands, {@code onHit}.
     * A null element means no damage (only the effect). A null onHit means a push instead.
     */
    static Ability bolt(String id, String name, String desc, int cost, int cooldown, double range, Element element, float damage,
                        net.minecraft.core.particles.SimpleParticleType trail, net.minecraft.sounds.SoundEvent sfx,
                        java.util.function.Consumer<LivingEntity> onHit) {
        return new Ability(id, name, desc, Ability.Fuel.MANA, cost, cooldown, p -> {
            LivingEntity t = target(p, range);
            if (t == null) return false;
            Vec3 eye = p.getEyePosition(), end = t.getBoundingBox().getCenter();
            for (int i = 1; i <= 12; i++) {
                Vec3 q = eye.lerp(end, i / 12.0);
                level(p).sendParticles(trail, q.x, q.y, q.z, 2, 0.05, 0.05, 0.05, 0.01);
            }
            sound(p, sfx, 0.7f, 1.2f);
            boolean landed = true;
            if (element != null) {
                var src = p.damageSources().indirectMagic(p, p);
                Hit.of(src).element(element);
                landed = t.hurtServer(level(p), src, damage);
            }
            if (landed) { if (onHit != null) onHit.accept(t); else push(t, p.position(), 0.6, 0.15); }
            return true;
        });
    }

    /** The foe in the player's line of sight within range, or null if there is none or it may not be hurt. */
    static LivingEntity target(ServerPlayer p, double range) {
        LivingEntity t = aimed(p, range);
        if (t == null || p.isAlliedTo(t) || t instanceof net.minecraft.world.entity.decoration.ArmorStand) return null;
        if (t instanceof ServerPlayer other && !p.canHarmPlayer(other)) return null;
        return t;
    }

    // Sensing skills (Noxys, 20 Dec 2026): Magic Sense is a Universal Skill from a book; Tao Sight comes with the soul at 100 Tao.
    static {
        add(new Ability("magic_sense", "Magic Sense", "See mana as clouds for 30 seconds: magical creatures and items glow, and the aura you look at shows how strong it is.",
            Ability.Fuel.MANA, 10, 600, p -> Sight.start(p, Sight.Kind.MANA, 600)));
        add(new Ability("tao_sight", "Soul Sight", "See Tao for 30 seconds: living souls glow, Tao-rich items shine, and the soul you look at shows how strong it is.",
            Ability.Fuel.TAO, 2, 600, p -> Sight.start(p, Sight.Kind.TAO, 600)));
    }

    static ServerLevel level(ServerPlayer p) { return (ServerLevel) p.level(); }

    static void sound(ServerPlayer p, net.minecraft.sounds.SoundEvent s, float volume, float pitch) {
        level(p).playSound(null, p.blockPosition(), s, SoundSource.PLAYERS, volume, pitch);
    }

    static void burst(ServerPlayer p, net.minecraft.core.particles.SimpleParticleType type, int n) {
        level(p).sendParticles(type, p.getX(), p.getY() + 1, p.getZ(), n, 0.6, 0.4, 0.6, 0.05);
    }

    /** Living things near the player that the player may hurt. */
    static java.util.List<LivingEntity> foes(ServerPlayer p, double radius) {
        return level(p).getEntitiesOfClass(LivingEntity.class, new AABB(p.blockPosition()).inflate(radius),
            e -> e != p && e.isAlive() && !e.isSpectator() && !p.isAlliedTo(e) && e.distanceToSqr(p) <= radius * radius
                && !(e instanceof net.minecraft.world.entity.decoration.ArmorStand)
                && !(e instanceof ServerPlayer other && !p.canHarmPlayer(other)));
    }

    /** First living thing along the player's line of sight, stopping at blocks. */
    static LivingEntity aimed(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition(), end = eye.add(p.getLookAngle().scale(range));
        var block = p.level().clip(new net.minecraft.world.level.ClipContext(eye, end, net.minecraft.world.level.ClipContext.Block.COLLIDER,
            net.minecraft.world.level.ClipContext.Fluid.NONE, p));
        end = block.getLocation();
        LivingEntity best = null; double bestDist = Double.MAX_VALUE;
        for (LivingEntity e : level(p).getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(1), e -> e != p && e.isAlive())) {
            var hit = e.getBoundingBox().inflate(0.3).clip(eye, end);
            if (hit.isPresent() && eye.distanceToSqr(hit.get()) < bestDist) { bestDist = eye.distanceToSqr(hit.get()); best = e; }
        }
        return best;
    }

    /** A player's movement is decided on their own client, so a server-side velocity change must be sent to them. */
    static void launch(ServerPlayer p) {
        p.needsSync = true;
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(p));
    }

    /** Pushes {@code e} away from {@code from}, respecting knockback resistance. */
    static void push(LivingEntity e, Vec3 from, double strength, double lift) {
        strength *= 1 - e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        if (strength <= 0) return;
        Vec3 d = e.position().subtract(from).multiply(1, 0, 1);
        if (d.lengthSqr() < 1e-4) d = new Vec3(0, 0, 1);
        d = d.normalize().scale(strength);
        e.setDeltaMovement(e.getDeltaMovement().add(d.x, lift, d.z));
        if (e instanceof ServerPlayer target) launch(target); else e.needsSync = true;
    }
}
