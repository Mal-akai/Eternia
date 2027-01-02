package eternia.race;

import eternia.artisans.PlayerPoints;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForgeMod;

/** The equipment stays untouched. Synced attributes also gate client prediction and input. */
public final class NaturalWings {
    static final String POWER = "poweredGlide", BLOCK = "wingBlock", FLIGHT = "trueFlight";
    static final String AIR = "wingSeconds", FLAPS = "wingFlaps";
    static final int POWER_AT = 90, BLOCK_AT = 180, FLIGHT_AT = 600, BOOSTS = 100;
    private static final Identifier SWEEP = Physiology.id("tail_sweep");
    private static final Identifier GLIDE = Physiology.id("natural_glide"), THRUST = Physiology.id("natural_thrust"),
        GUARD = Physiology.id("natural_guard"), LIFT = Physiology.id("natural_lift");

    /** Whether this part of flying is theirs: trained, or born with it. */
    static boolean has(ServerPlayer p, String part) { return DragonKind.of(p).flier() || BeastKind.of(p) == BeastKind.HAWKFOLK || PlayerPoints.journal(p).getBooleanOr(part, false); }
    private static boolean winged(ServerPlayer p) { return Physiology.race(p).equals("dragon") || BeastKind.of(p) == BeastKind.HAWKFOLK; }
    private static String skill(ServerPlayer p) { return BeastKind.of(p) == null ? "dragon_wings" : "beast_wings"; }
    private static boolean has(Player p, Identifier id) {
        var attr = p.getAttribute(NeoForgeMod.GLIDING_FLIGHT);
        return attr != null && attr.hasModifier(id);
    }
    public static boolean powered(Player p) { return has(p, THRUST); }
    public static boolean guard(Player p) { return has(p, GUARD); }

    public static boolean sweeping(Player p) { return has(p, SWEEP); }
    static void sweep(ServerPlayer p) {
        Physiology.d(p).putLong("eternia_tail_until", p.level().getGameTime()+10);
        marker(p, SWEEP, true);
    }

    static void update(ServerPlayer p) {
        boolean open = Physiology.wings(p) && winged(p) && p.isAlive()
            && !p.isSpectator() && (DragonForm.in(p) || PlayerPoints.skills(p).contains(skill(p)))
            && !(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).getItem() instanceof eternia.dragonkind.DragonWings);
        var add = AttributeModifier.Operation.ADD_VALUE;
        var flight = p.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        boolean lifted = flight != null && flight.hasModifier(LIFT);
        boolean fly = open && (has(p, FLIGHT) || DragonForm.in(p));
        if (open != has(p, GLIDE)) Physiology.mod(p, NeoForgeMod.GLIDING_FLIGHT, GLIDE, open ? 1 : 0, add);
        marker(p, THRUST, open && has(p, POWER));
        marker(p, GUARD, open && has(p, BLOCK));
        if (fly != lifted) Physiology.mod(p, NeoForgeMod.CREATIVE_FLIGHT, LIFT, fly ? 1 : 0, add);
        if (lifted && !fly && !p.mayFly() && p.getAbilities().flying) {
            p.getAbilities().flying = false;
            p.onUpdateAbilities();
        }
    }

    private static void marker(Player p, Identifier id, boolean on) {
        var a = p.getAttribute(NeoForgeMod.GLIDING_FLIGHT);
        if (a == null || a.hasModifier(id) == on) return;
        if (on) a.addTransientModifier(new AttributeModifier(id, 0, AttributeModifier.Operation.ADD_VALUE));
        else a.removeModifier(id);
    }

    static void tick(ServerPlayer p) {
        if (sweeping(p) && p.level().getGameTime() >= Physiology.d(p).getLongOr("eternia_tail_until",0))
            marker(p, SWEEP, false);
        if (!Physiology.wings(p) && !has(p, GLIDE)) return;
        if (!winged(p)) Physiology.d(p).remove("eternia_wings");
        if (p.tickCount % 5 == 0 || !Physiology.wings(p)) update(p);
        if (!has(p, GLIDE) || p.tickCount % 20 != 0 || p.isCreative()) return;
        var j = PlayerPoints.journal(p);
        if (p.isFallFlying() && !p.onGround() && !p.isPassenger() && j.getIntOr(AIR, 0) < FLIGHT_AT) {
            j.putInt(AIR, j.getIntOr(AIR, 0) + 1);
            PlayerPoints.save(p);
        }
        if (p.getAbilities().flying && !DragonForm.in(p) && has(p, FLIGHT)
            && !eternia.power.Vitals.of(p).spendStamina(eternia.progress.MasteryRules.cost(4, eternia.progress.Mastery.level(p, skill(p)))))
            Physiology.setWings(p, false);
    }

    public static boolean boost(ServerPlayer p) {
        if (!powered(p)) return false;
        if (p.isCreative()) return true;
        if (!eternia.power.Vitals.of(p).spendStamina(2)) return false;
        var j = PlayerPoints.journal(p);
        if (j.getIntOr(FLAPS, 0) < BOOSTS) {
            j.putInt(FLAPS, j.getIntOr(FLAPS, 0) + 1);
            PlayerPoints.save(p);
        }
        return true;
    }
}
