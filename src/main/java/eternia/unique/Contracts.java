package eternia.unique;

import eternia.power.Vfx.Theme;
import eternia.progress.Abilities;
import eternia.progress.Progress;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Terms and Conditions: nothing happens to anyone who hasn't agreed, and every term binds both sides. Attacking the
 * maker counts as a signature. One deal per creature, and a broken deal is settled at once or never. Evolved into See
 * You in Court, it can also hold a hearing and pass a verdict on what a foe has really done.
 */
final class Contracts {
    private Contracts() {}
    static final String ID = "power_terms_and_conditions";
    static final double RANGE = 20, FAR = 40;

    enum Kind { TRUCE("a truce"), BAN("a ban"), PARTNERS("a partnership"), DUEL("a duel"); final String text; Kind(String t) { text = t; } }
    enum Ban { RUNNING("no running"), SHOOTING("no shooting"), HEALING("no healing"); final String text; Ban(String t) { text = t; } }
    enum Penalty { PAIN("pain"), WEIGHT("slowness"), SKILL("the loss of a skill"); final String text; Penalty(String t) { text = t; } }

    private static final class Deal {
        final ServerPlayer maker; final LivingEntity other; final Kind kind; final Ban ban; final long from, until;
        Vec3 last; int ran;
        Deal(ServerPlayer maker, LivingEntity other, Kind kind, Ban ban, long from, long until) { this.maker = maker; this.other = other; this.kind = kind; this.ban = ban; this.from = from; this.until = until; last = other.position(); }
        boolean between(LivingEntity a, LivingEntity b) { return maker == a && other == b || maker == b && other == a; }
        boolean binds(LivingEntity e) { return maker == e || other == e; }
        LivingEntity partner(LivingEntity e) { return maker == e ? other : maker; }
    }
    private static final List<Deal> DEALS = new ArrayList<>();
    /** Terms waiting for a signature. */
    private record Offer(LivingEntity to, Kind kind, Ban ban, int ticks, long until) {}
    private static final Map<UUID, Offer> OFFERS = new HashMap<>();
    /** Who attacked whom lately: "maker other" and when. */
    private static final Map<String, Long> SIGNED = new HashMap<>();
    /** A foe that just broke a deal, waiting for the maker's choice. */
    private record Broken(LivingEntity by, long until) {}
    private static final Map<UUID, Broken> BROKEN = new HashMap<>();
    /** Makers who broke their own word. */
    private static final Map<UUID, Long> SILENCED = new HashMap<>();
    private static final Map<UUID, Ban> BAN = new HashMap<>();
    private static final Map<UUID, Penalty> PENALTY = new HashMap<>();
    static final int SIGNATURE = 600, OFFERED = 400, CHOICE = 100, SILENCE = 600;

    static void skills(Map<String, Uniques.Skill> out) {
        out.put(ID + "_1", new Uniques.Skill(Theme.PHYSICAL, (p, power) -> propose(p, Kind.TRUCE, null, 20, power)));
        out.put(ID + "_2", new Uniques.Skill(Theme.PHYSICAL, (p, power) -> propose(p, Kind.BAN, ban(p), 15, power), p -> {
            if (!p.isShiftKeyDown()) return false;
            BAN.put(p.getUUID(), Ban.values()[(ban(p).ordinal() + 1) % Ban.values().length]);
            Uniques.say(p, "Fine Print now says: " + ban(p).text);
            return true; }));
        out.put(ID + "_3", new Uniques.Skill(Theme.PHYSICAL, (p, power) -> propose(p, Kind.PARTNERS, null, 30, power)));
        out.put(ID + "_4", new Uniques.Skill(Theme.PHYSICAL, (p, power) -> propose(p, Kind.DUEL, null, 15, power)));
        out.put(ID + "_form1_1", new Uniques.Skill(Theme.PHYSICAL, Contracts::session));
        out.put(ID + "_form1_2", new Uniques.Skill(Theme.PHYSICAL, (p, power) -> verdict(p)));
        out.put(ID + "_5", new Uniques.Skill(Theme.PHYSICAL, Contracts::breach, p -> {
            if (!p.isShiftKeyDown()) return false;
            PENALTY.put(p.getUUID(), Penalty.values()[(penalty(p).ordinal() + 1) % Penalty.values().length]);
            Uniques.say(p, "The price of breaking a deal is now " + penalty(p).text);
            return true; }));
    }
    // ---- See You in Court ----

