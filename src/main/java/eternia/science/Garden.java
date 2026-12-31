package eternia.science;

import eternia.artisans.PlayerPoints;
import eternia.forging.Forging;
import eternia.life.Souls;
import eternia.progress.Might;
import eternia.text.Emphasis;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** The Garden Age: machines made with Nth Metal, the metal that drinks any energy, and the two fields that end magic. */
final class Garden {
    private Garden() {}

    /** Fields of one kind that stand right now, each with the tick until which it holds. */
    static final class Zone {
        static final double RANGE = 12;
        private final Map<ServerLevel, Map<BlockPos, Long>> up = new WeakHashMap<>();
        boolean over(LivingEntity e) {
            var all = e.level() instanceof ServerLevel l ? up.get(l) : null;
            if (all == null || all.isEmpty()) return false;
            all.values().removeIf(until -> until < e.level().getGameTime());
            var at = e.position().add(0, e.getBbHeight() / 2, 0);
            for (var q : all.keySet()) if (Vec3.atCenterOf(q).distanceToSqr(at) <= RANGE * RANGE) return true;
            return false;
        }
        void clear() { up.clear(); }
        /** Holds it for the next second and a half, and draws its edge. */
        void hold(ServerLevel l, BlockPos at, ParticleOptions edge) {
            up.computeIfAbsent(l, k -> new HashMap<>()).put(at.immutable(), l.getGameTime() + 30);
            var c = Vec3.atCenterOf(at);
            for (int i = 0; i < 28; i++) {
                double a = Math.PI * 2 * i / 28;
                l.sendParticles(edge, c.x + Math.cos(a) * RANGE, c.y + .4, c.z + Math.sin(a) * RANGE, 1, .1, .5, .1, 0);
            }
        }
        List<LivingEntity> inside(ServerLevel l, BlockPos at) {
            var c = Vec3.atCenterOf(at);
            return l.getEntitiesOfClass(LivingEntity.class, new AABB(at).inflate(RANGE), e -> e.isAlive() && e.position().add(0, e.getBbHeight() / 2, 0).distanceToSqr(c) <= RANGE * RANGE
                && !(e instanceof Player p && (p.isCreative() || p.isSpectator())));
        }
    }
    static final Zone NULLS = new Zone(), DECAYS = new Zone();
    private static boolean pay(Works works, BlockPos at, double watts) {
        works.saw(at, 0);
        if (works.stored(at) < watts * .9) return false;
        works.saw(at, watts);
        works.charge(at, Math.max(0, works.stored(at) - watts));
        return true;
    }

