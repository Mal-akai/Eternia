package eternia.science;

import eternia.text.Emphasis;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Mana Batteries. Lifting Mana out of the land into 40 ingots of iron takes work, and gets harder the fuller the iron is.
 * Letting it run back gives the work back, less a twentieth each way. So what a battery holds goes with the square of its
 * Mana, as with any capacitor: half the Mana is only a quarter of the energy.
 */
final class Packs {
    private Packs() {}
    /** Mana in a full battery, the joules that is worth (half of 4 kJ a point), watts it charges with, and what survives each way. */
    static final double MANA = 40 * Metals.PER_INGOT, FULL = .5 * 4000 * MANA, CHARGE = 4000, KEEPS = .95;
    static double mana(double joules) { return MANA * Math.sqrt(Math.clamp(joules / FULL, 0, 1)); }
    static double joules(double mana) { return FULL * mana * mana / (MANA * MANA); }

    // ---- in the bag ----

    static double joules(ItemStack s) { return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getDoubleOr("eterniaJoules", 0); }
    static ItemStack joules(ItemStack s, double n) {
        double left = Math.clamp(n, 0, FULL);
        if (left < 1) CustomData.update(DataComponents.CUSTOM_DATA, s, t -> t.remove("eterniaJoules")); else CustomData.update(DataComponents.CUSTOM_DATA, s, t -> t.putDouble("eterniaJoules", left));
        return s;
    }
    /** What every battery this player carries holds together. */
    static double carried(Player p) {
        if (p.isCreative()) return FULL;
        double n = 0;
        var bag = p.getInventory();
        for (int i = 0; i < bag.getContainerSize(); i++) if (bag.getItem(i).getItem() instanceof Pack) n += joules(bag.getItem(i));
        return n;
    }
    /** Takes this much from the batteries a player carries, the emptiest first, or nothing if they hold too little. Its Mana runs back into the land. */
    static boolean draw(ServerLevel l, Player p, double joules) {
        if (Stars.Dormancy.sleeps(p)) return false;
        if (p.isCreative()) return true;
        if (carried(p) < joules) return false;
        var bag = p.getInventory();
        double freed = 0;
        while (joules > 1e-6) {
            ItemStack low = null;
            for (int i = 0; i < bag.getContainerSize(); i++) {
                var s = bag.getItem(i);
                if (s.getItem() instanceof Pack && joules(s) > 0 && (low == null || joules(s) < joules(low))) low = s;
            }
            if (low == null) break;
            double had = joules(low), n = Math.min(had, joules);
            joules(low, had - n);
            freed += mana(had) - mana(joules(low));
            joules -= n;
        }
        ManaField.of(l).toLand(l, p.blockPosition(), freed);
        return true;
    }
    static String charge(double joules) { return "**" + Math.round(100 * joules / FULL) + "%**"; }

