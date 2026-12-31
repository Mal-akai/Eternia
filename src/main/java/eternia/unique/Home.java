package eternia.unique;

import eternia.artisans.PlayerPoints;
import eternia.power.Element;
import eternia.power.Hit;
import eternia.power.Status;
import eternia.power.Vfx.Theme;
import eternia.progress.Abilities;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

/**
 * House Rules: one claimed place, tied to one real door, where the owner decides how things work. Every rule binds the
 * owner first. The claim and its rule are saved with the owner, and sleep while the owner is offline.
 */
final class Home {
    private Home() {}
    static final String ID = "power_house_rules";
    static final int HALF = 24;

    enum Rule { FIRE("no fire"), FLYING("no flying"), HEALING("no healing"), SHOOTING("no shooting"), DIGGING("no digging"); final String text; Rule(String t) { text = t; } }

    private static final class Claim {
        final ServerPlayer owner; final ServerLevel level; final BlockPos door;
        final EnumSet<Rule> rules = EnumSet.noneOf(Rule.class);
        /** The second rule and the shut border of Because I Said So, and who was on which side. */
        Rule extra; long shut, shoes, ceasefire, threshold;
        final Map<UUID, Boolean> side = new HashMap<>(); final Map<UUID, Vec3> last = new HashMap<>();
        final Map<UUID, Long> banned = new HashMap<>();
        final Set<UUID> guests = new HashSet<>();
        final Set<LivingEntity> plain = new HashSet<>();
        Claim(ServerPlayer owner, ServerLevel level, BlockPos door) { this.owner = owner; this.level = level; this.door = door; }
        boolean holds(Level l, Vec3 at) { return l == level && Math.abs(at.x - door.getX() - 0.5) <= HALF && Math.abs(at.y - door.getY()) <= HALF && Math.abs(at.z - door.getZ() - 0.5) <= HALF; }
        boolean holds(net.minecraft.world.entity.Entity e) { return holds(e.level(), e.position()); }
        AABB box() { return new AABB(door).inflate(HALF); }
        boolean bans(Rule r) { return rules.contains(r) || extra == r && shut > Uniques.now(level); }
    }
    private static final Map<UUID, Claim> CLAIMS = new HashMap<>();
    /** The rule the next press sets. */
    private static final Map<UUID, Rule> NEXT = new HashMap<>();
    private static final Identifier PLAIN = Identifier.fromNamespaceAndPath("eternia", "shoes_off");

    static void skills(Map<String, Uniques.Skill> out) {
        out.put(ID + "_1", new Uniques.Skill(Theme.SPACE, (p, power) -> claim(p)));
        out.put(ID + "_2", new Uniques.Skill(Theme.SPACE, (p, power) -> rule(p), p -> {
            if (!p.isShiftKeyDown()) return false;
            NEXT.put(p.getUUID(), Rule.values()[(next(p).ordinal() + 1) % Rule.values().length]);
            Uniques.say(p, "The next house rule: " + next(p).text);
            return true; }));
        out.put(ID + "_3", new Uniques.Skill(Theme.SPACE, Home::shoesOff));
        out.put(ID + "_4", new Uniques.Skill(Theme.SPACE, Home::getOut));
        out.put(ID + "_5", new Uniques.Skill(Theme.SPACE, Home::saidSo));
        out.put(ID + "_form1_1", new Uniques.Skill(Theme.SPACE, (p,power) -> lordship(p,true)));
        out.put(ID + "_form1_2", new Uniques.Skill(Theme.SPACE, (p,power) -> lordship(p,false)));
    }
    private static boolean lordship(ServerPlayer p, boolean peace) {
        if (!atHome(p)) return Uniques.refuse(p, "You only make the rules at home");
        var c=CLAIMS.get(p.getUUID());
        long now=Uniques.now(c.level);
        if (peace) { c.ceasefire=now+160; tell(c,"Ceasefire. Nobody here may be hurt by another creature."); }
        else { c.threshold=now+240; tell(c,"Threshold. No harm across the border."); }
        return true;
    }

    static Rule next(ServerPlayer p) { return NEXT.getOrDefault(p.getUUID(), Rule.FIRE); }
    static boolean atHome(ServerPlayer p) { var c = CLAIMS.get(p.getUUID()); return c != null && c.holds(p); }
    static boolean bans(LivingEntity e, Rule r) { for (var c : CLAIMS.values()) if (c.bans(r) && c.holds(e)) return true; return false; }