    /**
     * Nth Metal swallows heat, so no fire gets it soft. The plasma of a Fusion Reactor makes heat faster than it can
     * drink, and in there it joins with Star Metal without losing a third of it, as it does on an anvil.
     */
    static final class Forge extends Machines.Working {
        static final double WATTS = 20e3, JOULES = 600e3, DRINKS = 3;
        static final int REACH = 3, STAR = 3, MAKES = 3;
        Forge(Properties p) { super(p); }
        /** A Fusion Reactor within 3 blocks that burns by itself. */
        static BlockPos star(ServerLevel l, BlockPos at, Atom a) {
            for (var q : BlockPos.betweenClosed(at.offset(-REACH, -REACH, -REACH), at.offset(REACH, REACH, REACH)))
                if (eternia.world.Loaded.at(l, q) && l.getBlockState(q).is(Science.FUSION.get()) && a.core(q).temp >= Ring.Fusion.LIT) return q.immutable();
            return null;
        }
        private static boolean stock(Container in) { return in.countItem(Forging.HIIHIIROKANE.get()) > 0 && in.countItem(Forging.ORICHALCUM.get()) >= STAR; }
        @Override void work(BlockState s, ServerLevel l, BlockPos at) { run(l, at, Atom.of(l), Works.of(l)); }
        static void run(ServerLevel l, BlockPos at, Atom a, Works works) {
            works.saw(at, 0);
            if (!(l.getBlockEntity(at.above()) instanceof Container in) || !(l.getBlockEntity(at.below()) instanceof Container out) || !stock(in) || Works.space(out, Forging.AETHERIUM.get(), MAKES) < 0) return;
            var star = star(l, at, a);
            if (star == null) return;
            double used = Math.min(works.stored(at), WATTS), done = works.cut(at) + used;
            works.charge(at, works.stored(at) - used);
            works.saw(at, used);
            if (used > 0) {
                a.core(star).temp -= DRINKS * used / WATTS;   // million degrees: what the metal drinks
                a.setDirty();
                l.sendParticles(ParticleTypes.END_ROD, at.getX() + .5, at.getY() + .7, at.getZ() + .5, 6, .25, .2, .25, .02);
                l.sendParticles(ParticleTypes.FLAME, at.getX() + .5, at.getY() + .7, at.getZ() + .5, 3, .2, .1, .2, .01);
            }
            if (done >= JOULES) {
                done = 0;
                Works.take(in, Forging.HIIHIIROKANE.get(), 1); Works.take(in, Forging.ORICHALCUM.get(), STAR);
                in.setChanged();
                Works.put(out, Forging.AETHERIUM.get(), MAKES);
                l.playSound(null, at, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1, 1.4f);
                l.playSound(null, at, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1, 1.6f);
            }
            works.cut(at, done);
        }
        @Override String report(BlockState s, ServerLevel l, BlockPos at) {
            if (star(l, at, Atom.of(l)) == null) return "{-Not hot enough.} It needs a **Fusion Reactor that burns by itself** within **3 blocks**. A Smithing Table within **5 blocks** can already work **Aetherium and Nth Metal**.";
            if (!(l.getBlockEntity(at.above()) instanceof Container in)) return "Put a **dropper on top** with **Nth Metal** and **Star Metal Ingots**.";
            if (!(l.getBlockEntity(at.below()) instanceof Container)) return "Put a **barrel underneath**.";
            if (!stock(in)) return "It needs **1 Nth Metal** and **3 Star Metal Ingots** on top for **3 Aetherium**.";
            var works = Works.of(l);
            return works.watts(at) < 1 ? "{-No power.} Run **Copper Cable** to it: 20 kW." : "{+Making Aetherium}, **" + Math.round(100 * works.cut(at) / JOULES) + "%**, with **" + Machines.watts(works.watts(at)) + "** of 20.0 kW.";
        }
    }

    /**
     * Nth Metal turns whatever energy it meets into Tao. A fifth ends up as heat whatever one does, so two cores feeding
     * each other run down. The Tao only fills a soul up. How much it can hold has to grow in other ways.
     */
    static final class Core extends Machines.Working {
        static final double WATTS = 20e3, SHARE = .8, TAO = 8000, TANK = 200, RANGE = 8, MANA = 2000;
        static final int EACH = 5;
        Core(Properties p) { super(p); }
        @Override void work(BlockState s, ServerLevel l, BlockPos at) { run(l, at, Works.of(l), ManaField.of(l)); }
        /** One second. Returns the Tao it gave away. */
        static int run(ServerLevel l, BlockPos at, Works works, ManaField field) {
            double tank = works.cut(at), room = Math.max(0, (TANK - tank) * TAO / SHARE), used = Math.min(works.stored(at), Math.min(WATTS, room));
            works.charge(at, works.stored(at) - used);
            double mana = Math.min(Math.min(WATTS - used, room - used) / MANA, Computer.iron(at, field)), left = mana;   // what the cable does not bring, it drinks from charged iron
            for (var d : Direction.values()) if (left > 1e-6) left -= field.spend(l, at.relative(d), left);
            used += (mana - Math.max(0, left)) * MANA;
            works.saw(at, used);
            tank += used * SHARE / TAO;
            int gave = 0;
            var c = Vec3.atCenterOf(at);
            for (var p : l.players()) {
                if (p.isSpectator() || !p.isAlive() || p.position().distanceToSqr(c) > RANGE * RANGE || Jammer.bursts(p)) continue;
                var soul = Souls.of(p);
                int n = Math.min(Math.min(EACH, (int) tank), soul.capacity() - soul.current());
                if (n <= 0) continue;
                PlayerPoints.returnTao(p, n);
                tank -= n;
                gave += n;
                for (int i = 1; i < 8; i++) { var q = c.lerp(p.position().add(0, 1, 0), i / 8.0); l.sendParticles(ParticleTypes.END_ROD, q.x, q.y, q.z, 1, .05, .05, .05, .005); }
            }
            works.cut(at, tank);
            if (used > 0) l.sendParticles(ParticleTypes.GLOW, at.getX() + .5, at.getY() + .6, at.getZ() + .5, 4, .4, .4, .4, .01);
            return gave;
        }
        @Override String report(BlockState s, ServerLevel l, BlockPos at) {
            var works = Works.of(l);
            double tank = works.cut(at);
            return "Holds **" + Math.round(tank) + " of 200 Tao**. " + (works.watts(at) < 1 && tank < TANK - 1 ? "{-No energy.} It drinks **20 kW** from **Copper Cable**, or Mana from **charged iron** beside it."
                : "{+Stand within 8 blocks} and it fills your soul, **5 Tao a second**. It never raises your maximum.");
        }
    }

