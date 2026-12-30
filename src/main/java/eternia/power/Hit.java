package eternia.power;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.damagesource.DamageSource;

/**
 * Extra facts about one instance of damage: its element, how far it pierces resistances and barriers, and
 * whether it can be dodged. Any code that deals damage tags it here; resistances, barriers and effects read
 * it back. Replaces Tensura's damage-source mixin fields (crosswalk #12). Untagged damage is plain physical.
 */
public final class Hit {
    /** Order of the power behind the hit. Higher orders pierce lower defences. PROVISIONAL tiers. */
    public enum Order { ORDINARY, UNIQUE, ULTIMATE }

    private static final Map<DamageSource, Hit> TAGS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Hit PLAIN = new Hit();

    private Element element = Element.NONE;
    private float resistBypass, barrierBypass, armourBypass;
    private boolean undodgeable, spiritual;
    private Order order = Order.ORDINARY;

    /** The tag for this damage, created if missing. Use when dealing damage. */
    public static Hit of(DamageSource source) { return TAGS.computeIfAbsent(source, s -> new Hit()); }
    /** The tag for this damage, or a shared plain tag. Use when reading; never mutate the result. */
    public static Hit read(DamageSource source) { Hit h = TAGS.get(source); return h == null ? PLAIN : h; }

    public Hit element(Element e) { element = e == null ? Element.NONE : e; return this; }
    public Hit resistBypass(float levels) { resistBypass = Math.max(0, levels); return this; }
    public Hit barrierBypass(float levels) { barrierBypass = Math.max(0, levels); return this; }
    /** The part of the target's worn armour this hit ignores, 0 to 1. */
    public Hit armourBypass(float part) { armourBypass = Math.clamp(part, 0, 1); return this; }
    public Hit undodgeable() { undodgeable = true; return this; }
    /** The hit also wounds the soul (Spirit). */
    public Hit spiritual() { spiritual = true; return this; }
    public Hit order(Order o) { order = o == null ? Order.ORDINARY : o; return this; }

    public Element element() { return element; }
    public float resistBypass() { return resistBypass; }
    public float armourBypass() { return armourBypass; }
    public float barrierBypass() { return barrierBypass; }
    public boolean isUndodgeable() { return undodgeable; }
    public Order order() { return order; }
    public boolean isSpiritual() { return spiritual; }
    public boolean magical() { return element.magical() || order != Order.ORDINARY; }
}
