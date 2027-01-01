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
        p.connection.markClientLoaded(); p.hasChangedDimension();   // nobody is there to say so
        p.teleportTo(AT.getX() + .5, AT.getY() + 1, AT.getZ() - 3 + .5);
        p.setYRot(0); p.setYHeadRot(0); p.setXRot(20);
        p.removeAllEffects(); p.damageCooldownTime = 0; p.setShiftKeyDown(false);
        p.getAttribute(eternia.power.Stats.DODGE).setBaseValue(-100);   // no blow misses by chance
        p.setHealth(p.getMaxHealth()); PlayerPoints.fill(p);
    }
    private static float struck(LivingEntity who, net.minecraft.world.damagesource.DamageSource by, float amount) {
        who.setHealth(who.getMaxHealth()); who.damageCooldownTime = 0; if (who instanceof ServerPlayer p) eternia.combat.Clash.fresh(p);
        float before = who.getHealth();
        who.hurtServer((ServerLevel) who.level(), by, amount);
        return before - who.getHealth();
    }
    private static boolean act(ServerPlayer p, String what) { return Demon.act(p, what); }
    private static boolean open(ServerPlayer p, Block b) {
        // Asked for a wall beside the player, not for the floor under them.
        return b.defaultBlockState().getCollisionShape(p.level(), p.blockPosition(), CollisionContext.of(p)).isEmpty();
    }

    /** Test pictures: the demon puts on a creature that stands before it. */
    public static void wear(ServerPlayer p, EntityType<? extends Mob> type) { Physiology.setGhost(p, true); Possession.enter(p, mob(p, type, 2), false); }
    /** Test pictures: into ghost form, and out of it. */
    public static void ghost(ServerPlayer p, boolean on) { Physiology.setGhost(p, on); }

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
            legends(a, b, l, alive);
            common(a, b, l, alive);
            for (var k : DemonKind.values()) for (int t = Demon.CAMBION; t <= Demon.BARON; t++) for (boolean slim : new boolean[] {false, true})
                check(DemonTest.class.getResource("/assets/eternia/" + k.markTexture(t, slim)) != null, "no marks for " + k + " tier " + t);
            return "demonkind OK (5 tiers, " + Demon.NEEDS[Demon.BARON] + " essence to the top, " + eternia.progress.Abilities.DATA_SKILLS.keySet().stream().filter(x -> x.startsWith("demon_")).count() + " skills, 14 legends, 4 common births)";
        } catch (RuntimeException e) {
            com.mojang.logging.LogUtils.getLogger().error("demonkind test", e);
            return "demonkind FAILED: " + e.getMessage();
        } finally {
            Demon.die = 0;
            Legends.clear();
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
        beast.damageCooldownTime = 0; float whole = beast.getHealth();
        check(struck(p, l.damageSources().playerAttack(o), 5) == 0 && beast.getHealth() < whole, "a blow at the demon did not land on its body");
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
        // A soul that comes due while the demon is away waits for it, once.
        SoulDeal.sign(p, o, SoulDeal.Gift.MIGHT); PlayerPoints.journal(o).putString(SoulDeal.HOLDER, "nobody here");
        NeoForge.EVENT_BUS.post(new LivingDeathEvent(o, l.damageSources().generic()));
        var owed = SoulDeal.Owed.of(l.getServer());
        check(owed.take("nobody here") >= SoulDeal.COLLECT && owed.take("nobody here") == 0, "a soul was lost while its demon was away");
        owed.add(p.getStringUUID(), 700); essence = Demon.essence(p); SoulDeal.settle(p);
        check(Demon.essence(p) == essence + 700 && owed.take(p.getStringUUID()) == 0, "what waited was not paid");
        // The body leaves the game: nobody died, so the demon is not hurt.
        var guest = Mock.join(l, "guest", p.getX(), p.getY(), p.getZ() + 3);
        ready(p, Demon.ADJUDICATOR, DemonKind.PLAIN); Physiology.setGhost(p, true); Possession.enter(p, guest, false);
        Mock.leave(guest); Possession.tick(p);
        check(!Possession.busy(p) && p.getHealth() == p.getMaxHealth(), "hurt because the other player left");
        Physiology.setGhost(p, false); ready(p, Demon.BARON, DemonKind.PLAIN);
        // Between worlds and back.
        check(act(p, "threshold") && p.level().dimension().equals(SpiritWorld.DIMENSION), "did not cross");
        check(act(p, "threshold") && p.level().dimension().equals(Level.OVERWORLD), "did not come back");
    }

    // ---- legends -----------------------------------------------------------------------------------------------

    /** A fresh husk with nothing on its mind, ahead of the demon. */
    private static Mob husk(ServerPlayer p, List<Mob> alive) { var m = mob(p, EntityTypes.HUSK, 3); alive.add(m); m.setNoAi(true); m.setHealth(m.getMaxHealth()); return m; }
    private static double damage(LivingEntity e) { return e.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE); }
    private static double base(LivingEntity e) { return e.getAttributeBaseValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE); }

    private static void legends(ServerPlayer p, ServerPlayer o, ServerLevel l, List<Mob> alive) {
        Birth.set(o, "human"); o.removeAllEffects(); o.teleportTo(AT.getX() + 4.5, AT.getY() + 1, AT.getZ() + 4.5); o.setHealth(o.getMaxHealth());
        for (var k : DemonKind.values()) if (k != DemonKind.PLAIN && k != DemonKind.DEVIL) {
            ready(p, Demon.CAMBION, k);
            check(Demon.skills(p).stream().filter(s -> Demon.blocked(p, s) == null).count() == 4 + (k.virtue() ? 3 : 1), k + " has the wrong skills: " + Demon.skills(p).stream().filter(s -> Demon.blocked(p, s) == null).toList());
        }
        // Healing: a Virtue's own, and what it does to others.
        ready(p, Demon.CAMBION, DemonKind.PATIENCE); p.setHealth(1); p.heal(4); check(Math.abs(p.getHealth() - 6) < .01, "healed to " + p.getHealth());
        o.setHealth(1); Legends.casting(p); o.heal(4); Legends.casting(null); check(Math.abs(o.getHealth() - 6) < .01, "healed another to " + o.getHealth());
        // Death Ward: nobody dies in it, everybody can after it.
        var m = husk(p, alive);
        act(p, "ward"); m.hurtServer(l, l.damageSources().playerAttack(o), 1000); check(m.isAlive() && m.getHealth() == 1, "died in a Death Ward");
        act(p, "ward"); m.damageCooldownTime = 0; m.hurtServer(l, l.damageSources().playerAttack(o), 1000); check(!m.isAlive(), "the ward did not end");
        // Humility never lowers anything below the one who casts it.
        ready(p, Demon.BARON, DemonKind.HUMILITY); m = husk(p, alive); m.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(60); m.setHealth(60);
        Demon.die = 1; act(p, "humility"); check(m.getMaxHealth() < 60 && m.getMaxHealth() >= p.getMaxHealth() && m.getHealth() == m.getMaxHealth() && damage(m) < base(m), "humbled to " + m.getMaxHealth() + " health, " + damage(m) + " damage");
        Shifts.end("humility", m); check(m.getMaxHealth() == 60 && damage(m) == base(m), "stayed humble"); Demon.die = 20; act(p, "humility"); check(m.getMaxHealth() == 60, "humbled in spite of a 20");
        // Charity lends, and has it all back when the other dies.
        ready(p, Demon.BARON, DemonKind.CHARITY); float mine = p.getMaxHealth(), theirs = m.getMaxHealth();
        act(p, "charity"); check(m.getMaxHealth() > theirs && p.getMaxHealth() < mine, "nothing was lent");
        o.setHealth(1); Legends.casting(p); o.heal(4); Legends.casting(null); check(Math.abs(o.getHealth() - 7) < .01, "a lending Charity healed to " + o.getHealth());
        m.kill(l); Legends.settle();
        check(p.getMaxHealth() == mine && !Legends.lending(p), "the loan was not returned");
        // Chastity's barrier stops curses and changes.
        ready(p, Demon.BARON, DemonKind.CHASTITY); act(p, "chastity"); check(p.getAbsorptionAmount() > 0 || p.hasEffect(MobEffects.ABSORPTION), "no barrier");
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 100)); check(!p.hasEffect(MobEffects.POISON), "cursed through a barrier");
        // Kindness: calm foes hold no grudge, and it knows no fear.
        ready(p, Demon.BARON, DemonKind.KINDNESS); PlayerPoints.journal(p).putInt("demonMood", 0); m = husk(p, alive); m.setTarget(p); Demon.die = 1;
        act(p, "kindness"); check(Legends.calm(m) && m.getTarget() == null, "not calm"); m.setTarget(p); check(m.getTarget() == null, "calm only for a moment");
        p.addEffect(new MobEffectInstance(eternia.power.Status.FEAR, 100)); check(!p.hasEffect(eternia.power.Status.FEAR), "Kindness was afraid");
        // Temperance seals magic, even when it is resisted.
        ready(p, Demon.BARON, DemonKind.TEMPERANCE); act(p, "temperance"); check(Legends.sealed(m), "not sealed");
        float magic = struck(o, l.damageSources().indirectMagic(m, m), 8); check(magic > 0 && magic <= 2.01f, "a sealed creature's magic did " + magic);
        o.teleportTo(p.getX(), p.getY(), p.getZ() + 2); m.discard(); Demon.die = 20; act(p, "temperance"); check(Legends.silenced(o, eternia.progress.Abilities.ALL.get("ember_dart")) != null, "a resisting player's magic was not suppressed");
        o.teleportTo(AT.getX() + 4.5, AT.getY() + 1, AT.getZ() + 4.5);
        ready(p, Demon.BARON, DemonKind.PATIENCE); act(p, "patience"); check(p.hasEffect(eternia.power.Status.FORESIGHT), "no foresight");
        ready(p, Demon.BARON, DemonKind.DILIGENCE); act(p, "diligence"); check(p.hasEffect(MobEffects.HASTE) && p.hasEffect(MobEffects.STRENGTH), "no diligence");

        // Sins.
        m = husk(p, alive); m.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(100); m.setHealth(100); Demon.die = 1;
        ready(p, Demon.BARON, DemonKind.PRIDE); act(p, "pride"); check(Legends.sealed(m) && m.hasEffect(MobEffects.WEAKNESS), "Pride did not suppress the stronger"); m.removeAllEffects();
        ready(p, Demon.BARON, DemonKind.GREED); mine = p.getMaxHealth(); m.addEffect(new MobEffectInstance(MobEffects.LUCK, 400)); act(p, "greed");
        check(m.getMaxHealth() < 100 && p.getMaxHealth() > mine && p.hasEffect(MobEffects.LUCK) && !m.hasEffect(MobEffects.LUCK), "Greed took nothing"); Shifts.end("greed", m); Shifts.end("greed_loot", p);
        check(p.getMaxHealth() == mine && m.getMaxHealth() == 100, "Greed kept it");
        ready(p, Demon.BARON, DemonKind.LUST); act(p, "lust"); check(DemonArts.spares(m, p), "not charmed");
        ready(p, Demon.BARON, DemonKind.ENVY); act(p, "envy"); check(p.getMaxHealth() > mine && p.hasEffect(MobEffects.NIGHT_VISION), "Envy copied nothing"); Shifts.end("envy", p);
        ready(p, Demon.BARON, DemonKind.GLUTTONY); m.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 400)); Demon.drain(p, 200); int mana = PlayerPoints.mana(p);
        act(p, "gluttony"); check(!m.hasEffect(MobEffects.STRENGTH) && PlayerPoints.mana(p) > mana, "Gluttony went hungry");
        mana = PlayerPoints.mana(p); struck(p, l.damageSources().indirectMagic(m, m), 8); check(PlayerPoints.mana(p) > mana, "Gluttony did not eat the spell");
        ready(p, Demon.BARON, DemonKind.WRATH); float calm = struck(m, l.damageSources().playerAttack(p), 10);
        for (int i = 0; i < 4; i++) struck(p, l.damageSources().mobAttack(m), 2);
        float angry = struck(m, l.damageSources().playerAttack(p), 10); check(Legends.rage(p) == 4 && angry > calm * 1.15f, "Wrath hit for " + calm + " then " + angry);
        ready(p, Demon.BARON, DemonKind.SLOTH); m.removeAllEffects(); act(p, "sloth"); check(m.hasEffect(eternia.power.Status.PARALYSIS) && Legends.sealed(m), "Sloth did not stop it");
        m.discard(); Demon.die = 0; Legends.clear();
    }

    private static void common(ServerPlayer p, ServerPlayer o, ServerLevel l, List<Mob> alive) {
        ready(p, Demon.CAMBION, DemonKind.DJINN); Demon.die = 10; PlayerPoints.journal(p).putInt("demonWish", 0); p.setHealth(1);
        act(p, "wish"); check(p.getHealth() == p.getMaxHealth() && Tricks.left(p) == 2, "a wish for life");
        Demon.die = 1; act(p, "wish"); act(p, "wish"); check(!act(p, "wish") && Demon.refused(), "a fourth wish");
        ready(p, Demon.CAMBION, DemonKind.FAE);
        for (int i = 0; i < Tricks.PRANKS; i++) { var m = husk(p, alive); Tricks.play(p, m, i); m.discard(); ready(p, Demon.CAMBION, DemonKind.FAE); }
        for (var c : l.getEntitiesOfClass(net.minecraft.world.entity.animal.chicken.Chicken.class, p.getBoundingBox().inflate(16))) c.discard();
        ready(p, Demon.CAMBION, DemonKind.DEVIL); check(Demon.blocked(p, "demon_deal") == null, "a Devil cannot deal");
        ready(p, Demon.CAMBION, DemonKind.PLAIN); float plain = p.getMaxHealth();
        ready(p, Demon.CAMBION, DemonKind.DIABLO); check(p.getMaxHealth() == plain + 4 && (p.getData(RaceLook.STYLE) & 12) != 0, "a Diablo is not beastly");
        double height = p.getScale(); act(p, "beast"); check(p.getScale() > height && p.getMaxHealth() > plain + 4, "no Beast Form"); act(p, "beast"); check(p.getMaxHealth() == plain + 4 && Math.abs(p.getScale() - height) < .01, "stuck as a beast");
        // A new birth keeps the tier.
        ready(p, Demon.CONSTABLE, DemonKind.PLAIN); int essence = Demon.essence(p); Demon.give(p, DemonKind.GREED);
        check(Demon.tier(p) == Demon.CONSTABLE && Demon.essence(p) == essence && PlayerPoints.skills(p).contains("demon_greed"), "a reroll cost a tier");
        check(Lineage.subrace(Demon.shown(p)).equals("Constable, Sin of Greed"), "shown as " + Lineage.subrace(Demon.shown(p)));
    }
}
