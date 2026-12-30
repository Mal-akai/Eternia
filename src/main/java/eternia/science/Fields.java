package eternia.science;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** The Pacifying Field, which pins magikas the way a superconductor pins a magnet, and the Star Metal Foundry. */
final class Fields {
    private Fields() {}

    /**
     * Magikas are tiny magnets that swim through a body. A superconductor lets no field line move, so near one they stick
     * where they are, and body and magic do half of what they could. Machines have no magikas and don't notice.
     */
    static final class Pacifier extends Machines.Working {
        static final double RANGE = 12, COOLING = 8000, KEEPING = 1500, COLD = 240e3;
        Pacifier(Properties p) { super(p); }
        /** Fields that stand, and the tick until which each one holds. */
        private static final Map<ServerLevel, Map<BlockPos, Long>> UP = new WeakHashMap<>();
        static boolean in(Entity e) {
            if (!(e.level() instanceof ServerLevel l)) return false;
            var all = UP.get(l);
            if (all == null || all.isEmpty()) return false;
            all.values().removeIf(until -> until < l.getGameTime());
            var at = e.position().add(0, e.getBbHeight() / 2, 0);
            for (var q : all.keySet()) if (Vec3.atCenterOf(q).distanceToSqr(at) <= RANGE * RANGE) return true;
            return false;
        }
        @Override void work(BlockState s, ServerLevel l, BlockPos at) { run(l, at, Works.of(l)); }
        /** Cooling it down takes long. Keeping it cold takes little, for a current in a superconductor meets no resistance. Returns whether it stands. */
        static boolean run(ServerLevel l, BlockPos at, Works works) {
            double cold = works.cut(at);
            boolean was = cold >= COLD;
            double used = Math.min(works.stored(at), was ? KEEPING : COOLING);
            works.charge(at, works.stored(at) - used);
            works.saw(at, used);
            cold = Math.min(COLD, was ? used >= KEEPING * .9 ? cold : cold - COLD / 20 : cold + used - (used < 1 ? COLD / 60 : 0));   // it warms up when the power fails
            works.cut(at, Math.max(0, cold));
            if (cold < COLD) return false;
            if (!was) l.playSound(null, at, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.5f, .6f);
            UP.computeIfAbsent(l, k -> new HashMap<>()).put(at.immutable(), l.getGameTime() + 30);
            var c = Vec3.atCenterOf(at);
            for (int i = 0; i < 24; i++) {
                double a = Math.PI * 2 * i / 24;
                l.sendParticles(ParticleTypes.SNOWFLAKE, c.x + Math.cos(a) * RANGE, c.y + .3, c.z + Math.sin(a) * RANGE, 1, .1, .4, .1, 0);
            }
            for (var e : l.getEntitiesOfClass(LivingEntity.class, new AABB(at).inflate(RANGE), x -> x.position().distanceToSqr(c) <= RANGE * RANGE)) hush(e);
            return true;
        }
        /** Good effects run out twice as fast. */
        static void hush(LivingEntity e) {
            for (var x : java.util.List.copyOf(e.getActiveEffects())) {
                if (!x.getEffect().value().isBeneficial() || x.isInfiniteDuration() || x.getDuration() <= 40 || x.isAmbient()) continue;
                e.removeEffect(x.getEffect());
                e.addEffect(new MobEffectInstance(x.getEffect(), x.getDuration() - 20, x.getAmplifier(), x.isAmbient(), x.isVisible(), x.showIcon()));
            }
        }
        /** Whether a blow comes from muscle or magic, and not from a machine. */
        static boolean living(DamageSource s) {
            return s.is(DamageTypes.PLAYER_ATTACK) || s.is(DamageTypes.MOB_ATTACK) || s.is(DamageTypes.MOB_ATTACK_NO_AGGRO) || s.is(DamageTypes.STING) || s.is(DamageTypes.MAGIC)
                || s.is(DamageTypes.INDIRECT_MAGIC) || s.is(DamageTypes.SONIC_BOOM) || s.is(DamageTypes.DRAGON_BREATH);
        }
        static void hurt(LivingIncomingDamageEvent e) {
            var by = e.getSource().getEntity();
            if (living(e.getSource()) && by instanceof LivingEntity && !(by instanceof Worker) && (in(by) || in(e.getEntity()))) e.setAmount(e.getAmount() / 2);
        }
        @Override String report(BlockState s, ServerLevel l, BlockPos at) {
            var works = Works.of(l);
            double cold = works.cut(at) / COLD;
            return cold >= 1 ? "{+Superconducting.} Within **12 blocks**, blows and magic do **half damage** and good effects run out **twice as fast**. **Machines and guns don't care.**"
                : works.watts(at) < 1 ? "{-No power.} Run **Copper Cable** to it: 8 kW to cool down, then 1.5 kW." : "Cooling down, **" + Math.round(cold * 100) + "%**. It works once it is superconducting.";
        }
    }

