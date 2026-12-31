package eternia.race;

import eternia.artisans.PlayerPoints;
import eternia.evolution.Step;
import eternia.text.Emphasis;
import eternia.life.LifeStory;
import eternia.power.Element;
import eternia.power.Hit;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingBreatheEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;

/**
 * Undead player races (GOD/Noxys, 26 Dec 2026): "Dying to a zombie? Like the infection spread." A human killed by a
 * zombie or a ghoul rises as a ghoul, with a villager's odds. A ghoul that finds no flesh rots to a skeleton,
 * Regeneration puts the flesh back, and a ghoul becomes human again by the villager's cure or by taking enough Tao from
 * its kills. What becomes what is data, see {@link Step}. Only humankind can turn: other bloods are not theirs to infect.
 *
 * PROVISIONAL BALANCE: all numbers are first playtest values.
 */
public final class Undeath {
    private Undeath() {}

    public static final String HUMAN = "human", GHOUL = "ghoul", SKELETON = "skeleton";
    public static final TagKey<EntityType<?>> INFECTIOUS = TagKey.create(Registries.ENTITY_TYPE, Physiology.id("infectious"));
    static final TagKey<Item> FLESH = TagKey.create(Registries.ITEM, Physiology.id("ghoul_food"));
    static final float CLAWS = 3, LIGHT = 1.5f, BOW = 1.25f;
    /** Food given by a kill, and the level a skeleton is held at: enough to run and to mend slowly. */
    static final int KILL_FOOD = 3, BONE_FOOD = 18;

    // Kept through death, beside the race itself in the player's journal.
    private static final String STATE = "eternia_undeath", RISING = "rising", HUNGRY = "hungry", TAO = "tao", CHANGE = "change", INTO = "into",
        FOOD = "eternia_food_before", SATURATION = "eternia_saturation_before";

