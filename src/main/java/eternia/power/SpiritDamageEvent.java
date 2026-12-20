package eternia.power;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;

/**
 * Posted on the game event bus before damage to a living entity's Spirit is applied, so creatures, races and
 * gear can change it. Use {@link Power#hurtSpirit} to deal spirit damage. Replaces Tensura's spiritual hurt event.
 */
public class SpiritDamageEvent extends Event implements ICancellableEvent {
    private final LivingEntity victim;
    private final Entity attacker;
    private final DamageSource source;
    private double amount;

    public SpiritDamageEvent(LivingEntity victim, Entity attacker, DamageSource source, double amount) {
        this.victim = victim; this.attacker = attacker; this.source = source; this.amount = amount;
    }
    public LivingEntity victim() { return victim; }
    public Entity attacker() { return attacker; }
    public DamageSource source() { return source; }
    public double amount() { return amount; }
    public void setAmount(double v) { amount = Math.max(0, v); }
}
