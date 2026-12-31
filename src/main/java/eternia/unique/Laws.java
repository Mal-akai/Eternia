package eternia.unique;

import eternia.power.Status;
import eternia.artisans.PlayerPoints;
import eternia.progress.Abilities;
import eternia.progress.Packages;
import eternia.progress.Progress;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The Mythic and Transcendent abilities with rules of their own. A <b>Mythic</b> breaks one rule of the fight for its
 * holder: {@link Borrow}, {@link Encore}, {@link Simon}, {@link Snip}. A <b>Transcendent</b> makes a rule that everyone
 * near it has to live by, its holder too: {@link No}, {@link Even}, {@link Sea}, {@link Lights}. They take the place of
 * eight remixed paths in {@code gift_paths.json} and keep those ids, so saved characters keep their ability. Names,
 * prices and cooldowns are data. What they share is here. PROVISIONAL: every number.
 */
final class Laws {
    private Laws() {}

    static void skills(Map<String, Uniques.Skill> out) {
        Borrow.skills(out); Encore.skills(out); Simon.skills(out); Snip.skills(out);
        No.skills(out); Even.skills(out); Sea.skills(out); Lights.skills(out); NextLaws.skills(out); ThirdLaws.skills(out); Cataclysms.skills(out); FourthLaws.skills(out);
        LastLaws.skills(out);
    }

