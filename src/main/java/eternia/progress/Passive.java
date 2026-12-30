package eternia.progress;

import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Always on, from the Word behind an Embodiment, Lordship or Vessel, or an ability that can't evolve and is level 100 ({@link Buffs}). The text never names the Word. PROVISIONAL. */
public enum Passive {
    FIREPROOF("Fire no longer burns you.", p -> { give(p, MobEffects.FIRE_RESISTANCE); p.clearFire(); }),
    FROSTPROOF("You can't freeze, and ice never slows you.", p -> { p.setTicksFrozen(0); p.removeEffect(MobEffects.SLOWNESS); }),
    CLEAR_SIGHT("You see in the dark and can't be blinded.", p -> { give(p, MobEffects.NIGHT_VISION); p.removeEffect(MobEffects.BLINDNESS); p.removeEffect(MobEffects.DARKNESS); }),
    ROOTED("Standing on the ground, you take 5% less damage.", p -> {}),
    UNNOTICED("Creatures only notice you at half the distance.", p -> {}),
    FEATHER("Falling never hurts you.", p -> {}),
    WATERBORN("You breathe and swim in water as if born there.", p -> { give(p, MobEffects.WATER_BREATHING); if (p.isInWater()) give(p, MobEffects.DOLPHINS_GRACE); }),
    CLEAN("Poison and withering leave you within a second.", p -> { p.removeEffect(MobEffects.POISON); p.removeEffect(MobEffects.WITHER); }),
    MENDING("Outside a fight, your wounds close slowly.", p -> { if (!Builds.fighting(p) && p.tickCount % 60 == 0) p.heal(1); }),
    SWIFT("You always move faster.", p -> give(p, MobEffects.SPEED)),
    QUICK_HANDS("Your hands work faster.", p -> give(p, MobEffects.HASTE)),
    TRUE_SHOT("Your arrows and thrown weapons hit a quarter harder.", p -> {}),
    /** Me, Incorporated and See You in Court ({@link eternia.unique}). */
    DELEGATION("Your bodies cover for each other: being split slows your skills half as much.", p -> {}),
    LAWYER("You have a lawyer: breaking your own deal costs no more than it costs anyone else.", p -> {}),
    UNSHAKEN("Nothing slows or lifts you for long.", p -> { p.removeEffect(MobEffects.SLOWNESS); p.removeEffect(MobEffects.LEVITATION); });

    public final String text;
    private final Consumer<ServerPlayer> second;
    Passive(String text, Consumer<ServerPlayer> second) { this.text = text; this.second = second; }

    /** Long enough that night vision never flickers; a stronger effect already there wins. */
    private static void give(ServerPlayer p, net.minecraft.core.Holder<MobEffect> effect) {
        var has = p.getEffect(effect);
        if (has == null || has.getAmplifier() == 0 && has.getDuration() < 240) p.addEffect(new MobEffectInstance(effect, 300, 0, true, false, false));
    }

    static Passive of(ServerPlayer p) { return Buffs.passive(Packages.owned(p), Packages.level(p)); }
    static void second(ServerPlayer p) { var mine = of(p); if (mine != null) mine.second.accept(p); }

    private static final java.util.Map<ServerPlayer,Integer> STEP = new java.util.WeakHashMap<>();
    static void safeStep(ServerPlayer p) {
        p.fallDistance = 0;
        STEP.put(p, p.tickCount + 200);
    }
    static boolean rooted(LivingIncomingDamageEvent e) { return e.getEntity() instanceof ServerPlayer p && p.onGround() && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) && of(p) == ROOTED; }
    static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (!(e.getEntity() instanceof ServerPlayer p)) return;
            Integer until = STEP.get(p);
            if (until != null && (p.tickCount >= until || p.isInWater() || p.isPassenger()
                || p.onClimbable() || (p.onGround() && p.getDeltaMovement().y <= 0))) STEP.remove(p);
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> { if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 20 == 0) second(p); });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingFallEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p && STEP.remove(p) != null) e.setDamageMultiplier(0);
        });
        NeoForge.EVENT_BUS.addListener((LivingEvent.LivingVisibilityEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && of(p) == UNNOTICED) e.modifyVisibility(0.5); });
        NeoForge.EVENT_BUS.addListener((LivingIncomingDamageEvent e) -> {
            if (rooted(e)) e.setAmount(e.getAmount() * .95f);   // not the Resistance effect: its 20% on top of other buffs decided duels (MightTest)
            if (e.getEntity() instanceof ServerPlayer p && e.getSource().is(DamageTypeTags.IS_FALL) && of(p) == FEATHER) e.setCanceled(true);
            else if (e.getSource().is(DamageTypeTags.IS_PROJECTILE) && e.getSource().getEntity() instanceof ServerPlayer p) {
                double more = (of(p) == TRUE_SHOT ? .25 : 0) + Buffs.part(p, Buffs.Kind.ARROW);
                if (more > 0) e.setAmount((float) (e.getAmount() * (1 + more)));
            }
        });
    }
}
