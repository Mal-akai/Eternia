package eternia.race;

import eternia.artisans.PlayerPoints;
import eternia.progress.Progress;
import eternia.text.Emphasis;
import eternia.text.Voice;
import java.util.List;
import java.util.Map;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * What a body grows into ("keep working on fleshing out the races", GOD/Noxys, 2 Jan 2027). Demons rise through tiers.
 * Dragonkind rises through five ranks by swallowing treasure: "an aerie is ranked by the size of its hoard"
 * (docs/lore/DRAGONS.md). Everybody else has one higher form, reached by living the way their kind does. The race stays
 * what it was and so does the look; the deeds of every race are counted apart, and kept when the race changes.
 *
 * PROVISIONAL: forms, deeds and numbers are Claude's, first playtest values.
 */
public enum Rise {
    HERO("human", "Hero", 150, "monsters slain", "{+2 more hearts}\n{+Stronger hits}", 4, 1),
    DARK_ELF("elf", "Dark elf", 1800, "seconds lived in the dark below the ground", "{+Sees in the dark}\n{+Stronger hits}", 0, 2),
    FOLK_HERO("halfling", "Lucky one", 60, "foes slain that were twice your size", "{+Lucky}\n{+Dodges 5% of all blows}", 0, 0),
    NIGHTBLADE("dhampir", "Nightblade", 100, "monsters slain at night", "{+Kills heal 4 hearts instead of 2}\n{+Stronger hits}", 0, 1.5),
    ORACLE("seer", "Oracle", 100, "blows taken and survived", "{+Dodges 5% more blows}\n{+1 more heart}", 2, 0),
    SAINT("aasimar", "Saint", 80, "undead laid to rest", "{+Healing Light heals 5 hearts instead of 3}\n{+2 more hearts}", 4, 0),
    WARLORD("berserker", "Warlord", 100, "monsters slain below half health", "{+Refuses death every 3 minutes instead of 5}\n{+Stronger hits}", 0, 1),
    DOPPELGANGER("polymorph", "Doppelganger", 15, "faces and smells borrowed", "{+A borrowed face lasts 15 minutes}\n{+2 more hearts}", 4, 0),
    MAGEBANE("nullborn", "Magebane", 300, "magic damage taken", "{+Magic hurts a quarter as much}\n{+1 more heart}", 2, 0),
    VAMPIRE_LORD(Vampire.VAMPIRE, "Vampire lord", 40, "drinks of blood", "{+The sun no longer burns you}\n{+2 more hearts}", 4, 1),
    PACK_LORD(Lycan.LYCAN, "Lord of the pack", 100, "monsters slain at night", "{+2 more hearts}\n{+Stronger hits}", 4, 1),
    ALPHA("beast", "Alpha", 150, "monsters slain", "{+2 more hearts}\n{+Stronger hits}\n{+5% faster}", 4, 1);

    public final String race, title, deed, gives;
    public final int goal;
    private final double health, might;
    Rise(String race, String title, int goal, String deed, String gives, double health, double might) { this.race = race; this.title = title; this.goal = goal; this.deed = deed; this.gives = gives; this.health = health; this.might = might; }

    static Rise of(String race) { for (var r : values()) if (r.race.equals(race)) return r; return null; }
    private String key() { return "deeds_" + race; }
    static int done(ServerPlayer p, Rise r) { return PlayerPoints.journal(p).getIntOr(r.key(), 0); }
    /** Whether they are in this form now. */
    static boolean is(ServerPlayer p, Rise r) { return Physiology.race(p).equals(r.race) && done(p, r) >= r.goal; }

