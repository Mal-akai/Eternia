package eternia.power;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Eternia's own status effects, shared by every ability, spell, creature and weapon. Native versions of the
 * effects the modpack used from Tensura and Iron's Spells. All strengths and durations are PROVISIONAL.
 * Barrier effects are applied in {@link Power}'s damage listener.
 */
public final class Status {
    private Status() {}
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, "eternia");

    private static Identifier id(String s) { return Identifier.fromNamespaceAndPath("eternia", s); }

    /** Cannot move or swing. */
    public static final DeferredHolder<MobEffect, MobEffect> PARALYSIS = EFFECTS.register("paralysis", () -> new Plain(MobEffectCategory.HARMFUL, 0xD8D84A)
        .addAttributeModifier(Attributes.MOVEMENT_SPEED, id("paralysis"), -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
        .addAttributeModifier(Attributes.JUMP_STRENGTH, id("paralysis_jump"), -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
        .addAttributeModifier(Attributes.ATTACK_SPEED, id("paralysis_swing"), -0.9, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    /** Weakened and shaken; creatures lose their target. */
    public static final DeferredHolder<MobEffect, MobEffect> FEAR = EFFECTS.register("fear", () -> new Ticking(MobEffectCategory.HARMFUL, 0x3A2A4A, 10) {
        @Override void tick(ServerLevel level, LivingEntity e, int amp) { if (e instanceof Mob m) m.setTarget(null); }
    }.addAttributeModifier(Attributes.ATTACK_DAMAGE, id("fear"), -0.3, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    /** Dark flame that keeps burning: steady damage that can kill. */
    public static final DeferredHolder<MobEffect, MobEffect> BLACK_BURN = EFFECTS.register("black_burn", () -> new Ticking(MobEffectCategory.HARMFUL, 0x1A0F1F, 20) {
        @Override void tick(ServerLevel level, LivingEntity e, int amp) { e.hurtServer(level, e.damageSources().magic(), 2f * (amp + 1)); }
    });

    /** Poison that can kill, unlike vanilla poison. */
    public static final DeferredHolder<MobEffect, MobEffect> FATAL_POISON = EFFECTS.register("fatal_poison", () -> new Ticking(MobEffectCategory.HARMFUL, 0x2F6B1F, 15) {
        @Override void tick(ServerLevel level, LivingEntity e, int amp) { e.hurtServer(level, e.damageSources().magic(), 1.5f * (amp + 1)); }
    });

    /** Drains Mana each second. */
    public static final DeferredHolder<MobEffect, MobEffect> MANA_POISON = EFFECTS.register("mana_poison", () -> new Ticking(MobEffectCategory.HARMFUL, 0x5B2C8C, 20) {
        @Override void tick(ServerLevel level, LivingEntity e, int amp) { var v = Vitals.of(e); v.setMana(v.mana() - v.maxMana() * 0.03 * (amp + 1)); }
    });

    /** Restores Mana each second. */
    public static final DeferredHolder<MobEffect, MobEffect> MANA_REGENERATION = EFFECTS.register("mana_regeneration", () -> new Ticking(MobEffectCategory.BENEFICIAL, 0x7FA8FF, 20) {
        @Override void tick(ServerLevel level, LivingEntity e, int amp) { var v = Vitals.of(e); v.setMana(v.mana() + v.maxMana() * 0.02 * (amp + 1)); }
    });

    /** Reduces magical damage (see Power). */
    public static final DeferredHolder<MobEffect, MobEffect> MAGIC_BARRIER = EFFECTS.register("magic_barrier", () -> new Plain(MobEffectCategory.BENEFICIAL, 0x9FD4FF));
    /** Reduces physical damage (see Power). */
    public static final DeferredHolder<MobEffect, MobEffect> PHYSICAL_BARRIER = EFFECTS.register("physical_barrier", () -> new Plain(MobEffectCategory.BENEFICIAL, 0xC9B27A));

    /** Stronger blows. */
    public static final DeferredHolder<MobEffect, MobEffect> STRENGTHEN = EFFECTS.register("strengthen", () -> new Plain(MobEffectCategory.BENEFICIAL, 0xE0602A)
        .addAttributeModifier(Attributes.ATTACK_DAMAGE, id("strengthen"), 0.2, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));

    // Word effects (see eternia.word.WordPowers for the damage rules that read them). PROVISIONAL.
    /** Takes 25% more damage per level. */
    public static final DeferredHolder<MobEffect, MobEffect> EXPOSED = EFFECTS.register("exposed", () -> new Plain(MobEffectCategory.HARMFUL, 0xB0302A));
    /** Smaller: 35% less size per level. */
    public static final DeferredHolder<MobEffect, MobEffect> SHRUNK = EFFECTS.register("shrunk", () -> new Plain(MobEffectCategory.NEUTRAL, 0x8E7CC3)
        .addAttributeModifier(Attributes.SCALE, id("shrunk"), -0.35, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    /** Armour eaten away: 3 armour less per level. */
    public static final DeferredHolder<MobEffect, MobEffect> CORRODED = EFFECTS.register("corroded", () -> new Plain(MobEffectCategory.HARMFUL, 0x7A8C2E)
        .addAttributeModifier(Attributes.ARMOR, id("corroded"), -3, AttributeModifier.Operation.ADD_VALUE));
    /** Cannot be brought below 1 health. */
    public static final DeferredHolder<MobEffect, MobEffect> LAST_STAND = EFFECTS.register("last_stand", () -> new Plain(MobEffectCategory.BENEFICIAL, 0xE8C060));
    /** 30% chance per level (max 60%) to avoid a hit entirely. */
    public static final DeferredHolder<MobEffect, MobEffect> FORESIGHT = EFFECTS.register("foresight", () -> new Plain(MobEffectCategory.BENEFICIAL, 0xBFE4FF));
    /** Half of incoming damage is taken in and turned into Stamina. */
    public static final DeferredHolder<MobEffect, MobEffect> ABSORBING = EFFECTS.register("absorbing", () -> new Plain(MobEffectCategory.BENEFICIAL, 0x3FA7A0));
    /** Your blows strike 50% harder (an echo of each hit). */
    public static final DeferredHolder<MobEffect, MobEffect> ECHOING = EFFECTS.register("echoing", () -> new Plain(MobEffectCategory.BENEFICIAL, 0xC9A0FF));
    /** Cannot be knocked back. */
    public static final DeferredHolder<MobEffect, MobEffect> STEADFAST = EFFECTS.register("steadfast", () -> new Plain(MobEffectCategory.BENEFICIAL, 0x8A8A8A)
        .addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, id("steadfast"), 1.0, AttributeModifier.Operation.ADD_VALUE));
    /** When it runs out, the bearer takes 12 damage per level. */
    public static final DeferredHolder<MobEffect, MobEffect> DOOMED = EFFECTS.register("doomed", () -> new MobEffect(MobEffectCategory.HARMFUL, 0x2A0A0A) {
        @Override public boolean shouldApplyEffectTickThisTick(int duration, int amp) { return duration == 1; }
        @Override public boolean applyEffectTick(ServerLevel level, LivingEntity e, int amp) { e.hurtServer(level, e.damageSources().magic(), 12f * (amp + 1)); return true; }
    });
    /** A warded ring: hostile creatures within 6 blocks are pushed out twice a second. */
    public static final DeferredHolder<MobEffect, MobEffect> SANCTUARY = EFFECTS.register("sanctuary", () -> new Ticking(MobEffectCategory.BENEFICIAL, 0xFFF2B0, 10) {
        @Override void tick(ServerLevel level, LivingEntity e, int amp) {
            for (var m : level.getEntitiesOfClass(Mob.class, e.getBoundingBox().inflate(6), m -> m instanceof net.minecraft.world.entity.monster.Enemy && m.isAlive())) {
                var d = m.position().subtract(e.position()).multiply(1, 0, 1);
                if (d.lengthSqr() < 1e-4) continue;
                d = d.normalize().scale(0.6);
                m.setDeltaMovement(m.getDeltaMovement().add(d.x, 0.15, d.z));
                m.needsSync = true;
            }
        }
    });

    // Tao techniques (Noxys's Tao system, 20 Dec 2026). PROVISIONAL.
    /** Tao imbued into your weapon: melee hits deal (level + 1) extra damage. */
    public static final DeferredHolder<MobEffect, MobEffect> IMBUED = EFFECTS.register("imbued", () -> new Plain(MobEffectCategory.BENEFICIAL, 0x4CBCB0));
    /** Tao concealed: creatures lose track of you and Soul Sight cannot read you. */
    public static final DeferredHolder<MobEffect, MobEffect> SUPPRESSED = EFFECTS.register("suppressed", () -> new Ticking(MobEffectCategory.BENEFICIAL, 0x2B3A44, 20) {
        @Override void tick(ServerLevel level, LivingEntity e, int amp) {
            for (var m : level.getEntitiesOfClass(Mob.class, e.getBoundingBox().inflate(24), m -> m.getTarget() == e)) m.setTarget(null);
        }
    });
    // Heavyweight ({@code eternia.unique.Weight}): weight moved from one thing to another. PROVISIONAL.
    /** Its weight is somewhere else: it hangs in the air. */
    public static final DeferredHolder<MobEffect, MobEffect> WEIGHTLESS = EFFECTS.register("weightless", () -> new Plain(MobEffectCategory.NEUTRAL, 0xB9C4E0)
        .addAttributeModifier(Attributes.GRAVITY, id("weightless"), -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    /** Carrying another's weight: slower, and you sink in water. */
    public static final DeferredHolder<MobEffect, MobEffect> BURDENED = EFFECTS.register("burdened", () -> new Plain(MobEffectCategory.HARMFUL, 0x5A5668)
        .addAttributeModifier(Attributes.MOVEMENT_SPEED, id("burdened"), -0.12, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
        .addAttributeModifier(Attributes.JUMP_STRENGTH, id("burdened_jump"), -0.1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
        .addAttributeModifier(Attributes.GRAVITY, id("burdened_sink"), 0.25, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    /** Pressed down: no jumping, half speed (none at the second level), and flyers drop out of the air. */
    public static final DeferredHolder<MobEffect, MobEffect> WEIGHED = EFFECTS.register("weighed", () -> new Ticking(MobEffectCategory.HARMFUL, 0x3C3850, 2) {
        @Override void tick(ServerLevel level, LivingEntity e, int amp) {
            if (e.onGround() || e.isInWater()) return;
            var v = e.getDeltaMovement();
            if (v.y <= -0.6) return;
            e.setDeltaMovement(v.x * 0.5, -0.6, v.z * 0.5);
            if (e instanceof net.minecraft.server.level.ServerPlayer p) p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(p)); else e.needsSync = true;
        }
    }.addAttributeModifier(Attributes.MOVEMENT_SPEED, id("weighed"), -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
        .addAttributeModifier(Attributes.JUMP_STRENGTH, id("weighed_jump"), -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    /** Your Soul Sanctum: your damage is multiplied by 1.5. */
    public static final DeferredHolder<MobEffect, MobEffect> SOUL_SANCTUM = EFFECTS.register("soul_sanctum", () -> new Plain(MobEffectCategory.BENEFICIAL, 0xFFE08A));

    /** Barrier strength per level: share of matching damage removed. PROVISIONAL. */
    public static final float BARRIER_PER_LEVEL = 0.25f, BARRIER_MAX = 0.8f;

    static class Plain extends MobEffect { Plain(MobEffectCategory c, int color) { super(c, color); } }

    abstract static class Ticking extends MobEffect {
        private final int every;
        Ticking(MobEffectCategory c, int color, int every) { super(c, color); this.every = every; }
        abstract void tick(ServerLevel level, LivingEntity e, int amp);
        @Override public boolean shouldApplyEffectTickThisTick(int duration, int amp) { return duration % every == 0; }
        @Override public boolean applyEffectTick(ServerLevel level, LivingEntity e, int amp) { tick(level, e, amp); return true; }
    }
}
