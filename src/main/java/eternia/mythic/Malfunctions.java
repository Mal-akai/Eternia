package eternia.mythic;

import static eternia.mythic.Mythic.*;

import eternia.power.Status;
import eternia.progress.Abilities;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

/**
 * What goes wrong. One table of twenty per Authority, from GOD/Noxys's D&D sheets, in Minecraft terms: 1 to 18 are
 * comedy or trouble, 19 gives a charge back with a catch, 20 gives two charges back and clears the meter.
 * Malfunctions that would need a new player model (a flat body, a wandering nose) are shown with what the game has;
 * they are marked "art" below for Aristotle.
 */
public final class Malfunctions {
    private Malfunctions() {}

    public record Result(String name, String line, Consumer<ServerPlayer> effect) {}
    private static Result r(String name, String line, Consumer<ServerPlayer> effect) { return new Result(name, line, effect); }

    static final int MINUTE = 1200;

    static final String[] ADS = {
        "Durgan's Discount Pickaxes: if it breaks, that's how you know it worked!", "Visit the Tipsy Wyvern. Now with walls!",
        "Try Old Marrow's Miracle Tonic. Cures everything except what you have.", "This adventure is brought to you by ROPE. Rope: you'll wish you had some."};
    static final String[] PASTS = {
        "A villager somewhere is certain you owe them money.", "You are unexpectedly engaged to someone.", "A tavern has permanently banned you.",
        "You have an extremely embarrassing nickname, and everyone remembers it.", "Someone claims you are their biological parent.", "You are the reigning champion of competitive turnip staring."};
    static final String[] THOUGHTS = {
        "'%s had no idea what they were doing,' said the narrator.", "'%s wondered whether anyone had noticed,' said the narrator. Everyone had.",
        "'It was at this moment,' said the narrator, 'that %s remembered leaving the furnace on.'", "'%s tried to look heroic,' said the narrator. 'It was not working.'"};
    static final String[] PROPHECIES = {"You will die standing next to a door.", "Someone will thank you, and you won't know why.", "The third chest is the wrong one.", "You were right about the cow."};

    private static final Map<UUID, String> SAID = new HashMap<>();

