package eternia.science;

import java.util.ArrayList;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Iron Wards: soft iron draws the Mana of a spell into itself, until it is full. */
final class Wards {
    private Wards() {}
    /** Mana in one point of magic damage, and how far in front of its target a ward works. */
    static final double MANA = 2, REACH = 3;

    static void hurt(LivingIncomingDamageEvent e) {
        var source = e.getSource();
        if (!(e.getEntity().level() instanceof ServerLevel l) || e.getAmount() <= 0) return;
        if (!source.is(DamageTypes.MAGIC) && !source.is(DamageTypes.INDIRECT_MAGIC)) return;
        var by = source.getDirectEntity() != null ? source.getDirectEntity() : source.getEntity();
        if (by == null || by == e.getEntity()) return;   // poison and the like come from inside
        if (e.getEntity() instanceof ServerPlayer p && !eternia.dev.Mock.is(p)) Research.quest(p, "f2");
        // A blast lands on its target, so then the direction is that of whoever cast it.
        var from = by.distanceToSqr(e.getEntity()) < 4 && source.getEntity() != null ? source.getEntity() : by;
        double took = soak(l, e.getEntity(), from.getEyePosition(), e.getAmount()), left = e.getAmount() - took;
        if (took <= 0) return;
        if (left <= .01) e.setCanceled(true); else e.setAmount((float) left);
    }

    /** Damage taken away by the wards that stand between this creature and where the spell comes from. */
    static double soak(ServerLevel l, LivingEntity hurt, Vec3 from, double damage) {
        var body = hurt.position().add(0, hurt.getBbHeight() / 2, 0);
        var way = from.subtract(body);
        double far = way.length();
        if (far < 1) return 0;
        var on = new ArrayList<BlockPos>();
        for (var q : BlockPos.betweenClosed(BlockPos.containing(body).offset(-3, -3, -3), BlockPos.containing(body).offset(3, 3, 3))) {
            if (!l.getBlockState(q).is(Science.WARD.get())) continue;
            var to = Vec3.atCenterOf(q).subtract(body);
            double d = to.length();
            if (d < REACH + .5 && d < far && to.dot(way) > .6 * d * far) on.add(q.immutable());
        }
        on.sort(Comparator.comparingDouble(q -> Vec3.atCenterOf(q).distanceToSqr(body)));
        double mana = damage * MANA, start = mana;
        var field = ManaField.of(l);
        for (var q : on) {
            double took = field.soak(l, q, mana);
            if (took <= 0) continue;
            mana -= took;
            l.sendParticles(ParticleTypes.GLOW, q.getX() + .5, q.getY() + .5, q.getZ() + .5, 10, .45, .45, .45, 0);
            l.playSound(null, q, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1, .7f);
            if (mana <= 0) break;
        }
        return (start - mana) / MANA;
    }
}