    /**
     * The field flips ten million times a second. Mana is heavy, so it only shivers in place, and Mana that can't move
     * does nothing. It has no pole that wins, so it takes no Mana, only a lot of power.
     */
    static final class Nullifier extends Machines.Working {
        static final double WATTS = 15e3;
        Nullifier(Properties p) { super(p); }
        @Override void work(BlockState s, ServerLevel l, BlockPos at) { run(l, at, Works.of(l)); }
        static boolean run(ServerLevel l, BlockPos at, Works works) {
            if (!pay(works, at, WATTS)) return false;
            NULLS.hold(l, at, ParticleTypes.ELECTRIC_SPARK);
            if (l.getGameTime() % 60 < 20) l.playSound(null, at, SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 1, 2);
            for (var e : NULLS.inside(l, at)) still(e);
            return true;
        }
        /** Good effects are magic at work in the body, and stop. A beacon's come back outside. */
        static void still(LivingEntity e) {
            for (var x : List.copyOf(e.getActiveEffects())) if (x.getEffect().value().isBeneficial() && !x.isInfiniteDuration()) e.removeEffect(x.getEffect());
        }
        /** A blow from a body whose magikas stand still is only as strong as its muscles and its weapon. */
        static void hurt(LivingIncomingDamageEvent e) {
            if (!e.getSource().is(DamageTypes.PLAYER_ATTACK) || !(e.getSource().getEntity() instanceof ServerPlayer p) || !NULLS.over(p)) return;
            double whole = p.getAttributeValue(Attributes.ATTACK_DAMAGE);
            if (whole > 0) e.setAmount((float) (e.getAmount() * Math.min(1, Might.blade(p) / whole)));
        }
        @Override String report(BlockState s, ServerLevel l, BlockPos at) {
            return Works.of(l).watts(at) > 1 ? "{+Magic is switched off} within **12 blocks**: no **Mana, Tao, good effects or trained strength**. **Fists, Stamina, machines and guns still work.**"
                : "{-Not enough power.} Run **Copper Cable** to it: 15 kW.";
        }
    }

