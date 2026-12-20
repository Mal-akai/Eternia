package eternia.power;

import com.mojang.serialization.Codec;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * Per-entity elemental resistances, shared by races, skills, gear and effects. Levels: 0 none,
 * 1 RESIST (half damage), 2 NULLIFY (no damage). A hit's {@link Hit#resistBypass()} lowers the level it faces.
 * Replaces Tensura's resist skills (crosswalk #12). PROVISIONAL scale.
 */
public final class Resistances {
    private Resistances() {}
    public static final int RESIST = 1, NULLIFY = 2;
    public static final Codec<Map<Element, Integer>> CODEC = Codec.unboundedMap(
        Codec.STRING.xmap(Element::valueOf, Element::name), Codec.INT);

    public static int level(LivingEntity e, Element el) {
        Map<Element, Integer> m = e.getData(Power.RESISTANCES);
        return m.getOrDefault(el, 0);
    }
    public static void set(LivingEntity e, Element el, int level) {
        var m = new EnumMap<Element, Integer>(Element.class);
        m.putAll(e.getData(Power.RESISTANCES));
        if (level <= 0) m.remove(el); else m.put(el, Math.min(NULLIFY, level));
        e.setData(Power.RESISTANCES, m);
    }
    /** Resistance level this hit actually faces, after bypass. */
    public static int facing(LivingEntity target, DamageSource source) {
        Hit h = Hit.read(source);
        return Math.max(0, level(target, h.element()) - (int) Math.floor(h.resistBypass()));
    }
    /** Whether the target fully nullifies this hit. */
    public static boolean nullifies(LivingEntity target, DamageSource source) { return facing(target, source) >= NULLIFY; }
    /** Damage multiplier the target's resistance applies to this hit. */
    public static float multiplier(LivingEntity target, DamageSource source) {
        return switch (facing(target, source)) { case 0 -> 1f; case RESIST -> .5f; default -> 0f; };
    }
}
