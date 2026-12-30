package eternia.power;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * The shared power layer: combat attributes, energy pools, damage tags, resistances and status effects that
 * every Eternia creature, race, weapon, spell and ability uses. Register once from the main mod class.
 */
public final class Power {
    private Power() {}

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, "eternia");
    public static final Supplier<AttachmentType<Vitals>> VITALS = ATTACHMENTS.register("vitals",
        () -> AttachmentType.builder(Vitals::new).serialize(Vitals.CODEC).build());
    public static final Supplier<AttachmentType<Map<Element, Integer>>> RESISTANCES = ATTACHMENTS.register("resistances",
        () -> AttachmentType.<Map<Element, Integer>>builder(() -> new EnumMap<>(Element.class)).serialize(Resistances.CODEC.fieldOf("levels"), m -> !m.isEmpty()).build());

    public static void register(IEventBus bus) {
        Vfx.register();
        Stats.ATTRIBUTES.register(bus);
        Status.EFFECTS.register(bus);
        ATTACHMENTS.register(bus);
        bus.addListener(Power::attributes);
        NeoForge.EVENT_BUS.addListener(Power::incoming);
    }

    /** Every living entity gets the Eternia stats. */
    private static void attributes(EntityAttributeModificationEvent event) {
        for (var type : event.getTypes())
            for (var stat : Stats.ATTRIBUTES.getEntries())
                if (!event.has(type, stat)) event.add(type, stat);
    }

    /** Resistances and barriers, applied to all incoming damage. */
    private static void incoming(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        DamageSource source = event.getSource();
        float amount = eternia.dev.EventHorizon.refraction(event) * Resistances.multiplier(target, source);
        // Magika circuits (general, any affinity): Power raises magical damage you deal; Ward lowers magical damage you take.
        boolean magical = source.is(net.minecraft.world.damagesource.DamageTypes.INDIRECT_MAGIC) || source.is(net.minecraft.world.damagesource.DamageTypes.MAGIC);
        // A skill also takes the rarity of its ability, the body behind it and the soul (Might).
        amount *= (float) eternia.progress.Might.hit(source, target, magical);
        if (magical && target instanceof net.minecraft.server.level.ServerPlayer victim) amount *= (float) eternia.artisans.PlayerPoints.circuitWard(victim);
        Hit hit = Hit.read(source);
        if (hit.armourBypass() > 0) event.addReductionModifier(net.neoforged.neoforge.common.damagesource.DamageContainer.Reduction.ARMOR, (container, less) -> less * (1 - hit.armourBypass()));
        // Dodge and critical hits (#28): every stat defaults to 0, so only gear and soul perks that raise them matter.
        // Crits only for player attackers for now (Dragonkind dragons resolve their own crits).
        LivingEntity attacker = source.getEntity() instanceof LivingEntity l ? l : null;
        if (attacker != null && attacker != target && !hit.isUndodgeable()) {
            double dodge = stat(target, Stats.DODGE) - stat(attacker, Stats.ACCURACY);
            if (dodge > 0 && target.getRandom().nextDouble() * 100 < Math.min(75, dodge)) { event.setCanceled(true); return; }
        }
        // Tao elemental cycles (Noxys's Tao Elemental System; rules in TaoAffinity): an elemental hit against an affinity
        // is doubled if it hinders it, halved if hindered, nothing if the target is immune. Dragons apply their own.
        if (hit.element() != Element.NONE && !(attacker instanceof eternia.dragonkind.InfernoDragon)) {
            var attack = eternia.dragonkind.TaoAffinity.of(hit.element());
            var defend = eternia.dragonkind.TaoAffinity.of(target);
            if (attack != null && defend != null) {
                double f = attack.contactDamageTo(defend);
                if (f == 0) { event.setCanceled(true); return; }
                amount *= (float) f;
            }
        }
        if (attacker != null && source.getDirectEntity() == attacker) {
            var imbued = attacker.getEffect(Status.IMBUED);
            if (imbued != null) amount += imbued.getAmplifier() + 1;
        }
        if (attacker != null && attacker.hasEffect(Status.SOUL_SANCTUM)) amount *= 1.5f;
        if (attacker instanceof net.minecraft.world.entity.player.Player && source.getDirectEntity() == attacker) {
            double crit = stat(attacker, Stats.CRIT_CHANCE);
            if (crit > 0 && attacker.getRandom().nextDouble() * 100 < Math.min(100, crit)) amount *= (float) Math.max(1, stat(attacker, Stats.CRIT_DAMAGE));
        }
        var barrier = hit.magical() ? target.getEffect(Status.MAGIC_BARRIER) : target.getEffect(Status.PHYSICAL_BARRIER);
        if (barrier != null) {
            int level = Math.max(0, barrier.getAmplifier() + 1 - (int) Math.floor(hit.barrierBypass()));
            amount *= 1f - Math.min(Status.BARRIER_MAX, Status.BARRIER_PER_LEVEL * level);
        }
        amount = eternia.dev.EventHorizon.defend(event, amount);
        if (amount <= 0) event.setCanceled(true); else event.setAmount(amount);
    }

    /**
     * Deals spirit (soul) damage, after listeners of {@link SpiritDamageEvent} adjust it.
     * Returns the damage actually dealt. Spirit reaching zero does not kill on its own yet (PROVISIONAL).
     */
    public static double hurtSpirit(LivingEntity victim, Entity attacker, DamageSource source, double amount) {
        var event = NeoForge.EVENT_BUS.post(new SpiritDamageEvent(victim, attacker, source, amount));
        if (event.isCanceled() || event.amount() <= 0) return 0;
        var v = Vitals.of(victim);
        double before = v.spirit();
        v.setSpirit(before - event.amount());
        return before - v.spirit();
    }

    static double stat(LivingEntity e, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> a) {
        var inst = e.getAttribute(a);
        return inst == null ? 0 : inst.getValue();
    }
}
