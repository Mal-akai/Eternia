package eternia.unique;

import eternia.artisans.PlayerPoints;
import eternia.power.Vfx.Theme;
import eternia.progress.Abilities;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;

/**
 * Not Today: a death can wait or change hands, but it is always paid. Only one waits at a time, so deaths can't be
 * saved up, and nobody healthy can be killed with one. The undead are past all this.
 */
final class Mortal {
    private Mortal() {}
    static final String ID = "power_not_today";
    static final int WAIT = 300;
    private static final Identifier TOLL = Identifier.fromNamespaceAndPath("eternia", "not_today");
    /** In the soul journal: hearts paid for delayed deaths, and whether a death is still waiting. */
    private static final String HEARTS = "deathHearts", WAITS = "deathWaits";

    /** Whose next death will be stopped, by whom. */
    private record Watch(ServerPlayer by, long until) {}
    private static final Map<UUID, Watch> WATCHED = new HashMap<>();
    /** When the waiting death lands on its keeper. */
    private static final Map<UUID, Long> OWED = new HashMap<>();
    private record Fallen(EntityType<?> type, ServerLevel level, Vec3 at, long when, Map<EquipmentSlot, ItemStack> gear) {}
    private static final List<Fallen> FALLEN = new ArrayList<>();
    private record Zone(ServerPlayer by, ServerLevel level, Vec3 at, double radius, long until, boolean lives, float healLimit, Set<LivingEntity> owed) {
        boolean holds(LivingEntity e) { return e.level() == level && e.position().distanceToSqr(at) <= radius * radius; }
    }
    private static final List<Zone> ZONES = new ArrayList<>();

    static void skills(Map<String, Uniques.Skill> out) {
        out.put(ID + "_1", new Uniques.Skill(Theme.DARK, Mortal::notToday));
        out.put(ID + "_2", new Uniques.Skill(Theme.DARK, (p, power) -> somebody(p)));
        out.put(ID + "_3", new Uniques.Skill(Theme.DARK, Mortal::fiveMinutes));
        out.put(ID + "_4", new Uniques.Skill(Theme.DARK, (p, power) -> zone(p, 10, Uniques.ticks(8, power), false, "Last call. Nobody near death here can be healed")));
        out.put(ID + "_5", new Uniques.Skill(Theme.DARK, (p, power) -> zone(p, 12, Uniques.ticks(8, power), true, "For a moment, nobody here can die")));
        out.put(ID + "_form1_1", new Uniques.Skill(Theme.DARK, (p,power) -> extension(p)));
        out.put(ID + "_form1_2", new Uniques.Skill(Theme.DARK, (p,power) -> eternia.death.Zones.at(p.level(),p.position())==eternia.death.Zones.Zone.SAFE ? Uniques.refuse(p,"Not in a safe zone") : zone(p,14,200,false,.4f,"Last Rites: no healing below forty percent here")));
    }

    private static boolean extension(ServerPlayer p) {
        var until=OWED.get(p.getUUID());
        if (until==null || until<=Uniques.now(p.level())) return Uniques.refuse(p,"No death waits for you");
        OWED.put(p.getUUID(),until+200);
        Uniques.say(p,"Ten more seconds. Death has not forgotten you.");
        return true;
    }
    static boolean undead(LivingEntity e) { return eternia.race.Undeath.is(e) || Doubles.is(e); }
    static boolean owes(ServerPlayer p) { return OWED.containsKey(p.getUUID()); }

    // ---- skills ----

