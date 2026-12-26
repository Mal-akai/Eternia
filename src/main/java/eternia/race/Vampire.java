package eternia.race;

import eternia.artisans.PlayerPoints;
import eternia.evolution.Step;
import eternia.text.Emphasis;
import java.util.List;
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
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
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
    /** Below this share of their health, someone is too weak to pull away. */
    static final float WEAK = .3f;

    static void register() {
        // Ahead of trading and daps, which use the same hand.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, (PlayerInteractEvent.EntityInteract e) -> {
            if (e.getHand() != InteractionHand.MAIN_HAND || !(e.getEntity() instanceof ServerPlayer p) || !p.isShiftKeyDown() || p.isSpectator() || !p.getMainHandItem().isEmpty()) return;
            if (drink(p, e.getTarget())) { e.setCanceled(true); e.setCancellationResult(InteractionResult.SUCCESS); }
        });
    }

    private static int needed() { return Step.race(Birth.ELF, Step.When.BLOOD).orElseThrow().drinks(); }
    static void clear(CompoundTag j) { j.remove(DRUNK); }

    private static boolean humankind(LivingEntity e) {
        return e instanceof ServerPlayer p ? Birth.humankind(Physiology.race(p)) : e.typeHolder().is(HUMANKIND) && !e.isBaby();
    }

    /** True when the hand was used for this, whether or not there was blood to be had. */
    static boolean drink(ServerPlayer p, Entity target) {
        String race = Physiology.race(p);
        boolean vampire = race.equals(VAMPIRE);
        if (!vampire && !race.equals(Birth.ELF) || !(target instanceof LivingEntity who) || !who.isAlive() || !humankind(who)) return false;
        boolean helpless = who.isSleeping() || who.getHealth() <= who.getMaxHealth() * WEAK;
        // Vampires can also hold down villagers and illagers who are awake.
        if (!helpless && (!vampire || who instanceof ServerPlayer)) return false;
        var l = (ServerLevel) p.level();
        if (who.getPersistentData().getLongOr(BLED, 0L) > l.getGameTime()) { hint(p, "{-No blood left here.} Find **someone else**."); return true; }
        // Does nothing where players cannot be hurt.
        if (!who.hurtServer(l, p.damageSources().playerAttack(p), BITE)) return true;
        who.getPersistentData().putLong(BLED, l.getGameTime() + RECOVERY);
        l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.defaultBlockState()), who.getX(), who.getEyeY() - .2, who.getZ(), 12, .15, .1, .15, 0);
        l.playSound(null, who.blockPosition(), SoundEvents.HONEY_DRINK.value(), SoundSource.PLAYERS, 1, .7f);
        drank(p, race);
        return true;
    }

    private static void drank(ServerPlayer p, String race) {
        p.getFoodData().eat(FOOD, .8f);
        p.heal(HEAL);
        if (race.equals(VAMPIRE)) return;
        var j = PlayerPoints.journal(p);
        int drunk = j.getIntOr(DRUNK, 0) + 1;
        j.putInt(DRUNK, drunk);
        PlayerPoints.save(p);
        if (drunk >= needed()) { become(p); return; }
        if (drunk == 1) p.sendSystemMessage(Emphasis.CHAT.of("The blood wakes something in you. Drink from **" + needed() + " people** to become a **vampire**."));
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
        p.sendSystemMessage(Emphasis.CHAT.of("Your heart slows, and the night turns bright. You are a **vampire**.\n{+Stronger, faster and tougher}, and you {+see in the dark}.\n"
            + "{-Sunlight burns you} without a **helmet**. {-Only blood feeds you.}\n**To drink:** sneak and use an **empty hand** on a villager or illager."));
    }

    /** For testing: straight from any of humankind's bodies. */
    public static void force(ServerPlayer p) { Birth.set(p, Birth.ELF); become(p); }

    /** Every tick for every player; does nothing for anyone else. */
    static void tick(ServerPlayer p, String race) {
        if (!race.equals(VAMPIRE) || !p.isAlive() || p.isSpectator()) return;
        if (!p.isCreative()) Undeath.sun(p);
        if (p.tickCount % 40 == 0) p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, false, false));
    }

    // ---- CI ----------------------------------------------------------------------------------------------------

    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }

    public static String test(ServerPlayer p) {
        var l = (ServerLevel) p.level();
        var j = PlayerPoints.journal(p);
        var before = j.copy();
        var made = new java.util.ArrayList<LivingEntity>();
        try {
            Birth.set(p, Birth.ELF);
            float health = p.getMaxHealth();
            int mana = PlayerPoints.manaMax(p), stamina = PlayerPoints.staminaMax(p);
            for (int i = 0; i <= needed(); i++) {
                var v = net.minecraft.world.entity.EntityTypes.VILLAGER.create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                v.setNoAi(true); v.snapTo(p.getX() + 2, p.getY(), p.getZ(), 0, 0); l.addFreshEntity(v); made.add(v);
            }
            var first = made.getFirst();
            check(!drink(p, first), "an elf bit someone awake and well");
            first.setHealth(5);
            check(drink(p, first) && first.getHealth() < 5 && j.getIntOr(DRUNK, 0) == 1, "an elf could not drink from someone nearly dead");
            check(drink(p, first) && j.getIntOr(DRUNK, 0) == 1, "the same villager was drunk from twice");
            for (int i = 1; i < needed(); i++) { made.get(i).setHealth(5); drink(p, made.get(i)); check(Physiology.race(p).equals(i < needed() - 1 ? Birth.ELF : VAMPIRE), "wrong body after " + (i + 1) + " drinks: " + Physiology.race(p)); }
            check(p.getData(RaceLook.TYPE).equals(VAMPIRE) && p.getMaxHealth() > health && PlayerPoints.manaMax(p) == mana && PlayerPoints.staminaMax(p) > stamina, "a vampire is not stronger than the elf was");
            check(!Undeath.is(p) && Step.race(VAMPIRE, Step.When.INFECTED).isEmpty() && Undeath.kind(p).equals(Undeath.HUMAN), "a vampire counts as undead");
            p.setHealth(4); p.getFoodData().setFoodLevel(4);
            check(drink(p, made.getLast()) && p.getHealth() > 4 && p.getFoodData().getFoodLevel() == 4 + FOOD, "blood does not feed a vampire");
            Undeath.remember(p); p.getFoodData().setFoodLevel(18); Undeath.ate(p, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BREAD));
            check(p.getFoodData().getFoodLevel() == 4 + FOOD, "bread feeds a vampire");
            return "vampire OK (" + needed() + " drinks)";
        } catch (RuntimeException e) {
            return "vampire FAILED: " + e.getMessage();
        } finally {
            made.forEach(Entity::discard);
            for (String k : List.copyOf(j.keySet())) j.remove(k);
            for (String k : before.keySet()) j.put(k, before.get(k).copy());
            PlayerPoints.save(p);
            String race = Physiology.race(p);
            Physiology.passives(p, race); RaceLook.update(p, race); DragonLook.update(p, race);
            p.removeEffect(MobEffects.NIGHT_VISION); p.setHealth(p.getMaxHealth()); p.getFoodData().setFoodLevel(20);
        }
    }
}
