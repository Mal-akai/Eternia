package eternia.world;

import eternia.text.Voice;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;


import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/**
 * Thermal load in the living world. Unprotected heat and cold build deterministic strain
 * based on the temperature beyond a comfortable range, armour and elemental resistance.
 * Each 100 points raises thermal fatigue. Shelter and sleep recover fatigue. Severe,
 * sustained exposure hurts at maximum fatigue instead of causing an instant death.
 */
public final class Exposure {
    private Exposure() {}

    public static final float COLD = -.6f, HEAT = 1.6f;
    static final int CHECK_TICKS = 1200;
    static final double[] SPEED_LOSS = {0, -.04, -.09, -.16, -.24, -.34};
    static final double[] DAMAGE_LOSS = {0, -.03, -.07, -.12, -.19, -.28};
    private static final net.minecraft.resources.Identifier SPEED = net.minecraft.resources.Identifier.fromNamespaceAndPath("eternia", "exhaustion_speed"),
        DAMAGE = net.minecraft.resources.Identifier.fromNamespaceAndPath("eternia", "exhaustion_damage");

    public enum Kind { NONE, COLD, HEAT }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Exposure::tick);
        NeoForge.EVENT_BUS.addListener(Exposure::commands);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Finish e) -> {
            if (e.getEntity() instanceof ServerPlayer p && e.getItem().is(Items.POTION)) p.getPersistentData().putInt("eternia_thermal_load", 0);
        });
    }

    /** Percent of speed and of strike damage lost at this level, for the Codex. */
    public static int slower(int level) { return (int) Math.round(-SPEED_LOSS[Math.clamp(level, 0, 5)] * 100); }
    public static int weaker(int level) { return (int) Math.round(-DAMAGE_LOSS[Math.clamp(level, 0, 5)] * 100); }

    public static int level(ServerPlayer p) { return Math.clamp(p.getPersistentData().getIntOr("eternia_exhaustion", 0), 0, 5); }

    public static void set(ServerPlayer p, int level) {
        level = Math.clamp(level, 0, 5);
        p.getPersistentData().putInt("eternia_exhaustion", level);
        apply(p, level);

    }

    static void apply(ServerPlayer p, int level) {
        mod(p, Attributes.MOVEMENT_SPEED, SPEED, SPEED_LOSS[level]);
        mod(p, Attributes.ATTACK_DAMAGE, DAMAGE, DAMAGE_LOSS[level]);
    }

    private static void mod(ServerPlayer p, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> a, net.minecraft.resources.Identifier id, double amount) {
        var inst = p.getAttribute(a);
        if (inst == null) return;
        if (amount == 0) { if (inst.getModifier(id) != null) inst.removeModifier(id); return; }
        inst.addOrUpdateTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    /** What kind of extreme weather is at this spot right now, ignoring the player's protection. */
    public static Kind at(ServerLevel l, BlockPos pos) {
        if (l.dimension() != Level.OVERWORLD) return Kind.NONE;
        // A skill's weather can shelter you from extreme cold or heat, but it never causes it.
        float t = Seasons.temperature(l, pos), before = t - Influences.skillHeat(l, pos);
        if (t < COLD && before < COLD) return Kind.COLD;
        if (t > HEAT && before > HEAT && l.isBrightOutside()) return Kind.HEAT;
        return Kind.NONE;
    }

    /** The current kind of exposure that actually affects this player: zero when they are protected. */
    public static Kind exposed(ServerPlayer p) {
        if (!(p.level() instanceof ServerLevel l)) return Kind.NONE;
        if (eternia.unique.Uniques.weatherproof(p)) return Kind.NONE;
        Kind k = at(l, p.blockPosition());
        if (k == Kind.COLD && (sheltered(l, p) || warmClothes(p) || nearFire(l, p.blockPosition()) || eternia.artisans.PlayerSouls.resistance(p, true) >= 3)) return Kind.NONE;
        if (k == Kind.HEAT && (!l.canSeeSky(p.blockPosition().above()) || p.isInWater() || p.hasEffect(MobEffects.FIRE_RESISTANCE) || eternia.artisans.PlayerSouls.resistance(p, false) >= 3)) return Kind.NONE;
        return k;
    }

    static boolean sheltered(ServerLevel l, ServerPlayer p) { return !l.canSeeSky(p.blockPosition().above()); }

    static boolean warmClothes(ServerPlayer p) {
        if (eternia.story.Story.holdsLight(p) || eternia.boss.SeaGear.scarfed(p)) return true;
        int n = 0;
        if (p.getItemBySlot(EquipmentSlot.HEAD).is(Items.LEATHER_HELMET)) n++;
        if (p.getItemBySlot(EquipmentSlot.CHEST).is(Items.LEATHER_CHESTPLATE)) n++;
        if (p.getItemBySlot(EquipmentSlot.LEGS).is(Items.LEATHER_LEGGINGS)) n++;
        if (p.getItemBySlot(EquipmentSlot.FEET).is(Items.LEATHER_BOOTS)) n++;
        return n >= 3;
    }

    static boolean metalArmour(ServerPlayer p) {
        var c = p.getItemBySlot(EquipmentSlot.CHEST);
        return c.is(Items.IRON_CHESTPLATE) || c.is(Items.GOLDEN_CHESTPLATE) || c.is(Items.CHAINMAIL_CHESTPLATE) || c.is(Items.NETHERITE_CHESTPLATE) || c.is(Items.DIAMOND_CHESTPLATE);
    }

    static boolean nearFire(ServerLevel l, BlockPos c) {
        if (LocalHeat.heatedPath(l, c.below())) return true;
        for (BlockPos q : BlockPos.betweenClosed(c.offset(-4, -2, -4), c.offset(4, 2, 4))) {
            var s = l.getBlockState(q);
            if (s.is(BlockTags.FIRE) || s.is(Blocks.LAVA) || (s.is(BlockTags.CAMPFIRES) && s.getValue(net.minecraft.world.level.block.CampfireBlock.LIT))) return true;
        }
        return false;
    }

    /** Thermal load added during a minute outdoors. */
    static int load(float temperature, Kind kind, int resistance, boolean heavyArmour) {
        float severity = kind == Kind.COLD ? COLD - temperature : temperature - HEAT;
        int pressure = 24 + Math.round(Math.max(0, severity) * 32);
        if (kind == Kind.HEAT && heavyArmour) pressure += 16;
        return Math.clamp(pressure - 8 * Math.max(0, resistance), 8, 80);
    }

    /** What is wrong and what to do about it, in words anyone knows. */
    private static Component warning(ServerPlayer p, Kind k, String how) {
        return eternia.text.Emphasis.CHAT.of(k == Kind.HEAT ? "{-Too hot!} " + how + (metalArmour(p) ? "Get into the **shade** or **water**, or take off your **metal chestplate**." : "Get into the **shade** or into **water**.")
            : "{-Too cold!} " + how + "Go **inside**, stand by a **fire**, or wear **leather**.");
    }

    static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        var d = p.getPersistentData();
        // A night's sleep recovers two levels and clears stored thermal load.
        if (p.isSleepingLongEnough()) d.putBoolean("eternia_rested", true);
        else if (!p.isSleeping() && d.getBooleanOr("eternia_rested", false)) {
            d.remove("eternia_rested");
            int lv = level(p);
            d.putInt("eternia_thermal_load", 0);
            if (lv > 0) { set(p, Math.max(0, lv - 2)); Voice.SOUL.say("You wake up rested", level(p) == 0 ? "" : "But {-still a little worn out.}").to(p); }
        }
        if (p.tickCount % 100 == 0) apply(p, level(p));
        // Tick 0 is the moment of joining. Launch tests tick players by hand, whose count stays at 0: without this, a cold world killed them.
        if (p.tickCount == 0 || p.tickCount % CHECK_TICKS != 0 || p.isCreative() || p.isSpectator()) return;
        Kind k = exposed(p);
        if (k == Kind.NONE) {
            int stored = d.getIntOr("eternia_thermal_load", 0);
            if (stored > 0) d.putInt("eternia_thermal_load", Math.max(0, stored - 40));
            else if (level(p) > 0) { set(p, level(p) - 1); p.sendSystemMessage(eternia.text.Emphasis.CHAT.of(level(p) == 0 ? "{+You feel fine again.}" : "{+You are recovering.} A night's **sleep** helps faster."), true); }
            return;
        }
        int bonus = eternia.artisans.PlayerSouls.resistance(p, k == Kind.COLD);
        int total = d.getIntOr("eternia_thermal_load", 0) + load(Seasons.temperature((ServerLevel)p.level(), p.blockPosition()), k, bonus, metalArmour(p));
        total -= (int) Math.round((total - d.getIntOr("eternia_thermal_load", 0)) * eternia.progress.Crafts.part(p, eternia.progress.Crafts.Kind.CLIMATE));
        if (total < 100) {
            d.putInt("eternia_thermal_load", total);
            p.sendSystemMessage(warning(p, k, "**" + total + "%** "), true);
            return;
        }
        d.putInt("eternia_thermal_load", total - 100);
        if (level(p) >= 5) p.hurt(p.damageSources().starve(), 4f);
        else set(p, level(p) + 1);
        p.sendSystemMessage(warning(p, k, "You are **" + Math.round(-SPEED_LOSS[level(p)] * 100) + "% slower**. "), true);
    }

    static void commands(RegisterCommandsEvent e) {
        java.util.function.Predicate<net.minecraft.commands.CommandSourceStack> op = s -> s.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER);
        e.getDispatcher().register(literal("exhaustion").executes(c -> {
                var p = c.getSource().getPlayerOrException();
                int lv = level(p);
                c.getSource().sendSuccess(() -> Component.literal("Exhaustion " + lv + (lv == 0 ? " (none)." : " (" + Math.round(-SPEED_LOSS[lv] * 100) + "% slower, " + Math.round(-DAMAGE_LOSS[lv] * 100) + "% weaker). Shelter recovers fatigue; sleeping recovers two levels.")), false);
                return lv; })
            .then(literal("set").requires(op).then(argument("level", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 5)).executes(c -> {
                var p = c.getSource().getPlayerOrException();
                set(p, com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "level"));
                c.getSource().sendSuccess(() -> Component.literal("Exhaustion set to " + level(p) + "."), true);
                return 1; }))));
    }

    /** Self-check for CI: speed falls by level and is restored, and the exposure rules classify places correctly. */
    public static String test(ServerPlayer p) {
        ServerLevel l = p.level().getServer().overworld();
        var speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        double before = speed.getValue();
        int old = level(p);
        set(p, 3);
        double during = speed.getValue();
        set(p, old);
        double after = speed.getValue();
        int coldLoad = load(COLD - 1, Kind.COLD, 0, false);
        int hotLoad = load(HEAT + 1, Kind.HEAT, 0, true);
        BlockPos here = p.blockPosition();
        Influences.sustain(l, "test:blizzard", "a test blizzard", here, 24, -2.5f, 0, 60_000);
        Kind cold = at(l, here);
        Influences.remove(l, "test:blizzard");
        return String.format("exposure: speed %.3f -> exhaustion 3 %.3f -> %.3f; thermal load cold %d%% (hot metal armour %d%%); blizzard here is %s, after %s",
            before, during, after, coldLoad, hotLoad, cold, at(l, here));
    }
}
