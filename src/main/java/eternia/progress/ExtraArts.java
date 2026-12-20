package eternia.progress;

import eternia.artisans.PlayerPoints;
import eternia.power.Status;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** Learned, paid Arts. Values are provisional playtest tuning, not lore. */
final class ExtraArts {
    private ExtraArts() {}

    static void register(Map<String, Ability> out) {
        put(out, new Ability("technique_backstep", "Backstep", "A quick grounded retreat; no teleport.", Ability.Fuel.STAMINA, 12, 65, p -> {
            if (!p.onGround()) return reject(p, "Backstep requires solid footing");
            Vec3 back = p.getLookAngle().multiply(1, 0, 1);
            if (back.lengthSqr() < 1e-4) return false;
            back = back.normalize().scale(-0.85);
            p.setDeltaMovement(back.x, 0.15, back.z);
            Abilities.launch(p);
            Abilities.sound(p, SoundEvents.ENDER_DRAGON_FLAP, 0.45f, 1.8f);
            return true;
        }));
        put(out, new Ability("technique_edge_alignment", "Edge Alignment", "A precisely aligned sword or axe strike.", Ability.Fuel.STAMINA, 22, 100, p -> {
            if (!blade(p)) return reject(p, "Edge Alignment needs a sword or axe");
            LivingEntity t = Abilities.target(p, Math.min(4, p.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE)));
            if (t == null) return reject(p, "Aim at a foe within reach");
            if (!t.hurtServer(Abilities.level(p), p.damageSources().playerAttack(p), 1.25f * (float)p.getAttributeValue(Attributes.ATTACK_DAMAGE))) return false;
            Abilities.sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 0.9f, 1.5f);
            return true;
        }));
        put(out, new Ability("technique_low_sweep", "Low Sweep", "A low weapon strike that briefly slows a close foe.", Ability.Fuel.STAMINA, 18, 110, p -> {
            if (!blade(p)) return reject(p, "Low Sweep needs a sword or axe");
            LivingEntity t = Abilities.target(p, Math.min(3, p.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE)));
            if (t == null) return reject(p, "Aim at a close foe");
            if (!t.hurtServer(Abilities.level(p), p.damageSources().playerAttack(p), 3f)) return false;
            t.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 0), p);
            Abilities.sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8f, 0.9f);
            return true;
        }));
        spell(out, "spell_current_step", "Current Step", "Ride a brief current forward while immersed in water.", 20, 80, p -> {
            if (!p.isInWater()) return reject(p, "Current Step requires water");
            Vec3 look = p.getLookAngle().normalize().scale(0.95);
            p.setDeltaMovement(look.x, look.y, look.z);
            Abilities.launch(p);
            Abilities.sound(p, SoundEvents.GENERIC_SPLASH, 0.6f, 1.1f);
            return true;
        });
        spell(out, "spell_stone_brace", "Stone Brace", "Reinforce your body against physical strikes for 5 seconds.", 30, 320, p -> {
            if (p.hasEffect(Status.PHYSICAL_BARRIER)) return reject(p, "A physical barrier is already active");
            p.addEffect(new MobEffectInstance(Status.PHYSICAL_BARRIER, 100, 0));
            Abilities.sound(p, SoundEvents.DEEPSLATE_BREAK, 0.7f, 0.8f);
            return true;
        });
        spell(out, "spell_soft_landing", "Soft Landing", "While falling, reduce downward speed and some accumulated fall distance.", 18, 220, p -> {
            Vec3 v = p.getDeltaMovement();
            if (p.onGround() || p.fallDistance < 2 || v.y >= -0.1) return reject(p, "Soft Landing requires a fall");
            p.setDeltaMovement(v.x, v.y * 0.55, v.z);
            p.fallDistance *= 0.6f;
            Abilities.launch(p);
            Abilities.sound(p, SoundEvents.ENDER_DRAGON_FLAP, 0.5f, 1.4f);
            return true;
        });
        spell(out, "spell_antidote_veil", "Antidote Veil", "Remove ordinary poison from yourself; not fatal poison or Wither.", 25, 240, p -> {
            if (!p.removeEffect(MobEffects.POISON)) return reject(p, "No ordinary poison to cleanse");
            Abilities.sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 0.75f, 1.5f);
            return true;
        });
        spell(out, "spell_quench", "Quench", "Extinguish your own flames without granting fire immunity.", 15, 100, p -> {
            if (!p.isOnFire()) return reject(p, "You are not burning");
            p.setRemainingFireTicks(0);
            Abilities.sound(p, SoundEvents.GENERIC_SPLASH, 0.7f, 1.3f);
            return true;
        });
        spell(out, "spell_lumen_mark", "Lumen Mark", "Illuminate one visible foe for 5 seconds without damaging it.", 16, 100, p -> {
            LivingEntity t = Abilities.target(p, 16);
            if (t == null || t.hasEffect(MobEffects.GLOWING)) return reject(p, "Aim at an unmarked foe");
            if (!t.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0), p)) return false;
            Abilities.level(p).sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD,
                t.getX(), t.getY() + 0.8, t.getZ(), 12, 0.25, 0.4, 0.25, 0.025);
            Abilities.sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 1.4f);
            return true;
        });
    }

    private static void put(Map<String, Ability> out, Ability a) {
        if (out.putIfAbsent(a.id(), a) != null) throw new IllegalStateException("Duplicate Art: " + a.id());
    }

    private static void spell(Map<String, Ability> out, String id, String name, String desc, int cost, int cd, Ability.Effect effect) {
        put(out, new Ability(id, name, desc, Ability.Fuel.MANA, cost, cd, p -> {
            if (!p.isCreative() && !PlayerPoints.monarch(p)) return reject(p, "Magika requires the Monarch path");
            return effect.apply(p);
        }));
    }

    private static boolean blade(ServerPlayer p) {
        var stack = p.getMainHandItem();
        return stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES);
    }

    private static boolean reject(ServerPlayer p, String why) {
        p.sendOverlayMessage(Component.literal(why));
        return false;
    }
}