    static final List<Result> TIME = List.of(
        r("Retirement Age", "You are suddenly sixty years older. Your knees hurt.", p -> { fx(p, MobEffects.SLOWNESS, 3 * MINUTE, 0); fx(p, MobEffects.WEAKNESS, 3 * MINUTE, 0); }),
        r("Back to School", "You are eight years old. Your equipment is not.", p -> { temp(p, "child", Attributes.SCALE, -.4, 3 * MINUTE); fx(p, MobEffects.WEAKNESS, 3 * MINUTE, 0); }),
        r("Puberty II", "Your voice cracks every time you speak.", p -> flag(p, "voice", 5 * MINUTE)),
        r("Premature Balding", "Your entire hair-loss journey, at once. Your scalp gleams.", p -> { doff(p); fx(p, MobEffects.GLOWING, MINUTE, 0); }),
        r("Yesterday's Dinner", "Your digestion jumps ahead 24 hours. Find a bathroom.", p -> { fx(p, MobEffects.HUNGER, 400, 2); fx(p, MobEffects.NAUSEA, 200, 0); p.getFoodData().setFoodLevel(Math.max(4, p.getFoodData().getFoodLevel() - 6)); }),
        r("Delayed Reaction", "You can't ready a reaction for a minute.", p -> flag(p, "no_reactions", MINUTE)),
        r("Buffering", "You freeze in place. Please wait...", p -> fx(p, Status.PARALYSIS, 60, 0)),
        r("Echo", "Everything you say is repeated by an invisible you.", p -> flag(p, "echo", 5 * MINUTE)),
        r("Wrong Save File", "Your hotbar is back to how you had it yesterday. Probably.", Malfunctions::shuffle),
        r("Jet Lag", "A whole sleepless night in an instant. Your next backlash roll has disadvantage.", p -> { state(p).putBoolean("jetlag", true); fx(p, MobEffects.MINING_FATIGUE, 600, 0); }),
        r("Spoilers", "You glimpse your own future.", Malfunctions::spoilers),
        r("Out of Sync", "Your mouth moves six seconds before your voice arrives.", p -> flag(p, "out_of_sync", 5 * MINUTE)),
        r("Expired", "The food on your hotbar ages ten years.", Malfunctions::expire),
        r("Rapid Growth", "Six months of hair and fingernails, instantly.", p -> { temp(p, "nails", Attributes.ATTACK_DAMAGE, 1, MINUTE); fx(p, MobEffects.MINING_FATIGUE, MINUTE, 0); }),
        r("Monday Again", "You repeat your last six seconds of gestures.", p -> { for (int i = 0; i < 6; i++) later(p, 1 + i * 10, q -> q.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true)); String last = SAID.get(p.getUUID()); if (last != null) later(p, 20, q -> broadcast(q, last)); }),
        r("Biological Clock", "It is bedtime. You are sure of it.", p -> { fx(p, MobEffects.SLOWNESS, 600, 0); for (int i = 0; i < 5; i++) later(p, 1 + i * 120, q -> fx(q, MobEffects.BLINDNESS, 40, 0)); }),
        r("Anachronism", "You forget the last ten minutes, including how your ability works.", p -> { flag(p, "forgot", 600); fx(p, MobEffects.DARKNESS, 100, 0); }),
        r("Future Me's Problem", "Nothing happens. Yet.", p -> state(p).putLong("due", now(p) + d(20) * (long) MINUTE)),
        r("Borrowed Time", "You recover 1 charge. Your next use strains twice as much.", p -> { state(p).putInt("charges", Math.min(Strain.CHARGES, charges(p) + 1)); state(p).putBoolean("doubled", true); }),
        r("Perfect Timing", "Against all odds, you did something correctly. 2 charges back, and no strain.", Malfunctions::jackpot));

    static final List<Result> SPACE = List.of(
        r("Where The Fuck Am I?", "You are somewhere else.", p -> Distance.scatter(p, d(6) * 3)),
        r("Wardrobe Malfunction", "Your trousers have gone on ahead. Your armour stayed.", p -> toss(p, named(Items.LEATHER_LEGGINGS, p.getName().getString() + "'s Trousers", "Found some distance away."), 5)),
        r("Long Distance Relationship", "Your arms are twice as long.", p -> { temp(p, "arms", Attributes.ENTITY_INTERACTION_RANGE, 1.5, 5 * MINUTE); temp(p, "arms_block", Attributes.BLOCK_INTERACTION_RANGE, 1.5, 5 * MINUTE); fx(p, MobEffects.MINING_FATIGUE, 5 * MINUTE, 0); }),
        r("Short King", "You are half as tall.", p -> { temp(p, "short", Attributes.SCALE, -.5, 3 * MINUTE); fx(p, MobEffects.SLOWNESS, 3 * MINUTE, 0); }),
        r("Inconvenient Placement", "Your nose has moved. It still works, unfortunately.", p -> fx(p, MobEffects.NAUSEA, 300, 0)), // art
        r("Butterfingers", "Everything you were holding is over there now.", p -> { for (var h : InteractionHand.values()) { var s = p.getItemInHand(h); if (!s.isEmpty()) { p.setItemInHand(h, ItemStack.EMPTY); toss(p, s, 3); } } }),
        r("Personal Space Violation", "You teleport into an awkward embrace.", Malfunctions::embrace),
        r("Perspective Issues", "Everything looks closer than it is. Your shots do half damage for a minute.", p -> flag(p, "perspective", MINUTE)),
        r("Return to Sender", "You are back where you were six seconds ago.", p -> { var at = sixSecondsAgo(p); if (at != null && Distance.fits(p, at)) Distance.go(p, at); }),
        r("Wrong Pocket", "The next time you open your pocket dimension, something in there isn't yours.", p -> state(p).putBoolean("wrong_pocket", true)),
        r("Dislocated", "Your legs have switched places.", p -> fx(p, MobEffects.SLOWNESS, MINUTE, 3)),
        r("Spatial Separation", "Your ears are somewhere else, and it is not nice there.", p -> { for (int i = 0; i < 8; i++) later(p, 1 + i * 100, q -> q.playSound(List.of(SoundEvents.CREEPER_PRIMED, SoundEvents.AMBIENT_CAVE.value(), SoundEvents.GHAST_SCREAM, SoundEvents.ENDERMAN_STARE).get(d(4) - 1), .8f, 1f)); }),
        r("Excess Baggage", "Your pocket dimension violently empties itself.", Pocket::expel),
        r("Social Distancing", "For a minute, getting close to anyone moves you away from them.", p -> flag(p, "distancing", MINUTE)),
        r("Missing Something", "One of your hands is in your pocket dimension. You drop what it held.", p -> { var s = p.getOffhandItem(); if (!s.isEmpty()) { p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY); toss(p, s, 1); } fx(p, MobEffects.MINING_FATIGUE, MINUTE, 1); }),
        r("The Backrooms", "An uncomfortable chair. An outdated magazine. Someone coughs behind a closed door.", p -> vanish(p, 120)),
        r("Anatomical Confusion", "Your mouth has moved. Nobody can tell where.", p -> { flag(p, "muffled", 5 * MINUTE); sound(p, SoundEvents.PLAYER_BURP, 1f, .7f); }), // art
        r("Unsolicited Delivery", "Something falls out of a rift above you.", Malfunctions::delivery),
        r("Spatial Debt", "You recover 1 charge. Your next teleport goes in a random direction.", p -> { state(p).putInt("charges", Math.min(Strain.CHARGES, charges(p) + 1)); state(p).putBoolean("debt", true); }),
        r("Fucking Nailed It", "Every atom in your body is exactly where it belongs. 2 charges back, and no displacement.", Malfunctions::jackpot));

    static final List<Result> REALITY = List.of(
        r("Reality Check", "An enormous spectral hand slaps the shit out of you.", p -> {
            double a = d(8) * Math.PI / 4;
            p.hurtServer((ServerLevel) p.level(), p.damageSources().magic(), d(6));
            fx(p, Status.PARALYSIS, 25, 0);
            p.setDeltaMovement(Math.sin(a) * 1.1, .4, Math.cos(a) * 1.1); Abilities.launch(p);
            sound(p, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.5f, .5f); }),
        r("Reverse Psychology", "Everything you say comes out backwards.", p -> flag(p, "backwards", MINUTE)),
        r("Main Character Syndrome", "A dramatic spotlight follows you everywhere.", p -> { fx(p, MobEffects.GLOWING, 3 * MINUTE, 0); flag(p, "spotlight", 3 * MINUTE); }),
        r("Budget Cuts", "You are now a poorly drawn, low-budget version of yourself.", p -> flag(p, "budget", 3 * MINUTE)), // art
        r("Truth Serum", "You cannot tell a lie.", p -> { flag(p, "truth", 3 * MINUTE); later(p, 20, q -> broadcast(q, String.format(java.util.Locale.ROOT, "I have %.0f health and I am hiding %s.", q.getHealth(), q.getMainHandItem().isEmpty() ? "nothing" : q.getMainHandItem().getHoverName().getString()))); }),
        r("Laugh Track", "An audience laughs whenever something goes wrong for you.", p -> flag(p, "laughter", 5 * MINUTE)),
        r("Cartoon Physics", "The next time you fall, you won't until you look down.", p -> flag(p, "cartoon", 5 * MINUTE)),
        r("Censorship", "Every swear word becomes a very loud BEEP.", p -> flag(p, "censored", 5 * MINUTE)),
        r("Unwanted Narration", "A narrator announces your thoughts to everyone nearby.", p -> { for (int i = 0; i < 4; i++) later(p, 40 + i * 280, Malfunctions::narrate); }),
        r("Emotional Damage", "You take everything very personally.", p -> flag(p, "sensitive", 3 * MINUTE)),
        r("Incorrect Species", "You are a chicken.", p -> { int t = d(4) * 120; temp(p, "chicken", Attributes.SCALE, -.6, t); fx(p, MobEffects.SLOW_FALLING, t, 0); flag(p, "chicken", t); sound(p, SoundEvents.CHICKEN_EGG, 1f, 1f); }), // art
        r("Product Placement", "You are contractually obliged to advertise.", p -> { for (int i = 0; i < 4; i++) later(p, 40 + i * 600, q -> broadcast(q, ADS[d(ADS.length) - 1])); }),
        r("Sound Effects", "Every movement you make is a cartoon.", p -> flag(p, "foley", 2 * MINUTE)),
        r("Art Department Error", "You have been assigned completely random colours.", p -> flag(p, "colours", 5 * MINUTE)), // art
        r("Inappropriate Timing", "A triumphant fanfare plays whenever something bad happens to you.", p -> flag(p, "fanfare", 5 * MINUTE)),
        r("Fourth Wall", "For six seconds, you see what you should not.", Malfunctions::fourthWall),
        r("Mandatory Commercial Break", "We'll be right back after these messages.", p -> { vanish(p, 120); p.sendSystemMessage(Component.literal(ADS[d(ADS.length) - 1]).withColor(0xffe066)); }),
        r("Continuity Error", "A small part of your past has been rewritten.", p -> { int k = d(PASTS.length) - 1; p.sendSystemMessage(Component.literal(PASTS[k]).withColor(0xff7ab8)); if (k == 3) flag(p, "nickname", 10 * MINUTE); }),
        r("Running Gag", "You recover 1 charge. And here it comes again...", p -> {
            state(p).putInt("charges", Math.min(Strain.CHARGES, charges(p) + 1));
            int last = state(p).getIntOr("last", 0);
            strike(p, held(p), last > 0 ? last : d(12)); }),
        r("Peak Fiction", "The unseen audience erupts into thunderous applause. 2 charges back, and no rejection.", Malfunctions::jackpot));

    // ---- the roll ----------------------------------------------------------------------------------------------

    static void register() {
        NeoForge.EVENT_BUS.addListener(Malfunctions::chat);
        NeoForge.EVENT_BUS.addListener((AttackEntityEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && (flagged(p, "chicken") || gone(p))) e.setCanceled(true); });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) -> { SAID.remove(e.getEntity().getUUID()); if (e.getEntity() instanceof ServerPlayer p) land(p); });
    }

    static void strike(ServerPlayer p, Power w, int roll) {
        var m = w.malfunctions().get(roll - 1);
        boolean good = roll == 20;
        // Long names go on the smaller line, so they fit small windows. The chat always has the whole text.
        var name = Component.literal(good ? m.name().toUpperCase(java.util.Locale.ROOT) + "!" : m.name()).withColor(good ? 0xffce71 : w.color());
        boolean big = m.name().length() <= 14;
        eternia.rewards.SatchelItem.title(p, big ? name : Component.empty(), !big ? name : m.line().length() <= 34 ? Component.literal(m.line()).withColor(0xeee6cd) : Component.empty());
        p.sendSystemMessage(Component.literal(w.authority() + " malfunction " + roll + " • " + m.name() + ": ").withColor(good ? 0xffce71 : w.color()).append(Component.literal(m.line()).withColor(0xeee6cd)));
        sound(p, good ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.ILLUSIONER_MIRROR_MOVE, .8f, good ? 1f : .7f);
        ((ServerLevel) p.level()).sendParticles(good ? ParticleTypes.TOTEM_OF_UNDYING : ParticleTypes.WITCH, p.getX(), p.getY() + 1, p.getZ(), 30, .5, .7, .5, .1);
        m.effect().accept(p);
        if (roll <= 17) state(p).putInt("last", roll);
        save(p);
    }

    private static void jackpot(ServerPlayer p) {
        state(p).putInt("charges", Math.min(Strain.CHARGES, charges(p) + 2));
        state(p).putInt("strain", 0);
    }

    /** Future Me's Problem arrives. */
    static void overdue(ServerPlayer p) {
        long due = state(p).getLongOr("due", 0L);
        if (due == 0 || now(p) < due) return;
        state(p).remove("due");
        p.sendSystemMessage(Component.literal("Past you sends their regards.").withColor(held(p).color()));
        strike(p, held(p), d(17));
    }

    /** Why the player cannot use their ability right now, or null. */
    static String silenced(ServerPlayer p) {
        if (flagged(p, "chicken")) return "Bk-kaw. (You are a chicken.)";
        if (flagged(p, "clucking")) return "Only chicken noises come out.";
        if (flagged(p, "forgot")) return "How did this work again?";
        return gone(p) ? "You don't exist right now." : null;
    }

    // ---- small tools -------------------------------------------------------------------------------------------

    private static void fx(ServerPlayer p, Holder<MobEffect> e, int ticks, int level) { p.addEffect(new MobEffectInstance(e, ticks, level)); }

    private static Identifier mod(String name) { return Identifier.fromNamespaceAndPath("eternia", "mythic_" + name); }
    /** An attribute change that ends by itself. SCALE changes multiply; the rest add. */
    static void temp(ServerPlayer p, String name, Holder<Attribute> attribute, double amount, int ticks) {
        var a = p.getAttribute(attribute);
        if (a == null) return;
        a.addOrUpdateTransientModifier(new AttributeModifier(mod(name), amount, attribute == Attributes.SCALE ? AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL : AttributeModifier.Operation.ADD_VALUE));
        flag(p, "mod_" + name, ticks);
        later(p, ticks, q -> { var b = q.getAttribute(attribute); if (b != null && !flagged(q, "mod_" + name)) b.removeModifier(mod(name)); });
    }

    static ItemStack named(Item item, String name, String lore) {
        var s = new ItemStack(item);
        s.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        s.set(DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(List.of(Component.literal(lore))));
        return s;
    }

    /** Puts an item on the ground some blocks away, in the open, never lost. */
    private static void toss(ServerPlayer p, ItemStack s, double blocks) {
        double a = d(8) * Math.PI / 4;
        Vec3 at = p.position();
        for (double far = blocks; far > 0; far -= 1) {
            Vec3 q = p.position().add(Math.sin(a) * far, .3, Math.cos(a) * far);
            if (Distance.fits(p, q)) { at = q; break; }
        }
        var e = new ItemEntity(p.level(), at.x, at.y + .3, at.z, s);
        e.setDefaultPickUpDelay();
        p.level().addFreshEntity(e);
    }

    static boolean gone(ServerPlayer p) { return flagged(p, "gone"); }
    /** Out of the world for a moment: unseen, untouchable and unable to act. */
    private static void vanish(ServerPlayer p, int ticks) {
        flag(p, "gone", ticks);
        fx(p, MobEffects.INVISIBILITY, ticks, 0); fx(p, MobEffects.BLINDNESS, ticks, 0); fx(p, Status.PARALYSIS, ticks, 0);
        Timeline.disengage(p, ticks);
    }

    // ---- longer effects ----------------------------------------------------------------------------------------

    private static void doff(ServerPlayer p) {
        var slot = net.minecraft.world.entity.EquipmentSlot.HEAD;
        var hat = p.getItemBySlot(slot);
        if (hat.isEmpty() || net.minecraft.world.item.enchantment.EnchantmentHelper.has(hat, net.minecraft.world.item.enchantment.EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE)) return;
        p.setItemSlot(slot, ItemStack.EMPTY);
        if (!p.getInventory().add(hat)) p.drop(hat, false, Prediction.SERVER_ONLY);
    }

    private static void shuffle(ServerPlayer p) {
        var inv = p.getInventory();
        var bar = new ArrayList<ItemStack>();
        for (int i = 0; i < 9; i++) bar.add(inv.getItem(i));
        Collections.shuffle(bar);
        for (int i = 0; i < 9; i++) inv.setItem(i, bar.get(i));
    }

    /** Ordinary food on the hotbar only: golden food and the rest of the pack are safe. */
    private static void expire(ServerPlayer p) {
        var inv = p.getInventory();
        for (int i = 0; i < 9; i++) {
            var s = inv.getItem(i);
            if (s.has(DataComponents.FOOD) && !s.is(Items.GOLDEN_APPLE) && !s.is(Items.ENCHANTED_GOLDEN_APPLE) && !s.is(Items.GOLDEN_CARROT) && !s.isEnchanted() && !s.has(DataComponents.CUSTOM_DATA))
                inv.setItem(i, new ItemStack(Items.ROTTEN_FLESH, Math.min(64, s.getCount())));
        }
    }

    /** The one true prophecy: your next malfunction, decided now. */
    private static void spoilers(ServerPlayer p) {
        int next = d(20);
        state(p).putInt("fated", next);
        p.sendSystemMessage(Component.literal("Spoilers: \"" + PROPHECIES[d(PROPHECIES.length) - 1] + "\" Also, your next malfunction is " + held(p).malfunctions().get(next - 1).name() + ".").withColor(0xf0c674));
    }

    private static void embrace(ServerPlayer p) {
        var l = p.level();
        var near = l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(9), e -> e != p && e.isAlive() && !e.isSpectator()).stream().sorted(Comparator.comparingDouble(e -> e.distanceToSqr(p))).toList();
        for (var e : near) for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4, far = (e.getBbWidth() + p.getBbWidth()) / 2 + .1;
            Vec3 at = e.position().add(Math.sin(a) * far, 0, Math.cos(a) * far);
            if (!Distance.fits(p, at)) continue;
            Distance.go(p, at);
            p.sendSystemMessage(Component.literal("You are hugging " + name(e) + ". It's lasting too long.").withColor(0x9fb4ff));
            return;
        }
    }

    private static void delivery(ServerPlayer p) {
        var l = (ServerLevel) p.level();
        int k = d(6);
        if (k == 3) { goose(p, l); return; }
        ItemStack s = switch (k) {
            case 1 -> named(Items.OAK_STAIRS, "A Wooden Chair", "Delivered to the wrong dimension.");
            case 2 -> named(Items.COOKED_CHICKEN, "A Freshly Cooked Chicken", "Still warm. Whose was it?");
            case 4 -> named(Items.WATER_BUCKET, "A Bucket of Questionable Liquid", "Do not ask.");
            case 5 -> named(Items.GOLD_NUGGET, "Someone's Wedding Ring", "They are going to be in so much trouble.");
            default -> named(Items.PAPER, "A Sealed Letter", "Addressed to " + p.getName().getString() + ". \"Stop doing that. Regards, the Universe.\"");
        };
        var e = new ItemEntity(l, p.getX(), p.getY() + 2.4, p.getZ(), s);
        e.setDefaultPickUpDelay();
        l.addFreshEntity(e);
        l.sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX(), p.getY() + 2.5, p.getZ(), 30, .3, .1, .3, .05);
    }

    private static void goose(ServerPlayer p, ServerLevel l) {
        var g = EntityTypes.CHICKEN.create(l, EntitySpawnReason.TRIGGERED);
        if (g == null) return;
        g.snapTo(p.getX(), p.getY() + 2, p.getZ(), 0, 0);
        g.setCustomName(Component.literal("An Extremely Angry Goose"));
        l.addFreshEntity(g);
        for (int i = 1; i <= 20; i++) later(p, i * 20, q -> {
            if (!g.isAlive() || g.level() != q.level()) return;
            g.getNavigation().moveTo(q, 1.8);
            if (g.distanceToSqr(q) < 4) { q.hurtServer(l, q.damageSources().mobAttack(g), 1f); l.playSound(null, g.blockPosition(), SoundEvents.CHICKEN_EGG, net.minecraft.sounds.SoundSource.HOSTILE, 1.5f, .5f); }
        });
    }

    private static void narrate(ServerPlayer p) { shout(p, String.format(THOUGHTS[d(THOUGHTS.length) - 1], p.getName().getString())); }

    private static void fourthWall(ServerPlayer p) {
        var all = p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(48), e -> e != p && e.isAlive() && Distance.threatens(p, e));
        for (var e : all) e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0, false, false));
        String near = all.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(p))).map(e -> " The closest is " + name(e) + ", " + Math.round(e.distanceTo(p)) + " blocks away.").orElse("");
        p.sendSystemMessage(Component.literal("Someone is holding a keyboard. They can see " + all.size() + " dangerous creature" + (all.size() == 1 ? "" : "s") + " around you." + near).withColor(0xff7ab8));
    }

    /** Everyone within 32 blocks. */
    private static void shout(ServerPlayer p, String text) {
        for (var q : ((ServerLevel) p.level()).players()) if (q.distanceTo(p) <= 32) q.sendSystemMessage(Component.literal(text).withStyle(net.minecraft.ChatFormatting.ITALIC, net.minecraft.ChatFormatting.GRAY));
    }

    // ---- while a malfunction lasts -----------------------------------------------------------------------------

    static void tick(ServerPlayer p) {
        var l = (ServerLevel) p.level();
        int t = p.tickCount;
        if (t % 20 == 0 && flagged(p, "distancing")) {
            var close = Abilities.foes(p, 1.8);
            if (!close.isEmpty()) Distance.scatter(p, 3);
        }
        if (t % 4 == 0 && flagged(p, "spotlight")) l.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 3.2, p.getZ(), 2, .25, .4, .25, 0);
        if (t % 6 == 0 && flagged(p, "colours")) l.sendParticles(new DustParticleOptions(java.awt.Color.HSBtoRGB(d(100) / 100f, .9f, 1f) & 0xffffff, 1.4f), p.getX(), p.getY() + 1, p.getZ(), 5, .3, .5, .3, 0);
        if (t % 8 == 0) {
            boolean moving = p.getKnownMovement().horizontalDistanceSqr() > .002;
            if (moving && flagged(p, "foley")) sound(p, List.<SoundEvent>of(SoundEvents.SLIME_SQUISH, SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), SoundEvents.NOTE_BLOCK_BANJO.value(), SoundEvents.PUFFER_FISH_BLOW_UP).get(d(4) - 1), .7f, .7f + d(8) / 10f);
            if (moving && flagged(p, "budget")) sound(p, SoundEvents.NOTE_BLOCK_BIT.value(), .5f, .5f + d(10) / 10f);
        }
        if (flagged(p, "cartoon") && !p.onGround() && p.fallDistance > 1.5 && !p.getAbilities().flying && !p.isFallFlying()) {
            unflag(p, "cartoon");
            p.setNoGravity(true);
            p.setDeltaMovement(Vec3.ZERO); Abilities.launch(p);
            say(p, "Don't look down.");
            flag(p, "hanging", 40);
            FLOATING.add(p.getUUID());
        }
        if (!flagged(p, "hanging") && land(p)) sound(p, SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 1f, .6f);
    }
    /** Ends Cartoon Physics: gravity notices the player again. */
    static boolean land(ServerPlayer p) {
        if (!FLOATING.remove(p.getUUID())) return false;
        p.setNoGravity(false);
        return true;
    }
    private static final java.util.Set<UUID> FLOATING = new java.util.HashSet<>();

    /** Something bad just happened to the player. */
    static void hurt(ServerPlayer p, DamageSource s) {
        if (flagged(p, "laughter")) sound(p, SoundEvents.WITCH_CELEBRATE, 1.2f, 1.3f);
        if (flagged(p, "fanfare")) for (int i = 0; i < 4; i++) { float pitch = new float[]{1f, 1f, 1f, 1.33f}[i]; later(p, 1 + i * 4, q -> sound(q, SoundEvents.NOTE_BLOCK_TRUMPET.value(), 1.2f, pitch)); }
        if (flagged(p, "sensitive") && s.getEntity() != null) {
            later(p, 1, q -> { bleed(q, 1); say(q, "That one really hurt your feelings."); });
        }
    }

    // ---- chat --------------------------------------------------------------------------------------------------

    private static final java.util.regex.Pattern RUDE = java.util.regex.Pattern.compile("(?i)\\b(?:mother|bull)?(fuck|shit|bitch|bastard|asshole|cunt|damn|crap|piss)\\w*\\b");

    private static void broadcast(ServerPlayer p, String text) {
        p.level().getServer().getPlayerList().broadcastSystemMessage(Component.literal("<" + p.getName().getString() + "> " + text), false);
    }

    /** What a sentence turns into under the player's current malfunctions. */
    static String garble(ServerPlayer p, String text) {
        if (flagged(p, "chicken") || flagged(p, "clucking")) return "Bk-bk-bk-KAW!";
        if (flagged(p, "backwards")) { var words = new ArrayList<>(List.of(text.split(" "))); Collections.reverse(words); text = String.join(" ", words); }
        if (flagged(p, "truth")) text = "Honestly? " + text;
        if (flagged(p, "censored")) { String clean = RUDE.matcher(text).replaceAll("[BEEP]"); if (!clean.equals(text)) sound(p, SoundEvents.NOTE_BLOCK_BIT.value(), 2f, 2f); text = clean; }
        if (flagged(p, "voice")) { var b = new StringBuilder(); for (char c : text.toCharArray()) b.append(d(3) == 1 ? Character.toUpperCase(c) : c); text = b.toString(); }
        if (flagged(p, "muffled")) text = text.replaceAll("[aeiouAEIOU]", "m");
        if (flagged(p, "nickname")) text = "(Turnip Boots) " + text;
        return text;
    }

    private static void chat(ServerChatEvent e) {
        var p = e.getPlayer();
        if (held(p) == null && !flagged(p, "clucking")) return;
        SAID.put(p.getUUID(), e.getRawText());
        String text = garble(p, e.getRawText());
        if (flagged(p, "out_of_sync")) { e.setCanceled(true); later(p, 120, q -> broadcast(q, text)); return; }
        if (!text.equals(e.getRawText())) e.setMessage(Component.literal(text));
        if (flagged(p, "echo")) later(p, 60, q -> broadcast(q, text + "..."));
    }
}
