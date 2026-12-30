package eternia.race;

import eternia.artisans.PlayerPoints;
import eternia.evolution.Step;
import eternia.life.LifeStory;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;

/** Launch test: a player catches the infection, lives as a ghoul and as bones, and comes back both ways. CI requires "undead players OK". */
public final class UndeathTest {
    private UndeathTest() {}
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }

    private static Mob mob(ServerPlayer p, net.minecraft.world.entity.EntityType<? extends Mob> type) {
        Mob m = type.create((ServerLevel) p.level(), EntitySpawnReason.NATURAL);
        m.getPersistentData().putInt("eternia_awakened", -1);
        m.snapTo(p.getX() + 1.5, p.getY(), p.getZ(), 0, 0);
        m.addTag("eternia_undeath_test");
        p.level().addFreshEntity(m);
        return m;
    }
    /** The death event alone, so the test does not lose the player. */
    private static void dies(LivingEntity who, DamageSource how) { NeoForge.EVENT_BUS.post(new LivingDeathEvent(who, how)); }
    private static void eats(ServerPlayer p, net.minecraft.world.item.Item what) {
        var s = new ItemStack(what);
        NeoForge.EVENT_BUS.post(new LivingEntityUseItemEvent.Start(p, s, net.minecraft.world.InteractionHand.MAIN_HAND, 32));
        var food = s.get(net.minecraft.core.component.DataComponents.FOOD);
        p.getFoodData().eat(food);
        NeoForge.EVENT_BUS.post(new LivingEntityUseItemEvent.Finish(p, s, 0, ItemStack.EMPTY));
    }
    private static void seconds(ServerPlayer p, int n) { for (int i = 0; i < n; i++) Undeath.second(p, Physiology.race(p)); }
    private static void is(ServerPlayer p, String race, String when) { check(Physiology.race(p).equals(race), when + ": " + Physiology.race(p) + ", not " + race); }

    public static String test(ServerPlayer p) {
        var l = (ServerLevel) p.level();
        var j = PlayerPoints.journal(p);
        String race = j.getStringOr("race", ""), birth = j.getStringOr(Birth.AS, "");
        var mode = p.gameMode.getGameModeForPlayer();
        var difficulty = l.getDifficulty();
        int food = p.getFoodData().getFoodLevel();
        var held = p.getMainHandItem().copy();
        try {
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.connection.markClientLoaded(); p.hasChangedDimension(); p.setInvulnerableTime(0);   // a joining player cannot be touched yet
            p.removeAllEffects();
            l.getServer().setDifficulty(Difficulty.HARD, true);
            for (var s : Step.ALL) if (s.from().startsWith(Step.RACE) && s.when() != Step.When.HEARTS && s.when() != Step.When.BLOOD) check(s.toRace().equals(Undeath.HUMAN) || Undeath.undead(s.toRace()), "unknown race " + s.to());
            check(!Undeath.takes(Difficulty.EASY, true) && Undeath.takes(Difficulty.NORMAL, true) && !Undeath.takes(Difficulty.NORMAL, false) && Undeath.takes(Difficulty.HARD, false), "wrong odds");

            Mob zombie = mob(p, EntityTypes.ZOMBIE), skeleton = mob(p, EntityTypes.SKELETON), cow = mob(p, EntityTypes.COW);
            var bite = l.damageSources().mobAttack(zombie);
            // Only a human, and only a zombie's kill.
            j.putString("race", "dragon"); dies(p, bite); Undeath.rise(p); is(p, "dragon", "a half-dragon was bitten");
            j.putString("race", "human"); dies(p, l.damageSources().mobAttack(skeleton)); Undeath.rise(p); is(p, "human", "killed by a skeleton");
            dies(p, bite); is(p, "human", "before the respawn");
            Undeath.rise(p); is(p, "ghoul", "killed by a zombie");
            check(Undeath.is(p) && Undeath.kind(p).equals("human") && p.getData(RaceLook.TYPE).equals("ghoul"), "a ghoul is not seen as one");

            // The undead leave it alone until it strikes.
            check(Undeath.spares(zombie, p) && Undeath.spares(skeleton, p) && !Undeath.spares(cow, p), "the undead hunt their own");
            zombie.setLastHurtByMob(p); check(!Undeath.spares(zombie, p), "a struck zombie does not fight back");

            // Bread does nothing, meat feeds, poison does not take.
            p.getFoodData().setFoodLevel(5); p.getFoodData().setSaturation(0);
            eats(p, Items.BREAD); check(p.getFoodData().getFoodLevel() == 5, "bread fed a ghoul");
            eats(p, Items.COOKED_BEEF); check(p.getFoodData().getFoodLevel() == 13, "meat did not feed a ghoul");
            p.addEffect(new MobEffectInstance(MobEffects.POISON, 100)); check(!p.hasEffect(MobEffects.POISON), "a ghoul was poisoned");

            // Bare claws rend and chill.
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            float before = cow.getHealth();
            cow.hurtServer(l, l.damageSources().playerAttack(p), 1);
            check(before - cow.getHealth() >= 1 + Undeath.CLAWS - 0.01f && cow.hasEffect(MobEffects.WEAKNESS), "claws did " + (before - cow.getHealth()) + ", chilled " + cow.hasEffect(MobEffects.WEAKNESS));

            // Three days without flesh, and a kill in between starts the count again.
            int day = (int) LifeStory.DAY / 20;
            seconds(p, 2 * day); dies(cow, l.damageSources().playerAttack(p)); seconds(p, 2 * day); is(p, "ghoul", "two days after a kill");
            seconds(p, day); is(p, "skeleton", "three days without flesh");
            check(p.getAttribute(Attributes.MAX_HEALTH).getModifier(Physiology.HEALTH) != null, "bones are not frail");
            seconds(p, 1); check(p.getFoodData().getFoodLevel() == Undeath.BONE_FOOD, "a skeleton hungers");

            // Regeneration, then the villager's cure.
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100)); seconds(p, 4); is(p, "skeleton", "too soon"); seconds(p, 1); is(p, "ghoul", "after Regeneration");
            eats(p, Items.GOLDEN_APPLE); seconds(p, 61); is(p, "ghoul", "an apple without Weakness");
            p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200)); eats(p, Items.GOLDEN_APPLE); seconds(p, 59); is(p, "ghoul", "too soon"); seconds(p, 1); is(p, "human", "after the cure");
            check(!Undeath.is(p) && p.getData(RaceLook.TYPE).isEmpty() && p.getAttribute(Attributes.MAX_HEALTH).getModifier(Physiology.HEALTH) == null, "something undead is left");

            // Under the seal a soul holds only 10 Tao, but the kill still counts for all it was worth.
            Undeath.become(p, "ghoul");
            boolean sealed = j.getBooleanOr("sealed", false); int left = j.getIntOr("taoLeft", 0);
            var ledger = j.getCompoundOrEmpty("harvest").copy();
            j.putBoolean("sealed", true); j.putInt("taoLeft", 10); j.remove("harvest");
            // Souls differ from husk to husk, and a weak one is worth no more than the seal allows: look for a richer one.
            Mob prey; int worth, tries = 0;
            do {
                prey = mob(p, EntityTypes.HUSK);
                worth = (int) (eternia.life.Souls.of(prey).current() * eternia.life.Extraction.ORDINARY_KILL.efficiency);
                if (worth <= 10) prey.discard();
            } while (worth <= 10 && ++tries < 50);
            eternia.life.Souls.harvestKill(prey, p);
            j.putBoolean("sealed", sealed); j.putInt("taoLeft", left); j.put("harvest", ledger);
            check(worth > 10 && Undeath.state(p).getIntOr("tao", 0) == worth, "a kill worth " + worth + " Tao counted as " + Undeath.state(p).getIntOr("tao", 0));
            Undeath.become(p, "human");

            // Earning it: Tao survives rotting to bone and back.
            Undeath.become(p, "ghoul"); Undeath.absorbed(p, Undeath.needed(p) - 1); check(!Undeath.ready(p), "ready too soon");
            Undeath.become(p, "skeleton"); Undeath.become(p, "ghoul"); Undeath.absorbed(p, 1); check(Undeath.ready(p), "the Tao it took was lost");
            Undeath.become(p, "human"); is(p, "human", "after it earned it");

            // An elf turned and cured is an elf again.
            Birth.set(p, Birth.ELF); dies(p, bite); Undeath.rise(p); is(p, "ghoul", "an elf was bitten");
            Undeath.become(p, "human"); is(p, "elf", "a cured elf"); Birth.set(p, "human");
            return "undead players OK (a kill turns you, " + Undeath.needed(p) + " Tao to earn it back)";
        } catch (RuntimeException e) {
            return "undead players FAILED: " + e.getMessage();
        } finally {
            for (var m : l.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(16), m -> m.entityTags().contains("eternia_undeath_test"))) m.discard();
            p.getPersistentData().getCompoundOrEmpty(Player.PERSISTED_NBT_TAG).remove("eternia_undeath");
            j.putString("race", race); j.putString(Birth.AS, birth); Physiology.passives(p, race); RaceLook.update(p, race); PlayerPoints.save(p);
            p.removeAllEffects(); p.getFoodData().setFoodLevel(food); p.setHealth(p.getMaxHealth()); p.setGameMode(mode);
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, held);
            l.getServer().setDifficulty(difficulty, true);
        }
    }
}
