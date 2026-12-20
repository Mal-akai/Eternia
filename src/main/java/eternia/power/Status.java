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