    /** A south pole that never lets up strips the Mana from magikas, and they starve one after the other. */
    static final class Decayer extends Machines.Working {
        static final double WATTS = 8000;
        /** Share of a player's magikas that starves each second, and seconds until a creature's are all dead. */
        static final double STARVES = .005;
        static final int CREATURE = 60;
        static final String STARVED = "eterniaStarved";
        Decayer(Properties p) { super(p); }
        @Override void work(BlockState s, ServerLevel l, BlockPos at) { run(l, at, Works.of(l)); }
        static boolean run(ServerLevel l, BlockPos at, Works works) {
            if (!pay(works, at, WATTS)) return false;
            DECAYS.hold(l, at, ParticleTypes.ASH);
            if (l.getGameTime() % 40 < 20) l.playSound(null, at, SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 1, .5f);
            for (var e : DECAYS.inside(l, at)) starve(l, e);
            return true;
        }
        /** One second in it. Whether there was still something to lose. */
        static boolean starve(ServerLevel l, LivingEntity e) {
            l.sendParticles(ParticleTypes.ASH, e.getX(), e.getY() + e.getBbHeight() / 2, e.getZ(), 8, .3, .5, .3, 0);
            if (!(e instanceof ServerPlayer p)) {
                var d = e.getPersistentData();
                if (e instanceof Player || starved(e)) return false;
                d.putInt(STARVED, d.getIntOr(STARVED, 0) + 1);
                return true;
            }
            var j = PlayerPoints.journal(p);
            int lost = j.getIntOr("labMana", 0), now = PlayerPoints.manaMax(p), whole = now - Math.min(0, lost), left = now - (whole + 1) / 2;
            if (left <= 0) { Research.decayed(p); p.sendOverlayMessage(Emphasis.CHAT.of("**Half your magikas are dead.** The rest can live on what the land gives.")); return false; }
            double owed = j.getDoubleOr("labStarving", 0) + whole * STARVES;   // less than 1 a second for most people, so it adds up
            int n = Math.min((int) (owed + 1e-9), left);
            j.putDouble("labStarving", owed - n);
            j.putInt("labMana", lost - n);
            Research.decayed(p);
            PlayerPoints.save(p);
            p.sendOverlayMessage(Emphasis.CHAT.of("{-Your magikas are dying for good!} **" + (now - n) + "** max Mana left. **Get out, 12 blocks.**"));
            return true;
        }
        /** Whether nothing is left in this creature that could do magic. */
        static boolean starved(LivingEntity e) { return !(e instanceof Player) && e.getPersistentData().getIntOr(STARVED, 0) >= CREATURE; }
        @Override String report(BlockState s, ServerLevel l, BlockPos at) {
            return Works.of(l).watts(at) > 1 ? "{-Killing magikas for good} within **12 blocks**. Players lose max Mana, **down to half**. Creatures lose their magic after **1 minute**. A **Gene Lab** with an **Echo Shard** heals it."
                : "{-Not enough power.} Run **Copper Cable** to it: 8 kW.";
        }
    }

    /**
     * An Exo-Suit chest plate with a frame of Nth Metal. Charged, it pulls its wearer halfway into the Nth dimension,
     * where the wall and the blade are not.
     */
    static final class Phase extends Suit.Plate {
        static final double STEP = 20e3, SLIP = 10e3;
        static final int REST = 200;
        private static final Map<ServerPlayer, Long> SLIPPED = new WeakHashMap<>();
        Phase(Properties p) { super(p); }
        static boolean worn(Player p) { return p.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof Phase && Suit.full(p); }
        /** Through the wall in front. Returns what to say, or null when the way is the message. */
        static String step(ServerPlayer p) {
            var plate = p.getItemBySlot(EquipmentSlot.CHEST);
            if (p.getCooldowns().isOnCooldown(plate)) return "The **Phase Suit** is still coming back. Wait a moment.";
            if (Packs.carried(p) < STEP) return "{-Too little power.} A step takes **20 kJ** from a **Mana Battery** you carry.";
            if (eternia.forging.Metals.step(p, plate)) Packs.draw(p.level(), p, STEP);
            return null;
        }
        /** Every ten seconds one blow, shot or spell meets nobody. */
        static void hurt(LivingIncomingDamageEvent e) {
            if (!(e.getEntity() instanceof ServerPlayer p) || !worn(p) || e.getSource().getEntity() == null || e.getSource().getEntity() == p || e.getAmount() <= 0 || e.isCanceled()) return;
            var l = p.level();
            if (l.getGameTime() < SLIPPED.getOrDefault(p, 0L) || !Packs.draw(l, p, SLIP)) return;
            SLIPPED.put(p, l.getGameTime() + REST);
            e.setCanceled(true);
            l.sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX(), p.getY() + 1, p.getZ(), 40, .3, .6, .3, .08);
            l.playSound(null, p.blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 1, 1.5f);
            p.sendOverlayMessage(Emphasis.CHAT.of("{+It went straight through you.} Again in **10 seconds**."));
        }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) {
            for (String line : List.of("Wear it with the other **3 Exo-Suit pieces**. It does all their chest plate does, and:", "**Sneak and right-click a wall** with an empty hand to {+step through}, up to **6 blocks** thick (20 kJ).",
                "Every **10 seconds** one blow, shot or spell {+goes straight through you} (10 kJ).", "Runs on the **Mana Battery** you carry.")) out.accept(Emphasis.CHAT.of(line));
        }
    }
}
