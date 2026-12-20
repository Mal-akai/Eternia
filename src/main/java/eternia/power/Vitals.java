package eternia.power;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.entity.LivingEntity;

/**
 * Current Mana, Stamina and Spirit of a living entity; the maxima are the {@link Stats} attributes.
 * Saved on the entity. Replaces Tensura's "existence" storage (crosswalk #12). Read and change it with
 * {@code Vitals.of(entity)}; values are clamped to the entity's maxima on read.
 */
public final class Vitals {
    double mana = -1, stamina = -1, spirit = -1;
    boolean noRewards;
    private LivingEntity owner;

    public static final MapCodec<Vitals> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        Codec.DOUBLE.fieldOf("mana").forGetter(v -> v.mana),
        Codec.DOUBLE.fieldOf("stamina").forGetter(v -> v.stamina),
        Codec.DOUBLE.fieldOf("spirit").forGetter(v -> v.spirit),
        Codec.BOOL.optionalFieldOf("no_rewards", false).forGetter(v -> v.noRewards)
    ).apply(i, (m, s, p, n) -> { var v = new Vitals(); v.mana = m; v.stamina = s; v.spirit = p; v.noRewards = n; return v; }));

    public static Vitals of(LivingEntity e) { Vitals v = e.getData(Power.VITALS); v.owner = e; return v; }

    private double max(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> a) {
        return owner != null && owner.getAttribute(a) != null ? owner.getAttributeValue(a) : 0;
    }
    /** Unset pools (new entity) start full. */
    private double read(double v, double max) { return v < 0 ? max : Math.min(v, max); }

    public double mana() { return read(mana, maxMana()); }
    public double stamina() { return read(stamina, maxStamina()); }
    public double spirit() { return read(spirit, maxSpirit()); }
    public double maxMana() { return max(Stats.MAX_MANA); }
    public double maxStamina() { return max(Stats.MAX_STAMINA); }
    public double maxSpirit() { return max(Stats.MAX_SPIRIT); }

    public void setMana(double v) { mana = Math.max(0, Math.min(v, maxMana())); }
    public void setStamina(double v) { stamina = Math.max(0, Math.min(v, maxStamina())); }
    public void setSpirit(double v) { spirit = Math.max(0, Math.min(v, maxSpirit())); }

    /** Rough measure of total combat energy (Mana + Stamina). PROVISIONAL, for appraisal and AI only. */
    public double appraisal() { return mana() + stamina(); }

    /** Pays {@code cost} Mana if there is enough; returns whether it was paid. */
    public boolean spendMana(double cost) { if (cost <= 0) return true; if (mana() < cost) return false; setMana(mana() - cost); return true; }
    public boolean spendStamina(double cost) { if (cost <= 0) return true; if (stamina() < cost) return false; setStamina(stamina() - cost); return true; }

    /** True for creatures whose death must give no energy reward (e.g. summoned or spawner-made). */
    public boolean noRewards() { return noRewards; }
    public void setNoRewards(boolean v) { noRewards = v; }

    /** Kept for ported code; attachments save with the entity, so nothing to do. */
    public void markDirty() {}
}