    /** Counts a deed of theirs, if it is one of their kind's. */
    static void did(ServerPlayer p, Rise r, int n) {
        if (n <= 0 || !Physiology.race(p).equals(r.race)) return;
        int had = done(p, r);
        if (had >= r.goal) return;
        PlayerPoints.journal(p).putInt(r.key(), Math.min(r.goal, had + n));
        PlayerPoints.save(p);
        if (had + n < r.goal) return;
        second(p);
        p.setHealth(p.getMaxHealth());
        fanfare(p);
        Voice.SOUL.say("You have grown into more", "You are a **" + r.title + "** now.\n" + r.gives).to(p);
        Progress.sync(p);
    }
    private static void fanfare(ServerPlayer p) {
        ((ServerLevel) p.level()).sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.getX(), p.getY() + 1, p.getZ(), 60, .5, .8, .5, .3);
        p.level().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, .8f, 1);
    }

    // ---- the hoard ---------------------------------------------------------------------------------------------

    static final String HOARD = "dragonHoard";
    public static final List<String> RANKS = List.of("Wyrmling", "Youngling", "Adept", "Prime", "Alpha");
    /** The worth a dragon must have swallowed for each rank. An emerald is 4, a diamond 12. */
    static final int[] NEEDS = {0, 60, 240, 800, 2400};
    private static final Map<Item, Integer> WORTH = Map.of(Items.EMERALD, 4, Items.DIAMOND, 12, Items.GOLD_INGOT, 3, Items.NETHERITE_SCRAP, 30, Items.NETHERITE_INGOT, 130, Items.LAPIS_LAZULI, 1, Items.AMETHYST_SHARD, 1, Items.QUARTZ, 1);

    static int worth(ItemStack s) { return s.isEmpty() ? 0 : WORTH.getOrDefault(s.getItem(), s.is(Tags.Items.GEMS) ? 4 : 0); }
    static int hoard(ServerPlayer p) { return PlayerPoints.journal(p).getIntOr(HOARD, 0); }
    /** 0 to 4, and 0 for anyone who is no dragon. */
    public static int rank(ServerPlayer p) {
        if (!Physiology.race(p).equals("dragon")) return 0;
        int r = 0, has = hoard(p);
        while (r < 4 && has >= NEEDS[r + 1]) r++;
        return r;
    }
    /** Swallows one piece of treasure. False if it is none, or they are no dragon, or can grow no more. */
    static boolean swallow(ServerPlayer p, ItemStack s) {
        int worth = worth(s), was = rank(p);
        if (worth == 0 || was == 4 || !Physiology.race(p).equals("dragon")) return false;
        s.shrink(1);
        int now = hoard(p) + worth;
        PlayerPoints.journal(p).putInt(HOARD, now);
        PlayerPoints.save(p);
        p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, .4f, .8f + Math.min(.8f, worth / 40f));
        int rank = rank(p);
        if (rank == was) { p.sendSystemMessage(Emphasis.CHAT.of("Hoard: **" + now + " of " + NEEDS[rank + 1] + "** to become " + RANKS.get(rank + 1)), true); return true; }
        second(p);
        p.setHealth(p.getMaxHealth());
        fanfare(p);
        Voice.SOUL.say("Your hoard has made you grow", "You are a dragon of the rank **" + RANKS.get(rank) + "** now.\n{+1 more heart}\n{+Stronger hits}\n{+1 more armor}\n{+Your breath burns 10% hotter}").to(p);
        Progress.sync(p);
        return true;
    }
    /** How much stronger the breath of this dragon is. */
    static float breath(ServerPlayer p) { return 1 + .1f * rank(p); }

    // ---- living ------------------------------------------------------------------------------------------------

    private static final Identifier HEALTH = Physiology.id("rise_health"), MIGHT = Physiology.id("rise_might"), ARMOR = Physiology.id("rise_armor"), SPEED = Physiology.id("rise_speed"), LUCK = Physiology.id("rise_luck"), DODGE = Physiology.id("rise_dodge");

    /** Every second, for everyone: gives a grown body what it has, and takes it from a body that was left. */
    static void second(ServerPlayer p) {
        var r = of(Physiology.race(p));
        if (r != null && !is(p, r)) r = null;
        int rank = rank(p);
        var add = AttributeModifier.Operation.ADD_VALUE;
        Physiology.mod(p, Attributes.MAX_HEALTH, HEALTH, rank * 2 + (r == null ? 0 : r.health), add);
        Physiology.mod(p, Attributes.ATTACK_DAMAGE, MIGHT, rank * .5 + (r == null ? 0 : r.might), add);
        Physiology.mod(p, Attributes.ARMOR, ARMOR, rank, add);
        Physiology.mod(p, Attributes.MOVEMENT_SPEED, SPEED, r == ALPHA ? .05 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        Physiology.mod(p, Attributes.LUCK, LUCK, r == FOLK_HERO ? 2 : 0, add);
        Physiology.mod(p, eternia.power.Stats.DODGE, DODGE, r == FOLK_HERO || r == ORACLE ? 5 : 0, add);
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
        if (r == DARK_ELF) p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, false, false));
    }
    static void tick(ServerPlayer p) {
        if (p.tickCount % 20 != 0 || !p.isAlive()) return;
        second(p);
        if (!p.isSpectator() && below(p)) did(p, DARK_ELF, 1);
    }
    /** Deep down where no daylight comes. */
    private static boolean below(ServerPlayer p) { return p.getY() < 40 && p.level().getBrightness(net.minecraft.world.level.LightLayer.SKY, p.blockPosition()) == 0; }

    static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(net.neoforged.bus.api.EventPriority.LOWEST, (LivingDeathEvent e) -> { if (!e.isCanceled() && e.getSource().getEntity() instanceof ServerPlayer p) slew(p, e.getEntity()); });
        bus.addListener((LivingDamageEvent.Post e) -> {
            if (!(e.getEntity() instanceof ServerPlayer p) || e.getHealthDamage() <= 0 || !p.isAlive()) return;
            if (e.getSource().getEntity() instanceof LivingEntity by && by != p) did(p, ORACLE, 1);
            if (Physiology.magical(e.getSource())) did(p, MAGEBANE, (int) Math.ceil(e.getHealthDamage()));
        });
        // Sneaking, in the air and not at a block, so that nobody eats what they meant to place or to trade.
        bus.addListener((PlayerInteractEvent.RightClickItem e) -> {
            if (!(e.getEntity() instanceof ServerPlayer p) || !p.isShiftKeyDown() || p.isSpectator() || !swallow(p, e.getItemStack())) return;
            e.setCanceled(true); e.setCancellationResult(InteractionResult.SUCCESS_SERVER);
        });
    }
    private static void slew(ServerPlayer p, LivingEntity dead) {
        var r = of(Physiology.race(p));
        if (r == null || !(dead instanceof Enemy)) return;
        boolean counts = switch (r) {
            case HERO, ALPHA -> true;
            case FOLK_HERO -> dead.getBbHeight() * dead.getBbWidth() >= 2 * p.getBbHeight() * p.getBbWidth() || Demon.boss(dead);
            case NIGHTBLADE, PACK_LORD -> p.level().isDarkOutside();
            case SAINT -> Undeath.is(dead);
            case WARLORD -> p.getHealth() < p.getMaxHealth() / 2;
            default -> false;
        };
        if (counts) did(p, r, 1);
    }

    /** For testing: grown as far as this body can. */
    public static boolean grow(ServerPlayer p) {
        var r = of(Physiology.race(p));
        if (r != null) did(p, r, r.goal);
        else if (Physiology.race(p).equals("dragon")) { PlayerPoints.journal(p).putInt(HOARD, NEEDS[4]); PlayerPoints.save(p); second(p); }
        else return false;
        return true;
    }
    static void forget(ServerPlayer p) { for (var r : values()) PlayerPoints.journal(p).remove(r.key()); PlayerPoints.journal(p).remove(HOARD); }
    /** What the journal keeps about all of this. */
    static List<String> keys() { return java.util.stream.Stream.concat(java.util.stream.Stream.of(HOARD), java.util.Arrays.stream(values()).map(Rise::key)).toList(); }

    /** Launch test, called by {@link HumanKindTest} with somebody who can be changed at will. */
    static void test(ServerPlayer p) {
        for (var r : values()) {
            PlaytestRace.become(p, r == ALPHA ? "catfolk" : r.race);
            second(p);
            float before = p.getMaxHealth();
            did(p, r, r.goal - 1); if (is(p, r)) throw new IllegalStateException(r + " came early");
            did(p, r, 1);
            if (!is(p, r) || p.getMaxHealth() != before + (float) r.health) throw new IllegalStateException(r + " gave nothing: " + before + " to " + p.getMaxHealth());
            PlaytestRace.become(p, "skeleton"); second(p);
            if (p.getAttribute(Attributes.MAX_HEALTH).hasModifier(HEALTH)) throw new IllegalStateException(r + " stays in another body");
        }
        PlaytestRace.become(p, "drake"); second(p);
        float before = p.getMaxHealth();
        var coins = new ItemStack(Items.DIAMOND, 64);
        for (int i = 0; i < 5; i++) if (!swallow(p, coins)) throw new IllegalStateException("a dragon that eats no diamonds");
        if (rank(p) != 1 || coins.getCount() != 59 || p.getMaxHealth() != before + 2 || swallow(p, new ItemStack(Items.DIRT))) throw new IllegalStateException("five diamonds made rank " + rank(p));
        grow(p); if (rank(p) != 4 || swallow(p, coins)) throw new IllegalStateException("no highest rank");
        PlaytestRace.become(p, "human"); second(p);
        if (rank(p) != 0 || swallow(p, coins)) throw new IllegalStateException("a human with a hoard");
    }
}