    // ---- skills ----

    private static BlockPos doorAt(ServerLevel l, BlockPos q) {
        var s = l.getBlockState(q);
        if (!s.is(BlockTags.DOORS) || !(s.getBlock() instanceof DoorBlock)) return null;
        return s.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? q.below() : q.immutable();
    }
    private static boolean claim(ServerPlayer p) {
        Vec3 eye = p.getEyePosition();
        var hit = p.level().clip(new ClipContext(eye, eye.add(p.getLookAngle().scale(6)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p));
        var door = hit.getType() == HitResult.Type.BLOCK ? doorAt(p.level(), hit.getBlockPos()) : null;
        if (door == null) return Uniques.refuse(p, "Look at the front door of the place you want");
        var mine = CLAIMS.get(p.getUUID());
        if (mine != null && mine.level == p.level() && mine.door.equals(door)) return Uniques.refuse(p, "You are already home");
        for (var c : CLAIMS.values()) if (c.owner != p && c.level == p.level() && c.box().intersects(new AABB(door).inflate(HALF))) return Uniques.refuse(p, "This is too close to " + c.owner.getScoreboardName() + "'s territory");
        drop(p);
        CLAIMS.put(p.getUUID(), new Claim(p, p.level(), door));
        save(p);
        Uniques.say(p, "Home. Everything within " + HALF + " blocks of this door is your territory");
        return true;
    }
    private static boolean rule(ServerPlayer p) {
        if (!atHome(p)) return Uniques.refuse(p, "You only make the rules at home");
        var c = CLAIMS.get(p.getUUID());
        if (c.bans(next(p))) return Uniques.refuse(p, "That is already the rule here");
        c.rules.clear(); c.rules.add(next(p));
        save(p);
        tell(c, "House rule: " + next(p).text);
        return true;
    }
    /** Everyone's gear counts as plain iron, the owner's too. Away from home, only the creature you look at, and briefly. */
    private static boolean shoesOff(ServerPlayer p, double power) {
        if (atHome(p)) {
            var c = CLAIMS.get(p.getUUID());
            c.shoes = Uniques.now(c.level) + Uniques.ticks(30, power);
            tell(c, "Shoes off! All gear counts as plain iron here");
            return true;
        }
        var t = Abilities.target(p, 12);
        if (t == null) return Uniques.refuse(p, "You aren't home. Look at one creature");
        plain(t); plain(p);
        AWAY.put(t, Uniques.now(t.level()) + Uniques.ticks(6, power)); AWAY.put(p, Uniques.now(p.level()) + Uniques.ticks(6, power));
        return true;
    }
    private static final Map<LivingEntity, Long> AWAY = new HashMap<>();

    private static boolean getOut(ServerPlayer p, double power) {
        var t = Abilities.target(p, 20);
        if (t == null) return false;
        if (Uniques.boss(t)) return Uniques.refuse(p, t.getName().getString() + " goes where it wants");
        if (!atHome(p) || !CLAIMS.get(p.getUUID()).holds(t)) {   // away from home it is only a shove
            var d = t.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(1.1);
            t.setDeltaMovement(d.x, 0.35, d.z); Weight.moved(t);
            return true;
        }
        var c = CLAIMS.get(p.getUUID());
        if (c.shut > Uniques.now(c.level)) return Uniques.refuse(p, "Nobody can leave right now");
        c.banned.put(t.getUUID(), Uniques.now(c.level) + Uniques.ticks(30, power));
        out(c, t);
        if (t instanceof ServerPlayer o) Uniques.say(o, "You are not welcome in " + p.getScoreboardName() + "'s home");
        return true;
    }
    /** Puts someone just past the border, on the side they are nearest to. */
    private static void out(Claim c, LivingEntity e) {
        double x = e.getX() - c.door.getX() - 0.5, z = e.getZ() - c.door.getZ() - 0.5;
        if (Math.abs(x) >= Math.abs(z)) x = x < 0 ? -HALF - 2 : HALF + 2; else z = z < 0 ? -HALF - 2 : HALF + 2;
        x += c.door.getX() + 0.5; z += c.door.getZ() + 0.5;
        double y = c.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
        if (y <= c.level.getMinY()) y = e.getY();   // nothing below: over the void, or the test's empty sky
        e.stopRiding(); move(e, new Vec3(x, y, z));
        e.setDeltaMovement(Vec3.ZERO); e.resetFallDistance();
    }
    private static void move(LivingEntity e, Vec3 to) {
        if (e instanceof ServerPlayer o) o.teleportTo(o.level(), to.x, to.y, to.z, Set.of(), o.getYRot(), o.getXRot(), false);
        else e.teleportTo(to.x, to.y, to.z);
    }

    private static boolean saidSo(ServerPlayer p, double power) {
        if (!atHome(p)) return Uniques.refuse(p, "You only make the rules at home");
        var c = CLAIMS.get(p.getUUID());
        Rule second = next(p);
        while (c.rules.contains(second)) second = Rule.values()[(second.ordinal() + 1) % Rule.values().length];
        c.extra = second;
        c.shut = Uniques.now(c.level) + Uniques.ticks(10, power);
        c.side.clear(); c.last.clear();
        for (var e : c.level.getEntitiesOfClass(LivingEntity.class, c.box().inflate(8), LivingEntity::isAlive)) { c.side.put(e.getUUID(), c.holds(e)); c.last.put(e.getUUID(), e.position()); }
        tell(c, "Because I said so: " + String.join(" and ", java.util.stream.Stream.concat(c.rules.stream(), java.util.stream.Stream.of(second)).map(r -> r.text).toList()) + ". Nobody comes in or leaves");
        return true;
    }

    private static void tell(Claim c, String text) { for (var o : c.level.players()) if (c.holds(o)) Uniques.say(o, text); }

    // ---- the place ----

    static void tick() {
        for (var c : List.copyOf(CLAIMS.values())) {
            long now = Uniques.now(c.level);
            if (eternia.world.Loaded.at(c.level, c.door) && doorAt(c.level, c.door) == null) { broken(c); continue; }
            var here = c.level.getEntitiesOfClass(LivingEntity.class, c.box().inflate(4), e -> e.isAlive() && !e.isSpectator());
            if (c.shut > now) border(c, here);
            c.banned.values().removeIf(t -> t <= now);
            for (var e : here) if (c.banned.containsKey(e.getUUID()) && c.holds(e)) out(c, e);
            boolean fire = c.bans(Rule.FIRE), sky = c.bans(Rule.FLYING);
            for (var e : here) if (c.holds(e)) { if (fire && e.isOnFire()) e.clearFire(); if (sky) ground(e); }
            if (c.level.getGameTime() % 10 != 0 && Uniques.skipped == 0) continue;
            shoes(c, here, c.shoes > now);
            guests(c, here);
            for (var o : c.level.players()) edge(c, o);
        }
        AWAY.entrySet().removeIf(x -> { boolean over = x.getKey().isRemoved() || x.getValue() <= Uniques.now(x.getKey().level()); if (over) own(x.getKey()); return over; });
    }
    /** Nothing flies: wings fold, and whatever floats comes down. */
    private static void ground(LivingEntity e) {
        if (e instanceof Player p) {
            if (p.isFallFlying()) p.stopFallFlying();
            if (p.getAbilities().flying && !p.isCreative()) { p.getAbilities().flying = false; p.onUpdateAbilities(); }
            return;
        }
        if (!e.onGround() && (e.isNoGravity() || e.isFallFlying() || e.typeHolder().is(net.minecraft.tags.EntityTypeTags.FALL_DAMAGE_IMMUNE)) && e.getDeltaMovement().y > -0.4) { e.setDeltaMovement(e.getDeltaMovement().multiply(0.5, 0, 0.5).add(0, -0.4, 0)); e.needsSync = true; }
    }
    private static void border(Claim c, List<LivingEntity> here) {
        for (var e : here) c.side.putIfAbsent(e.getUUID(), c.holds(e));
        for (var x : c.side.entrySet()) {
            if (!(c.level.getEntity(x.getKey()) instanceof LivingEntity e) || !e.isAlive()) continue;
            if (c.holds(e) == x.getValue()) { c.last.put(x.getKey(), e.position()); continue; }
            var back = c.last.get(x.getKey());
            if (back != null) { move(e, back); e.setDeltaMovement(Vec3.ZERO); if (e instanceof ServerPlayer o) Uniques.say(o, x.getValue() ? "Nobody leaves yet" : "Nobody comes in yet"); }
        }
    }
    private static void guests(Claim c, List<LivingEntity> here) {
        var now = new HashSet<UUID>();
        for (var e : here) {
            if (e == c.owner || !c.holds(e) || !(e instanceof Player || e instanceof Enemy)) continue;
            now.add(e.getUUID());
            if (!c.guests.contains(e.getUUID())) {
                Uniques.say(c.owner, e.getName().getString() + " has stepped into your home");
                if (e instanceof ServerPlayer o) Uniques.say(o, "You enter " + c.owner.getScoreboardName() + "'s home" + (c.rules.isEmpty() ? "" : ". House rule: " + c.rules.iterator().next().text));
            }
        }
        c.guests.clear(); c.guests.addAll(now);
    }
    /** The border shimmers for anyone close to it. */
    private static void edge(Claim c, ServerPlayer o) {
        double x = o.getX() - c.door.getX() - 0.5, z = o.getZ() - c.door.getZ() - 0.5;
        if (Math.abs(x) > HALF + 6 || Math.abs(z) > HALF + 6 || Math.abs(o.getY() - c.door.getY()) > HALF) return;
        var r = c.level.getRandom();
        for (int i = 0; i < 6; i++) {
            double along = (r.nextDouble() - 0.5) * 10, up = r.nextDouble() * 3;
            if (Math.abs(HALF - Math.abs(x)) < 6) c.level.sendParticles(o, ParticleTypes.END_ROD, false, false, c.door.getX() + 0.5 + Math.signum(x) * HALF, o.getY() + up, o.getZ() + along, 1, 0, 0, 0, 0);
            if (Math.abs(HALF - Math.abs(z)) < 6) c.level.sendParticles(o, ParticleTypes.END_ROD, false, false, o.getX() + along, o.getY() + up, c.door.getZ() + 0.5 + Math.signum(z) * HALF, 1, 0, 0, 0, 0);
        }
    }

    // ---- plain iron ----

    private static final EquipmentSlot[] ARMOUR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final int[] IRON = {2, 6, 5, 2};
    static final double SWORD = 5;
    private static double worn(LivingEntity e, EquipmentSlot s, Holder<Attribute> what) {
        double[] sum = {0};
        e.getItemBySlot(s).forEachModifier(s, (a, m) -> { if (a.equals(what) && m.operation() == AttributeModifier.Operation.ADD_VALUE) sum[0] += m.amount(); });
        return sum[0];
    }
    /** The difference between what someone wears and holds and the same in iron. */
    private static void plain(LivingEntity e) {
        double armour = 0, tough = 0;
        for (int i = 0; i < ARMOUR.length; i++) {
            double has = worn(e, ARMOUR[i], Attributes.ARMOR);
            if (has > 0) armour += IRON[i] - has;
            tough -= worn(e, ARMOUR[i], Attributes.ARMOR_TOUGHNESS);
        }
        double blade = worn(e, EquipmentSlot.MAINHAND, Attributes.ATTACK_DAMAGE);
        set(e, Attributes.ARMOR, armour); set(e, Attributes.ARMOR_TOUGHNESS, tough); set(e, Attributes.ATTACK_DAMAGE, blade > 0 ? SWORD - blade : 0);
    }
    private static void own(LivingEntity e) { set(e, Attributes.ARMOR, 0); set(e, Attributes.ARMOR_TOUGHNESS, 0); set(e, Attributes.ATTACK_DAMAGE, 0); }
    private static void set(LivingEntity e, Holder<Attribute> what, double by) {
        var a = e.getAttribute(what);
        if (a == null) return;
        if (Math.abs(by) < 1e-6) a.removeModifier(PLAIN); else a.addOrUpdateTransientModifier(new AttributeModifier(PLAIN, by, AttributeModifier.Operation.ADD_VALUE));
    }
    private static void shoes(Claim c, List<LivingEntity> here, boolean on) {
        c.plain.removeIf(e -> { boolean over = !on || e.isRemoved() || !c.holds(e); if (over) own(e); return over; });
        if (on) for (var e : here) if (c.holds(e)) { plain(e); c.plain.add(e); }
    }

    // ---- events ----

    static void incoming(LivingIncomingDamageEvent e) {
        if (e.getSource().getEntity() instanceof LivingEntity by && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            for (var c : CLAIMS.values()) {
                if (c.level != e.getEntity().level()) continue;
                long now=Uniques.now(c.level);
                boolean victim=c.holds(e.getEntity()), attacker=c.holds(by);
                if (c.ceasefire>now && victim || c.threshold>now && victim!=attacker) { e.setCanceled(true); return; }
            }
        }
        if ((e.getSource().is(DamageTypeTags.IS_FIRE) || Hit.read(e.getSource()).element() == Element.FIRE) && bans(e.getEntity(), Rule.FIRE)) e.setCanceled(true);
    }
    static void heal(LivingHealEvent e) { if (bans(e.getEntity(), Rule.HEALING)) e.setCanceled(true); }
    static void joins(EntityJoinLevelEvent e) {
        if (e.loadedFromDisk() || !(e.getEntity() instanceof Projectile shot) || shot instanceof FishingHook) return;
        for (var c : CLAIMS.values()) if (c.bans(Rule.SHOOTING) && (c.holds(e.getLevel(), shot.position()) || shot.getOwner() != null && c.holds(shot.getOwner()))) {
            e.setCanceled(true);
            if (shot.getOwner() instanceof ServerPlayer o) Uniques.say(o, "House rule: no shooting");
            return;
        }
    }
    static void dig(BreakBlockEvent e) {
        if (!(e.getLevel() instanceof ServerLevel l) || e.getPlayer().isCreative()) return;
        for (var c : CLAIMS.values()) {
            // The front door can always be broken: that is how anyone gets rid of a house rule.
            if (e.getPos().equals(c.door) || e.getPos().equals(c.door.above()) || !c.bans(Rule.DIGGING) || !c.holds(l, Vec3.atCenterOf(e.getPos()))) continue;
            e.setCanceled(true);
            if (e.getPlayer() instanceof ServerPlayer o) Uniques.say(o, "House rule: no digging");
            return;
        }
    }
    /** Doors, walls and lights tell their owner who touches them. */
    static void touch(PlayerInteractEvent e) {
        if (!(e.getLevel() instanceof ServerLevel l)) return;
        for (var c : CLAIMS.values()) {
            if (e.getEntity() == c.owner || !c.holds(l, Vec3.atCenterOf(e.getPos()))) continue;
            var s = l.getBlockState(e.getPos());
            if (e instanceof PlayerInteractEvent.LeftClickBlock || s.is(BlockTags.DOORS) || s.is(BlockTags.TRAPDOORS) || s.getLightEmission(l, e.getPos()) > 0 || l.getBlockEntity(e.getPos()) != null)
                Uniques.say(c.owner, e.getEntity().getName().getString() + " is touching the " + s.getBlock().getName().getString() + " in your home");
        }
    }

    private static void broken(Claim c) {
        drop(c.owner); save(c.owner);
        Uniques.effect(c.owner, Status.PARALYSIS, 60, 0);
        Uniques.say(c.owner, "Your front door is gone, and your home with it");
    }

    // ---- saving ----

    private static void save(ServerPlayer p) {
        var j = PlayerPoints.journal(p); var c = CLAIMS.get(p.getUUID());
        for (String k : List.of("homeDoor", "homeLevel", "homeRule")) j.remove(k);
        if (c != null) {
            j.putLong("homeDoor", c.door.asLong()); j.putString("homeLevel", c.level.dimension().identifier().toString());
            j.putString("homeRule", c.rules.isEmpty() ? "" : c.rules.iterator().next().name());
        }
        PlayerPoints.save(p);
    }
    /** The owner is back: the claim wakes up. Someone who no longer has this ability has no claim either. */
    static void tick(ServerPlayer p) {
        if (p.tickCount % 20 != 0) return;
        var j = PlayerPoints.journal(p); String where = j.getStringOr("homeLevel", "");
        if (where.isEmpty()) return;
        if (!Uniques.holds(p, ID)) { forget(p); return; }
        if (CLAIMS.containsKey(p.getUUID())) return;
        for (var l : p.level().getServer().getAllLevels()) if (l.dimension().identifier().toString().equals(where)) {
            var c = new Claim(p, l, BlockPos.of(j.getLongOr("homeDoor", 0)));
            for (var o : CLAIMS.values()) if (o.level == l && o.box().intersects(c.box())) { forget(p); Uniques.say(p, o.owner.getScoreboardName() + " claimed your home while you were away"); return; }
            for (var r : Rule.values()) if (r.name().equals(j.getStringOr("homeRule", ""))) c.rules.add(r);
            CLAIMS.put(p.getUUID(), c);
        }
    }
    private static void drop(ServerPlayer p) { var c = CLAIMS.remove(p.getUUID()); if (c != null) for (var e : c.plain) own(e); }
    static void forget(ServerPlayer p) { drop(p); save(p); }
    /** Logging out or changing worlds: the saved claim stays. */
    static void leave(ServerPlayer p) { drop(p); if (AWAY.remove(p) != null) own(p); }
}
