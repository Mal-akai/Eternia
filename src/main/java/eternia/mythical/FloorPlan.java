package eternia.mythical;

import eternia.power.Element;
import eternia.power.Hit;
import eternia.vfx.SpellFx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import eternia.power.Vfx;

/** The Floor Plan, Moltilda's heart: for four seconds the floor around you is lava to everyone but you. Standing on a block or jumping keeps them safe, as with hers. */
final class FloorPlan {
    private FloorPlan() {}
    static final int LASTS = 80, WAIT = 1200; static final double REACH = 8;
    private static final float PULSE = 5;
    private record Plan(ServerPlayer by, ServerLevel in, Vec3 at, long start) { }
    private static final List<Plan> PLANS = new ArrayList<>();

    static void install() { NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post e) -> { if (e.getLevel() instanceof ServerLevel w && !PLANS.isEmpty()) tick(w); }); NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> PLANS.clear()); }
    static void draw(ServerPlayer p) {
        ServerLevel w = p.level(); PLANS.add(new Plan(p, w, p.position(), w.getGameTime()));
        SpellFx.spawn(w, p.position().add(0, .12, 0), SpellFx.MOLTEN, Moltilda.GLOW, (float) REACH, LASTS + 12, null, 0, Vfx.Theme.FIRE); SpellFx.spawn(w, p.position(), SpellFx.RING, Moltilda.BRIGHT, (float) REACH, 14, null, 0, Vfx.Theme.FIRE);
        w.playSound(null, p.blockPosition(), SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.PLAYERS, 1.6f, .7f);
    }
    /** The first burn comes half a second after it is drawn, so there is time to jump. */
    static void tick(ServerLevel w) {
        PLANS.removeIf(p -> p.in == w && w.getGameTime() - p.start > LASTS + 10 || p.by.isRemoved());
        for (Plan p : List.copyOf(PLANS)) if (p.in == w) pulse(p, w.getGameTime() - p.start);
    }
    /** For the launch test: burns as if the newest plan of this player were k ticks old. */
    static void pulse(ServerPlayer p, ServerLevel w, long k) { for (Plan q : List.copyOf(PLANS)) if (q.by == p && q.in == w) pulse(q, k); }
    private static void pulse(Plan plan, long k) {
        ServerLevel w = plan.in; ServerPlayer p = plan.by;
        if (k % 4 == 0) w.sendParticles(ParticleTypes.LAVA, plan.at.x, plan.at.y + .2, plan.at.z, 5, REACH * .45, .05, REACH * .45, 0);
        if (k < 10 || k % 10 != 0) return;
        for (LivingEntity f : w.getEntitiesOfClass(LivingEntity.class, new AABB(plan.at, plan.at).inflate(REACH, 3, REACH), f -> f != p && MythicalBeast.fair(f) && !f.isAlliedTo(p) && !(f instanceof net.minecraft.world.entity.TamableAnimal pet && pet.isOwnedBy(p)) && !(f instanceof Player o && !p.canHarmPlayer(o)))) {
            if (f.position().subtract(plan.at).horizontalDistance() > REACH || Moltilda.high(w, f)) continue;
            var burn = w.damageSources().indirectMagic(p, p); Hit.of(burn).element(Element.FIRE); f.hurtServer(w, burn, eternia.progress.Might.later(p, f, PULSE));
        }
    }
}