    private static boolean notToday(ServerPlayer p, double power) {
        if (owes(p)) return Uniques.refuse(p, "One death is already waiting. It has to go somewhere first");
        if (p.getMaxHealth() <= 6) return Uniques.refuse(p, "You have too few hearts left to pay for another. Sleep first");
        var seen = Abilities.aimed(p, 16);
        LivingEntity who = seen != null && (seen instanceof ServerPlayer || p.isAlliedTo(seen) || seen instanceof net.minecraft.world.entity.TamableAnimal a && a.isOwnedBy(p)) ? seen : p;
        if (undead(who)) return Uniques.refuse(p, "It is too late for that one");
        WATCHED.put(who.getUUID(), new Watch(p, Uniques.now(p.level()) + Uniques.ticks(8, power)));
        Uniques.say(p, (who == p ? "You refuse" : "You won't let " + who.getName().getString()) + " to die today");
        return true;
    }
    private static boolean somebody(ServerPlayer p) {
        if (!owes(p)) return Uniques.refuse(p, "No death is waiting to be passed on");
        var t = Abilities.target(p, 20);
        if (t == null) return false;
        if (undead(t) || Uniques.boss(t)) return Uniques.refuse(p, "Death has no hold on " + t.getName().getString());
        if (t.getHealth() > t.getMaxHealth() * 0.25f) return Uniques.refuse(p, t.getName().getString() + " is too healthy to die of this");
        paid(p);
        land(t, p);
        return true;
    }
    private static boolean fiveMinutes(ServerPlayer p, double power) {
        long now = Uniques.now(p.level());
        Fallen best = null;
        for (var f : FALLEN) if (f.level == p.level() && now - f.when <= 200 && f.at.distanceToSqr(p.position()) < 256 && (best == null || f.when >= best.when)) best = f;
        if (best == null) return Uniques.refuse(p, "Nothing that can fight has just died here");
        if (!(best.type.create(best.level, EntitySpawnReason.COMMAND) instanceof Mob m)) return false;
        FALLEN.remove(best);
        m.snapTo(best.at.x, best.at.y, best.at.z, p.getYRot(), 0);
        best.gear.forEach(m::setItemSlot);
        Workers.take(p, m, Workers.Kind.RISEN, Uniques.ticks(60, Math.min(1, power)));
        best.level.addFreshEntity(m);
        best.level.sendParticles(ParticleTypes.SOUL, m.getX(), m.getY() + 0.5, m.getZ(), 20, 0.4, 0.6, 0.4, 0.04);
        return true;
    }
    private static boolean zone(ServerPlayer p, double radius, int ticks, boolean lives, String text) { return zone(p,radius,ticks,lives,.2f,text); }
    private static boolean zone(ServerPlayer p, double radius, int ticks, boolean lives, float healLimit, String text) {
        for (var z : List.copyOf(ZONES)) if (z.by == p && z.lives == lives) return Uniques.refuse(p, "That is already happening");
        ZONES.add(new Zone(p, p.level(), p.position(), radius, Uniques.now(p.level()) + ticks, lives, healLimit, new LinkedHashSet<>()));
        for (var o : p.level().players()) if (o.position().distanceToSqr(p.position()) <= radius * radius) Uniques.say(o, text);
        return true;
    }

    // ---- deaths ----

