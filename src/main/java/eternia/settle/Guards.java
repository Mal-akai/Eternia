package eternia.settle;

import eternia.world.Loaded;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What protects a settlement by itself. The Arc Tower strikes monsters down, the Ward Stone wears them out and keeps buildings near it whole. */
final class Guards {
    private Guards() {}
    /** How far each reaches, in blocks, and what it takes from the store for one second of work. */
    static final int ARC = 28, WARD = 22;
    static final double METAL = .1, FOOD = .1, BOLT = 7, BURN = 1.5;

    static void second(ServerLevel l, Settlement s) {
        for (var x : s.sites) if (x.works() && (x.plan.equals("ward") || x.plan.equals("arc") && (l.getGameTime() / 20 + x.id) % 2 == 0) && Loaded.column(l, x.at) && Perils.staffed(s, x)) work(l, s, x);
    }
    static void work(ServerLevel l, Settlement s, Settlement.Site x) {
        boolean arc = x.plan.equals("arc"); var top = top(s, x); int reach = arc ? ARC : WARD;
        var foes = l.getEntitiesOfClass(LivingEntity.class, new AABB(x.at).inflate(reach, 20, reach), e -> foe(e) && e.blockPosition().closerThan(x.at, reach + 6));
        var cost = arc ? Stuff.METAL : Stuff.FOOD; if (foes.isEmpty() || s.has(cost) < 1) return;
        s.add(cost, -(arc ? METAL * 2 : FOOD));
        if (arc) { eternia.science.Science.arc(l, top, foes.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(top))).get(), BOLT, 4, Guards::foe); return; }
        hum(l, s, x);
        for (var e : foes) { e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1, true, false)); e.hurtServer(l, l.damageSources().magic(), (float) BURN); l.sendParticles(ParticleTypes.WITCH, e.getX(), e.getY() + 1, e.getZ(), 5, .3, .5, .3, 0); }
    }
    /** Monsters, but not the great ones: a boss is a player's work. */
    static boolean foe(LivingEntity e) { return e instanceof Enemy && e.isAlive() && !e.isInvulnerable() && (e.getMaxHealth() <= 100 || e.entityTags().contains(Perils.RAIDER)); }
    static Vec3 top(Settlement s, Settlement.Site x) { var p = s.plan(x); return Vec3.atCenterOf(x.world(new BlockPos(0, p.high().getY(), p.low().getZ() / 2))).add(0, .8, 0); }
    /** Shows that a building is doing its work. */
    static void hum(ServerLevel l, Settlement s, Settlement.Site x) {
        var t = top(s, x); boolean magic = Rules.KINDS.get(x.plan).way().equals("magic");
        l.sendParticles(magic ? ParticleTypes.ENCHANT : ParticleTypes.ELECTRIC_SPARK, t.x, t.y, t.z, 24, 1.2, 1, 1.2, magic ? .6 : .2);
        if (magic) for (int i = 0; i < 24; i++) { double a = i * Math.PI / 12; l.sendParticles(ParticleTypes.END_ROD, x.at.getX() + .5 + Math.cos(a) * 6, x.at.getY() + 1.4, x.at.getZ() + .5 + Math.sin(a) * 6, 1, 0, 0, 0, 0); }
        l.playSound(null, x.at, magic ? SoundEvents.AMETHYST_BLOCK_RESONATE : SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 1.5f, magic ? .8f : 1.4f);
    }
}
