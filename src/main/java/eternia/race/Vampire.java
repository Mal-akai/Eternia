package eternia.race;

import eternia.text.Voice;
import eternia.artisans.PlayerPoints;
import eternia.evolution.Step;
import eternia.text.Emphasis;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * "Elves should evolve into vampire after consuming a set amount of humankind blood" (GOD/Noxys, 26 Dec 2026). An elf
 * drinks by sneaking and using an empty hand on someone of humankind who is asleep or nearly dead. How many drinks it
 * takes is data, see {@link Step}. A vampire is still alive: a mutation, not one of the undead.
 *
 * PROVISIONAL BALANCE: all numbers are first playtest values.
 */
public final class Vampire {
    private Vampire() {}
    public static final String VAMPIRE = "vampire";
    static final TagKey<EntityType<?>> HUMANKIND = TagKey.create(Registries.ENTITY_TYPE, Physiology.id("humankind"));
    private static final String DRUNK = "bloodDrunk", BLED = "eternia_bled_until";
    /** What a drink takes from the victim and gives to the drinker, and how long the victim needs to recover: half a day. */
    static final float BITE = 4, HEAL = 4;
    static final int FOOD = 8, RECOVERY = 12000;
    /** Ticks a drink takes, ticks since the last blow before one can start, how far the drinker may sway, and how far they reach. */
    static final int DRINK = 30, CALM = 60;
    static final double SWAY = .4, REACH = 3.5;
    /** What a feed leaves in a vampire: Regeneration II for ten seconds. */
    static final int REGENERATION = 200;
    /** Below this share of their health, someone is too weak to pull away. */
    static final float WEAK = .3f;