    static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener((PlayerEvent.PlayerLoggedInEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) welcome(p); });
        bus.addListener((ServerTickEvent.Post e) -> tick());
        bus.addListener((PlayerTickEvent.Post e) -> { if (e.getEntity() instanceof ServerPlayer p) tick(p); });
        // The game kicks whoever floats for four seconds. It waits while they weigh nothing, but goes on counting, and kicked them the moment their weight came back.
        bus.addListener((PlayerTickEvent.Post e) -> { if (e.getEntity() instanceof ServerPlayer p && p.connection != null && p.getGravity() < .079) p.connection.resetFlyingTicks(); });
        bus.addListener(EventPriority.HIGH, (LivingIncomingDamageEvent e) -> {
            if (!(e.getEntity().level() instanceof ServerLevel) || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
            No.incoming(e);
            if (!e.isCanceled()) Simon.incoming(e);
            if (!e.isCanceled()) Snip.incoming(e);
            if (!e.isCanceled()) Sea.incoming(e);
            if (!e.isCanceled()) Lights.incoming(e);
            if (!e.isCanceled()) Borrow.incoming(e);
            if (!e.isCanceled()) NextLaws.incoming(e);
            if (!e.isCanceled()) ThirdLaws.incoming(e);
            if (!e.isCanceled()) FourthLaws.incoming(e);
            if (!e.isCanceled()) Rule.incomingAll(e);
        });
        bus.addListener(EventPriority.LOWEST, (LivingDamageEvent.Pre e) -> { if (e.getEntity().level() instanceof ServerLevel && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) Rule.soakAll(e); });
        bus.addListener((LivingDamageEvent.Post e) -> {
            if (!(e.getEntity().level() instanceof ServerLevel)) return;
            quarrel(e); Encore.dealt(e); Even.dealt(e); Snip.dealt(e); No.dealt(e); NextLaws.dealt(e); ThirdLaws.dealt(e); Rule.dealtAll(e);
        });
        bus.addListener(EventPriority.LOW, (LivingHealEvent e) -> {
            if (e.getEntity().level() instanceof ServerLevel && (No.unhealed(e.getEntity()) || Snip.unhealed(e.getEntity()) || NextLaws.unhealed(e.getEntity()))) e.setCanceled(true);
            if (!e.isCanceled()) ThirdLaws.heal(e);
            if (!e.isCanceled() && e.getEntity().level() instanceof ServerLevel) Rule.healAll(e);
        });
        bus.addListener((MobEffectEvent.Applicable e) -> {
            if (e.getEntity().level() instanceof ServerLevel && (No.refuses(e) || Snip.refuses(e) || ThirdLaws.refuses(e) || FourthLaws.refuses(e) || Rule.refusesAll(e))) e.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        });
        bus.addListener((LivingChangeTargetEvent e) -> {
            var t = e.getNewAboutToBeSetTarget();
            if (t != null && t.level() instanceof ServerLevel && (Snip.unknown(e.getEntity(), t) || No.muted(e.getEntity()) || Simon.spares(e.getEntity(), t))) e.setCanceled(true);
            if (!e.isCanceled()) NextLaws.target(e);
            if (!e.isCanceled()) ThirdLaws.target(e);
            if (!e.isCanceled()) FourthLaws.target(e);
            if (!e.isCanceled() && e.getNewAboutToBeSetTarget() != null) Rule.targetAll(e);
        });
        bus.addListener((ExplosionEvent.Start e) -> { if (e.getLevel() instanceof ServerLevel l && No.still(l, e.getExplosion().center())) e.setCanceled(true); });
        Conjured.register();
        bus.addListener((net.neoforged.neoforge.event.entity.living.MobSpawnEvent.PositionCheck e) -> Glows.spawns(e));
        bus.addListener(EventPriority.HIGH, (LivingDeathEvent e) -> { ThirdLaws.dies(e); if (!e.isCanceled()) Rule.diesAll(e); });
        bus.addListener((net.neoforged.neoforge.event.entity.living.LivingDropsEvent e) -> Rule.dropsAll(e));
        bus.addListener(EventPriority.LOWEST, (LivingDeathEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) leave(p); });
    }

    /**
     * Someone who chose one of these paths before it had skills of its own: the old skills leave their keys and the new
     * ones take their place, once. What they had stays in the journal (lawsOldGift, lawsOldKeys), so this can be undone.
     */
    static void welcome(ServerPlayer p) {
        var pack = Packages.owned(p); var j = PlayerPoints.journal(p);
        if (pack == null || !pack.id().startsWith("path_") || !Uniques.is(pack.skills().getFirst().cast()) || j.getStringOr("lawsKept", "").equals(pack.id())) return;
        j.putString("lawsKept", pack.id());
        boolean old = !Uniques.is(j.getStringOr("gift", ""));
        if (old) {
            j.putString("lawsOldGift", j.getStringOr("gift", ""));
            j.putString("lawsOldKeys", String.join(",", p.getData(Progress.SLOTTED)));   // empty keys stay empty entries
            j.putString("gift", pack.skills().getFirst().cast());
        }
        PlayerPoints.save(p);
        if (!old) return;
        var mine = Progress.owned(p);
        var keys = new ArrayList<>(p.getData(Progress.SLOTTED));
        keys.replaceAll(k -> k.isEmpty() || mine.contains(k) ? k : "");
        p.setData(Progress.SLOTTED, keys);
        for (var s : Packages.skills(p)) Progress.autoSlot(p, s);
        p.sendSystemMessage(net.minecraft.network.chat.Component.literal("SYSTEMUS • Your ability has become " + pack.name() + ", with new skills of its own. Read them in the Codex under Skills.").withColor(0xffce71));
        Progress.sync(p);
    }

    static void tick() {
        if (!QUEUE.isEmpty()) {
            var due = new ArrayList<Later>();
            QUEUE.removeIf(x -> x.at <= Uniques.now(x.by.level()) && due.add(x));
            for (var x : due) if (x.by.isAlive() && !x.by.isRemoved()) x.what.run();
        }
        Simon.tick(); Snip.tick(); No.tick(); Even.tick(); Sea.tick(); Lights.tick(); NextLaws.tick(); ThirdLaws.tick(); FourthLaws.tick(); Rule.tickAll();
    }
    static void tick(ServerPlayer p) { Borrow.tick(p); Sea.tick(p); Lights.tick(p); NextLaws.tick(p); ThirdLaws.tick(p); }

    static void leave(ServerPlayer p) {
        QUEUE.removeIf(x -> x.by == p);
        Borrow.leave(p); Encore.leave(p); Simon.leave(p); Snip.leave(p); No.leave(p); Even.leave(p); Sea.leave(p); Lights.leave(p); NextLaws.leave(p); ThirdLaws.leave(p); FourthLaws.leave(p); Rule.leave(p);
    }
    /** Launch test only. */
    static void forgetAll() { QUEUE.clear(); FEUDS.clear(); eternia.combat.Duel.forgive(); Borrow.forgetAll(); Encore.forgetAll(); Simon.forgetAll(); Snip.forgetAll(); No.forgetAll(); Even.forgetAll(); Sea.forgetAll(); Lights.forgetAll(); NextLaws.forgetAll(); ThirdLaws.forgetAll(); FourthLaws.forgetAll(); Rule.forgetAll(); }

    // ---- what they share ----

    private record Later(long at, ServerPlayer by, Runnable what) {}
    private static final List<Later> QUEUE = new ArrayList<>();
    /** Something that happens in a moment, unless the one behind it has died or left. */
    static void later(ServerPlayer p, int ticks, Runnable what) { QUEUE.add(new Later(Uniques.now(p.level()) + ticks, p, what)); }

    /** A mark on someone, left by someone, for a while. */
    record Mark(LivingEntity who, ServerPlayer by, long until) {
        boolean over() { return gone(who, by) || Uniques.now(who.level()) >= until; }
    }
    static boolean gone(LivingEntity who, ServerPlayer by) { return !who.isAlive() || who.isRemoved() || by.isRemoved() || !by.isAlive() || who.level() != by.level(); }

    static boolean pet(ServerPlayer p, LivingEntity e) { return e instanceof TamableAnimal a && a.isOwnedBy(p); }
    static boolean friend(ServerPlayer p, LivingEntity e) { return e == p || p.isAlliedTo(e) || pet(p, e) || e instanceof ServerPlayer o && !p.canHarmPlayer(o); }
    static List<LivingEntity> foes(ServerPlayer p, double r) { return Abilities.foes(p, r).stream().filter(e -> !Doubles.is(e) && !friend(p, e)).toList(); }
    static LivingEntity foe(ServerPlayer p, double range) { var t = Abilities.target(p, range); return t == null || Doubles.is(t) || friend(p, t) ? null : t; }
    /** For rings that burn and heal at once: Duel.rivals, or one has struck the other in the last 30 seconds. Wider, so that nobody is burned and healed by the same ring. */
    private static final int GRUDGE = 600;
    private static final Map<java.util.Set<java.util.UUID>, Long> FEUDS = new java.util.HashMap<>();
    static boolean rivals(ServerPlayer p, ServerPlayer o) {
        if (p == o) return false;
        if (eternia.combat.Duel.rivals(p, o)) return true;
        Long last = FEUDS.get(java.util.Set.of(p.getUUID(), o.getUUID()));
        return last != null && Uniques.now(p.level()) - last < GRUDGE && p.canHarmPlayer(o);
    }
    /** A ring that burns both of them must not keep a quarrel alive for ever: magic starts one, but only blows and shots make it last. */
    private static void quarrel(LivingDamageEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer v) || !(e.getSource().getEntity() instanceof ServerPlayer by) || v == by || e.getInflictedDamage() <= 0) return;
        if (rivals(by, v) && e.getSource().is(net.minecraft.world.damagesource.DamageTypes.INDIRECT_MAGIC)) return;
        FEUDS.values().removeIf(at -> Uniques.now(v.level()) - at >= GRUDGE);
        FEUDS.put(java.util.Set.of(v.getUUID(), by.getUUID()), Uniques.now(v.level()));
    }
    /** The player, every player near them who isn't fighting them, and their own animals. */
    static List<LivingEntity> company(ServerPlayer p, double r) { return around(p.level(), p.position(), r).stream().filter(e -> e == p || e instanceof ServerPlayer o && !rivals(p, o) || p.isAlliedTo(e) || pet(p, e)).toList(); }
    static List<LivingEntity> around(ServerLevel l, Vec3 at, double r) {
        return l.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(r + 1), e -> e.isAlive() && !(e instanceof ArmorStand) && !eternia.death.Fallen.figure(e) && !Doubles.is(e) && e.position().distanceToSqr(at) <= r * r
            && !(e instanceof ServerPlayer o && (o.isSpectator() || o.isCreative())));
    }
    /** Shots in the air here. A hook on a fishing line is not one. */
    static List<Projectile> shots(ServerLevel l, Vec3 at, double r) {
        return l.getEntitiesOfClass(Projectile.class, new AABB(at, at).inflate(r), e -> !(e instanceof FishingHook) && e.position().distanceToSqr(at) <= r * r);
    }
    /** An arrow drops where it is, so it can be picked up again. Anything else is gone. */
    static void drop(Projectile shot) {
        if (shot instanceof AbstractArrow) { shot.setDeltaMovement(0, Math.min(0, shot.getDeltaMovement().y), 0); shot.needsSync = true; }
        else shot.discard();
    }

    /** Harm that armour doesn't stop. Returns what it really took. */
    static float hurt(ServerPlayer by, LivingEntity t, float amount) {
        float was = t.getHealth() + t.getAbsorptionAmount();
        t.damageCooldownTime = 0;
        t.hurtServer((ServerLevel) t.level(), t == by ? by.damageSources().magic() : by.damageSources().indirectMagic(by, by), eternia.progress.Might.later(by, t, amount));
        t.damageCooldownTime = 0;
        return Math.max(0, was - Math.max(0, t.getHealth()) - t.getAbsorptionAmount());
    }
    static void angers(ServerPlayer p, LivingEntity t) { if (t != p) { t.setLastHurtByMob(p); if (t instanceof Mob m && Workers.fights(m)) Uniques.hunt(m, p); } }

    static void hold(LivingEntity e, int ticks) { Uniques.effect(e, Status.PARALYSIS, ticks, 0); }
    static void unhold(LivingEntity e) { for (var x : List.of(Status.PARALYSIS, Status.WEIGHED, Status.BURDENED)) e.removeEffect(x); e.removeEffect(MobEffects.SLOWNESS); }

    static void ring(ServerLevel l, Vec3 at, double r, ParticleOptions what) {
        int n = (int) (r * 3);
        for (int i = 0; i < n; i++) l.sendParticles(what, at.x + Math.cos(i * 2 * Math.PI / n) * r, at.y + 0.3, at.z + Math.sin(i * 2 * Math.PI / n) * r, 1, 0, 0.1, 0, 0);
    }
    /** The ground inside a ring, so everyone sees where the rule holds. */
    static void floor(ServerLevel l, Vec3 at, double r, ParticleOptions what, int n) { l.sendParticles(what, at.x, at.y + 0.2, at.z, n, r * 0.45, 0.1, r * 0.45, 0); }
    static void puff(LivingEntity e, ParticleOptions what, int n) {
        ((ServerLevel) e.level()).sendParticles(what, e.getX(), e.getY() + e.getBbHeight() * 0.6, e.getZ(), n, e.getBbWidth() * 0.5, e.getBbHeight() * 0.3, e.getBbWidth() * 0.5, 0.02);
    }
    static void tell(ServerLevel l, Vec3 at, double r, String text) { for (var o : l.players()) if (o.position().distanceToSqr(at) <= r * r) Uniques.say(o, text); }
    static String name(LivingEntity e) { return e.getName().getString(); }
}

