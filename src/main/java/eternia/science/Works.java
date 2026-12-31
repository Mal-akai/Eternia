package eternia.science;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.tags.FluidTags;

/**
 * Turning power in watts. Once a second each wheel or boiler works out what it can give and sends it along shafts and
 * gearboxes to the machines at the other end, losing a little to rubbing on the way. Formulas and numbers: docs/SCIENCE.md.
 */
final class Works extends SavedData {
    private static final SavedDataType<Works> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath("eternia", "works"),
        Works::new, CompoundTag.CODEC.xmap(Works::new, Works::write), null);
    static Works of(ServerLevel l) { return l.getDataStorage().computeIfAbsent(TYPE); }

    /** A boiler's drum: °C, kilograms of water, seconds of fuel left, the heat it gives (watts), and whether its safety valve is shut. */
    static final class Boiler { double temp = 15, water, burn, heat; boolean shut; }
    private final Map<Long, Boiler> boilers = new HashMap<>();
    /** Joules waiting in each machine. Never saved: a machine only holds two seconds' worth. */
    private final Map<Long, Double> stored = new HashMap<>();
    /** What each block gave or received in the last second, for anyone who looks. */
    private final Map<Long, Double> seen = new HashMap<>();

    /** Joules in each Mana Battery that stands in the world. */
    private final Map<Long, Double> packs = new HashMap<>();
    /** The spell in each Rune Computer, and who put it there. */
    record Program(String spell, String owner) {}
    private final Map<Long, Program> programs = new HashMap<>();
    double pack(BlockPos at) { return packs.getOrDefault(at.asLong(), 0d); }
    void pack(BlockPos at, double joules) { packs.put(at.asLong(), joules); setDirty(); }
    Program program(BlockPos at) { return programs.get(at.asLong()); }
    void program(BlockPos at, Program p) { if (p == null) programs.remove(at.asLong()); else programs.put(at.asLong(), p); setDirty(); }

    /** What batteries at these places hold trickles away as heat, a hundredth of a full one. Their Mana goes back to the land. */
    void leak(ServerLevel l, java.util.function.Predicate<BlockPos> where) {
        for (var e : packs.entrySet()) {
            var at = BlockPos.of(e.getKey());
            if (e.getValue() <= 0 || !where.test(at) || !eternia.world.Loaded.at(l, at) || !l.getBlockState(at).is(Science.BATTERY.get())) continue;
            double left = Math.max(0, e.getValue() - Packs.FULL / 100);
            ManaField.of(l).toLand(l, at, Packs.mana(e.getValue()) - Packs.mana(left));
            e.setValue(left);
            setDirty();
        }
    }

    Works() {}
    private Works(CompoundTag t) {
        for (String k : t.keySet()) {
            var c = t.getCompoundOrEmpty(k);
            if (c.contains("pack")) packs.put(Long.parseLong(k), c.getDoubleOr("pack", 0));
            if (c.contains("spell")) programs.put(Long.parseLong(k), new Program(c.getStringOr("spell", ""), c.getStringOr("owner", "")));
            if (c.contains("pack") || c.contains("spell")) continue;
            var b = new Boiler();
            b.temp = c.getDoubleOr("temp", 15); b.water = c.getDoubleOr("water", 0); b.burn = c.getDoubleOr("burn", 0); b.heat = c.getDoubleOr("heat", 0); b.shut = c.getBooleanOr("shut", false);
            boilers.put(Long.parseLong(k), b);
        }
    }
    private CompoundTag write() {
        var t = new CompoundTag();
        boilers.forEach((k, b) -> {
            var c = new CompoundTag();
            c.putDouble("temp", b.temp); c.putDouble("water", b.water); c.putDouble("burn", b.burn); c.putDouble("heat", b.heat); c.putBoolean("shut", b.shut);
            t.put(Long.toString(k), c);
        });
        packs.forEach((k, n) -> { var c = new CompoundTag(); c.putDouble("pack", n); t.put(Long.toString(k), c); });
        programs.forEach((k, n) -> { var c = t.getCompoundOrEmpty(Long.toString(k)); c.putString("spell", n.spell); c.putString("owner", n.owner); t.put(Long.toString(k), c); });
        return t;
    }
    /** For the launch test: whether this place comes back whole from a save. */
    boolean saved(BlockPos at) { var w = new Works(write()); return w.pack(at) == pack(at) && program(at).equals(w.program(at)); }
    double watts(BlockPos at) { return seen.getOrDefault(at.asLong(), 0d); }
    Boiler boiler(BlockPos at) { return boilers.computeIfAbsent(at.asLong(), k -> new Boiler()); }
    void forget(BlockPos at) { if (boilers.remove(at.asLong()) != null | packs.remove(at.asLong()) != null | programs.remove(at.asLong()) != null) setDirty(); stored.remove(at.asLong()); seen.remove(at.asLong()); cut.remove(at.asLong()); }

    // ---- wheels ----

    static final double AIR = 1.225, SWEPT = Math.PI * 1.5 * 1.5, BLADES = .35;
    /** Metres per second: 5 on a clear day, 9 in rain, 16 in a storm, and more higher up (the one-seventh power law). */
    static double wind(ServerLevel l, BlockPos at) {
        if (l.dimension() != Level.OVERWORLD) return 0;
        double v = eternia.world.Wind.strong(l) ? 16 : l.isRaining() ? 9 : 5;
        return v * Math.pow(Math.max(2, at.getY() - l.getSeaLevel()) / 10d, 1 / 7d);
    }
    /** Half the air's density, times the area swept, times the cube of its speed, times the share the blades can catch. */
    static double windPower(double v) { return v > 25 ? 0 : .5 * AIR * SWEPT * BLADES * v * v * v; }

    /** Why a wheel stands still, or null when nothing is in its way. */
    static String blocked(ServerLevel l, BlockPos at, Direction.Axis axis, boolean water) {
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
            if (a == 0 && b == 0) continue;
            var q = axis == Direction.Axis.X ? at.offset(0, a, b) : at.offset(b, a, 0);
            var s = l.getBlockState(q);
            if (!s.isAir() && !(water && s.getFluidState().is(FluidTags.WATER) && s.canBeReplaced())) return "{-Something is in its way.} It needs **3 by 3 blocks** of room.";
        }
        if (!water && !l.canSeeSky(at.above(2))) return "{-No wind here.} It needs **open sky**.";
        return null;
    }
    static double windWheel(ServerLevel l, BlockPos at, Direction.Axis axis) {
        if (blocked(l, at, axis, false) != null) return 0;
        int others = 0;   // wheels close together take the wind out of each other
        for (var q : BlockPos.betweenClosed(at.offset(-5, -3, -5), at.offset(5, 3, 5))) if (!q.equals(at) && l.getBlockState(q).is(Science.WIND.get())) others++;
        return windPower(wind(l, at)) / (1 + others);
    }
    /** Water falling beside the wheel: weight of water per second, times the height it falls, times 70% for a good wheel. */
    static double waterWheel(ServerLevel l, BlockPos at, Direction.Axis axis) {
        if (blocked(l, at, axis, true) != null) return 0;
        var side = axis == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
        int best = 0;
        for (int s = -2; s <= 2; s++) {
            if (s == 0) continue;
            int fall = 0;
            for (int y = -1; y <= 1; y++) {
                var f = l.getFluidState(at.relative(side, s).above(y));
                if (f.is(FluidTags.WATER) && !f.isSource()) fall++;
            }
            best = Math.max(best, fall);
        }
        return 1000 * 9.81 * .1 * best * .7;
    }

    // ---- shafts ----

    private static boolean open(BlockState s, Direction d) {
        return s.is(Science.GEARBOX.get()) || s.is(Science.SHAFT.get()) && s.getValue(Machines.Shaft.AXIS) == d.getAxis();
    }
    private record Reach(BlockPos at, Direction from, double share) {}
    /** Every machine the power can get to, and the share of it that arrives. */
    static Map<BlockPos, Double> reach(ServerLevel l, BlockPos source, Direction.Axis only) {
        var out = new LinkedHashMap<BlockPos, Double>();
        var queue = new ArrayDeque<Reach>();
        var been = new HashSet<Long>();
        been.add(source.asLong());
        for (var d : Direction.values()) if (only == null || d.getAxis() == only) queue.add(new Reach(source.relative(d), d, 1));
        while (!queue.isEmpty() && been.size() < 512) {
            var r = queue.poll();
            if (!eternia.world.Loaded.at(l, r.at) || !been.add(r.at.asLong())) continue;
            var s = l.getBlockState(r.at);
            if (turned(s) > 0) { out.put(r.at, r.share); continue; }
            if (!open(s, r.from)) { been.remove(r.at.asLong()); continue; }
            if (s.is(Science.GEARBOX.get())) for (var d : Direction.values()) queue.add(new Reach(r.at.relative(d), d, r.share * .97));
            else queue.add(new Reach(r.at.relative(r.from), r.from, r.share * .99));
        }
        return out;
    }
    /** Watts a machine can take from a shaft. */
    static double turned(BlockState s) { return s.is(Science.PUMP.get()) || s.is(Science.HOIST.get()) ? 4000 : s.is(Science.LATHE.get()) ? 1000 : s.is(Science.GENERATOR.get()) ? Grid.FULL : 0; }
    /** Watts it wants from shafts or cables. */
    static double demand(BlockState s) { return Math.max(turned(s), Grid.wired(s)); }

    /** Splits up to this many watts over the machines that still want some, for one second. Returns what was used. */
    double send(ServerLevel l, BlockPos source, Direction.Axis only, double watts) {
        double used = share(l, source, reach(l, source, only), watts);
        seen.put(source.asLong(), used);
        return used;
    }
    /** Joules it takes at the source to fill every machine on the line. */
    double wants(ServerLevel l, Map<BlockPos, Double> to) { double n = 0; for (var e : to.entrySet()) n += Math.max(0, room(l, e.getKey())) / e.getValue(); return n; }
    double share(ServerLevel l, BlockPos source, Map<BlockPos, Double> to, double watts) {
        double left = watts;
        for (int round = 0; round < 3 && left > .5; round++) {
            var hungry = to.keySet().stream().filter(q -> room(l, q) > 1).toList();
            if (hungry.isEmpty()) break;
            double each = left / hungry.size();
            for (var q : hungry) {
                double share = to.get(q), give = Math.min(each, room(l, q) / share);
                stored.merge(q.asLong(), give * share, Double::sum);
                left -= give;
            }
        }
        return watts - left;
    }
    private double room(ServerLevel l, BlockPos at) { return 2 * demand(l.getBlockState(at)) - stored.getOrDefault(at.asLong(), 0d); }

    // ---- steam ----

    /** Coal gives 24 million joules a kilogram and burns for 80 seconds, which is 300 kilowatts. */
    static final double COAL = 24e6, BURN = 80, DRUM = 50, STEAM = 2.257e6, WATER = 4186, SHELL = 100 * 490, VALVE = 10, BURST = 25;
    /** Pressure of steam over boiling water in bar, by the engineer's rule (T/100)^4. Real tables say 10.0 bar at 180 °C; this gives 10.5. */
    static double pressure(Boiler b) { return b.water <= 0 ? 1 : Math.max(1, Math.pow(b.temp / 100, 4)); }
    /** Half of the best any heat engine can do between the steam and the air it lets out into at 100 °C (Carnot). */
    static double efficiency(double temp) { return Math.max(0, .5 * (1 - 373.15 / (temp + 273.15))); }

    /** Pieces of coal's worth of fuel in a list of items. */
    static double count(Iterable<ItemStack> items) { double n = 0; for (var s : items) n += fuel(s) * s.getCount(); return n; }
    static double fuel(ItemStack s) {
        if (s.is(Items.COAL) || s.is(Items.CHARCOAL)) return 1;
        if (s.is(Items.COAL_BLOCK)) return 9;
        return BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals("eternia:fire_mote") ? 4 : 0;
    }

    /** One second in a boiler. Returns false if it blew up. */
    boolean steam(ServerLevel l, BlockPos at) {
        var b = boiler(at);
        setDirty();
        if (b.burn <= 0 && !l.hasNeighborSignal(at) && l.getBlockEntity(at.below()) instanceof Container box)
            for (int i = 0; i < box.getContainerSize(); i++) {
                double n = fuel(box.getItem(i));
                if (n <= 0) continue;
                box.removeItem(i, 1);
                box.setChanged();
                b.burn = BURN * n;
                break;
            }
        boolean fire = b.burn > 0;
        if (fire) b.burn--;
        if (b.water < DRUM) for (var d : Direction.values())
            if (d != Direction.DOWN && l.getFluidState(at.relative(d)).isSourceOfType(Fluids.WATER)) { if (!fill(l, at, b, 1)) return false; break; }
        double heat = (fire ? COAL / BURN * .8 : 0) - 40 * Math.max(0, b.temp - 15);   // a fifth goes up the chimney, and the drum loses some to the air
        double boil = b.water <= 0 ? 0 : 6e4 * (pressure(b) - 1);   // how much heat the engine can draw off as steam
        double eta = efficiency(b.temp), used = 0;
        if (boil > 0 && eta > 0) {
            double work = send(l, at, null, boil * eta);
            used = work / eta;
        } else seen.put(at.asLong(), 0d);
        boolean vent = !b.shut && pressure(b) > VALVE;
        if (vent) used += Math.max(0, heat - used) + 3e4;
        b.water = Math.max(0, b.water - used / STEAM);
        b.temp = Math.max(15, b.temp + (heat - used) / (b.water * WATER + SHELL));
        if (b.water <= 0) b.temp = Math.min(b.temp, 700);
        if (vent) {
            l.sendParticles(ParticleTypes.CLOUD, at.getX() + .5, at.getY() + 1.3, at.getZ() + .5, 6, .1, .3, .1, .06);
            if (l.getGameTime() % 60 < 20) l.playSound(null, at, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, .5f, 1.6f);
        }
        if (fire) l.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.getX() + .5, at.getY() + 1.2, at.getZ() + .5, 1, .05, .1, .05, .01);
        if (pressure(b) > BURST) { burst(l, at); return false; }
        return true;
    }
    /** Pours in water. On plates that have run dry and glow, it flashes to steam at once and the drum bursts. */
    boolean fill(ServerLevel l, BlockPos at, Boiler b, double kg) {
        kg = Math.min(kg, DRUM - b.water);
        if (kg <= 0) return true;
        if (b.water <= 0 && b.temp > 300) { burst(l, at); return false; }
        b.temp = ((b.water * WATER + SHELL) * b.temp + kg * WATER * 15) / ((b.water + kg) * WATER + SHELL);
        b.water += kg;
        setDirty();
        return true;
    }
    private void burst(ServerLevel l, BlockPos at) {
        forget(at);
        l.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
        l.explode(null, at.getX() + .5, at.getY() + .5, at.getZ() + .5, 4, Level.ExplosionInteraction.NONE);   // hurts, but leaves builds standing
        l.sendParticles(ParticleTypes.CLOUD, at.getX() + .5, at.getY() + .5, at.getZ() + .5, 80, 1, 1, 1, .3);
    }

    // ---- machines that use power ----

    /** Mana moves for 2 kilojoules each, and up to 4 more to push it into iron that is already fuller. */
    static double lift(double from, double to) { return 2000 + 4000 * Math.max(0, to - from); }
    void pump(ServerLevel l, BlockPos at, Direction front) {
        double have = stored.getOrDefault(at.asLong(), 0d);
        double moved = have < 1 ? 0 : ManaField.of(l).pump(l, at.relative(front.getOpposite()), at.relative(front), have);
        double used = ManaField.lastWork;
        if (moved <= 0) used = 0;
        stored.put(at.asLong(), have - used);
        seen.put(at.asLong(), used);
        if (moved > 0) {
            l.sendParticles(ParticleTypes.GLOW, at.getX() + .5, at.getY() + .9, at.getZ() + .5, 2, .2, .1, .2, 0);
            Research.pumped(l, at, moved);
        }
    }
    static final double CUT = 20_000;
    /** One set of parts costs 20 kilojoules, 2 iron and 1 copper: dropper above, barrel below, like the workshop's machines. */
    void lathe(ServerLevel l, BlockPos at) {
        double have = stored.getOrDefault(at.asLong(), 0d);
        double done = cut.getOrDefault(at.asLong(), 0d);
        boolean ready = l.getBlockEntity(at.above()) instanceof Container in && l.getBlockEntity(at.below()) instanceof Container out && stock(in) && space(out, Science.PARTS.get(), 3) >= 0;
        double used = ready ? Math.min(have, 1000) : 0;
        stored.put(at.asLong(), have - used);
        seen.put(at.asLong(), used);
        done += used;
        if (ready && done >= CUT) {
            done -= CUT;
            var in = (Container) l.getBlockEntity(at.above());
            var out = (Container) l.getBlockEntity(at.below());
            take(in, Items.IRON_INGOT, 2); take(in, Items.COPPER_INGOT, 1);
            put(out, Science.PARTS.get(), 3);
            in.setChanged();
            l.playSound(null, at, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, .5f, 1.3f);
        }
        if (used > 0) l.sendParticles(ParticleTypes.CRIT, at.getX() + .5, at.getY() + 1, at.getZ() + .5, 2, .2, .1, .2, .05);
        cut.put(at.asLong(), done);
    }
    private final Map<Long, Double> cut = new HashMap<>();
    static boolean stock(Container in) { return in.countItem(Items.IRON_INGOT) >= 2 && in.countItem(Items.COPPER_INGOT) >= 1; }
    /** The slot of a container that can take this many more of an item, or -1. */
    static int space(Container out, net.minecraft.world.item.Item item, int n) {
        int empty = -1;
        for (int i = 0; i < out.getContainerSize(); i++) {
            var s = out.getItem(i);
            if (s.is(item) && s.getCount() + n <= s.getMaxStackSize()) return i;
            if (s.isEmpty() && empty < 0) empty = i;
        }
        return empty;
    }
    static void put(Container out, net.minecraft.world.item.Item item, int n) {
        int slot = space(out, item, n);
        if (slot < 0) return;
        out.setItem(slot, new ItemStack(item, n + out.getItem(slot).getCount()));
        out.setChanged();
    }
    static void take(Container c, net.minecraft.world.item.Item item, int n) {
        for (int i = 0; i < c.getContainerSize() && n > 0; i++) if (c.getItem(i).is(item)) n -= c.removeItem(i, n).getCount();
    }
    double cut(BlockPos at) { return cut.getOrDefault(at.asLong(), 0d); }
    void cut(BlockPos at, double joules) { cut.put(at.asLong(), joules); }
    void saw(BlockPos at, double watts) { seen.put(at.asLong(), watts); }
    void charge(BlockPos at, double joules) { stored.put(at.asLong(), joules); }
    double stored(BlockPos at) { return stored.getOrDefault(at.asLong(), 0d); }
}
