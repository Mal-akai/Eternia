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
    /** Body ranks earned and not spent yet. */
    public static int freeRanks(ServerPlayer p) { return Cultivation.freeRanks(journal(p)); }
    public static int free(ServerPlayer p) { var d = d(p); return Cultivation.naturalFree(d) + Cultivation.fusedFree(d); }

    /** Adds natural points (admin and test use). */
    public static void grant(ServerPlayer p, int amount) {
        var d = d(p); d.putInt("naturalPP", Math.min(Cultivation.POINT_CAP, Cultivation.natural(d) + Math.max(0, amount))); dirty(p);
    }

    /** Raw natural balance and raw Magika credit, even while a Monarch is absent. No training, XP, or Tao price. */
    public record SunDropGrant(int physical,int magika,boolean dormant) {}
    static SunDropGrant sunDrop(CompoundTag d) {
        Cultivation.init(d);
        int body=Cultivation.natural(d), magic=Math.clamp(d.getIntOr("workers",0),0,Cultivation.POINT_CAP);
        int pp=Math.min(1,Cultivation.POINT_CAP-body),mp=Math.min(1,Cultivation.POINT_CAP-magic);
        d.putInt("naturalPP",body+pp);d.putInt("workers",magic+mp);
        return new SunDropGrant(pp,mp,!Cultivation.monarch(d));
    }
    public static SunDropGrant goldenSunDrop(ServerPlayer p) { var grant=sunDrop(d(p));dirty(p);return grant; }
    public static boolean canEatSunDrop(ServerPlayer p) {
        var data=d(p);return Energy.survival(p)&&!eternia.creation.Creation.pending(p)
            &&(Cultivation.natural(data)<Cultivation.POINT_CAP||data.getIntOr("workers",0)<Cultivation.POINT_CAP);
    }
    public static String testSunDrop() {
        for(boolean monarch:new boolean[]{false,true})for(int n:new int[]{0,49,50000,Cultivation.POINT_CAP-1,Cultivation.POINT_CAP}){
            var d=new CompoundTag();d.putInt("cultivationVersion",1);d.putBoolean("monarch",monarch);
            d.putInt("naturalPP",n);d.putInt("workers",n);d.putInt("tao",100);d.putLong("nextWorkout",99999);
            var g=sunDrop(d);int expected=Math.min(1,Cultivation.POINT_CAP-n);
            if(g.physical!=expected||g.magika!=expected||g.dormant==monarch||Cultivation.natural(d)!=n+expected
                ||d.getIntOr("workers",0)!=n+expected||d.getIntOr("tao",0)!=100||d.getLongOr("nextWorkout",0)!=99999)
                throw new IllegalStateException("Golden Sun Drop fixed-point rule");
        }
        return "Golden Sun Drops OK: exact raw points, dormant Magika, cost and cap";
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
    /** Rank of Melee strength, or what the soul gives in its place. */
    public static double strengthRank(ServerPlayer p) { return Body.reach(d(p), 2); }
    /** Rank of one of the 8 body stats, or what the soul gives in its place. */
    public static int bodyRank(ServerPlayer p, int stat) { return (int) Body.reach(d(p), stat); }
    /** Whether the soul is mending a rested body right now. */
    public static boolean mending() { return Cultivation.mending; }
    /** What the soul tree adds to the Mana and Stamina that skills are paid with. */
    public static void treePools(ServerPlayer p, int mana, int stamina) {
        var d = d(p);
        if (d.getIntOr("treeMana", 0) == mana && d.getIntOr("treeStamina", 0) == stamina) return;
        d.putInt("treeMana", mana); d.putInt("treeStamina", stamina); dirty(p);
    }
    /** Magika circuit multipliers (general, any affinity): effect duration, magical damage, healing/shields, Mana cooldowns, magical damage taken. */
    public static double circuitDuration(ServerPlayer p) { return Circuits.duration(d(p)); }
    public static double circuitPower(ServerPlayer p) { return Circuits.power(d(p)); }
    public static double circuitSupport(ServerPlayer p) { return Circuits.support(d(p)); }
    public static double circuitCooldown(ServerPlayer p) { return Circuits.cooldown(d(p)); }
    public static double circuitWard(ServerPlayer p) { return Circuits.ward(d(p)); }
    /** Using a Stamina skill trains the body, and a Mana skill trains Magika (see {@link Training}). */
    public static boolean payStamina(ServerPlayer p, int n) { boolean ok = Cultivation.payStamina(d(p), n); if (ok) { dirty(p); if (n > 0) Training.exercise(p, Training.Kind.BODY); } return ok; }
    /** What is left of a player's Stamina, 0 to 100. */
    public static float vigor(ServerPlayer p) { return 100f * stamina(p) / Math.max(1, staminaMax(p)); }
    /**
     * A fight move takes this many hundredths of the whole Stamina, or what is left of it: a share, so a new player and a
     * veteran can do equally much. It teaches the body nothing by itself, or dodging on the spot would earn points.
     */
    public static void exert(ServerPlayer p, float percent) {
        var d = d(p); int had = Cultivation.stamina(d);
        d.putInt("stamina", Math.max(0, had - Math.max(1, Math.round(Cultivation.staminaMax(d) * percent / 100))));
        d.putLong("lastExertion", Meditation.clock(p)); dirty(p);
    }
    public static boolean payMana(ServerPlayer p, int n) { boolean ok = Cultivation.payMana(d(p), n); if (ok) { dirty(p); if (n > 0) Training.exercise(p, Training.Kind.MAGIKA); } return ok; }
    /** A lesson from a teacher: worth this many exercises at once. Returns false if it teaches this soul nothing. */
    public static boolean lesson(ServerPlayer p, boolean magika, int worth) {
        var kind = magika ? Training.Kind.MAGIKA : Training.Kind.BODY;
        if (magika && !Cultivation.monarch(d(p))) return false;
        for (int i = 0; i < worth; i++) { d(p).remove(kind.next); Training.exercise(p, kind); }
        return true;
    }
    /** Points of both kinds at once, such as for a boss. A free soul gets Tao in their place, one without a Monarch half as many Physical Points for the Magika. Says what came of it. */
    public static String award(ServerPlayer p, int each) { return Training.award(p, each); }
    public static int naturalPoints(ServerPlayer p) { return Cultivation.natural(d(p)); }
    /** Launch test for how points are earned. */
    public static String testTraining(ServerPlayer p) { return Training.test(p); }
    /** Death: this share (0 to 1) of the Tao held now stays with the body. Returns how much. */
    public static int leaveTao(ServerPlayer p, double share) {
        var d = d(p); int now = Tao.current(d), left = (int) Math.floor(now * share);
        if (left > 0) { d.putInt("taoLeft", now - left); dirty(p); }
        return left;
    }
    /** The Tao comes back with the body. What the soul has no room for goes to Gaia's sun. */
    public static void returnTao(ServerPlayer p, int amount) {
        int got = Tao.restore(d(p), amount, false);
        if (got > 0) dirty(p);
        eternia.life.GaiaSun.get(p.level().getServer()).overflow(amount - got);
    }
    public static void restoreStamina(ServerPlayer p, int n) {
        var d = d(p); d.putInt("stamina", Math.min(Cultivation.staminaMax(d), Cultivation.stamina(d) + Math.max(0, n))); dirty(p);
    }
    public static void restoreMana(ServerPlayer p, int n) {
        if (eternia.science.Voids.over(p)) return;   // whatever gives it, a void takes it at once
        var d = d(p); int now = Cultivation.mana(d), then = Math.min(Cultivation.manaMax(d), now + Math.max(0, n));
        if (then != now) { d.putInt("manaBalance", then); dirty(p); }
    }
    /** Mana and Tao run out into land that has none: this share (0 to 1) of what fits goes at once. Nothing is earned by it and no maximum changes. */
    public static void drain(ServerPlayer p, double share) {
        var d = d(p); int mana = Cultivation.mana(d), tao = Tao.current(d);
        if (mana == 0 && tao == 0) return;
        d.putInt("manaBalance", Math.max(0, mana - Math.max(3, (int) Math.ceil(Cultivation.manaMax(d) * share))));
        d.putInt("taoLeft", Math.max(0, tao - Math.max(3, (int) Math.ceil(Math.max(tao, Tao.max(d)) * share))));
        dirty(p);
    }
    /** A newborn starts with full Stamina and Mana. */
    public static void fill(ServerPlayer p) { var d = d(p); d.putInt("stamina", Cultivation.staminaMax(d)); d.putInt("manaBalance", Cultivation.manaMax(d)); dirty(p); }
    /** Refills up to this share (0 to 1) of the soul's Tao, never past its maximum. Returns how much came back. */
    public static int restoreTao(ServerPlayer p, double share) {
        if (eternia.science.Voids.over(p)) return 0;
        int got = Tao.restore(d(p), (int) Math.ceil(Tao.max(d(p)) * share), false); if (got > 0) dirty(p); return got;
    }
    /** Whether Magika (Mana) is open to this player: canon gates it behind the Monarch route. */
    public static boolean monarch(ServerPlayer p) { return Cultivation.monarch(d(p)); }

    // ---- Soul tree ledger (Noxys, 20 Dec 2026): soul points come from maximum-Tao milestones after the seal lifts. ----

    public static boolean sealed(ServerPlayer p) { return Tao.sealed(d(p)); }
    /** Whether this soul gave up its points for good. */
    public static boolean ascended(ServerPlayer p) { return Tao.ascended(d(p)); }
    /** Every trained rank, spent or not, {@link eternia.power.Scaling#MOST_RANKS} at most. */
    public static int trained(ServerPlayer p) { return Cultivation.ranks(d(p)); }
    /** All ranks and points become maximum Tao and the seal is gone. No way back. Returns the new maximum. */
    public static int ascend(ServerPlayer p) {
        int tao = Cultivation.ascend(d(p));
        dirty(p); body(p); fill(p); eternia.progress.Progress.sync(p);
        return tao;
    }

    /** Launch-test hook: spend one Physical Point on a body stat through the real investment rules. */
    public static String testInvest(ServerPlayer p, int stat) {
        var d = d(p); int before = d.getIntOr("body", 0);
        boolean ok = Cultivation.invest(d, Circuits.replace(before, stat, Body.rank(before, stat) + 1), d.getIntOr("allocation", 0), d.getIntOr("circuits", 0));
        if (ok) { dirty(p); Body.apply(p, d); }
        return "invest " + (ok ? "accepted" : "rejected") + ", stat " + stat + " rank " + Body.rank(before, stat) + " -> " + Body.rank(d.getIntOr("body", 0), stat) + ", ranks left " + Cultivation.freeRanks(d);
    }
    /** True once Systemus has returned to this world (its Character interface only exists then). */
    public static boolean systemus(ServerPlayer p) { return Meditation.get(p).systemus; }
    /** The soul's own maximum (milestones use this, not perk bonuses). */
    public static int taoBase(ServerPlayer p) { return Tao.max(d(p)); }

    /** Soul points earned by a maximum Tao: 5 per 100 up to 1,000, then 5 per 250. PROVISIONAL. */
    public static int soulPointsFor(int max) {
        if (max < 100) return 0;
        return 5 * (Math.min(max, 1000) / 100) + 5 * (Math.max(0, max - 1000) / 250);
    }

    /** Highest unsealed maximum ever reached (points are not lost when Tao is). Updated by {@link #soulTick}. */
    public static int soulPeak(ServerPlayer p) { return d(p).getIntOr("soulPeak", 0); }
    public static int soulEarned(ServerPlayer p) { return soulPointsFor(soulPeak(p)); }
    public static int soulFree(ServerPlayer p) { return soulEarned(p) - d(p).getIntOr("soulSpent", 0); }

    public static List<String> soulNodes(ServerPlayer p) {
        var out = new ArrayList<String>();
        for (String e : d(p).getStringOr("soulNodes", "").split(",")) if (!e.isEmpty()) out.add(e);
        return out;
    }

    public static boolean buySoul(ServerPlayer p, String id, int cost) {
        var d = d(p);
        if (cost < 0 || soulFree(p) < cost || soulNodes(p).contains(id)) return false;
        String list = d.getStringOr("soulNodes", "");
        d.putString("soulNodes", (list.isEmpty() ? "" : list + ",") + id);
        d.putInt("soulSpent", d.getIntOr("soulSpent", 0) + cost);
        dirty(p);
        return true;
    }

    /** Universal skills learned from books. */
    public static List<String> skills(ServerPlayer p) {
        var out = new ArrayList<String>();
        for (String e : d(p).getStringOr("skills", "").split(",")) if (!e.isEmpty()) out.add(e);
        return out;
    }
    public static boolean learn(ServerPlayer p, String skill) {
        if (skills(p).contains(skill)) return false;
        var d = d(p); String list = d.getStringOr("skills", "");
        d.putString("skills", (list.isEmpty() ? "" : list + ",") + skill); dirty(p); return true;
    }

    /**
     * Once a second: refund the old Arts tree once (its Physical Points go back), record the soul's peak, apply the
     * Tao perks of the soul tree. Returns true if a new milestone was reached (so the caller can tell the player).
     */
    public static boolean soulTick(ServerPlayer p, double taoMaxBonus, double regenPerMinute) {
        var d = d(p); boolean changed = false, milestone = false;
        if (d.getIntOr("treeVersion", 0) < 2) {
            d.remove("treeNodes"); d.remove("treeNatural"); d.remove("treeFused"); d.putInt("treeVersion", 2); changed = true;
        }
        int bonus = Tao.sealed(d) ? 0 : (int) taoMaxBonus;
        if (d.getIntOr("taoBonus", 0) != bonus) { d.putInt("taoBonus", bonus); changed = true; }
        if (!Tao.sealed(d)) {
            int base = Tao.max(d) - bonus;
            if (base > d.getIntOr("soulPeak", 0)) {
                milestone = soulPointsFor(base) > soulPointsFor(d.getIntOr("soulPeak", 0)) || (d.getIntOr("soulPeak", 0) < 100 && base >= 100);
                d.putInt("soulPeak", base); changed = true;
            }
            if (regenPerMinute > 0) {
                double carry = d.getDoubleOr("soulRegenCarry", 0) + regenPerMinute / 60.0;
                int whole = (int) carry;
                if (whole > 0 && Tao.restore(d, whole, false) > 0) changed = true;
                d.putDouble("soulRegenCarry", carry - whole);
            }
        }
        if (changed) dirty(p);
        return milestone;
    }

    // ---- Character creation (#34): the player's soul journal, for eternia.creation. ----

    /** The player's soul journal (server-authoritative). Call {@link #save} after changing it. */
    public static CompoundTag journal(ServerPlayer p) { return d(p); }
    public static void save(ServerPlayer p) { dirty(p); }
    /** An empty journal, as /eternia admin reset gives: the same soul without its progress, or a new soul that has yet to be made. */
    public static void startOver(ServerPlayer p, boolean newSoul) { AdminCore.reset(p.createCommandSourceStack().withSuppressedOutput(), p, newSoul); }
    /** Launch-test hook: the world forgets this player, which frees their Word for others. */
    public static void forget(ServerPlayer p) { Meditation.forget(p); }
    /** Launch-test hook: this player's journal as the world save would write it. */
    public static CompoundTag savedJournal(ServerPlayer p) {
        return Meditation.get(p).save(new CompoundTag(), null).copy().getCompoundOrEmpty("players").getCompoundOrEmpty(p.getStringUUID());
    }

    /**
     * RP death is different from an ordinary Minecraft death: no loot drops, no keepInventory bypass,
     * no old starter kit, and no retained soul journal. Shared world and account permissions stay intact.
     */
    public static void reincarnate(ServerPlayer p) { eternia.family.Heirs.ended(p); reincarnate(p, false); }
    /** {@code heir}: a child carries on, so belongings, money and the bodies that wait somewhere stay. */
    public static void reincarnate(ServerPlayer p, boolean heir) {
        var next = AdminCore.resetData(d(p), true, Meditation.clock(p));
        eternia.unique.Uniques.leave(p);
        p.closeContainer();
        p.stopUsingItem();
        Meditation.cancel(p); Artisans.sessions.remove(p.getUUID()); Cultivation.positions.remove(p);
        if(!heir){p.getInventory().clearContent(); p.getEnderChestInventory().clearContent();}
        p.experienceLevel=0; p.experienceProgress=0; p.totalExperience=0;
        if(!heir){
            var currency=com.eternia.glory.GloryLedger.get(p.level().getServer());
            currency.set(p.getUUID(),0);
            currency.setOrdinary(p.getUUID(),0);
        }
        p.removeData(eternia.progress.Progress.SLOTTED);
        p.removeData(eternia.power.Power.VITALS); p.removeData(eternia.power.Power.RESISTANCES);
        p.removeData(eternia.evolution.Evolution.PAST); eternia.look.Self.forget(p);
        eternia.guide.Guide.forget(p); eternia.codex.Discovery.forget(p); eternia.hunt.Bounties.forget(p); eternia.folk.Civic.forget(p); eternia.story.Story.forget(p); eternia.maker.Quests.forget(p);
        // Forget character-local Eternia flags, not other mods' data, operator tags or server permissions.
        var persistent=p.getPersistentData();
        for(String k:java.util.List.copyOf(persistent.keySet())) if(k.startsWith("eternia_")&&!(heir&&k.equals("eternia_fallen")))persistent.remove(k);
        var kept=persistent.getCompoundOrEmpty(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);
        for(String k:java.util.List.copyOf(kept.keySet())) if(k.startsWith("eternia_")&&!(heir&&k.equals("eternia_fallen")))kept.remove(k);
        p.removeAllEffects(); p.setAbsorptionAmount(0); p.clearFire();
        p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);p.fallDistance=0;
        p.getFoodData().setFoodLevel(20);p.getFoodData().setSaturation(5);
        p.setRespawnPosition(null,false);
        Meditation.replaceJournal(p,next);
        body(p); fill(p); Resistance.sync(p); eternia.progress.Progress.sync(p);
        p.setHealth(p.getMaxHealth());
        eternia.creation.Creation.rebirth(p);
    }

    /** Writes down how many free ranks this soul already has. Call before its background changes. */
    public static void settleGranted(ServerPlayer p) { d(p).putInt("grantedRanks", Cultivation.granted(d(p))); }

    /** Everything that shapes the body, at once: Tao and trained ranks, race, and the soul tree. */
    public static void body(ServerPlayer p) {
        Body.apply(p, d(p));
        eternia.progress.Buffs.apply(p);
        eternia.race.Physiology.passives(p, eternia.race.Physiology.race(p));
        eternia.progress.Progress.apply(p);
    }

    /** One trained rank in a body stat, earned by a background (natural, not bought with points). */
    public static void grantRank(ServerPlayer p, int stat) {
        var d = d(p);
        int body = d.getIntOr("body", 0), rank = Body.rank(body, stat);
        if (rank >= 10) return;
        d.putInt("body", Circuits.replace(body, stat, rank + 1));
        int nat = d.getIntOr("naturalBody", 0), granted = Cultivation.granted(d);
        d.putInt("naturalBody", Circuits.replace(nat, stat, Body.rank(nat, stat) + 1));
        d.putInt("grantedRanks", granted + 1);
        dirty(p); Body.apply(p, d);
    }
}