    static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(EventPriority.LOWEST, (LivingDeathEvent e) -> { if (!e.isCanceled()) died(e.getEntity(), e.getSource()); });
        bus.addListener((PlayerEvent.PlayerRespawnEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && !e.isEndConquered()) rise(p); });
        bus.addListener((PlayerWakeUpEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && p.isSleepingLongEnough() && ready(p)) become(p, HUMAN); });
        bus.addListener((LivingEntityUseItemEvent.Start e) -> { if (e.getEntity() instanceof ServerPlayer p) remember(p); });
        bus.addListener((LivingEntityUseItemEvent.Finish e) -> { if (e.getEntity() instanceof ServerPlayer p) ate(p, e.getItem()); });
        bus.addListener((MobEffectEvent.Applicable e) -> {
            if (e.getEntity() instanceof ServerPlayer p && e.getEffectInstance() != null && undead(Physiology.race(p))
                && (e.getEffectInstance().is(MobEffects.POISON) || e.getEffectInstance().is(MobEffects.HUNGER))) e.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        });
        bus.addListener((MobEffectEvent.Added e) -> { if (e.getEntity() instanceof ServerPlayer p) regrow(p, e.getEffectInstance()); });
        bus.addListener((LivingBreatheEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && undead(Physiology.race(p))) e.setCanBreathe(true); });
        bus.addListener(Undeath::targeting);
        bus.addListener(Undeath::blow);
        bus.addListener((LivingDamageEvent.Post e) -> { if (e.getHealthDamage() > 0 && clawing(e.getSource()) instanceof ServerPlayer p) eternia.creature.Ghoul.graveChill(p, e.getEntity()); });
    }

    public static boolean undead(String race) { return race.equals(GHOUL) || race.equals(SKELETON); }
    /** Undead creatures, and players who have turned. */
    public static boolean is(LivingEntity e) { return e.typeHolder().is(EntityTypeTags.UNDEAD) || e instanceof ServerPlayer p && undead(Physiology.race(p)); }
    /** The kind a player was born to: only humankind turns. */
    public static String kind(ServerPlayer p) { return undead(Physiology.race(p)) || Birth.born(p) ? HUMAN : Physiology.race(p); }

    static CompoundTag state(ServerPlayer p) {
        var all = p.getPersistentData();
        var kept = all.getCompoundOrEmpty(Player.PERSISTED_NBT_TAG);
        all.put(Player.PERSISTED_NBT_TAG, kept);
        var mine = kept.getCompoundOrEmpty(STATE);
        kept.put(STATE, mine);
        return mine;
    }

    private static void tell(ServerPlayer p, String text) { p.sendSystemMessage(Emphasis.CHAT.of(text).withStyle(ChatFormatting.DARK_GREEN)); }

    // ---- turning -----------------------------------------------------------------------------------------------

    private static void died(LivingEntity dead, DamageSource how) {
        if (dead instanceof ServerPlayer p) {
            boolean caught = how.getEntity() instanceof LivingEntity by && by != p && infectious(by)
                && Step.race(Physiology.race(p), Step.When.INFECTED).isPresent() && takes(p.level().getDifficulty(), p.getRandom().nextBoolean());
            if (caught) state(p).putBoolean(RISING, true);
        }
        if (how.getEntity() instanceof ServerPlayer p && p != dead && Physiology.race(p).equals(GHOUL) && !is(dead)) {
            fed(p);
            p.getFoodData().eat(KILL_FOOD, 0.3f);
        }
    }

    static boolean infectious(LivingEntity e) { return e.typeHolder().is(INFECTIOUS) || e instanceof ServerPlayer p && Physiology.race(p).equals(GHOUL); }
    /** A villager's odds: never on Easy, half the time on Normal, always on Hard. */
    static boolean takes(Difficulty d, boolean coin) { return d == Difficulty.HARD || d == Difficulty.NORMAL && coin; }

    static void rise(ServerPlayer p) {
        if (!state(p).getBooleanOr(RISING, false)) return;
        state(p).remove(RISING);
        Step.race(Physiology.race(p), Step.When.INFECTED).ifPresent(s -> become(p, s.toRace()));
    }

    /** Changes a player's race and tells them what it means. Becoming human gives back the body they were born in. */
    public static void become(ServerPlayer p, String race) {
        String was = Physiology.race(p);
        if (race.equals(HUMAN) && undead(was)) race = Birth.as(p);
        if (was.equals(race)) return;
        PlayerPoints.journal(p).putString("race", race);
        PlayerPoints.save(p);
        var kept = p.getPersistentData().getCompoundOrEmpty(Player.PERSISTED_NBT_TAG);
        var s = state(p);
        int tao = s.getIntOr(TAO, 0);
        kept.remove(STATE);
        // Rotting to bone and back does not undo what a ghoul has taken.
        if (undead(race) && undead(was)) state(p).putInt(TAO, tao);
        Physiology.passives(p, race);
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
        RaceLook.update(p, race);
        var l = (ServerLevel) p.level();
        boolean living = !undead(race);
        if (living && was.equals(GHOUL)) eternia.science.Research.cured(l, p.blockPosition());
        l.sendParticles(living ? ParticleTypes.HAPPY_VILLAGER : race.equals(GHOUL) ? ParticleTypes.SOUL : ParticleTypes.ASH, p.getX(), p.getY() + 1, p.getZ(), 30, .4, .7, .4, .02);
        l.playSound(null, p.blockPosition(), living ? SoundEvents.ZOMBIE_VILLAGER_CONVERTED : race.equals(GHOUL) ? SoundEvents.HUSK_CONVERTED_TO_ZOMBIE : SoundEvents.SKELETON_AMBIENT, SoundSource.PLAYERS, 1, .8f);
        switch (race) {
            case GHOUL -> {
                tell(p, was.equals(SKELETON) ? "Flesh closes over your bones. You are a **ghoul** again." : "The infection took you. You rise as a **ghoul**.");
                p.sendSystemMessage(Emphasis.CHAT.of("{+Undead leave you alone}, and your bare claws {+weaken living foes}.\n{-Only meat and kills feed you.} " + (int) days() + " days without and you rot to bone.\n**Human again:** Weakness and a **golden apple**, or take " + needed(p) + " Tao from your kills and **sleep**.").withStyle(ChatFormatting.GRAY));
            }
            case SKELETON -> {
                tell(p, "The last of your flesh falls away. You are a **skeleton**.");
                p.sendSystemMessage(Emphasis.CHAT.of("{+You never hunger}, and your {+arrows hit harder}.\n{-You are frail, and sunlight burns you} without a **helmet**.\n**Flesh again:** any **Regeneration**.").withStyle(ChatFormatting.GRAY));
            }
            default -> p.sendSystemMessage(Emphasis.CHAT.of(undead(was) ? "Your heart beats. You are **" + Birth.name(race) + "** again." : "You are **" + Birth.name(race) + "**.").withStyle(ChatFormatting.GOLD));
        }
    }

    // ---- hunger ------------------------------------------------------------------------------------------------

    private static double days() { return Step.race(GHOUL, Step.When.STARVED).orElseThrow().days(); }
    private static void fed(ServerPlayer p) { state(p).putInt(HUNGRY, 0); }

    static void remember(ServerPlayer p) {
        if (!Physiology.race(p).equals(GHOUL) && !Physiology.race(p).equals(Vampire.VAMPIRE)) return;
        p.getPersistentData().putInt(FOOD, p.getFoodData().getFoodLevel());
        p.getPersistentData().putFloat(SATURATION, p.getFoodData().getSaturationLevel());
    }

    static void ate(ServerPlayer p, net.minecraft.world.item.ItemStack what) {
        boolean ghoul = Physiology.race(p).equals(GHOUL);
        if (!ghoul && !Physiology.race(p).equals(Vampire.VAMPIRE)) return;
        if (ghoul && (what.is(FLESH) || eternia.dragonkind.DragonHeart.of(what) != null)) { fed(p); return; }
        if (ghoul && what.is(Items.GOLDEN_APPLE) && p.hasEffect(MobEffects.WEAKNESS)) {
            Step.race(GHOUL, Step.When.CURED).ifPresent(s -> { begin(p, s); tell(p, "Something in your chest stirs. Hold on."); });
            return;
        }
        // Bread and berries pass through it.
        if (what.has(net.minecraft.core.component.DataComponents.FOOD) && p.getPersistentData().contains(FOOD)) {
            p.getFoodData().setFoodLevel(p.getPersistentData().getIntOr(FOOD, 0));
            p.getFoodData().setSaturation(p.getPersistentData().getFloatOr(SATURATION, 0));
            p.sendSystemMessage(Emphasis.CHAT.of("It turns to ash in your mouth. {-You need " + (ghoul ? "meat" : "blood") + ".}").withStyle(ChatFormatting.DARK_GREEN), true);
        }
    }

    // ---- the way back ------------------------------------------------------------------------------------------

    private static void begin(ServerPlayer p, Step s) {
        if (state(p).contains(CHANGE)) return;
        state(p).putInt(CHANGE, s.seconds());
        state(p).putString(INTO, s.toRace());
        p.level().playSound(null, p.blockPosition(), SoundEvents.ZOMBIE_VILLAGER_CURE, SoundSource.PLAYERS, 1, 1.4f);
    }

    private static void regrow(ServerPlayer p, MobEffectInstance effect) {
        if (effect == null) return;
        Step.race(Physiology.race(p), Step.When.EFFECT).filter(s -> effect.getEffect().is(Identifier.parse(s.effect()))).ifPresent(s -> begin(p, s));
    }

    /** The Tao a ghoul must take before it can be human: its own weight, and never less than the file says. */
    static int needed(ServerPlayer p) { return Math.max(Step.race(GHOUL, Step.When.ABSORBED).orElseThrow().tao(), PlayerPoints.taoBase(p)); }
    static boolean ready(ServerPlayer p) { return Physiology.race(p).equals(GHOUL) && state(p).getIntOr(TAO, 0) >= needed(p); }

    /** Called with the Tao a player's kill was worth to them, whether or not their soul had room for it. */
    public static void absorbed(ServerPlayer p, int tao) {
        if (tao <= 0 || !Physiology.race(p).equals(GHOUL)) return;
        boolean before = ready(p);
        state(p).putInt(TAO, (int) Math.min(1_000_000L, state(p).getIntOr(TAO, 0) + (long) tao));
        if (!before && ready(p)) tell(p, "You have taken enough life to live again. **Sleep**, and you will {+wake human}.");
    }

    // ---- living as one -----------------------------------------------------------------------------------------

    /** Every tick for every player; does nothing for the living. */
    static void tick(ServerPlayer p, String race) {
        if (p.tickCount % 10 == 1) RaceLook.update(p, race);
        if (!undead(race) || !p.isAlive() || p.isSpectator()) return;
        if (race.equals(SKELETON) && !p.isCreative()) sun(p);
        if (p.tickCount % 20 == 0) second(p, race);
    }

    static void second(ServerPlayer p, String race) {
        var s = state(p);
        if (s.contains(CHANGE)) {
            int left = s.getIntOr(CHANGE, 0) - 1;
            ((ServerLevel) p.level()).sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1, p.getZ(), 3, .3, .6, .3, 0);
            if (left <= 0) { become(p, s.getStringOr(INTO, HUMAN)); return; }
            s.putInt(CHANGE, left);
        }
        if (p.isCreative()) return;
        if (race.equals(SKELETON)) { p.getFoodData().setFoodLevel(BONE_FOOD); p.getFoodData().setSaturation(0); return; }
        int was = s.getIntOr(HUNGRY, 0), is = was + 20, end = (int) (days() * LifeStory.DAY), warn = end - (int) LifeStory.DAY;
        s.putInt(HUNGRY, is);
        if (is >= end) Step.race(race, Step.When.STARVED).ifPresent(step -> become(p, step.toRace()));
        else if (was < warn && is >= warn) tell(p, "Your flesh is coming loose. {-Eat meat or hunt within a day}, or you will be bone.");
    }

    /** Burns like a skeleton: under open sky by day, unless something covers its head. */
    static void sun(ServerPlayer p) {
        if (eternia.unique.Uniques.shaded(p)) return;
        var l = p.level();
        if (!l.environmentAttributes().getValue(EnvironmentAttributes.MONSTERS_BURN, p.position())) return;
        float light = p.getLightLevelDependentMagicValue();
        if (light <= 0.5f || p.getRandom().nextFloat() * 30 >= (light - 0.4f) * 2 || p.isInWaterOrRain() || p.isInPowderSnow) return;
        if (!l.canSeeSky(BlockPos.containing(p.getX(), p.getEyeY(), p.getZ()))) return;
        var hat = p.getItemBySlot(EquipmentSlot.HEAD);
        if (hat.isEmpty()) p.igniteForSeconds(4);
        else if (hat.isDamageableItem()) hat.hurtAndBreak(p.getRandom().nextInt(2), p, EquipmentSlot.HEAD);
    }

    private static void targeting(LivingChangeTargetEvent e) {
        if (e.getNewAboutToBeSetTarget() instanceof ServerPlayer p && e.getEntity() instanceof Mob m && spares(m, p)) e.setCanceled(true);
    }
    /** The undead leave their own alone, until struck. Bosses spare no one. */
    static boolean spares(Mob m, ServerPlayer p) {
        return m.typeHolder().is(EntityTypeTags.UNDEAD) && !m.typeHolder().is(Tags.EntityTypes.BOSSES) && m.getLastHurtByMob() != p && undead(Physiology.race(p));
    }

    /** The ghoul player behind a bare-handed blow, or null. */
    private static ServerPlayer clawing(DamageSource s) {
        return s.getEntity() instanceof ServerPlayer p && s.getDirectEntity() == p && s.is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK)
            && p.getMainHandItem().isEmpty() && Physiology.race(p).equals(GHOUL) ? p : null;
    }

    private static void blow(LivingIncomingDamageEvent e) {
        var s = e.getSource();
        if (clawing(s) != null) e.setAmount(e.getAmount() + CLAWS);
        if (s.getEntity() instanceof ServerPlayer p && s.getDirectEntity() instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow && Physiology.race(p).equals(SKELETON)) e.setAmount(e.getAmount() * BOW);
        if (e.getEntity() instanceof ServerPlayer p && (undead(Physiology.race(p)) || Physiology.race(p).equals(Vampire.VAMPIRE)) && Hit.of(s).element() == Element.LIGHT) e.setAmount(e.getAmount() * LIGHT);
    }
}
