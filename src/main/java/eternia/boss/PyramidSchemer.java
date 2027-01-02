package eternia.boss;

import eternia.vfx.SpellFx;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import eternia.power.Vfx;

/** A pyramid in a pinstripe suit. What no other beast does: he recruits. Five small pyramids grow step by step, and whoever reaches the top pays him, so the biggest has to fall first. */
public final class PyramidSchemer extends Boss {
    private static final Move STOMP = new Move("stomp", 44), SPIN = new Move("spin", 56), COINS = new Move("coins", 44), PITCH = new Move("pitch", 340);
    private static final List<Move> MOVES = List.of(STOMP, SPIN, COINS, PITCH);
    /** How many he recruits, and how many may pay him. Ticks: until they stand, until the first one pays, from one to the next, and before the next pitch. */
    static final int RECRUITS = 5, MAY = 1, UP = 20, FIRST = 108, EVERY = 46, NEXT = 380;
    private static final int GOLD = 0xffcc40;

    private int clock, paid, cash = -1; private final Prop[] down = new Prop[RECRUITS]; private final int[] steps = new int[RECRUITS]; private Vec3 mid = Vec3.ZERO, from = Vec3.ZERO, land = Vec3.ZERO, heading = Vec3.ZERO; private double turn; private final Set<UUID> run = new HashSet<>();

