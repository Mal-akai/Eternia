package eternia.family;

import eternia.family.Kin.Person;
import eternia.folk.Citizen;
import eternia.folk.People;
import eternia.folk.Relatives;
import eternia.folk.TalkSync;
import eternia.maker.Made;
import eternia.world.Loaded;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/** The bodies of relatives: where they are, whom they follow, and how they fight. What is written in {@link Kin} counts; a body that is missing is made again, one too many goes. */
final class Bodies implements Relatives.Rules {
    /** How long somebody who fell in a fight sits out, in ticks. */
    static final int FAINT = 2400;

    static void listen(IEventBus game) {
        // Nobody of the family ever dies in a fight. They go down, and get up again later.
        game.addListener((LivingDeathEvent e) -> {
            if (!(e.getEntity() instanceof Citizen c) || c.kin().isEmpty() || !(c.level() instanceof ServerLevel l) || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
            var k = Kin.of(l.getServer()); var p = person(k, c); if (p == null) return;
            e.setCanceled(true); c.setHealth(1); c.removeAllEffects(); c.clearFire(); p.rest = l.getGameTime() + FAINT; Mood.add(p, -12, "I got hurt"); c.sink(); k.setDirty();
            for (var o : Family.ears(l.getServer(), k, p)) Family.say(p, p.first() + " is down", "Hurt, but alive. {-Back on their feet in 2 minutes.}").to(o);
        });
    }

    static Person person(Kin k, Citizen c) { try { return k.get(Integer.parseInt(c.kin())); } catch (NumberFormatException e) { return null; } }
    static ServerLevel level(MinecraftServer s, String dim) { return s.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(dim))); }
    static void place(Person c, net.minecraft.world.level.Level l, BlockPos at) { c.dim = l.dimension().identifier().toString(); c.at = at.immutable(); }
    static Citizen body(MinecraftServer s, Person c) { var l = level(s, c.dim); return c.body != null && l != null && l.getEntity(c.body) instanceof Citizen b && !b.isRemoved() ? b : null; }
    /** A free spot a few steps from here, or this one. */
    static BlockPos beside(ServerLevel l, BlockPos at, int reach) {
        for (int i = 0; i < 24; i++) { var q = at.offset(l.getRandom().nextInt(reach * 2 + 1) - reach, 0, l.getRandom().nextInt(reach * 2 + 1) - reach); if (!q.equals(at) && Loaded.column(l, q)) for (int dy : new int[] {0, 2, -2}) if (Citizen.clear(l, q.above(dy)) instanceof BlockPos free) return free; }
        return at;
    }
    static void dress(MinecraftServer s, Kin k, Person c, Citizen b) {
        var partner = k.spouse(c); var parent = k.get(c.mum);
        b.relate(c.id, c.name, c.temper, !c.teen(), partner != null ? partner.first() : parent != null ? parent.first() : "", c.seen(), c.genes, c.tall(), c.marks());
        b.setItemSlot(EquipmentSlot.MAINHAND, c.teen() ? Chores.tool(c, Made.read(s, c.hand)) : net.minecraft.world.item.ItemStack.EMPTY);
        double health = 20 + 2 * Math.max(-5, c.mod(Kin.Score.CON)) + (eternia.look.Trait.STURDY.in(c.traits) ? 2 : 0);
        b.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health); if (b.getHealth() > health) b.setHealth((float) health);
        b.home = b.work = c.home;
        eternia.folk.Being.set(b, eternia.folk.Being.kin(c.race, c.blood, c.scores, c.tall()));
    }
    static Citizen spawn(MinecraftServer s, Kin k, Person c) {
        var l = level(s, c.dim); var b = l == null ? null : People.CITIZEN.get().create(l, EntitySpawnReason.EVENT); if (b == null) return null;
        b.snapTo(c.at.getX() + .5, c.at.getY(), c.at.getZ() + .5, l.getRandom().nextFloat() * 360, 0); dress(s, k, c, b); b.setHealth(b.getMaxHealth());
        c.body = b.getUUID(); k.setDirty(); l.addFreshEntity(b); return b;
    }
    /** Takes their body away: they are somewhere else now. */
    static void leave(MinecraftServer s, Person c) { if (body(s, c) instanceof Citizen b) b.discard(); c.body = null; }

    private static boolean welcome(ServerPlayer p) { return p.isAlive() && !p.isSpectator() && !eternia.creation.WhiteRoom.in(p); }
    private static ServerPlayer boss(MinecraftServer s, Person c) { return c.job.equals("follow") && c.boss != null && s.getPlayerList().getPlayer(c.boss) instanceof ServerPlayer p && welcome(p) ? p : null; }

    /** Once a second for everybody who should be somewhere: a body where the land is loaded. */
    static void keep(MinecraftServer s, Kin k, Person c) {
        if (!c.trip.isEmpty()) return;
        var b = body(s, c); var boss = boss(s, c);
        if (b != null) { if (!b.blockPosition().equals(c.at)) place(c, b.level(), b.blockPosition()); if (boss == null || boss.level() == b.level() && boss.distanceToSqr(b) < 40 * 40) return; }
        if (boss != null) {   // followers are never left behind
            if (!boss.onGround() && !boss.isInWater() && s.getTickCount() % 200 != 0) return;
            if (b != null) b.discard(); place(c, boss.level(), beside(boss.level(), boss.blockPosition(), 3)); spawn(s, k, c); return;
        }
        var l = level(s, c.dim);
        if (l != null && Loaded.column(l, c.at) && l.areEntitiesLoaded(ChunkPos.containing(c.at).pack()) && l.getEntity(c.body == null ? new java.util.UUID(0, 0) : c.body) == null) spawn(s, k, c);
    }

    // ---- their day ----

    private static final Map<Citizen, LivingEntity> FOES = new WeakHashMap<>();

    @Override public void tick(ServerLevel l, Citizen b, boolean second) {
        if (!second && b.tickCount % 5 != 0) return;
        var k = Kin.of(l.getServer()); var c = person(k, b);
        if (c == null || c.gone || c.own || c.player != null || !b.getUUID().equals(c.body)) { b.discard(); return; }
        if (c.rest > l.getGameTime()) { if (b.act() != Citizen.SIT) b.sink(); b.getNavigation().stop(); return; }
        if (c.rest > 0) { c.rest = 0; b.setHealth(b.getMaxHealth()); b.up(); }
        if (second && b.tickCount % 100 < 20 && b.getHealth() < b.getMaxHealth()) b.heal(1);
        if (c.teen() && !Chores.ALL.contains(c.job) && !c.job.equals("home") && fight(l, b, c, second)) return;
        if (boss(l.getServer(), c) instanceof ServerPlayer p && p.level() == l) {
            double far = b.distanceToSqr(p);
            if (far > 16) b.up();
            if (far > 26 * 26 && p.onGround()) { var at = beside(l, p.blockPosition(), 3); b.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5, b.getYRot(), 0); b.getNavigation().stop(); }
            else if (far > 16) b.getNavigation().moveTo(p, far > 100 ? 1.7 : 1.3);
            else if (far < 7 && !b.getNavigation().isDone()) b.getNavigation().stop();
            else if (second && !c.grown() && b.getRandom().nextInt(6) == 0) b.roam(l, p.blockPosition(), 3, 1.2);
            if (second) chatter(l, b, c);
            return;
        }
        if (!second) return;
        boolean home = c.homeDim.equals(l.dimension().identifier().toString()); var at = home ? c.home : c.at; double far = b.distanceToSqr(at.getX() + .5, at.getY(), at.getZ() + .5);
        if (c.job.equals("follow")) { if (b.getRandom().nextInt(8) == 0) b.roam(l, b.blockPosition(), 3, 1); return; }   // waits where they were left
        if (!home || far > 48 * 48) { if (level(l.getServer(), c.homeDim) != null) { b.discard(); c.dim = c.homeDim; c.at = c.home; } return; }   // on the way home; they will be there when somebody is
        if (far > 20 * 20 || l.isDarkOutside() && !c.job.equals("guard") && far > 9 && b.act() != Citizen.SIT && !b.isSleeping()) { b.up(); b.getNavigation().moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 1.2); return; }
        if (l.isDarkOutside() && !c.job.equals("guard")) { b.rest(l); return; }
        if (b.isSleeping()) b.up();
        if (Chores.ALL.contains(c.job)) { b.up(); if (Chores.work(l, b, c)) return; }
        int r = b.getRandom().nextInt(20);
        if (r < 4 || c.job.equals("guard") && r < 8) { b.up(); b.roam(l, at, c.job.equals("guard") ? 10 : 6, c.teen() ? 1 : 1.35); } else if (r == 4 && c.teen()) b.rest(l);
        chatter(l, b, c);
    }
    private static void chatter(ServerLevel l, Citizen b, Person c) {
        if (b.getRandom().nextInt(50) == 0 && b.bubble().isEmpty() && !b.isSleeping() && l.getNearestPlayer(b, 10) != null) b.call(FamilyTalk.murmur(c, b.getRandom()), 70);
    }

    /** What they hit with, for their strength, their age and what is in their hand. */
    static float blow(Citizen b, Person c) {
        double[] sum = {2};
        b.getMainHandItem().forEachModifier(EquipmentSlot.MAINHAND, (a, m) -> { if (a.is(Attributes.ATTACK_DAMAGE)) sum[0] += m.amount(); });
        return (float) Math.max(1, (sum[0] + c.mod(Kin.Score.STR)) * (c.grown() ? 1 : .7) * (eternia.look.Trait.STRONG.in(c.traits) ? 1.04 : 1));
    }
    private static boolean foe(Citizen b, LivingEntity e) { return e != null && e.isAlive() && !e.isRemoved() && e.level() == b.level() && !(e instanceof Player) && !(e instanceof Citizen) && e.distanceToSqr(b) < 18 * 18; }
    private static boolean fight(ServerLevel l, Citizen b, Person c, boolean look) {
        var foe = FOES.get(b);
        if (!foe(b, foe)) {
            FOES.remove(b); foe = null; if (!look) return false;
            var p = boss(l.getServer(), c);
            if (p != null && foe(b, p.getLastHurtByMob()) && p.tickCount - p.getLastHurtByMobTimestamp() < 200) foe = p.getLastHurtByMob();
            else if (p != null && foe(b, p.getLastHurtMob()) && p.getLastHurtMob() instanceof Enemy && p.tickCount - p.getLastHurtMobTimestamp() < 200) foe = p.getLastHurtMob();
            else if (foe(b, b.getLastHurtByMob())) foe = b.getLastHurtByMob();
            else for (var m : l.getEntitiesOfClass(Mob.class, b.getBoundingBox().inflate(c.job.equals("guard") ? 14 : 8, 4, c.job.equals("guard") ? 14 : 8), m -> m instanceof Enemy && foe(b, m) && (c.job.equals("guard") || m.getTarget() != null) && b.hasLineOfSight(m))) if (foe == null || m.distanceToSqr(b) < foe.distanceToSqr(b)) foe = m;
            if (foe == null || foe instanceof net.minecraft.world.entity.monster.Creeper) return false;   // nobody hits a creeper with a hoe
            FOES.put(b, foe);
        }
        b.up(); b.getLookControl().setLookAt(foe, 40, 40); b.getNavigation().moveTo(foe, 1.45);
        double reach = 1.6 + b.getBbWidth() + foe.getBbWidth() / 2;
        if (b.distanceToSqr(foe) < reach * reach && b.tickCount % 20 < 5) {
            b.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
            foe.hurtServer(l, l.damageSources().mobAttack(b), blow(b, c));
        }
        return true;
    }
    @Override public boolean fights(Citizen b, DamageSource s) {
        if (!(b.level() instanceof ServerLevel l) || !(s.getEntity() instanceof LivingEntity by) || by instanceof Player || by instanceof Citizen) return false;
        var c = person(Kin.of(l.getServer()), b); return c != null && c.teen() && c.rest <= l.getGameTime();
    }

    // ---- the rest is talk ----

    @Override public void menu(ServerPlayer p, AbstractVillager c, List<TalkSync.Option> out) { FamilyTalk.court(p, c, out); }
    @Override public void open(ServerPlayer p, Citizen c) { FamilyTalk.open(p, c); }
    @Override public void pick(ServerPlayer p, AbstractVillager c, String id) { if (c instanceof Citizen b && !b.kin().isEmpty()) FamilyTalk.pick(p, b, id); else FamilyTalk.courted(p, c, id); }
    @Override public int left(Citizen c, String slot) { return c.level() instanceof ServerLevel l ? Kin.of(l.getServer()).left.getIntOr(slot, 0) : 0; }
}