    /**
     * Stars make gold and uranium by flooding iron with neutrons as they die. This does a little of it with a strong field
     * and Mana, so one pinch of stardust goes as far as two in a forge.
     */
    static final class Foundry extends Machines.Working {
        static final double WATTS = 8000, JOULES = 400e3, MANA = 8;
        Foundry(Properties p) { super(p); }
        private static boolean stock(Container in) { return in.countItem(eternia.forging.Forging.STARDUST.get()) > 0 && in.countItem(eternia.forging.Forging.MAGISTEEL.get()) > 0; }
        @Override void work(BlockState s, ServerLevel l, BlockPos at) { run(l, at, Works.of(l), ManaField.of(l)); }
        static void run(ServerLevel l, BlockPos at, Works works, ManaField field) {
            boolean ready = l.getBlockEntity(at.above()) instanceof Container in && l.getBlockEntity(at.below()) instanceof Container out && stock(in)
                && Works.space(out, eternia.forging.Forging.ORICHALCUM.get(), 1) >= 0 && Computer.iron(at, field) >= MANA;
            double used = ready ? Math.min(works.stored(at), WATTS) : 0, done = works.cut(at) + used;
            works.charge(at, works.stored(at) - used);
            works.saw(at, used);
            if (used > 0) l.sendParticles(ParticleTypes.END_ROD, at.getX() + .5, at.getY() + .6, at.getZ() + .5, 4, .3, .2, .3, .03);
            if (ready && done >= JOULES) {
                done = 0;
                var in = (Container) l.getBlockEntity(at.above());
                Works.take(in, eternia.forging.Forging.STARDUST.get(), 1); Works.take(in, eternia.forging.Forging.MAGISTEEL.get(), 1);
                in.setChanged();
                Works.put((Container) l.getBlockEntity(at.below()), eternia.forging.Forging.ORICHALCUM.get(), 1);
                double left = MANA;
                for (var d : Direction.values()) if (left > 1e-6) left -= field.spend(l, at.relative(d), left);
                l.playSound(null, at, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.5f, .6f);
            }
            works.cut(at, done);
        }
        @Override String report(BlockState s, ServerLevel l, BlockPos at) {
            if (!(l.getBlockEntity(at.above()) instanceof Container in)) return "Put a **dropper on top** with **Stardust** and **Mythril Ingots**.";
            if (!(l.getBlockEntity(at.below()) instanceof Container)) return "Put a **barrel underneath**.";
            if (!stock(in)) return "It needs **1 Stardust** and **1 Mythril Ingot** on top for each **Star Metal Ingot**.";
            double iron = Computer.iron(at, ManaField.of(l));
            if (iron < MANA) return "{-" + Math.round(iron) + " of 8 Mana.} Put **charged iron** beside it.";
            var works = Works.of(l);
            return works.watts(at) < 1 ? "{-No power.} Run **Copper Cable** to it." : "{+Making Star Metal}, **" + Math.round(100 * works.cut(at) / JOULES) + "%**, with **" + Machines.watts(works.watts(at)) + "** of 8.0 kW.";
        }
    }
}