    public PyramidSchemer(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double near() { return 3.8; }
    @Override protected double pace() { return .23; }
    /** For the launch test. */
    Prop recruit(int i) { return down[i]; }
    int steps(int i) { return steps[i]; }
    private int left() { int n = 0; for (Prop p : down) if (p != null) n++; return n; }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        if (tickCount > clock && dist < 15) return PITCH;
        if (up > 2.5) return dist < 16 ? COINS : null; if (dist > near() + 1.5) return dist < 16 ? random.nextInt(3) == 0 ? COINS : random.nextBoolean() ? SPIN : STOMP : null;
        return switch (random.nextInt(4)) { case 0 -> COINS; case 1 -> SPIN; default -> STOMP; };
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m == STOMP) stomp(w, k, t); else if (m == SPIN) spin(w, k, t); else if (m == COINS) {
            halt(); if (t != null) face(t.position(), 9);
            if (k >= 8 && k <= 32 && k % 6 == 2) { var all = foes(w, 20); Vec3 at = all.isEmpty() ? ahead(5) : all.get(k / 6 % all.size()).position(); if (k % 12 == 2) at = at.add(scatter(3.4)); playSound(SoundEvents.CHAIN_PLACE, 2, 1.5f); lob(w, new Vec3(at.x, floor(w, at), at.z), 2.2, 22, 1, ParticleTypes.WAX_ON, q -> { w.playSound(null, net.minecraft.core.BlockPos.containing(q), SoundEvents.ANVIL_LAND, getSoundSource(), 1, 1.5f); dust(w, q, 12, 1); }); }
        } else pitch(w, k);
    }
    private void stomp(ServerLevel w, int k, LivingEntity t) {
        if (k < 11) { halt(); if (t != null) face(t.position(), 14); return; }
        if (k == 11) { from = position(); land = landing(w, from, t == null ? ahead(4) : t.position(), 12); mark(w, land, 3.7, 17); playSound(SoundEvents.PISTON_EXTEND, 3, .5f); }
        if (k <= 28) { leap(from, land, (k - 11) / 17.0, 6); return; }
        halt(); if (k == 29) { playSound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 3, .6f); dust(w, position(), 40, 2.4); shake(w, 3, GOLD); strike(w, position(), 3.7, 1.6, 1); ring(position(), .46, 10, .9, ParticleTypes.CLOUD); }
    }
    /** Every tier turns its own way, and he comes straight through. Twice. */
    private void spin(ServerLevel w, int k, LivingEntity t) {
        int s = k <= 27 ? k : k - 24; if (s < 13) { halt(); if (t != null && s < 5) face(t.position(), 30); if (s == 5) { heading = look(); run.clear(); line(w, position().add(0, .2, 0), heading, 9, 8); playSound(SoundEvents.GRINDSTONE_USE, 3, .6f); } return; }
        if (s > 26 || cliff(w, position().add(heading.scale(2)))) { halt(); return; } rush(heading, .62); dust(w, position(), 8, 1.4); ram(w, run, 1.4, 1.2); if (k % 4 == 0) playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, .5f);
    }
    private Vec3 spot(ServerLevel w, int i) { double a = turn + 1.75 * i, r = 5.4 + .7 * (i * 2 % 3); Vec3 q = mid.add(Math.cos(a) * r, 0, Math.sin(a) * r); return new Vec3(q.x, floor(w, q), q.z); }
    private static int pays(int i) { return FIRST + EVERY * i; }
    private static int grown(int left) { return left <= 40 ? 4 : left <= 88 ? 3 : left <= 136 ? 2 : 1; }
    private void put(ServerLevel w, int i, int n) { if (down[i] != null) down[i].discard(); steps[i] = n; down[i] = prop(w, HighBosses.RECRUITS[n - 1], spot(w, i)); if (down[i] != null) down[i].glide(down[i].position(), (float) Math.toDegrees(turn + 1.75 * i) + 90); }
    private void pitch(ServerLevel w, int k) {
        halt(); if (k == 1) { gone(); mid = position(); turn = random.nextDouble() * Math.PI * 2; playSound(SoundEvents.VILLAGER_CELEBRATE, 3, .6f); for (int i = 0; i < RECRUITS; i++) mark(w, spot(w, i), 1.1, UP); }
        if (k < UP) return;
        if (cash >= 0) {
            gauge("He cashes in. Run!", 1, BossEvent.BossBarColor.RED); if (k < cash) return;
            cash = -1; playSound(SoundEvents.GENERIC_EXPLODE.value(), 3, .6f); w.sendParticles(ParticleTypes.WAX_ON, getX(), getY() + 1, getZ(), 120, 4, 1, 4, .2); dust(w, position(), 60, 4); shake(w, 3, GOLD); strike(w, position(), 8, 1.7, 1.2); begin(NONE); clock = tickCount + NEXT; return;
        }
        int next = RECRUITS - 1; for (int i = RECRUITS - 1; i >= 0; i--) {
            if (k > UP && down[i] == null) continue; int wait = pays(i) - k, n = grown(wait); next = i;
            if (k == UP || n != steps[i]) { put(w, i, n); dust(w, spot(w, i), 10 + 4 * n, .6); w.playSound(null, blockPosition(), SoundEvents.STONE_PLACE, getSoundSource(), 2, .6f + .2f * n); if (n == 4) mark(w, spot(w, i), 3, wait); }
            if (wait == 0) pay(w, i);
        }
        if (cash < 0 && now() == PITCH) gauge("Knock them over, biggest first! " + left() + " left", Math.max(0, pays(next) - k) / (double) EVERY, BossEvent.BossBarColor.YELLOW);
        if (k % 64 == 44) { playSound(SoundEvents.MACE_SMASH_GROUND, 2, .6f); ring(position(), .44, 12, .8, ParticleTypes.CLOUD); }
    }
    private void pay(ServerLevel w, int i) {
        Vec3 at = spot(w, i), d = position().add(0, 2.6, 0).subtract(at.add(0, 2, 0)); down[i].discard(); down[i] = null; paid++; heal(getMaxHealth() * .015f);
        SpellFx.spawn(w, at.add(0, 2, 0), SpellFx.BEAM, GOLD, .5f, 14, d.normalize(), (float) d.length(), Vfx.Theme.LIGHT); w.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 1, at.z, 5, 1, .5, 1, 0); playSound(SoundEvents.GENERIC_EXPLODE.value(), 2, 1); playSound(SoundEvents.PLAYER_LEVELUP, 2, .6f); strike(w, at, 3, 1.3, .9); over(w);
    }
    /** Once nobody is left below him. */
    private void over(ServerLevel w) {
        if (left() > 0) return;
        if (paid > MAY) { cash = ticksIn() + 26; mark(w, position(), 8, 26); playSound(SoundEvents.WARDEN_SONIC_CHARGE, 3, .8f); return; }
        gone(); playSound(SoundEvents.STONE_BREAK, 4, .5f); playSound(SoundEvents.VILLAGER_NO, 3, .5f); dust(w, position().add(0, 2, 0), 80, 2); w.sendParticles(ParticleTypes.WAX_ON, getX(), getY() + 3, getZ(), 60, 1.5, 1.5, 1.5, .2); clock = tickCount + NEXT; stun(128);
    }
    @Override protected void smashed(ServerLevel w, Prop p, LivingEntity by) {
        for (int i = 0; i < RECRUITS; i++) if (down[i] == p) { down[i] = null; if (now() != PITCH) return; Vec3 at = p.position(); dust(w, at, 30, 1); w.sendParticles(ParticleTypes.WAX_ON, at.x, at.y + 1, at.z, 20, .6, .6, .6, .1); w.playSound(null, p.blockPosition(), SoundEvents.STONE_BREAK, getSoundSource(), 3, .7f); w.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), getSoundSource(), 2, .8f + .2f * (RECRUITS - left())); over(w); return; }
    }
    private void gone() { for (int i = 0; i < RECRUITS; i++) { if (down[i] != null) down[i].discard(); down[i] = null; steps[i] = 0; } paid = 0; cash = -1; }
    @Override protected void always(ServerLevel w) { if (now() != PITCH && left() > 0) gone(); }
    @Override protected void ended(ServerLevel w, Move m) { if (m == PITCH) { clock = tickCount + NEXT; gone(); } }
    @Override protected void begun(ServerLevel w, LivingEntity by) { clock = tickCount + 140; }
    @Override protected void restart(ServerLevel w) { clock = 0; gone(); }
}
