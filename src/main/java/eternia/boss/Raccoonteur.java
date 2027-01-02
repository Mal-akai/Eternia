package eternia.boss;

import eternia.model.Pose;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A raccoon who runs a shell game. What no other beast does: he hides in one of three barrels, they change places, and
 * whoever kept an eye on the right one pulls him out by the tail.
 */
public final class Raccoonteur extends Boss {
    private static final Move STAB = new Move("stab", 26), SACK = new Move("sack", 36), THROW = new Move("throw", 28), VANISH = new Move("vanish", 20), POP = new Move("pop", 26), LAUGH = new Move("laugh", 36);
    private static final List<Move> MOVES = List.of(STAB, SACK, THROW, VANISH, POP, LAUGH);
    /** Ticks he shows himself first, ticks for one swap, ticks to choose a barrel, and ticks between two games. */
    static final int SHOW = 26, SWAP = 16, CHOOSE = 90, NEXT = 360;

    private final List<Prop> kegs = new ArrayList<>(); private final List<Vec3> spots = new ArrayList<>();
    private int game, clock, swaps, wrong, mine, a, b; private boolean moving;

    public Raccoonteur(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double range() { return 4; }
    @Override protected int rest() { return 13; }
    boolean hidden() { return state() == 1; }
    boolean choosing() { return hidden() && !moving; }
    /** The barrel he is in, and one he is not in. For the launch test. */
    Prop keg(boolean his) { return his ? kegs.get(mine) : kegs.get(mine == 0 ? 1 : 0); }
    @Override protected EntityDimensions getDefaultDimensions(net.minecraft.world.entity.Pose pose) { return state() == 1 ? EntityDimensions.scalable(.3f, .4f) : super.getDefaultDimensions(pose); }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) { return hidden() ? 0 : amount; }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        if (tickCount > game && dist < 12 && up < 3) return VANISH;
        if (dist > near() + 2) return random.nextInt(3) > 0 ? THROW : null;
        return switch (random.nextInt(6)) { case 0 -> THROW; case 1, 2 -> SACK; default -> STAB; };
    }
    @Override protected double pace() { return .25; }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt();
        if (m == STAB) { if (t != null && k != 11 && k != 18) face(t.position(), 9); if (k == 11 || k == 18) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.4f, 1.4f); sweep(w, 4, 45, .95, .25); } }
        else if (m == SACK) {
            if (t != null && k < 10) face(t.position(), 9);
            if (k == 7) mark(w, ahead(2.6), 2.8, 12);
            if (k == 19) { Vec3 at = ahead(2.6); strike(w, at, 2.8, 1.35, .6); dust(w, at, 40, 1.4); shake(w, 1, 0xffe0a0); playSound(SoundEvents.ARMOR_EQUIP_CHAIN.value(), 2, .6f); playSound(SoundEvents.GENERIC_EXPLODE.value(), .4f, 1.4f); }
        } else if (m == THROW) {
            if (t != null && k < 11) face(t.position(), 10);
            if (k == 5) for (int i = -1; i <= 1; i++) line(w, position().add(0, .8, 0), Vec3.directionFromRotation(0, getYRot() + i * 14), 18, 8);
            if (k == 14) { playSound(SoundEvents.TRIDENT_THROW.value(), 2, 1.4f); var cut = new HashSet<LivingEntity>(); for (int i = -1; i <= 1; i++) { Vec3 d = Vec3.directionFromRotation(0, getYRot() + i * 14); for (int j = 2; j < 36; j++) { Vec3 q = position().add(d.scale(j * .5)); w.sendParticles(ParticleTypes.CRIT, q.x, q.y + 1.2, q.z, 1, .03, .03, .03, 0); } for (LivingEntity e : along(w, position(), d, 18, .6)) if (cut.add(e)) hit(w, e, .9, .2); } }
        } else if (m == POP) { if (k == 1) mark(w, position(), 3.2, 9); if (k == 10) { strike(w, position(), 3.2, 1.3, .7); dust(w, position(), 30, 1.2); playSound(SoundEvents.FIREWORK_ROCKET_BLAST, 2, .8f); } }
        else if (m == VANISH) { if (k == 12) { w.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1.4, getZ(), 60, .7, 1, .7, .04); playSound(SoundEvents.FIREWORK_ROCKET_BLAST, 1.6f, 1.2f); } }
        else if (m == LAUGH && k % 8 == 2) playSound(SoundEvents.FOX_SCREECH, 1.6f, 1.3f);
    }
    @Override protected void ended(ServerLevel w, Move m) { if (m == VANISH) deal(w); else if (m == POP) { game = tickCount + NEXT; begin(LAUGH); } }

    // ---- the game
    private void deal(ServerLevel w) {
        clear(); spots.clear(); Vec3 at = position();
        double turn = random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < 3; i++) for (int j = 0; j < 12; j++) {
            double g = turn + i * Math.PI * 2 / 3 + j * .15, r = 3.4 - j * .12; Vec3 q = at.add(Math.cos(g) * r, 0, Math.sin(g) * r); q = new Vec3(q.x, floor(w, q), q.z);
            if (j == 11 || Math.abs(q.y - at.y) < 1.6 && w.noCollision(new net.minecraft.world.phys.AABB(q, q).inflate(.5, 0, .5).expandTowards(0, 1.3, 0).move(0, .05, 0))) { spots.add(j == 11 ? at.add(Math.cos(g) * 1.6, 0, Math.sin(g) * 1.6) : q); break; }
        }
        for (Vec3 q : spots) { Prop p = prop(w, HighBosses.BARREL, q); if (p != null) { kegs.add(p); w.sendParticles(ParticleTypes.POOF, q.x, q.y + .6, q.z, 10, .4, .4, .4, .02); } }
        if (kegs.size() < 3) { clear(); game = tickCount + 100; return; }
        mine = random.nextInt(3); state(1); moving = true; clock = 0; wrong = 0; swaps = share() < .5f ? 6 : 4; teleportTo(spots.get(mine).x, spots.get(mine).y, spots.get(mine).z); playSound(SoundEvents.BARREL_CLOSE, 2, .8f);
    }
    private void clear() { for (Prop p : kegs) p.discard(); kegs.clear(); }
    private void sparks(ServerLevel w, Prop p, int n) { w.sendParticles(ParticleTypes.WAX_ON, p.getX(), p.getY() + 1.5, p.getZ(), n, .3, .2, .3, 0); }
    @Override protected void fight(ServerLevel w, LivingEntity t) {
        if (!hidden()) { super.fight(w, t); return; }
        halt(); clock++; if (kegs.size() < 3) { out(w, false); return; }
        teleportTo(kegs.get(mine).getX(), kegs.get(mine).getY(), kegs.get(mine).getZ());
        if (!moving) { if (clock > CHOOSE) out(w, false); return; }
        if (clock <= SHOW) { if (clock % 2 == 0) sparks(w, kegs.get(mine), 5); return; }
        int k = (clock - SHOW - 1) % SWAP, n = (clock - SHOW - 1) / SWAP;
        if (n >= swaps) { for (int i = 0; i < 3; i++) set(kegs.get(i), spots.get(i)); moving = false; clock = 0; playSound(SoundEvents.NOTE_BLOCK_BELL.value(), 2, 1); return; }
        if (k == 0) { a = random.nextInt(3); b = (a + 1 + random.nextInt(2)) % 3; playSound(SoundEvents.BARREL_OPEN, 1.6f, 1.3f); }
        Vec3 p = spots.get(a), q = spots.get(b), mid = p.add(q).scale(.5), half = p.subtract(mid); double g = Math.PI * (k + 1) / SWAP, side = .45;
        Vec3 across = new Vec3(-half.z, 0, half.x).scale(side); Vec3 off = half.scale(Math.cos(g)).add(across.scale(Math.sin(g)));
        set(kegs.get(a), mid.add(off)); set(kegs.get(b), mid.subtract(off));
        if (k == SWAP - 1) { set(kegs.get(a), q); set(kegs.get(b), p); Prop one = kegs.get(a); kegs.set(a, kegs.get(b)); kegs.set(b, one); if (mine == a) mine = b; else if (mine == b) mine = a; }
    }
    /** Whatever stuns him in the middle of a game knocks him out of his barrel: hidden, nothing could hurt him. */
    @Override public void stun(int ticks) { if (hidden()) { clear(); moving = false; state(0); game = tickCount + NEXT; } super.stun(ticks); }
    private static void set(Prop p, Vec3 at) { p.setPos(at.x, at.y, at.z); p.needsSync = true; }
    /** Out he comes: pulled out, or at somebody's throat. */
    private void out(ServerLevel w, boolean caught) {
        clear(); moving = false; state(0); if (caught) { game = tickCount + NEXT; w.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, getX(), getY() + 1, getZ(), 30, .5, .8, .5, .2); stun(100); return; }
        LivingEntity t = getTarget(); if (t != null) for (int i = 0; i < 16; i++) { Vec3 q = t.position().add(scatter(2)); q = new Vec3(q.x, floor(w, q), q.z); if (Math.abs(q.y - t.getY()) < 2 && w.noCollision(this, getBoundingBox().move(q.subtract(position())).deflate(.1, 0, .1).move(0, .05, 0))) { teleportTo(q.x, q.y, q.z); break; } }
        begin(POP);
    }
    @Override protected void smashed(ServerLevel w, Prop p, LivingEntity by) {
        int i = kegs.indexOf(p); if (i < 0 || !hidden()) return;
        if (moving) { Prop fresh = prop(w, HighBosses.BARREL, p.position()); if (fresh == null) { out(w, false); return; } fresh.damageCooldownTime = 20; kegs.set(i, fresh); playSound(SoundEvents.VILLAGER_NO, 1.4f, 1.3f); return; }
        if (i == mine) { out(w, true); return; }
        Vec3 at = p.position(); w.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + .7, at.z, 3, .4, .3, .4, 0); playSound(SoundEvents.GENERIC_EXPLODE.value(), 1, 1.2f); strike(w, at, 2.6, 1.1, .6);
        if (++wrong > 1) { out(w, false); return; }
    }
    @Override protected void always(ServerLevel w) {
        if (getTarget() == null) { if (hidden()) { clear(); moving = false; state(0); game = tickCount + NEXT; } gauge(null, 0, null); return; }
        if (!hidden()) gauge(null, 0, null);
        else if (moving) gauge(clock <= SHOW ? "He is in the barrel that glitters. Watch it!" : "Keep your eye on his barrel", clock / (double) (SHOW + swaps * SWAP), BossEvent.BossBarColor.YELLOW);
        else gauge("Where is he? Smash his barrel! Wrong ones blow up", 1 - clock / (double) CHOOSE, BossEvent.BossBarColor.RED);
    }
    @Override protected void begun(ServerLevel w, LivingEntity by) { game = tickCount + 140; }
    @Override protected void restart(ServerLevel w) { clear(); moving = false; state(0); game = 0; }
    @Override protected void tickDeath() { clear(); if (!level().isClientSide()) state(0); super.tickDeath(); }
    @Override public void bend(Pose pose, float partial) { if (state() == 1) { int r = pose.bone("root"); if (r >= 0) pose.setScale(r, 0, 0, 0); } }
}
