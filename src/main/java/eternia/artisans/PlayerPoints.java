package eternia.artisans;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/**
 * Public bridge from the core's point and energy ledgers (the player journal) to shared systems such as the
 * skill tree and the ability engine. Tree purchases are recorded in the same ledger as Anatomy ranks, so every
 * screen agrees on how many points are free. Natural points are spent first, then fused (Monarch) points; nodes
 * bought with fused points are lost if the Monarch attachment is severed, like fused Anatomy ranks.
 */
public final class PlayerPoints {
    private PlayerPoints() {}

    private static CompoundTag d(ServerPlayer p) { return Meditation.journal(p); }
    private static void dirty(ServerPlayer p) { Meditation.get(p).setDirty(); Energy.sync(p); }

    /** Spendable points (natural + fused). */
    public static int free(ServerPlayer p) { var d = d(p); return Cultivation.naturalFree(d) + Cultivation.fusedFree(d); }

    /** Adds natural points (admin and test use). */
    public static void grant(ServerPlayer p, int amount) {
        var d = d(p); d.putInt("naturalPP", Math.min(Cultivation.POINT_CAP, Cultivation.natural(d) + Math.max(0, amount))); dirty(p);
    }

    /** Learned tree nodes, in purchase order. */
    public static List<String> nodes(ServerPlayer p) {
        var out = new ArrayList<String>();
        for (String e : d(p).getStringOr("treeNodes", "").split(",")) if (!e.isEmpty()) out.add(e.split(":")[0]);
        return out;
    }

    /** Pays {@code cost} points for node {@code id}. Returns false, changing nothing, if there are not enough. */
    public static boolean buy(ServerPlayer p, String id, int cost) {
        var d = d(p);
        int nat = Cultivation.naturalFree(d), fus = Cultivation.fusedFree(d);
        if (cost < 0 || nat + fus < cost || nodes(p).contains(id)) return false;
        int fromNatural = Math.min(nat, cost), fromFused = cost - fromNatural;
        d.putInt("treeNatural", d.getIntOr("treeNatural", 0) + fromNatural);
        d.putInt("treeFused", d.getIntOr("treeFused", 0) + fromFused);
        String list = d.getStringOr("treeNodes", "");
        d.putString("treeNodes", (list.isEmpty() ? "" : list + ",") + id + ":" + fromNatural + ":" + fromFused);
        dirty(p);
        return true;
    }

    /** Severing the Monarch attachment removes nodes paid for with fused points. */
    static void dropFusedNodes(CompoundTag d) {
        var keep = new ArrayList<String>();
        for (String e : d.getStringOr("treeNodes", "").split(",")) {
            if (e.isEmpty()) continue;
            String[] f = e.split(":");
            if (f.length < 3 || Integer.parseInt(f[2]) == 0) keep.add(e);
        }
        d.putString("treeNodes", String.join(",", keep));
        d.putInt("treeFused", 0);
    }

    public static int stamina(ServerPlayer p) { return Cultivation.stamina(d(p)); }
    public static int staminaMax(ServerPlayer p) { return Cultivation.staminaMax(d(p)); }
    public static int mana(ServerPlayer p) { return Cultivation.mana(d(p)); }
    public static int manaMax(ServerPlayer p) { return Cultivation.manaMax(d(p)); }
    public static boolean payStamina(ServerPlayer p, int n) { boolean ok = Cultivation.payStamina(d(p), n); if (ok) dirty(p); return ok; }
    public static boolean payMana(ServerPlayer p, int n) { boolean ok = Cultivation.payMana(d(p), n); if (ok) dirty(p); return ok; }
    public static void restoreStamina(ServerPlayer p, int n) {
        var d = d(p); d.putInt("stamina", Math.min(Cultivation.staminaMax(d), Cultivation.stamina(d) + Math.max(0, n))); dirty(p);
    }
    /** Whether Magika (Mana) is open to this player: canon gates it behind the Monarch route. */
    public static boolean monarch(ServerPlayer p) { return Cultivation.monarch(d(p)); }
}
