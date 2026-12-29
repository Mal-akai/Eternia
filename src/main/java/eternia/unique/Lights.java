package eternia.unique;

import eternia.power.Status;
import eternia.power.Vfx.Theme;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Red Light, Green Light: movement needs permission. The light is the same for everyone, the one who switched it on
 * too, and being pushed counts as moving.
 */
final class Lights {
    private Lights() {}
    static final String ID = "path_still_transcendent";
    static final double RADIUS = 14;
    /** Each light lasts two seconds, and red leaves this long to stop. */
    static final int PHASE = 40, GRACE = 10;
    private static final Map<UUID, Laws.Mark> TAGGED = new HashMap<>();
    private record Pose(ServerPlayer who, Vec3 at, long until) {}
    private static final Map<UUID, Pose> STATUES = new HashMap<>();
    private static final class Game {
        final ServerPlayer by; final ServerLevel level; final Vec3 at; final long from, until; int phase = -1;
        final Map<UUID, Vec3> stood = new HashMap<>(); final Set<UUID> caught = new HashSet<>();
        Game(ServerPlayer by, long from, long until) { this.by = by; level = by.level(); at = by.position(); this.from = from; this.until = until; }
    }
    private static final List<Game> GAMES = new ArrayList<>();
    private static final DustParticleOptions RED = new DustParticleOptions(0xff2a2a, 1.6f), GREEN = new DustParticleOptions(0x35e05a, 1.6f);

    static void skills(Map<String, Uniques.Skill> out) {
        out.put(ID + "_1", new Uniques.Skill(Theme.ICE, Lights::tag));
        out.put(ID + "_2", new Uniques.Skill(Theme.ICE, (p, power) -> { STATUES.put(p.getUUID(), new Pose(p, p.position(), Uniques.now(p.level()) + Uniques.ticks(8, power))); Uniques.say(p, "Don't move a muscle"); return true; }));
        out.put(ID + "_3", new Uniques.Skill(Theme.ICE, Lights::greenLight));
        out.put(ID + "_4", new Uniques.Skill(Theme.ICE, (p, power) -> caughtYou(p, power)));
        out.put(ID + "_5", new Uniques.Skill(Theme.ICE, (p, power) -> { GAMES.removeIf(g -> g.by == p); long now = Uniques.now(p.level()); GAMES.add(new Game(p, now, now + 8 * PHASE)); return true; }));
    }

    private static boolean tag(ServerPlayer p, double power) {
        var t = Laws.foe(p, 16);
        if (t == null) return Uniques.refuse(p, "Look at the one who's it");
        int ticks = Uniques.ticks(Uniques.boss(t) ? 2.5 : 7, power);
        TAGGED.put(t.getUUID(), new Laws.Mark(t, p, Uniques.now(p.level()) + ticks));
        Laws.hold(t, ticks);
        return true;
    }
    private static boolean greenLight(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(10, power);
        for (var e : Laws.company(p, RADIUS)) { Laws.unhold(e); Uniques.effect(e, MobEffects.SPEED, ticks, 2); Uniques.effect(e, MobEffects.HASTE, ticks, 1); }
        return true;
    }
    static boolean moving(LivingEntity e) {
        if (e.getDeltaMovement().horizontalDistanceSqr() > 1e-3) return true;
        return e instanceof ServerPlayer o ? o.getKnownMovement().horizontalDistanceSqr() > 1e-3 : e.position().subtract(e.xo, e.yo, e.zo).horizontalDistanceSqr() > 1e-3;
    }
    private static boolean caughtYou(ServerPlayer p, double power) {
        var foes = Laws.foes(p, RADIUS).stream().filter(Lights::moving).toList();
        if (foes.isEmpty()) return Uniques.refuse(p, "Nobody is moving. Well played");
        for (var t : foes) { Laws.hurt(p, t, 20); Laws.hold(t, Uniques.ticks(3, power)); Laws.puff(t, RED, 12); }
        return true;
    }

    static void tick() {
        for (var m : List.copyOf(TAGGED.values())) {
            if (m.over()) { TAGGED.remove(m.who().getUUID()); continue; }
            if (m.who().tickCount % 10 == 0) Laws.puff(m.who(), ParticleTypes.SNOWFLAKE, 4);
        }
        GAMES.removeIf(g -> g.by.isRemoved() || Uniques.now(g.level) >= g.until);
        for (var g : GAMES) play(g);
    }
    static boolean red(ServerPlayer p) { for (var g : GAMES) if (g.by == p) return g.phase % 2 == 1; return false; }
    private static void play(Game g) {
        long in = Uniques.now(g.level) - g.from;
        int phase = (int) (in / PHASE);
        boolean red = phase % 2 == 1;
        if (phase != g.phase) {
            g.phase = phase; g.stood.clear(); g.caught.clear();
            Laws.tell(g.level, g.at, RADIUS + 4, red ? "RED LIGHT! Don't move!" : "Green light! Go!");
            g.level.playSound(null, g.at.x, g.at.y, g.at.z, red ? SoundEvents.NOTE_BLOCK_BASS.value() : SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 2f, red ? 0.6f : 1.4f);
        }
        if (g.level.getGameTime() % 4 == 0) { Laws.ring(g.level, g.at, RADIUS, red ? RED : GREEN); Laws.floor(g.level, g.at, RADIUS, red ? RED : GREEN, 50); }
        if (!red || in % PHASE < GRACE) return;
        for (var e : Laws.around(g.level, g.at, RADIUS)) {
            var stood = g.stood.putIfAbsent(e.getUUID(), e.position());
            if (stood == null || g.caught.contains(e.getUUID()) || e.position().subtract(stood).horizontalDistanceSqr() < 0.04) continue;
            g.caught.add(e.getUUID());
            Laws.hold(e, 40);
            Laws.puff(e, RED, 16);
            if (e instanceof ServerPlayer o) Uniques.say(o, "You moved!");
            Laws.hurt(g.by, e, 10);
        }
    }
    static void tick(ServerPlayer p) {
        var s = STATUES.get(p.getUUID());
        if (s == null) return;
        if (Uniques.now(p.level()) >= s.until || p.position().distanceToSqr(s.at) > 0.04) { STATUES.remove(p.getUUID()); Uniques.say(p, "You are no statue any more"); return; }
        if (p.tickCount % 10 == 0) Laws.puff(p, ParticleTypes.WHITE_ASH, 6);
    }

    static void incoming(LivingIncomingDamageEvent e) {
        var who = e.getEntity(); var by = e.getSource().getEntity();
        if (by != null && by != who) STATUES.remove(by.getUUID());   // statues don't hit
        var s = STATUES.get(who.getUUID());
        if (s != null && Uniques.now(who.level()) < s.until && who.position().distanceToSqr(s.at) <= 0.04) { e.setCanceled(true); return; }
        if (by instanceof LivingEntity b && b != who && TAGGED.containsKey(b.getUUID())) { e.setCanceled(true); return; }
        if (e.getAmount() <= 0 || who.damageCooldownTime > 10 || by == null || by == who) return;
        if (TAGGED.remove(who.getUUID()) != null) { e.setAmount(e.getAmount() * 2); who.removeEffect(Status.PARALYSIS); Laws.puff(who, ParticleTypes.CRIT, 16); }
    }
    static void leave(ServerPlayer p) { STATUES.remove(p.getUUID()); GAMES.removeIf(g -> g.by == p); TAGGED.values().removeIf(m -> { if (m.by() != p) return false; m.who().removeEffect(Status.PARALYSIS); return true; }); }
    static void forgetAll() { STATUES.clear(); GAMES.clear(); TAGGED.clear(); }
}
