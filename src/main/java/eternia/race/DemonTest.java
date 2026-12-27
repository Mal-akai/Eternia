package eternia.race;

import eternia.artisans.PlayerPoints;
import eternia.dev.Mock;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/** Launch test: two demons on a platform in the sky go through every tier and use what it opens. CI requires "demonkind OK". */
public final class DemonTest {
    private DemonTest() {}
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }
    private static BlockPos AT = BlockPos.ZERO;

    private static <T extends Mob> T mob(ServerPlayer p, EntityType<T> type, double ahead) {
        T m = type.create((ServerLevel) p.level(), EntitySpawnReason.NATURAL);
        m.getPersistentData().putInt("eternia_awakened", -1);
        m.snapTo(p.getX(), p.getY(), p.getZ() + ahead, 0, 0);
        m.setNoGravity(true);
        p.level().addFreshEntity(m);
        return m;
    }
    /** Back to the middle, rested, looking at whatever stands ahead at that height. */
    private static void ready(ServerPlayer p, int tier, DemonKind kind) {
        Demon.set(p, tier, kind);
        p.teleportTo(AT.getX() + .5, AT.getY() + 1, AT.getZ() - 3 + .5);
        p.setYRot(0); p.setYHeadRot(0); p.setXRot(20);
        p.removeAllEffects(); p.damageCooldownTime = 0; p.setShiftKeyDown(false);
        p.getAttribute(eternia.power.Stats.DODGE).setBaseValue(-100);   // no blow misses by chance
        p.setHealth(p.getMaxHealth()); PlayerPoints.fill(p);
    }
    private static float struck(LivingEntity who, net.minecraft.world.damagesource.DamageSource by, float amount) {
        who.setHealth(who.getMaxHealth()); who.damageCooldownTime = 0;
        float before = who.getHealth();
        who.hurtServer((ServerLevel) who.level(), by, amount);
        return before - who.getHealth();
    }
    private static boolean act(ServerPlayer p, String what) { return Demon.act(p, what); }
    private static boolean open(ServerPlayer p, Block b) {
        // Asked for a wall beside the player, not for the floor under them.
        return b.defaultBlockState().getCollisionShape(p.level(), p.blockPosition(), CollisionContext.of(p)).isEmpty();
    }

    public static String test(ServerLevel l) {
        ServerPlayer a = null, b = null;
        AT = l.getRespawnData().pos().atY(250);   // these chunks are kept awake
        for (var at : BlockPos.betweenClosed(AT.offset(-5, 0, -5), AT.offset(5, 0, 5))) l.setBlockAndUpdate(at, Blocks.STONE.defaultBlockState());
        var alive = new java.util.ArrayList<Mob>();
        try {
            a = Mock.join(l, "baron", AT.getX() + .5, AT.getY() + 1, AT.getZ() - 2.5);
            b = Mock.join(l, "cambion", AT.getX() + .5, AT.getY() + 1, AT.getZ() + .5);
            tiers(a);
            body(a, l, alive);
            souls(a, b, l, alive);
            return "demonkind OK (5 tiers, " + Demon.NEEDS[Demon.BARON] + " essence to the top, " + Demon.skills(a).size() + " skills)";
        } catch (RuntimeException e) {
            com.mojang.logging.LogUtils.getLogger().error("demonkind test", e);
            return "demonkind FAILED: " + e.getMessage();
        } finally {
            Demon.die = 0;
            for (var m : alive) m.discard();
            for (var p : java.util.Arrays.asList(a, b)) if (p != null) Mock.leave(p);
            for (var at : BlockPos.betweenClosed(AT.offset(-5, 0, -5), AT.offset(5, 0, 5))) l.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
        }
    }

    private static void tiers(ServerPlayer p) {
        Birth.set(p, "human");
        int human = PlayerPoints.manaMax(p);
        check(Demon.tier(p) == 0 && Demon.blocked(p, "demon_dematerialize") != null, "a human has a tier");
        ready(p, Demon.CAMBION, DemonKind.PLAIN);
        check(Demon.essence(p) == 0 && PlayerPoints.manaMax(p) >= Math.max(human * 2, Demon.LEAST_MANA), "a Cambion's mana is " + PlayerPoints.manaMax(p) + " against " + human);
        check(Demon.blocked(p, "demon_dematerialize") == null && Demon.blocked(p, "demon_possess") != null, "wrong skills for a Cambion");
        int mana = PlayerPoints.manaMax(p); float health = p.getMaxHealth();
        for (int t = 2; t <= Demon.BARON; t++) {
            Demon.feed(p, Demon.NEEDS[t] - Demon.essence(p) - 1); check(Demon.tier(p) == t - 1, "rose too soon to " + t);
            Demon.feed(p, 1); check(Demon.tier(p) == t, "did not rise to " + t);
            check(PlayerPoints.manaMax(p) >= mana && p.getMaxHealth() == health + 2 * (t - 1), "tier " + t + " has " + PlayerPoints.manaMax(p) + " mana and " + p.getMaxHealth() + " health");
        }
        for (String s : Demon.skills(p)) check(Demon.blocked(p, s) == null, "a Baron cannot use " + s);
        check(Lineage.subrace(Demon.shown(p)).startsWith("Baron") && Lineage.species(Demon.shown(p)).equals("Demonkind"), "shown as " + Demon.shown(p));
        // A drained demon falls apart; a fed one refills.
        Demon.drain(p, Integer.MAX_VALUE); check(PlayerPoints.mana(p) == 0, "not drained");
        p.setHealth(p.getMaxHealth()); p.tickCount = 30; Demon.tick(p); check(p.getHealth() < p.getMaxHealth(), "an empty demon does not come apart, health " + p.getHealth());
        p.tickCount = 40; Demon.tick(p); check(PlayerPoints.mana(p) > 0, "mana does not come back");
        check(!Demon.holds(1, 20, 5, false) && Demon.holds(20, 0, 50, false) && Demon.holds(1, 0, 50, true) && Demon.holds(10, 2, 12, false) && !Demon.holds(9, 2, 12, false), "saving throws");
        int plain = 0, legends = 0, djinn = 0;
        for (int d = 1; d <= 100; d++) { var k = DemonKind.born(d, d); if (k == DemonKind.PLAIN) plain++; if (k.legend()) legends++; if (k == DemonKind.DJINN) djinn++; }
        check(legends == 1 && djinn == DemonKind.COMMON_ODDS && plain == 99 - 4 * DemonKind.COMMON_ODDS, "births: " + plain + " plain, " + legends + " legends, " + djinn + " djinn");
    }

    private static void body(ServerPlayer p, ServerLevel l, List<Mob> alive) {
        // Pure metals and stolen spirit, from Servitor on.
        ready(p, Demon.CAMBION, DemonKind.PLAIN);
        var foe = mob(p, EntityTypes.ZOMBIE, 2); alive.add(foe); foe.setNoAi(true);
        foe.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.GOLDEN_SWORD));
        float gold = struck(p, l.damageSources().mobAttack(foe), 4), wither = struck(p, l.damageSources().wither(), 4);
        ready(p, Demon.SERVITOR, DemonKind.PLAIN);
        float gold2 = struck(p, l.damageSources().mobAttack(foe), 4), wither2 = struck(p, l.damageSources().wither(), 4);
        check(gold > 0 && Math.abs(gold2 - gold * Demon.METAL) < .1f, "gold did " + gold + " then " + gold2);
        check(wither > 0 && Math.abs(wither2 - wither * Demon.RESIST) < .1f, "wither did " + wither + " then " + wither2);
        int full = PlayerPoints.mana(p); check(Demon.steal(p, 20) == 10 && PlayerPoints.mana(p) == full - 10, "a Servitor lost more than half");
        // Ghosts: blades miss, walls open at Constable.
        check(act(p, "ghost") && Physiology.ghost(p) && !open(p, Blocks.STONE), "a Servitor walks through walls");
        check(struck(p, l.damageSources().mobAttack(foe), 4) == 0, "a ghost was cut");
        ready(p, Demon.CONSTABLE, DemonKind.PLAIN);
        check(open(p, Blocks.STONE) && open(p, Blocks.IRON_DOOR) && !open(p, Blocks.BEDROCK) && !open(p, Blocks.BARRIER), "phasing is wrong");
        check(!Blocks.STONE.defaultBlockState().getCollisionShape(l, p.blockPosition().below(), CollisionContext.of(p)).isEmpty(), "a ghost falls through the floor");
        l.setBlockAndUpdate(p.blockPosition().above(), Blocks.STONE.defaultBlockState());
        check(Phasing.inside(p) && !act(p, "ghost") && Demon.refused() && Physiology.ghost(p), "took form inside a wall");
        l.setBlockAndUpdate(p.blockPosition().above(), Blocks.AIR.defaultBlockState());
        check(act(p, "ghost") && !Physiology.ghost(p) && !open(p, Blocks.STONE), "did not take form");
        check(act(p, "sight") && act(p, "souls"), "sight");
        // Stealing mana from a creature that has some.
        ready(p, Demon.CONSTABLE, DemonKind.PLAIN); Demon.drain(p, 50);
        int low = PlayerPoints.mana(p); act(p, "steal"); check(PlayerPoints.mana(p) >= low, "pickpocket cost mana");
        foe.discard();
    }

    private static void souls(ServerPlayer p, ServerPlayer o, ServerLevel l, List<Mob> alive) {
        Birth.set(o, "human"); o.setHealth(o.getMaxHealth());
        // Exorcism lifts what is weaker than the demon.
        ready(p, Demon.ADJUDICATOR, DemonKind.PLAIN); p.setShiftKeyDown(true);
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 0)); p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 5));
        check(act(p, "exorcism") && !p.hasEffect(MobEffects.POISON) && p.hasEffect(MobEffects.WEAKNESS), "exorcism at tier IV");
        ready(p, Demon.CAMBION, DemonKind.HUMILITY); p.setShiftKeyDown(true);
        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 5));
        check(Demon.blocked(p, "demon_exorcism") == null && act(p, "exorcism") && !p.hasEffect(MobEffects.WEAKNESS), "a Virtue's exorcism");
        // Asking a player, and riding along.
        ready(p, Demon.ADJUDICATOR, DemonKind.PLAIN);
        check(!act(p, "possess") && Demon.refused(), "possessed someone in the flesh");
        act(p, "ghost"); check(Physiology.ghost(p), "no ghost");
        boolean asked = act(p, "possess"); check(asked && !Possession.busy(p), "did not ask first: asked " + asked + ", sees " + eternia.progress.Abilities.aimed(p, 8) + " from " + p.position() + " to " + o.position());
        Consent.answer(o, Consent.last(), false); check(!Possession.busy(p), "went in after a no");
        act(p, "possess"); Consent.answer(o, Consent.last(), true);
        check(Possession.busy(p) && p.getVehicle() == o, "did not go in after a yes");
        p.tickCount = 20; Possession.tick(p); check(o.hasEffect(MobEffects.STRENGTH), "the host is no stronger");
        check(Possession.dismiss(o) == 1 && !Possession.busy(p) && p.getVehicle() == null, "the host cannot end it");
        o.removeAllEffects(); o.teleportTo(AT.getX() + 4.5, AT.getY() + 1, AT.getZ() + 4.5);
        // Wearing a creature: it can resist, and it takes the blows.
        ready(p, Demon.ADJUDICATOR, DemonKind.PLAIN); Physiology.setGhost(p, true);
        var beast = mob(p, EntityTypes.PIGLIN_BRUTE, 3); alive.add(beast); beast.setNoAi(true);
        Demon.die = 20; act(p, "possess"); check(!Possession.busy(p), "a 20 did not hold");
        Demon.die = 1; act(p, "possess"); check(Possession.worn(p) == beast, "a 1 held");
        check(p.getData(DemonLook.TYPE).host() == beast.getId(), "clients are not told");
        check(struck(p, l.damageSources().mobAttack(beast), 5) == 0, "the demon took the blow");
        for (int i = 0; i < 40; i++) p.doTick();   // a rested arm
        o.setHealth(o.getMaxHealth()); o.damageCooldownTime = 0; Possession.strike(p, o);
        check(o.getHealth() < o.getMaxHealth(), "the body does not strike");
        act(p, "possess"); check(!Possession.busy(p) && !beast.isNoAi() && !beast.noPhysics, "the body is not free again");
        beast.discard(); Physiology.setGhost(p, false);
        // Judgement.
        ready(p, Demon.BARON, DemonKind.PLAIN);
        var sinner = mob(p, EntityTypes.HUSK, 3); alive.add(sinner); sinner.setNoAi(true);
        check(!act(p, "judge") && Demon.refused(), "judged someone unhurt");
        sinner.setHealth(sinner.getMaxHealth() / 2 - 1); Demon.die = 1; p.setHealth(2);
        check(act(p, "judge") && !sinner.isAlive() && p.getHealth() > 2, "heaven: alive " + sinner.isAlive() + ", healed to " + p.getHealth());
        // Lesser demons serve.
        var blaze = mob(p, EntityTypes.BLAZE, 3); alive.add(blaze); blaze.setNoAi(true);
        check(act(p, "command") && DemonArts.spares(blaze, p), "a blaze does not serve"); blaze.discard();
        // A soul deal lasts until death.
        Demon.die = 0; ready(p, Demon.BARON, DemonKind.PLAIN); o.teleportTo(p.getX(), p.getY(), p.getZ() + 3);
        float hearts = o.getMaxHealth(); act(p, "deal"); Consent.answer(o, Consent.last(), true);
        check(o.getMaxHealth() == hearts + 6 && SoulDeal.gift(o) != null, "the gift did not come");
        int essence = Demon.essence(p);
        NeoForge.EVENT_BUS.post(new LivingDeathEvent(o, l.damageSources().generic()));
        check(SoulDeal.gift(o) == null && Demon.essence(p) >= essence + SoulDeal.COLLECT, "the soul was not collected");
        // Between worlds and back.
        check(act(p, "threshold") && p.level().dimension().equals(SpiritWorld.DIMENSION), "did not cross");
        check(act(p, "threshold") && p.level().dimension().equals(Level.OVERWORLD), "did not come back");
    }
}
