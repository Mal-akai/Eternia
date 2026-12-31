package eternia.science;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** The two machines of the Particle Age that are built out of rings of magnets: the Particle Smasher and the Fusion Reactor. */
final class Ring {
    private Ring() {}
    static final List<String> MOTES = List.of("fire", "water", "earth", "air", "ice", "lightning", "light", "darkness");
    static Item mote(String element) { return BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("eternia", element + "_mote")); }

    /** A piece of the ring: a pipe with nothing in it, not even air, inside its magnets. */
    static final class Pipe extends Grid.Cable {
        Pipe(Properties p) { super(p); }
        @Override boolean meets(BlockState by, Direction d) { return d.getAxis().isHorizontal() && (by.is(Science.PIPE.get()) || by.is(Science.SMASHER.get())); }
    }

    /**
     * Magnets keep a beam in its ring, and the bigger the ring, the faster the beam may be before it flies off. At 7.6 GeV
     * and up, a pinch of Mana Crystal breaks into the pure elements its arcana is made of.
     */
    static final class Smasher extends Machines.Working {
        static final double WATTS = 12e3, JOULES = 480e3, TESLA = 8, LEAST = 6;
        static final int MOST = 160;
        Smasher(Properties p) { super(p); }
        /** Blocks in the closed ring that starts and ends here, or 0 when it is open, forks or is not flat. */
        static int ring(ServerLevel l, BlockPos at) {
            Direction go = null;
            int sides = 0;
            for (var d : Direction.Plane.HORIZONTAL) if (pipe(l, at.relative(d))) { sides++; go = d; }
            if (sides != 2) return 0;
            var q = at.relative(go);
            for (int n = 2; n <= MOST; n++) {
                Direction next = null;
                int ways = 0;
                for (var d : Direction.Plane.HORIZONTAL) {
                    if (d == go.getOpposite()) continue;
                    var x = q.relative(d);
                    if (x.equals(at) || pipe(l, x)) { ways++; next = d; }
                }
                if (ways != 1) return 0;
                if (q.relative(next).equals(at)) return n;
                go = next;
                q = q.relative(go);
            }
            return 0;
        }
        private static boolean pipe(ServerLevel l, BlockPos q) { return eternia.world.Loaded.at(l, q) && l.getBlockState(q).is(Science.PIPE.get()); }
        /** Billions of electron volts: 0.3 times the field in tesla times the radius in metres. */
        static double energy(int blocks) { return .3 * TESLA * blocks / (2 * Math.PI); }
        /** Motes out of one pinch: more energy, more pieces. */
        static int pieces(double gev) { return gev < LEAST ? 0 : Math.min(4, 1 + (int) ((gev - LEAST) / 6)); }

        private static Item dust(Container in) {
            for (int i = 0; i < in.getContainerSize(); i++) {
                var s = in.getItem(i);
                if (!s.isEmpty() && BuiltInRegistries.ITEM.getKey(s.getItem()).getPath().endsWith("mana_crystal_dust")) return s.getItem();
            }
            return null;
        }
        /** The mote that lies in the dropper as a pattern, or a random one. */
        static Item pattern(Container in, net.minecraft.util.RandomSource r) {
            for (String e : MOTES) if (in.countItem(mote(e)) > 0) return mote(e);
            return mote(MOTES.get(r.nextInt(MOTES.size())));
        }
        @Override void work(BlockState s, ServerLevel l, BlockPos at) { run(l, at, Works.of(l)); }
        static void run(ServerLevel l, BlockPos at, Works works) {
            works.saw(at, 0);
            if (!(l.getBlockEntity(at.above()) instanceof Container in) || !(l.getBlockEntity(at.below()) instanceof Container out)) return;
            var dust = dust(in);
            int n = dust == null ? 0 : pieces(energy(ring(l, at)));
            if (n == 0 || Works.space(out, mote("fire"), n) < 0) return;
            double used = Math.min(works.stored(at), WATTS), done = works.cut(at) + used;
            works.charge(at, works.stored(at) - used);
            works.saw(at, used);
            if (used > 0) l.sendParticles(ParticleTypes.END_ROD, at.getX() + .5, at.getY() + .5, at.getZ() + .5, 3, .5, .1, .5, .02);
            if (done >= JOULES) {
                done -= JOULES;
                var what = pattern(in, l.getRandom());
                Works.take(in, dust, 1);
                in.setChanged();
                Works.put(out, what, n);
                l.sendParticles(ParticleTypes.FIREWORK, at.getX() + .5, at.getY() + .5, at.getZ() + .5, 40, .1, .1, .1, .2);
                l.playSound(null, at, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.BLOCKS, 1, 1.5f);
            }
            works.cut(at, done);
        }
        @Override String report(BlockState s, ServerLevel l, BlockPos at) {
            int n = ring(l, at);
            if (n == 0) return "{-The ring is not closed.} Lay **Beam Pipe** flat, out of one side and back into another, with **no forks**.";
            double gev = energy(n);
            String size = "**" + n + " blocks** round, **" + String.format(java.util.Locale.ROOT, "%.1f", gev) + " GeV**";
            if (gev < LEAST) return size + ". {-Too slow to break anything.} It needs **6 GeV**, a ring of **16 blocks**.";
            if (!(l.getBlockEntity(at.above()) instanceof Container in)) return size + ". Put a **dropper on top** with **Mana Crystal Dust**.";
            if (!(l.getBlockEntity(at.below()) instanceof Container)) return size + ". Put a **barrel underneath**.";
            if (dust(in) == null) return size + ". It needs **Mana Crystal Dust** on top. **Lay a mote beside it** to choose the element.";
            var works = Works.of(l);
            return size + ", **" + pieces(gev) + " motes** from each dust • " + (works.watts(at) < 1 ? "{-no power}: 12 kW" : "**" + Math.round(100 * works.cut(at) / JOULES) + "%**");
        }
    }

    /**
     * Hydrogen so hot that its nuclei stick together. Nothing can hold it but magnets. It takes a fission reactor to light
     * it. Then it heats itself, and when anything fails it is simply out: there is never more than a pinch of fuel inside.
     */
    static final class Fusion extends Machines.Working {
        /** Watts it can be heated with, watts of fusion at its best, the share that stays in the plasma, and the share of the rest that becomes electricity. */
        static final double HEATER = 100e3, BEST = 1.8e6, ALPHA = .2, SHARE = .33;
        /** Joules to warm the plasma by a million degrees, watts it loses for each million in the full field, and that field in bar magnets. */
        static final double WARMS = 20e3, LOSES = 2000, FIELD = 64;
        /** Seconds one cell of heavy hydrogen lasts at full power, and the heat from which it carries itself. */
        static final double CELL = 3600, LIT = 90;
        Fusion(Properties p) { super(p); }

        /** One second. Temperatures are in millions of degrees. Returns the electricity it gives. */
        static double burn(Atom.Core r, double field, double heater) {
            if (field < 8 || r.temp > 400) { r.temp = 0; r.power = 0; return 0; }   // the plasma touches the wall and is out
            double hot = Math.clamp((r.temp - 30) / 120, 0, 1);
            r.power = r.fuel <= 0 ? 0 : BEST * hot;
            r.fuel = Math.max(0, r.fuel - r.power / BEST);
            // The field holds the heat in with its square: half the magnets, a quarter of the grip.
            double grip = Math.min(1, field / FIELD), loss = LOSES * r.temp / (grip * grip);
            r.temp = Math.max(0, r.temp + (heater + r.power * ALPHA - loss) / WARMS);
            return r.power * (1 - ALPHA) * SHARE;
        }
        /** Strength of every running electromagnet that touches the core. */
        static double field(ServerLevel l, BlockPos at, Works works) {
            double n = 0;
            for (var q : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) if (l.getBlockState(q).is(Science.ELECTROMAGNET.get())) n += Grid.Electromagnet.strength(works.watts(q));
            return n;
        }
        @Override void work(BlockState s, ServerLevel l, BlockPos at) { run(l, at, Atom.of(l), Works.of(l)); }
        static void run(ServerLevel l, BlockPos at, Atom a, Works works) {
            var r = a.core(at);
            boolean was = r.temp >= LIT;
            if (r.fuel <= 0 && l.getBlockEntity(at.above()) instanceof Container in && in.countItem(Science.DEUTERIUM.get()) > 0) { Works.take(in, Science.DEUTERIUM.get(), 1); in.setChanged(); r.fuel = CELL; }
            double field = field(l, at, works), heater = field >= 8 && r.fuel > 0 && r.temp < 1.3 * LIT ? Math.min(works.stored(at), HEATER) : 0;
            works.charge(at, works.stored(at) - heater);
            double made = burn(r, field, heater);
            a.setDirty();
            double used = 0;
            if (made > 100) {
                var to = Grid.reach(l, at, made);
                var packs = Packs.packs(l, to);
                to.keySet().removeAll(packs.keySet());
                used = works.share(l, at, to, made);
                used += works.share(l, at, packs, made - used);
            }
            works.saw(at, used);
            if (r.temp > 5) l.sendParticles(r.temp >= LIT ? ParticleTypes.END_ROD : ParticleTypes.ELECTRIC_SPARK, at.getX() + .5, at.getY() + .5, at.getZ() + .5, 6, .6, .3, .6, .04);
            if (!was && r.temp >= LIT) l.playSound(null, at, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 3, .7f);
            if (was && r.temp <= 0) l.playSound(null, at, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 3, .7f);
        }
        @Override protected void affectNeighborsAfterRemoval(BlockState s, ServerLevel l, BlockPos at, boolean moved) {
            super.affectNeighborsAfterRemoval(s, l, at, moved);
            if (!l.getBlockState(at).is(this)) Atom.of(l).forget(at);
        }
        @Override String report(BlockState s, ServerLevel l, BlockPos at) {
            var works = Works.of(l);
            var r = Atom.of(l).core(at);
            double field = field(l, at, works);
            if (field < 8) return "{-Nothing holds the plasma.} Put running **Electromagnets** round it, touching it. All together they need the strength of **64 Bar Magnets**, and this is **" + Math.round(field) + "**.";
            if (r.fuel <= 0) return "{-No fuel.} Put a **dropper on top** with **Heavy Hydrogen**, which an Arcane Refinery makes from ice.";
            String hot = "**" + Math.round(r.temp) + " million °C** • field **" + Math.round(field) + " of 64**";
            return r.temp >= LIT ? "{+It burns by itself.} " + hot + " • giving **" + Machines.watts(works.watts(at)) + "** of **" + Machines.watts(r.power * (1 - ALPHA) * SHARE) + "** • fuel **" + Math.round(100 * r.fuel / CELL) + "%**"
                : hot + ". It lights at **90 million** and needs **100 kW** until then" + (works.stored(at) < HEATER / 4 ? " • {-too little power}: an Atomic Reactor can give it" : "") + (field < 56 ? " • {-the field is too weak to light it}" : "");
        }
    }
}