    /** A waiting or passed-on death can't be stopped again. */
    private static boolean landing;
    private static void land(LivingEntity e, ServerPlayer by) {
        if (!e.isAlive() || e instanceof ServerPlayer c && (c.isCreative() || c.isSpectator())) return;
        var l = (ServerLevel) e.level();
        l.sendParticles(ParticleTypes.SCULK_SOUL, e.getX(), e.getY() + 1, e.getZ(), 15, 0.3, 0.6, 0.3, 0.02);
        landing = true;
        try {
            e.damageCooldownTime = 0;
            e.hurtServer(l, by == null || by == e || e instanceof ServerPlayer ? l.damageSources().magic() : l.damageSources().indirectMagic(by, by), 1_000_000);
        } finally { landing = false; }
    }
    static void dies(LivingDeathEvent e) {
        if (landing || e.isCanceled() || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        var who = e.getEntity();
        if (undead(who)) return;
        for (var z : ZONES) if (z.lives && z.holds(who)) { e.setCanceled(true); who.setHealth(1); z.owed.add(who); return; }
        var w = WATCHED.get(who.getUUID());
        if (w == null || w.until < Uniques.now(who.level()) || owes(w.by)) return;
        WATCHED.remove(who.getUUID());
        e.setCanceled(true); who.setHealth(1); who.damageCooldownTime = 20;
        OWED.put(w.by.getUUID(), Uniques.now(w.by.level()) + WAIT);
        var j = PlayerPoints.journal(w.by);
        j.putBoolean(WAITS, true); j.putInt(HEARTS, j.getIntOr(HEARTS, 0) + 1); PlayerPoints.save(w.by);
        weigh(w.by);
        Uniques.say(w.by, "Not today. That death lands on you in " + WAIT / 20 + " seconds, unless you pass it on");
    }
    /** Remembers who just fell, for Five More Minutes. Runs after everything that could still have saved them. */
    static void fell(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof Mob m) || undead(m) || Uniques.boss(m) || m.getMaxHealth() > 60 || !Workers.fights(m) || Workers.is(m)) return;
        var l = (ServerLevel) m.level();
        if (l.players().stream().noneMatch(p -> Uniques.holds(p, ID) && p.distanceToSqr(m) < 400)) return;
        var gear = new HashMap<EquipmentSlot, ItemStack>();
        for (var s : EquipmentSlot.values()) if (!m.getItemBySlot(s).isEmpty()) gear.put(s, m.getItemBySlot(s).copy());
        FALLEN.add(new Fallen(m.getType(), l, m.position(), Uniques.now(l), gear));
        if (FALLEN.size() > 20) FALLEN.remove(0);
    }
    static void heal(LivingHealEvent e) {
        var who = e.getEntity();
        if (undead(who)) return;
        for (var z : ZONES) if (!z.lives && z.holds(who) && who.getHealth() < who.getMaxHealth() * z.healLimit && (z.healLimit<=.2f || eternia.death.Zones.at((ServerLevel)who.level(),who.position())!=eternia.death.Zones.Zone.SAFE)) { e.setCanceled(true); return; }
    }

    private static void paid(ServerPlayer p) { OWED.remove(p.getUUID()); PlayerPoints.journal(p).remove(WAITS); PlayerPoints.save(p); }
    /** One heart less for each delayed death. */
    private static void weigh(ServerPlayer p) {
        int hearts = PlayerPoints.journal(p).getIntOr(HEARTS, 0);
        var a = p.getAttribute(Attributes.MAX_HEALTH);
        var has = a.getModifier(TOLL);
        if (hearts == 0) { if (has != null) a.removeModifier(TOLL); }
        else if (has == null || has.amount() != -2 * hearts) a.addOrUpdateTransientModifier(new AttributeModifier(TOLL, -2 * hearts, AttributeModifier.Operation.ADD_VALUE));
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }

    static void tick() {
        for (var z : List.copyOf(ZONES)) {
            if (z.level.getGameTime() % 10 == 0) for (int i = 0; i < 24; i++) {
                double a = i * Math.PI / 12;
                z.level.sendParticles(z.lives ? ParticleTypes.END_ROD : ParticleTypes.SOUL, z.at.x + Math.cos(a) * z.radius, z.at.y + 0.2, z.at.z + Math.sin(a) * z.radius, 1, 0, 0.1, 0, 0);
            }
            if (Uniques.now(z.level) >= z.until) close(z);
        }
        WATCHED.values().removeIf(w -> w.until < Uniques.now(w.by.level()));
    }
    /** Every blow that should have killed lands now. */
    private static void close(Zone z) { ZONES.remove(z); for (var e : List.copyOf(z.owed)) land(e, z.by); }

    static void tick(ServerPlayer p) {
        var until = OWED.get(p.getUUID());
        if (until != null) {
            long left = until - Uniques.now(p.level());
            if (left <= 0) { paid(p); Uniques.say(p, "The death you put off has found you"); land(p, null); return; }
            if (left % 20 == 0 && left <= 200) Uniques.say(p, "A death is waiting: " + left / 20);
        }
        if (p.tickCount % 20 != 0) return;
        var j = PlayerPoints.journal(p);
        if (until == null && p.isAlive() && j.getBooleanOr(WAITS, false)) OWED.put(p.getUUID(), Uniques.now(p.level()) + 100);   // logging out doesn't pay it
        if (p.isSleepingLongEnough() && j.getIntOr(HEARTS, 0) > 0) { j.remove(HEARTS); PlayerPoints.save(p); }
        if (j.getIntOr(HEARTS, 0) > 0 || p.getAttribute(Attributes.MAX_HEALTH).getModifier(TOLL) != null) weigh(p);
        if (Uniques.holds(p, ID) || NEAR.containsKey(p.getUUID())) near(p);
    }

    // ---- who is close to death ----

    private static final EntityDataAccessor<Byte> FLAGS = new EntityDataAccessor<>(0, EntityDataSerializers.BYTE);
    private static final byte GLOW = 0x40;
    private static final Map<UUID, Set<LivingEntity>> NEAR = new HashMap<>();
    /** Only the one with this ability sees the glow. */
    private static void near(ServerPlayer p) {
        var before = NEAR.getOrDefault(p.getUUID(), Set.of());
        var now = new HashSet<LivingEntity>();
        if (Uniques.holds(p, ID)) now.addAll(p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(24), e -> e != p && e.isAlive() && !undead(e) && e.getHealth() <= e.getMaxHealth() * 0.25f));
        for (var e : before) if (!now.contains(e) && !e.isRemoved()) glow(p, e, false);
        for (var e : now) glow(p, e, true);
        if (now.isEmpty()) NEAR.remove(p.getUUID()); else NEAR.put(p.getUUID(), now);
    }
    private static void glow(ServerPlayer p, LivingEntity e, boolean on) {
        byte real = e.getEntityData().get(FLAGS);
        p.connection.send(new ClientboundSetEntityDataPacket(e.getId(), List.of(SynchedEntityData.DataValue.create(FLAGS, (byte) (on ? real | GLOW : real)))));
    }
    static int nearDeath(ServerPlayer p) { near(p); return NEAR.getOrDefault(p.getUUID(), Set.of()).size(); }

    /** A new life owes nothing. */
    static void forget(ServerPlayer p) {
        OWED.remove(p.getUUID()); WATCHED.remove(p.getUUID());
        var j = PlayerPoints.journal(p); j.remove(HEARTS); j.remove(WAITS); PlayerPoints.save(p);
        weigh(p);
    }
    static void leave(ServerPlayer p) {
        for (var z : List.copyOf(ZONES)) if (z.by == p) close(z);
        OWED.remove(p.getUUID()); NEAR.remove(p.getUUID());
        WATCHED.values().removeIf(w -> w.by == p);
    }
    /** Launch test only. */
    static void forgetAll() { ZONES.clear(); FALLEN.clear(); WATCHED.clear(); OWED.clear(); }
}