    private record Court(ServerPlayer judge, ServerLevel level, Vec3 at, long until) {}
    private static final List<Court> COURTS = new ArrayList<>();
    private record Wound(UUID by, UUID to, float amount, long when) {}
    private static final List<Wound> RECORD = new ArrayList<>();
    static final double COURTROOM = 12;
    static final int EVIDENCE = 400;
    static final float WORST = 24, COSTS = 4;

    private static boolean session(ServerPlayer p, double power) {
        if (COURTS.stream().anyMatch(c -> c.judge == p)) return Uniques.refuse(p, "Court is already in session");
        COURTS.add(new Court(p, p.level(), p.position(), now(p) + Uniques.ticks(10, power)));
        for (var o : p.level().players()) if (o.distanceToSqr(p) <= COURTROOM * COURTROOM) Uniques.say(o, "Order! Nobody strikes anyone while court is in session");
        p.level().playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.ANVIL_LAND, net.minecraft.sounds.SoundSource.PLAYERS, 0.6f, 0.7f);
        return true;
    }
    /** Inside the courtroom no blow lands, and whoever tried is held in contempt. The judge too. */
    static void court(LivingIncomingDamageEvent e) {
        if (settling || !(e.getSource().getEntity() instanceof LivingEntity by) || by == e.getEntity()) return;
        for (var c : COURTS) if (c.level == by.level() && (by.position().distanceToSqr(c.at) <= COURTROOM * COURTROOM || e.getEntity().position().distanceToSqr(c.at) <= COURTROOM * COURTROOM)) {
            e.setCanceled(true);
            Uniques.effect(by, MobEffects.SLOWNESS, 60, 2); Uniques.effect(by, MobEffects.WEAKNESS, 60, 1);
            if (by instanceof ServerPlayer o) Uniques.say(o, "Contempt of court!");
            return;
        }
    }
    /** Everything someone with this ability has suffered lately is on record. */
    static void evidence(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post e) {
        if (settling || !(e.getEntity() instanceof ServerPlayer p) || !Uniques.holds(p, ID) || !(e.getSource().getEntity() instanceof LivingEntity by) || by == p || e.getHealthDamage() <= 0) return;
        RECORD.add(new Wound(by.getUUID(), p.getUUID(), e.getHealthDamage(), now(p)));
        if (RECORD.size() > 200) RECORD.remove(0);
    }
    /** The sentence is exactly what the foe did to you. An innocent one costs you the court fees. */
    private static boolean verdict(ServerPlayer p) {
        var t = Abilities.target(p, 24);
        if (t == null) return false;
        double sum = 0;
        for (var w : RECORD) if (w.by.equals(t.getUUID()) && w.to.equals(p.getUUID()) && now(p) - w.when <= EVIDENCE) sum += w.amount;
        RECORD.removeIf(w -> w.by.equals(t.getUUID()) && w.to.equals(p.getUUID()));   // nobody is tried twice
        if (sum <= 0) {
            punish(p.level(), p, null, Penalty.PAIN, COSTS);
            Uniques.say(p, "Not guilty! " + t.getName().getString() + " never hurt you, so you pay the court");
            return true;
        }
        punish(p.level(), t, p, Penalty.PAIN, (float) Math.min(WORST, sum));
        for (var side : List.of(p, t)) if (side instanceof ServerPlayer o) Uniques.say(o, "Guilty! " + t.getName().getString() + " pays back every wound");
        return true;
    }

    static Ban ban(ServerPlayer p) { return BAN.getOrDefault(p.getUUID(), Ban.RUNNING); }
    static Penalty penalty(ServerPlayer p) { return PENALTY.getOrDefault(p.getUUID(), Penalty.PAIN); }

    private static long now(LivingEntity e) { return Uniques.now(e.level()); }
    private static String signature(LivingEntity maker, LivingEntity other) { return maker.getUUID() + " " + other.getUUID(); }
    /** Whoever attacked you in the last half minute has agreed to deal with you. */
    static boolean signed(ServerPlayer p, LivingEntity e) { return SIGNED.getOrDefault(signature(p, e), -1L) > now(p); }
    static boolean dealt(LivingEntity e, Kind k) { return DEALS.stream().anyMatch(d -> d.kind == k && d.binds(e)); }

    private static boolean propose(ServerPlayer p, Kind kind, Ban ban, int seconds, double power) {
        if (SILENCED.getOrDefault(p.getUUID(), 0L) > now(p)) return Uniques.refuse(p, "You broke your word. Nobody deals with you for now");
        var t = Abilities.aimed(p, RANGE);
        if (t == null) return false;
        if (Doubles.is(t)) return Uniques.refuse(p, "Nobody there to sign");
        if (DEALS.stream().anyMatch(d -> d.binds(t))) return Uniques.refuse(p, t.getName().getString() + " already has a deal");
        int ticks = Uniques.ticks(seconds, power);
        boolean pet = t instanceof TamableAnimal a && a.isOwnedBy(p);
        if (kind == Kind.PARTNERS && !pet && !(t instanceof ServerPlayer)) return Uniques.refuse(p, "Only a player or your own pet can be a partner");
        if (kind != Kind.PARTNERS && (pet || p.isAlliedTo(t))) return Uniques.refuse(p, "That one is on your side already");
        if (pet || kind != Kind.PARTNERS && signed(p, t)) { sign(p, t, kind, ban, ticks); return true; }
        OFFERS.put(p.getUUID(), new Offer(t, kind, ban, ticks, now(p) + OFFERED));
        Uniques.say(p, "You offer " + kind.text + ". " + (kind == Kind.PARTNERS ? "They sign by sneaking" : "Attacking you signs it"));
        if (t instanceof ServerPlayer o) Uniques.say(o, p.getScoreboardName() + " offers " + kind.text + (ban == null ? "" : " (" + ban.text + ")") + ". " + (kind == Kind.PARTNERS ? "Sneak to sign" : "Attack them and you have signed"));
        return true;
    }
    private static void sign(ServerPlayer p, LivingEntity t, Kind kind, Ban ban, int ticks) {
        OFFERS.remove(p.getUUID());
        DEALS.add(new Deal(p, t, kind, ban, now(p), now(p) + ticks));
        if (kind == Kind.TRUCE && t instanceof Mob m && m.getTarget() == p) Uniques.forget(m);
        if (kind == Kind.DUEL && t instanceof Mob m) Uniques.hunt(m, p);
        for (var side : List.of(p, t)) if (side instanceof ServerPlayer o) Uniques.say(o, "Signed: " + kind.text + (ban == null ? "" : ", " + ban.text) + ", for " + ticks / 20 + " seconds. It binds you too");
        p.level().playSound(null, t.blockPosition(), net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN, net.minecraft.sounds.SoundSource.PLAYERS, 1, 1);
    }

    /** The deal is over, and whoever broke it pays at once. */
    private static void broken(Deal d, LivingEntity by) {
        if (!DEALS.remove(d)) return;
        var l = (ServerLevel) d.maker.level();
        if (by == d.maker) {
            boolean lawyer = Uniques.has(d.maker, eternia.progress.Passive.LAWYER);   // talks it down to what anyone else pays
            int silence = lawyer ? SILENCE / 2 : SILENCE;
            SILENCED.put(by.getUUID(), now(by) + silence);
            punish(l, by, null, Penalty.PAIN, lawyer ? 4 : 8); Uniques.effect(by, MobEffects.SLOWNESS, lawyer ? 80 : 160, 1);
            Uniques.say(d.maker, "You broke your own deal. It costs you" + (lawyer ? "" : " double") + ", and your contracts are silent for " + silence / 20 + " seconds");
            return;
        }
        punish(l, by, d.maker, Penalty.PAIN, 4); Uniques.effect(by, MobEffects.SLOWNESS, 80, 1);
        BROKEN.put(d.maker.getUUID(), new Broken(by, now(by) + CHOICE));
        var at = by.blockPosition();
        Uniques.say(d.maker, by.getName().getString() + " broke " + d.kind.text + " at " + at.getX() + ", " + at.getY() + ", " + at.getZ());
        if (by instanceof ServerPlayer o) Uniques.say(o, "You broke " + d.kind.text + " with " + d.maker.getScoreboardName());
    }
    private static void punish(ServerLevel l, LivingEntity e, ServerPlayer by, Penalty how, float pain) {
        switch (how) {
            case PAIN -> { e.damageCooldownTime = 0; settling = true; try { e.hurtServer(l, by == null ? l.damageSources().magic() : l.damageSources().indirectMagic(by, by), eternia.progress.Might.later(by, e, pain)); } finally { settling = false; } }
            case WEIGHT -> Uniques.effect(e, MobEffects.SLOWNESS, 120, 3);
            case SKILL -> { if (e instanceof ServerPlayer o) Progress.loseSkill(o, 300); Uniques.effect(e, MobEffects.WEAKNESS, 160, 1); }
        }
    }
    /** A punishment or a shared wound is not a new attack, and breaks nothing. */
    private static boolean settling;

    private static boolean breach(ServerPlayer p, double power) {
        var b = BROKEN.remove(p.getUUID());
        if (b == null || b.until < now(p) || !b.by.isAlive() || b.by.level() != p.level()) return Uniques.refuse(p, "Nobody has just broken a deal with you");
        punish(p.level(), b.by, p, penalty(p), 8);   // Builds makes this stronger or weaker like any other skill
        return true;
    }

    static void tick() {
        for (var c : List.copyOf(COURTS)) {
            if (Uniques.now(c.level) >= c.until) { COURTS.remove(c); Uniques.say(c.judge, "Court is adjourned"); }
            else if (c.level.getGameTime() % 10 == 0) for (int i = 0; i < 24; i++) c.level.sendParticles(net.minecraft.core.particles.ParticleTypes.WAX_ON, c.at.x + Math.cos(i * Math.PI / 12) * COURTROOM, c.at.y + 0.4, c.at.z + Math.sin(i * Math.PI / 12) * COURTROOM, 1, 0, 0.2, 0, 0);
        }
        for (var x : List.copyOf(OFFERS.entrySet())) {
            var o = x.getValue(); var t = o.to;
            if (!t.isAlive() || t.isRemoved() || o.until < now(t)) { OFFERS.remove(x.getKey()); continue; }
            if (o.kind == Kind.PARTNERS && t instanceof ServerPlayer friend && friend.isShiftKeyDown()) { var maker = Uniques.online(friend.level(), x.getKey()); if (maker != null && maker.level() == t.level()) sign(maker, t, o.kind, o.ban, o.ticks); }
        }
        for (var d : List.copyOf(DEALS)) {
            if (!d.maker.isAlive() || !d.other.isAlive() || d.other.isRemoved() || d.maker.level() != d.other.level() || now(d.maker) >= d.until || d.maker.distanceToSqr(d.other) > FAR * FAR) {
                if (DEALS.remove(d)) Uniques.say(d.maker, "Your deal with " + d.other.getName().getString() + " has ended");
                continue;
            }
            if (d.ban != Ban.RUNNING || now(d.maker) - d.from < 20) { d.last = d.other.position(); continue; }   // a second to stop
            if (d.maker.isSprinting()) { broken(d, d.maker); continue; }
            double moved = d.other.position().subtract(d.last).horizontalDistance();
            d.last = d.other.position();
            boolean runs = d.other instanceof ServerPlayer o ? o.isSprinting() : moved > 0.17;
            d.ran = runs ? d.ran + 1 : 0;
            if (d.ran >= (d.other instanceof ServerPlayer ? 1 : 10)) broken(d, d.other);
        }
        if (SIGNED.size() > 500 && !DEALS.isEmpty()) SIGNED.values().removeIf(t -> t < now(DEALS.get(0).maker));
    }

    static boolean keepsPeace(LivingEntity e, LivingEntity target) {
        for (var d : DEALS) {
            if (d.kind == Kind.TRUCE && d.between(e, target) && now(e) - d.from < 100) return true;   // creatures keep a truce for five seconds, then forget
            if (d.kind == Kind.PARTNERS && d.between(e, target) || d.kind == Kind.DUEL && d.other == e && d.maker != target) return true;
        }
        return false;
    }

    static void incoming(LivingIncomingDamageEvent e) {
        if (settling || e.getAmount() <= 0) return;
        var victim = e.getEntity();
        var attacker = e.getSource().getEntity() instanceof LivingEntity a && a != victim ? a : null;
        if (attacker != null) {
            if (victim instanceof ServerPlayer p && Uniques.holds(p, ID)) {
                SIGNED.put(signature(p, attacker), now(p) + SIGNATURE);
                var o = OFFERS.get(p.getUUID());
                if (o != null && o.to == attacker && o.kind != Kind.PARTNERS && o.until >= now(p)) { sign(p, attacker, o.kind, o.ban, o.ticks); return; }   // the blow that signs doesn't also break it
            }
            for (var d : List.copyOf(DEALS)) {
                // Thorns and the like answer the very blow that signed; that is not breaking your word.
                if (now(d.maker) > d.from && d.between(attacker, victim) && (d.kind == Kind.TRUCE || d.kind == Kind.PARTNERS)) { broken(d, attacker); return; }
                if (d.kind == Kind.DUEL && (d.binds(attacker) != d.binds(victim))) { e.setAmount(e.getAmount() * 0.2f); break; }
            }
        }
        if (victim.damageCooldownTime > 10) return;
        for (var d : DEALS) if (d.kind == Kind.PARTNERS && d.binds(victim)) {
            var other = d.partner(victim);
            float half = e.getAmount() / 2;
            e.setAmount(half);
            settling = true;
            try { eternia.progress.Might.exact(() -> other.hurtServer((ServerLevel) other.level(), e.getSource(), half)); } finally { settling = false; }
            return;
        }
    }

    static void heal(LivingHealEvent e) {
        if (settling || e.getAmount() <= 0 || eternia.artisans.PlayerPoints.mending()) return;
        var who = e.getEntity();
        for (var d : List.copyOf(DEALS)) {
            if (!d.binds(who)) continue;
            // Your body's own slow healing is not a choice, so only a real heal breaks the ban.
            if (d.ban == Ban.HEALING && e.getAmount() > 1) { e.setCanceled(true); broken(d, who); return; }
            if (d.kind == Kind.PARTNERS) {
                float half = e.getAmount() / 2;
                e.setAmount(half);
                settling = true;
                try { d.partner(who).heal(half); } finally { settling = false; }
                return;
            }
        }
    }

    static void joins(EntityJoinLevelEvent e) {
        if (e.loadedFromDisk() || !(e.getEntity() instanceof Projectile shot) || !(shot.getOwner() instanceof LivingEntity by)) return;
        for (var d : List.copyOf(DEALS)) if (d.ban == Ban.SHOOTING && d.binds(by)) { broken(d, by); return; }
    }

    /** Launch test only. */
    static void forgetAll() { DEALS.clear(); OFFERS.clear(); SIGNED.clear(); BROKEN.clear(); SILENCED.clear(); COURTS.clear(); RECORD.clear(); }

    static void leave(ServerPlayer p) {
        DEALS.removeIf(d -> d.binds(p)); OFFERS.remove(p.getUUID()); BROKEN.remove(p.getUUID()); COURTS.removeIf(c -> c.judge == p);
    }
}
