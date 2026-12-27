package com.eternia.glory.shop;

import com.eternia.glory.GloryInventory;
import com.eternia.glory.GloryLedger;
import com.eternia.glory.GloryMath;
import net.minecraft.server.level.ServerPlayer;

/** What a player can spend: the God Coins in their Glory bank first, then the ones they carry. */
public final class Purse {
    private Purse() {}

    public static long bank(ServerPlayer p) { return GloryLedger.get(p.level().getServer()).balance(p.getUUID()); }

    public static long total(ServerPlayer p) {
        long bank = bank(p), carried = GloryInventory.count(p);
        return bank > Long.MAX_VALUE - carried ? Long.MAX_VALUE : bank + carried;
    }

    /** Takes the whole price or nothing. */
    public static boolean spend(ServerPlayer p, long price) {
        if (price <= 0 || total(p) < price) return false;
        long fromBank = Math.min(bank(p), price), carried = price - fromBank;
        if (fromBank > 0) {
            var ledger = GloryLedger.get(p.level().getServer());
            ledger.set(p.getUUID(), GloryMath.subtract(ledger.balance(p.getUUID()), fromBank));
        }
        if (carried > 0) {
            GloryInventory.remove(p, carried);
            GloryInventory.changed(p);
        }
        return true;
    }
}
