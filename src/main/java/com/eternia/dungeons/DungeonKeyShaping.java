package com.eternia.dungeons;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Shaping a key before you open it (approved by Noxys, 23 Dec 2026). With an identified key in your main hand and
 * a reagent in your off hand, sneak and right-click:
 * <ul>
 * <li><b>Omens</b> (risks). Each omen makes the dungeon harder in its own way, and each one adds 25% more treasure
 * chests. A key holds up to three omens.
 *   <ul>
 *   <li>Fermented spider eye, <i>Bloodthirst</i>: more foes in every room, each with 25% more health.</li>
 *   <li>Sugar, <i>Swiftness</i>: foes move faster.</li>
 *   <li>Iron ingot, <i>Iron Hide</i>: foes resist damage.</li>
 *   <li>Gunpowder, <i>Collapse</i>: the dungeon collapses 25% sooner.</li>
 *   </ul></li>
 * <li><b>Reshaping.</b> An uncut crystal re-rolls the key's dungeon (theme, layout and twist) at the same rarity.
 * It also clears any omens.</li>
 * <li><b>Choosing the twist.</b> Redstone, lapis, emerald or an echo shard fixes the key's modifier to Abundant Ores,
 * Treasure Hunter, Cursed Enemies or Unstable respectively, in place of the random roll.</li>
 * </ul>
 * The chosen shape travels with the key's seed to the dungeon session.
 */
public final class DungeonKeyShaping {
    private DungeonKeyShaping() {}

    public enum Omen {
        BLOODTHIRST("Bloodthirst", "more foes, each tougher", Items.FERMENTED_SPIDER_EYE),
        SWIFTNESS("Swiftness", "foes move faster", Items.SUGAR),
        IRON_HIDE("Iron Hide", "foes resist damage", Items.IRON_INGOT),
        COLLAPSE("Collapse", "the dungeon collapses sooner", Items.GUNPOWDER);
        public final String title, effect; final net.minecraft.world.item.Item reagent;
        Omen(String title, String effect, net.minecraft.world.item.Item reagent) { this.title = title; this.effect = effect; this.reagent = reagent; }
    }

    public static final int MAX_OMENS = 3;
    record Shape(DungeonModifier modifier, List<Omen> omens) {}
    static final Map<Long, Shape> BY_SEED = new ConcurrentHashMap<>();

    public static List<Omen> omens(CompoundTag key) {
        List<Omen> out = new ArrayList<>();
        for (String s : key.getStringOr("omens", "").split(",")) if (!s.isBlank()) try { out.add(Omen.valueOf(s)); } catch (IllegalArgumentException ignored) {}
        return out;
    }

    public static DungeonModifier modifierOf(CompoundTag key, int rank) {
        String chosen = key.getStringOr("chosen_modifier", "");
        if (!chosen.isEmpty()) try { return DungeonModifier.valueOf(chosen); } catch (IllegalArgumentException ignored) {}
        return DungeonModifier.roll(key.getLongOr("seed", 0L), rank);
    }

    /** Called just before a key opens its dungeon. */
    static void handOff(CompoundTag key, int rank) { BY_SEED.put(key.getLongOr("seed", 0L), new Shape(modifierOf(key, rank), omens(key))); }

    /** The session's modifier: the key's choice when it made one, otherwise the usual roll. */
    public static DungeonModifier modifier(long seed, int rank) {
        Shape s = BY_SEED.get(seed);
        return s != null ? s.modifier : DungeonModifier.roll(seed, rank);
    }

    static List<Omen> omensFor(long seed) { Shape s = BY_SEED.get(seed); return s == null ? List.of() : s.omens; }
    public static boolean has(long seed, Omen o) { return omensFor(seed).contains(o); }
    public static int count(long seed) { return omensFor(seed).size(); }

    /** Extra foes per room, and the health multiplier, from Bloodthirst. */
    public static int extraFoes(long seed) { return has(seed, Omen.BLOODTHIRST) ? 3 : 0; }
    public static double healthScale(long seed) { return has(seed, Omen.BLOODTHIRST) ? 1.25 : 1.0; }
    public static int chests(long seed, int base) { return base * (4 + count(seed)) / 4; }
    public static int collapse(long seed, int seconds) { return has(seed, Omen.COLLAPSE) ? Math.max(30, seconds * 3 / 4) : seconds; }

    public static void empower(Mob mob, long seed) {
        if (has(seed, Omen.SWIFTNESS)) mob.addEffect(new MobEffectInstance(MobEffects.SPEED, -1, 0, false, false));
        if (has(seed, Omen.IRON_HIDE)) mob.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, -1, 0, false, false));
    }

    /** Applies the off-hand reagent to the key. Returns true when something was done. */
    static boolean shape(ServerPlayer p, CompoundTag key, DungeonKeyItem item, ItemStack keyStack) {
        ItemStack off = p.getItemInHand(InteractionHand.OFF_HAND);
        if (off.isEmpty()) return false;
        for (Omen o : Omen.values()) if (off.is(o.reagent)) {
            List<Omen> now = omens(key);
            if (now.contains(o)) { p.sendSystemMessage(Component.literal("This key already bears the omen of " + o.title + ".").withStyle(ChatFormatting.GRAY), true); return true; }
            if (now.size() >= MAX_OMENS) { p.sendSystemMessage(Component.literal("A key can bear at most " + MAX_OMENS + " omens.").withStyle(ChatFormatting.GRAY), true); return true; }
            now.add(o);
            key.putString("omens", String.join(",", now.stream().map(Enum::name).toList()));
            off.shrink(1);
            p.level().playSound(null, p.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.PLAYERS, .4f, 1.4f);
            p.sendSystemMessage(Component.literal("Omen of " + o.title + ": " + o.effect + ". More treasure waits (+" + 25 * now.size() + "% chests).").withStyle(ChatFormatting.DARK_RED), true);
            return true;
        }
        DungeonModifier pick = off.is(Items.REDSTONE) ? DungeonModifier.ABUNDANT_ORES : off.is(Items.LAPIS_LAZULI) ? DungeonModifier.TREASURE_HUNTER
            : off.is(Items.EMERALD) ? DungeonModifier.CURSED_ENEMIES : off.is(Items.ECHO_SHARD) ? DungeonModifier.UNSTABLE : null;
        if (pick != null) {
            key.putString("chosen_modifier", pick.name());
            key.putString("modifier", pick.title);
            off.shrink(1);
            p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 1.2f);
            p.sendSystemMessage(Component.literal("The key's twist is set: " + pick.title + ".").withStyle(ChatFormatting.GOLD), true);
            return true;
        }
        var uncut = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(off.getItem());
        if (uncut.getNamespace().equals("eternia_artisans") && uncut.getPath().equals("uncut")) {
            off.shrink(1);
            item.reshape(keyStack, p);
            p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1f, .8f);
            return true;
        }
        return false;
    }
}