    static void register() {
        // Ahead of trading and daps, which use the same hand.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, (PlayerInteractEvent.EntityInteract e) -> {
            if (e.getHand() != InteractionHand.MAIN_HAND || !(e.getEntity() instanceof ServerPlayer p) || !p.isShiftKeyDown() || p.isSpectator() || !p.getMainHandItem().isEmpty()) return;
            if (bite(p, e.getTarget())) { e.setCanceled(true); e.setCancellationResult(InteractionResult.SUCCESS); }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (LivingIncomingDamageEvent e) -> { if (biting) e.setAmount(BITE); });
    }

    private static int needed() { return Step.race(Birth.ELF, Step.When.BLOOD).orElseThrow().drinks(); }
    static void clear(CompoundTag j) { j.remove(DRUNK); }

    private static boolean humankind(LivingEntity e) {
        return e instanceof ServerPlayer p ? Birth.humankind(Physiology.race(p)) : e.typeHolder().is(HUMANKIND) && !e.isBaby();
    }

    // ---- feeding -----------------------------------------------------------------------------------------------

    /** A drink under way: from whom, where the drinker stood, and for how many ticks so far. */
    private static final class Feeding {
        final LivingEntity who; final Vec3 at; int ticks;
        Feeding(LivingEntity who, Vec3 at) { this.who = who; this.at = at; }
    }
    private static final Map<ServerPlayer, Feeding> FEEDING = new WeakHashMap<>();

    /** Whether this player could feed on them right now. */
    private static boolean open(ServerPlayer p, String race, LivingEntity who) {
        boolean vampire = race.equals(VAMPIRE);
        if (!vampire && !race.equals(Birth.ELF) || !who.isAlive() || !humankind(who)) return false;
        // Vampires can also hold down villagers and illagers who are awake.
        return who.isSleeping() || who.getHealth() <= who.getMaxHealth() * WEAK || vampire && !(who instanceof ServerPlayer);
    }
    private static boolean fighting(ServerPlayer p) { return p.getLastHurtByMob() != null && p.tickCount - p.getLastHurtByMobTimestamp() < CALM; }

    /**
     * Starts to drink; true when the hand was used for this, whether or not there was blood to be had. "It has to be
     * deliberate" (GOD/Noxys): nobody drinks in the middle of a fight or while running past.
     */
    static boolean bite(ServerPlayer p, Entity target) {
        if (!(target instanceof LivingEntity who) || !open(p, Physiology.race(p), who)) return false;
        var now = FEEDING.get(p);
        if (now != null && now.who == who) return true;   // the button is held down
        long left = who.getPersistentData().getLongOr(BLED, 0L) - p.level().getGameTime();
        if (left > 0) { if (left < RECOVERY - 60) hint(p, "{-No blood left here.} Find **someone else**."); return true; }
        if (fighting(p)) { hint(p, "{-Not in the middle of a fight.}"); return true; }
        FEEDING.put(p, new Feeding(who, p.position()));
        hint(p, "Drinking... **stand still**");
        p.level().playSound(null, who.blockPosition(), SoundEvents.HONEY_DRINK.value(), SoundSource.PLAYERS, .6f, .6f);
        return true;
    }

    /** Every tick of a drink. Moving, standing up, being hit or losing hold of them breaks it off. */
    static void feed(ServerPlayer p, String race) {
        var f = FEEDING.get(p);
        if (f == null) return;
        if (!p.isAlive() || p.isSpectator() || !p.isShiftKeyDown() || !p.getMainHandItem().isEmpty() || fighting(p) || p.position().distanceToSqr(f.at) > SWAY * SWAY
            || f.who.level() != p.level() || f.who.distanceToSqr(p) > REACH * REACH || !open(p, race, f.who)) {
            FEEDING.remove(p);
            hint(p, "{-You lost your hold.} **Stand still** and keep sneaking to drink.");
            return;
        }
        if (!(f.who instanceof ServerPlayer) && !f.who.isSleeping()) f.who.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 5, 6, false, false));
        if (f.ticks % 5 == 0) blood(f.who, 3);
        if (++f.ticks < DRINK) return;
        FEEDING.remove(p);
        swallow(p, race, f.who);
    }

    private static void blood(LivingEntity who, int drops) {
        ((ServerLevel) who.level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.defaultBlockState()), who.getX(), who.getEyeY() - .2, who.getZ(), drops, .15, .1, .15, 0);
    }

    /** A bite is not a blow: a strong arm or a sharp skill must not make it deadlier. */
    private static boolean biting;

    private static void swallow(ServerPlayer p, String race, LivingEntity who) {
        var l = (ServerLevel) p.level();
        // Does nothing where players cannot be hurt.
        biting = true;
        boolean bitten = who.hurtServer(l, p.damageSources().playerAttack(p), BITE);
        biting = false;
        if (!bitten) return;
        who.getPersistentData().putLong(BLED, l.getGameTime() + RECOVERY);
        blood(who, 12);
        l.playSound(null, who.blockPosition(), SoundEvents.HONEY_DRINK.value(), SoundSource.PLAYERS, 1, .7f);
        drank(p, race);
    }

    private static void drank(ServerPlayer p, String race) {
        p.getFoodData().eat(FOOD, .8f);
        p.heal(HEAL);
        if (race.equals(VAMPIRE)) { p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, REGENERATION, 1)); Rise.did(p, Rise.VAMPIRE_LORD, 1); return; }
        var j = PlayerPoints.journal(p);
        int drunk = j.getIntOr(DRUNK, 0) + 1;
        j.putInt(DRUNK, drunk);
        PlayerPoints.save(p);
        if (drunk >= needed()) { become(p); return; }
        if (drunk == 1) Voice.SOUL.say("It tastes like a memory", "The blood wakes something in you. Drink from **" + needed() + " people** to become a **vampire**.").to(p);
        hint(p, "Blood: **" + drunk + " of " + needed() + "**");
    }

    private static void hint(ServerPlayer p, String text) { p.sendSystemMessage(Emphasis.CHAT.of(text), true); }

    /** Turns an elf. Whatever a dragon's heart had begun in them, the blood ends. */
    static void become(ServerPlayer p) {
        var j = PlayerPoints.journal(p);
        DragonBlood.clear(j);
        clear(j);
        j.putString("race", VAMPIRE);
        PlayerPoints.save(p);
        Physiology.passives(p, VAMPIRE);
        RaceLook.update(p, VAMPIRE);
        DragonLook.update(p, VAMPIRE);
        var l = (ServerLevel) p.level();
        l.sendParticles(ParticleTypes.CRIMSON_SPORE, p.getX(), p.getY() + 1, p.getZ(), 60, .4, .8, .4, 0);
        l.playSound(null, p.blockPosition(), SoundEvents.BAT_TAKEOFF, SoundSource.PLAYERS, 1, .6f);
        Voice.SOUL.say("Your heart slows. The night turns bright", "You are a **vampire**: {+stronger, faster and tougher}, and you {+see in the dark}.\n"
            + "{-Sunlight burns you} without a **helmet**. {-Only blood feeds you.}\n**To drink:** sneak, **stand still** and use an **empty hand** on a villager or illager.").to(p);
    }

    /** For testing: straight from any of humankind's bodies. */
    public static void force(ServerPlayer p) { Birth.set(p, Birth.ELF); become(p); }

    /** Every tick for every player; does nothing for anyone else. */
    static void tick(ServerPlayer p, String race) {
        feed(p, race);
        if (!race.equals(VAMPIRE) || !p.isAlive() || p.isSpectator()) return;
        if (!p.isCreative() && !Rise.is(p, Rise.VAMPIRE_LORD)) Undeath.sun(p);
        if (p.tickCount % 40 == 0) p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, false, false));
    }

    // ---- CI ----------------------------------------------------------------------------------------------------

    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }

    /** A whole drink, standing still. */
    private static boolean drink(ServerPlayer p, LivingEntity who) {
        if (!bite(p, who)) return false;
        for (int i = 0; i < DRINK; i++) feed(p, Physiology.race(p));
        return true;
    }

    public static String test(ServerPlayer p) {
        var l = (ServerLevel) p.level();
        var j = PlayerPoints.journal(p);
        var before = j.copy();
        var held = p.getMainHandItem().copy();
        var mode = p.gameMode.getGameModeForPlayer();
        var spot = p.position();
        var made = new java.util.ArrayList<LivingEntity>();
        try {
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            Birth.set(p, Birth.ELF);
            p.setItemInHand(InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY); p.setShiftKeyDown(true); p.setLastHurtByMob(null);
            float health = p.getMaxHealth();
            int mana = PlayerPoints.manaMax(p), stamina = PlayerPoints.staminaMax(p);
            for (int i = 0; i <= needed(); i++) {
                var v = net.minecraft.world.entity.EntityTypes.VILLAGER.create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                v.setNoAi(true); v.snapTo(p.getX() + 2, p.getY(), p.getZ(), 0, 0); l.addFreshEntity(v); made.add(v);
            }
            var first = made.getFirst();
            check(!drink(p, first), "an elf bit someone awake and well");
            first.setHealth(5);
            bite(p, first); for (int i = 0; i < DRINK - 1; i++) feed(p, Birth.ELF);
            check(FEEDING.containsKey(p) && first.getHealth() == 5, "a drink takes no time");
            p.setPos(spot.x + 1, spot.y, spot.z); feed(p, Birth.ELF); p.setPos(spot);
            check(!FEEDING.containsKey(p) && first.getHealth() == 5, "moving does not break a drink");
            bite(p, first); p.setLastHurtByMob(made.getLast()); feed(p, Birth.ELF);
            check(!FEEDING.containsKey(p), "a blow does not break a drink");
            bite(p, first); check(!FEEDING.containsKey(p), "a drink can start in a fight"); p.setLastHurtByMob(null);
            check(drink(p, first) && Math.abs(first.getHealth() - 1) < .01 && j.getIntOr(DRUNK, 0) == 1, "an elf could not drink from someone nearly dead");
            check(drink(p, first) && j.getIntOr(DRUNK, 0) == 1, "the same villager was drunk from twice");
            for (int i = 1; i < needed(); i++) { made.get(i).setHealth(5); drink(p, made.get(i)); check(Physiology.race(p).equals(i < needed() - 1 ? Birth.ELF : VAMPIRE), "wrong body after " + (i + 1) + " drinks: " + Physiology.race(p)); }
            check(p.getData(RaceLook.TYPE).equals(VAMPIRE) && p.getMaxHealth() > health && PlayerPoints.manaMax(p) == mana && PlayerPoints.staminaMax(p) > stamina, "a vampire is not stronger than the elf was");
            check(!Undeath.is(p) && Step.race(VAMPIRE, Step.When.INFECTED).isEmpty() && Undeath.kind(p).equals(Undeath.HUMAN), "a vampire counts as undead");
            p.setHealth(4); p.getFoodData().setFoodLevel(4);
            check(drink(p, made.getLast()) && p.getHealth() > 4 && p.getFoodData().getFoodLevel() == 4 + FOOD && p.hasEffect(MobEffects.REGENERATION), "blood does not feed a vampire");
            Undeath.remember(p); p.getFoodData().setFoodLevel(18); Undeath.ate(p, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BREAD));
            check(p.getFoodData().getFoodLevel() == 4 + FOOD, "bread feeds a vampire");
            return "vampire OK (" + needed() + " drinks)";
        } catch (RuntimeException e) {
            return "vampire FAILED: " + e.getMessage();
        } finally {
            made.forEach(Entity::discard);
            p.setGameMode(mode);
            FEEDING.remove(p); p.setPos(spot); p.setShiftKeyDown(false); p.setLastHurtByMob(null); p.setItemInHand(InteractionHand.MAIN_HAND, held); p.removeEffect(MobEffects.REGENERATION);
            for (String k : List.copyOf(j.keySet())) j.remove(k);
            for (String k : before.keySet()) j.put(k, before.get(k).copy());
            PlayerPoints.save(p);
            String race = Physiology.race(p);
            Physiology.passives(p, race); RaceLook.update(p, race); DragonLook.update(p, race);
            p.removeEffect(MobEffects.NIGHT_VISION); p.setHealth(p.getMaxHealth()); p.getFoodData().setFoodLevel(20);
        }
    }
}
