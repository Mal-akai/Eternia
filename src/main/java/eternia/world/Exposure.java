package eternia.world;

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

import java.util.Random;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/**
 * Extreme cold and extreme heat, and the Exhaustion condition they cause. These follow the D&D 5e (SRD 5.2.1)
 * rules, adapted to Minecraft time.
 *
 * <p>Exposure:
 * <ul>
 * <li><b>Extreme cold</b> is where the season's temperature falls below {@link #COLD}. Each check, an exposed
 * creature makes a DC 10 Constitution save, and on a failure gains one level of Exhaustion. Warm clothes (three or
 * more leather pieces), shelter (no open sky), a fire nearby, or real cold resistance all mean an automatic success.</li>
 * <li><b>Extreme heat</b> is where it rises above {@link #HEAT}, in daylight under open sky. The save is DC 5, and the
 * DC rises by 1 for each check in a row. It is rolled with disadvantage in metal body armour. Shade, standing in
 * water, or fire resistance mean an automatic success. Drinking water resets the count.</li>
 * </ul>
 *
 * <p>Exhaustion (SRD 2024) is cumulative from level 1 to 6. Each level costs 6% movement speed and 4% attack damage,
 * the Minecraft equivalent of -5 ft speed and -2 on d20 tests. At level 6 the creature dies. A full night's sleep
 * (a Long Rest) removes one level.
 *
 * <p>PROVISIONAL BALANCE: a check every {@link #CHECK_TICKS} ticks (2.5 minutes, about three in-game hours) stands
 * in for D&D's hourly save.
 */
public final class Exposure {
    private Exposure() {}

    public static final float COLD = -.6f, HEAT = 1.6f;
    static final int CHECK_TICKS = 3000;
    static final double SPEED_PER_LEVEL = -.06, DAMAGE_PER_LEVEL = -.04;
    static final Random RNG = new Random();
    private static final net.minecraft.resources.Identifier SPEED = net.minecraft.resources.Identifier.fromNamespaceAndPath("eternia", "exhaustion_speed"),
        DAMAGE = net.minecraft.resources.Identifier.fromNamespaceAndPath("eternia", "exhaustion_damage");

    public enum Kind { NONE, COLD, HEAT }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Exposure::tick);
        NeoForge.EVENT_BUS.addListener(Exposure::commands);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Finish e) -> {
            if (e.getEntity() instanceof ServerPlayer p && e.getItem().is(Items.POTION)) p.getPersistentData().putInt("eternia_heat_run", 0);
        });
    }

    public static int level(ServerPlayer p) { return Math.clamp(p.getPersistentData().getIntOr("eternia_exhaustion", 0), 0, 6); }

    public static void set(ServerPlayer p, int level) {
        level = Math.clamp(level, 0, 6);
        p.getPersistentData().putInt("eternia_exhaustion", level);
        apply(p, level);
        if (level >= 6 && !p.isCreative() && !p.isSpectator()) {
            p.getPersistentData().putInt("eternia_exhaustion", 0);
            apply(p, 0);
            p.hurt(p.damageSources().starve(), Float.MAX_VALUE);
        }
    }

    static void apply(ServerPlayer p, int level) {
        mod(p, Attributes.MOVEMENT_SPEED, SPEED, level * SPEED_PER_LEVEL);
        mod(p, Attributes.ATTACK_DAMAGE, DAMAGE, level * DAMAGE_PER_LEVEL);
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

    /** A Constitution save: d20 plus the bonus against the DC; disadvantage rolls twice and keeps the lower. */
    static boolean save(int dc, int bonus, boolean disadvantage) {
        int r = 1 + RNG.nextInt(20);
        if (disadvantage) r = Math.min(r, 1 + RNG.nextInt(20));
        return r + bonus >= dc;
    }

    static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        var d = p.getPersistentData();
        // Long Rest: a full night's sleep removes one level.
        if (p.isSleepingLongEnough()) d.putBoolean("eternia_rested", true);
        else if (!p.isSleeping() && d.getBooleanOr("eternia_rested", false)) {
            d.remove("eternia_rested");
            int lv = level(p);
            if (lv > 0) { set(p, lv - 1); p.sendSystemMessage(Component.literal("You wake rested. Exhaustion " + (lv - 1) + ".")); }
        }
        if (p.tickCount % 100 == 0) apply(p, level(p));
        // Tick 0 is the moment of joining. Launch tests tick players by hand, whose count stays at 0: without this, a cold world killed them.
        if (p.tickCount == 0 || p.tickCount % CHECK_TICKS != 0 || p.isCreative() || p.isSpectator()) return;
        Kind k = exposed(p);
        if (k == Kind.NONE) { d.putInt("eternia_heat_run", 0); return; }
        int bonus = eternia.artisans.PlayerSouls.resistance(p, k == Kind.COLD);
        boolean ok;
        if (k == Kind.COLD) ok = save(10, bonus, false);
        else {
            int run = d.getIntOr("eternia_heat_run", 0);
            ok = save(5 + run, bonus, metalArmour(p));
            d.putInt("eternia_heat_run", run + 1);
        }
        if (ok) {
            p.sendSystemMessage(Component.literal(k == Kind.COLD ? "The cold bites, but you endure it." : "The heat presses down, but you endure it."), true);
            return;
        }
        int lv = level(p) + 1;
        p.sendSystemMessage(Component.literal((k == Kind.COLD ? "The cold seeps into you." : "The heat saps your strength.") + " Exhaustion " + lv
            + (lv >= 6 ? "." : lv >= 4 ? ". Find shelter, warmth or rest soon." : ".")));
        set(p, lv);
    }

    static void commands(RegisterCommandsEvent e) {
        java.util.function.Predicate<net.minecraft.commands.CommandSourceStack> op = s -> s.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER);
        e.getDispatcher().register(literal("exhaustion").executes(c -> {
                var p = c.getSource().getPlayerOrException();
                int lv = level(p);
                c.getSource().sendSuccess(() -> Component.literal("Exhaustion " + lv + (lv == 0 ? " (none)." : " (" + Math.round(-lv * SPEED_PER_LEVEL * 100) + "% slower, " + Math.round(-lv * DAMAGE_PER_LEVEL * 100) + "% weaker). Sleep through a night to recover one level.")), false);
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
        int passes = 0;
        for (int i = 0; i < 2000; i++) if (save(10, 0, false)) passes++;
        int hard = 0;
        for (int i = 0; i < 2000; i++) if (save(10, 0, true)) hard++;
        BlockPos here = p.blockPosition();
        Influences.sustain(l, "test:blizzard", "a test blizzard", here, 24, -2.5f, 0, 60_000);
        Kind cold = at(l, here);
        Influences.remove(l, "test:blizzard");
        return String.format("exposure: speed %.3f -> exhaustion 3 %.3f -> %.3f; DC10 saves %d%% (disadvantage %d%%); blizzard here is %s, after %s",
            before, during, after, passes / 20, hard / 20, cold, at(l, here));
    }
}