    static final class Pack extends BlockItem {
        Pack(Block b, Properties p) { super(b, p); }
        @Override public boolean shouldCauseReequipAnimation(ItemStack a, ItemStack b, boolean moved) { return moved || !a.is(b.getItem()); }
        @Override public boolean isBarVisible(ItemStack s) { return true; }
        @Override public int getBarWidth(ItemStack s) { return (int) Math.round(13 * joules(s) / FULL); }
        @Override public int getBarColor(ItemStack s) { return 0x6fd6ff; }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) {
            for (String line : List.of(charge(joules(s)) + " full • **" + Math.round(joules(s) / 1000) + " of " + Math.round(FULL / 1000) + " kJ**",
                "**Carry it** to power a drill, Coilgun, Spell Breaker or Exo-Suit.", "**Put it down on Copper Cable** to charge it, then mine it. It keeps its charge."))
                out.accept(Emphasis.CHAT.of(line));
        }
    }

    // ---- on the ground ----

    static final class Battery extends Machines.Working {
        Battery(Properties p) { super(p); }
        @Override public void setPlacedBy(Level level, BlockPos at, BlockState state, LivingEntity by, ItemStack s) { if (level instanceof ServerLevel l) Works.of(l).pack(at, joules(s)); }
        @Override void work(BlockState s, ServerLevel l, BlockPos at) { work(l, at, Works.of(l), ManaField.of(l)); }
        /** Feeds machines on its cable that are running short. Takes in whatever a generator had to spare. */
        static void work(ServerLevel l, BlockPos at, Works works, ManaField field) {
            double have = works.pack(at), in = works.stored(at);
            if (in > .5 && have < FULL) {
                double want = Math.min(FULL, have + Math.min(in, CHARGE) * KEEPS), need = mana(want) - mana(have);
                double got = field.fromLand(l, at, need), now = joules(mana(have) + got);
                works.pack(at, now);
                works.charge(at, in - (now - have) / KEEPS);
                works.saw(at, (now - have) / KEEPS);
                if (now > have) l.sendParticles(ParticleTypes.GLOW, at.getX() + .5, at.getY() + 1, at.getZ() + .5, 1, .3, .1, .3, 0);
                return;
            }
            var to = new LinkedHashMap<BlockPos, Double>();
            for (var e : Grid.reach(l, at, CHARGE).entrySet()) {
                var state = l.getBlockState(e.getKey());
                if (!(state.getBlock() instanceof Battery) && works.stored(e.getKey()) < Works.demand(state)) to.put(e.getKey(), e.getValue());
            }
            double out = have < 1 || to.isEmpty() ? 0 : works.share(l, at, to, Math.min(Grid.FULL, have * KEEPS));
            works.saw(at, -out);
            if (out <= 0) return;
            double left = Math.max(0, have - out / KEEPS);
            works.pack(at, left);
            field.toLand(l, at, mana(have) - mana(left));
        }
        @Override protected void affectNeighborsAfterRemoval(BlockState s, ServerLevel l, BlockPos at, boolean moved) {
            if (!l.getBlockState(at).is(this)) popResource(l, at, joules(new ItemStack(Science.BATTERY_ITEM.get()), Works.of(l).pack(at)));
            super.affectNeighborsAfterRemoval(s, l, at, moved);
        }
        @Override String report(BlockState s, ServerLevel l, BlockPos at) {
            double n = Works.of(l).pack(at), w = Works.of(l).watts(at);
            return charge(n) + " full • **" + Math.round(n / 1000) + " of " + Math.round(FULL / 1000) + " kJ**, held by **" + Math.round(mana(n)) + " Mana** • "
                + (w > .5 ? "{+charging} with **" + Machines.watts(w) + "**" : w < -.5 ? "giving **" + Machines.watts(-w) + "**" : n >= FULL - 1 ? "{+full}. Mine it to take it along" : Works.of(l).stored(at) > 1 ? "{-the land has no Mana left}"
                : "waiting. Run **Copper Cable** to it from an **Arcana Generator**");
        }
    }
    /** Batteries on a line only get what the machines leave over. */
    static Map<BlockPos, Double> packs(ServerLevel l, Map<BlockPos, Double> to) {
        var out = new LinkedHashMap<BlockPos, Double>();
        for (var e : to.entrySet()) if (l.getBlockState(e.getKey()).getBlock() instanceof Battery) out.put(e.getKey(), e.getValue());
        return out;
    }

    // ---- the drill ----

    /** Joules to break a block, for each point of its hardness. */
    static final double BITE = 500;
    static final class Drill extends Item {
        Drill(Properties p) { super(p); }
        @Override public boolean mineBlock(ItemStack s, Level level, BlockState state, BlockPos at, LivingEntity by) {
            if (level instanceof ServerLevel l && by instanceof Player p) draw(l, p, Math.max(0, state.getDestroySpeed(l, at)) * BITE);
            return super.mineBlock(s, level, state, at, by);
        }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) {
            out.accept(Emphasis.CHAT.of("Digs **stone and earth** faster than Netherite, as deep as diamond can."));
            out.accept(Emphasis.CHAT.of("Runs on **Mana Batteries** you carry: about **210 stone** each. {-Without one it barely scratches.}"));
        }
    }
    static void dig(PlayerEvent.BreakSpeed e) {
        if (e.getEntity().getMainHandItem().getItem() instanceof Drill && carried(e.getEntity()) < e.getState().getDestroySpeed(e.getEntity().level(), e.getPosition().orElse(e.getEntity().blockPosition())) * BITE)
            e.setNewSpeed(Math.min(e.getNewSpeed(), .5f));
    }
}
