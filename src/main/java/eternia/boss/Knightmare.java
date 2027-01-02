package eternia.boss;

import eternia.power.Element;
import java.util.HashSet;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The knight of a chess set nobody put away. What no other beast does: he lays a board over the whole field, and every time
 * he stamps, one colour of it goes off. Whoever reads five calls in a row, each quicker than the last, has beaten him at it.
 */
public final class Knightmare extends Boss {
    private static final Move PAWNS = new Move("pawns", 26), GALLOP = new Move("gallop", 36), FILES = new Move("files", 48), BOARD = new Move("board", 160);
    private static final List<Move> MOVES = List.of(PAWNS, GALLOP, FILES, BOARD);
    /** The ticks at which a colour goes off, how wide a square is, how far round somebody squares are shown, and ticks between two boards. */
    static final int[] BEATS = {50, 80, 106, 128, 148}; static final int SQUARE = 3, SHOWN = 8, NEXT = 320;

    private int clock, colour; private boolean hurt, seen; private Vec3 from = Vec3.ZERO, corner = Vec3.ZERO, land = Vec3.ZERO;

    public Knightmare(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double near() { return 3.6; }
    @Override protected double pace() { return .19; }

    private static int file(double v) { return Mth.floor(v / SQUARE); }
    /** Whether the square under this point is of the colour that goes off next. */
    boolean bad(Vec3 at) { return now() == BOARD && Math.floorMod(file(at.x) + file(at.z), 2) == colour; }
    /** The middle of the square beside this one, which is always of the other colour. */
    static Vec3 beside(Vec3 at) { return new Vec3((file(at.x) + 1.5) * SQUARE, at.y, (file(at.z) + .5) * SQUARE); }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        if (tickCount > clock && dist < 18) return BOARD;
        if (up > 3 || dist > 8) return random.nextInt(4) == 0 ? FILES : GALLOP;
        return switch (random.nextInt(7)) { case 0, 1 -> FILES; case 2, 3 -> GALLOP; default -> dist < near() + 1.5 ? PAWNS : null; };
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != GALLOP) halt();
        if (m == PAWNS) { if (t != null && k != 11 && k != 19) face(t.position(), 9); if (k == 11 || k == 19) { playSound(SoundEvents.ANVIL_LAND, .9f, 1.5f); dust(w, ahead(3), 16, 1); sweep(w, 5, 50, .85, .4); } }
        else if (m == GALLOP) gallop(w, k, t);
        else if (m == FILES) {
            // First the way a rook goes, then the way a bishop does.
            for (int i = 0; i < 2; i++) {
                int at = 16 + i * 16; double turn = i * 45;
                if (k == at - 14) { playSound(SoundEvents.NOTE_BLOCK_BELL.value(), 2, i == 0 ? .7f : 1); for (int j = 0; j < 4; j++) line(w, position(), Vec3.directionFromRotation(0, (float) (turn + j * 90)), 18, 14); }
                if (k == at) { var cut = new HashSet<LivingEntity>(); playSound(SoundEvents.GENERIC_EXPLODE.value(), .8f, 1.3f); shake(w, 1, 0xffd080);
                    for (int j = 0; j < 4; j++) { Vec3 d = Vec3.directionFromRotation(0, (float) (turn + j * 90)); for (int n = 3; n < 18; n++) { Vec3 q = position().add(d.scale(n)); w.sendParticles(ParticleTypes.FLAME, q.x, q.y + .4, q.z, 5, .25, .2, .25, .03); } for (LivingEntity e : along(w, position(), d, 18, .9)) if (cut.add(e)) hit(w, e, 1.15, .4); } }
            }
        } else board(w, k);
    }
    /** Two squares along and one across, as a knight goes: the second jump is the one that hurts more. */
    private void gallop(ServerLevel w, int k, LivingEntity t) {
        if (k == 1) {
            from = position(); Vec3 to = t == null ? from : t.position(), d = to.subtract(from); boolean along = Math.abs(d.x) > Math.abs(d.z); if (d.horizontalDistance() > 18) { d = d.multiply(1, 0, 1).normalize().scale(18); to = from.add(d); }
            corner = landing(w, from, along ? new Vec3(to.x, from.y, from.z) : new Vec3(from.x, from.y, to.z), 18); mark(w, corner, 2.8, 13);
        }
        if (k < 7) { halt(); face(corner, 14); return; }
        if (k <= 14) { leap(from, corner, (k - 6) / 8.0, 3); if (k == 14) stamp(w, corner, 2.8, .9); return; }
        if (k == 15) { from = position(); land = landing(w, from, t == null ? from : t.position(), 12); mark(w, land, 3.4, 11); }
        if (k < 19) { halt(); face(land, 20); return; }
        if (k <= 26) { leap(from, land, (k - 18) / 8.0, 4); if (k == 26) { stamp(w, land, 3.4, 1.3); ring(land, .45, 10, .7, ParticleTypes.FLAME); } return; }
        halt();
    }
    private void stamp(ServerLevel w, Vec3 at, double r, double times) { strike(w, at, r, times, .7); dust(w, at, 50, r * .5); shake(w, 1, 0xffe0b0); playSound(SoundEvents.ANVIL_LAND, 1.4f, .6f); playSound(SoundEvents.GENERIC_EXPLODE.value(), .6f, .8f); }

    private void board(ServerLevel w, int k) {
        if (k == 1) { hurt = seen = false; playSound(SoundEvents.BELL_BLOCK, 3, .5f); }
        for (int i = 0; i < BEATS.length; i++) {
            int start = i == 0 ? 20 : BEATS[i - 1] + 2;
            if (k == start) call(w, BEATS[i] - start);
            if (k == BEATS[i]) go(w, i);
        }
        if (k == BEATS[BEATS.length - 1] + 2 && seen && !hurt) { clock = tickCount + NEXT; playSound(SoundEvents.ANVIL_BREAK, 2, .7f); stun(110); }
    }
    /** Picks a colour and shows its squares round everybody who is in the game. */
    private void call(ServerLevel w, int lead) {
        colour = random.nextInt(2); playSound(SoundEvents.NOTE_BLOCK_BELL.value(), 3, colour == 0 ? .8f : 1.3f); var shown = new HashSet<Long>();
        for (LivingEntity e : foes(w, 34)) for (int x = file(e.getX() - SHOWN); x <= file(e.getX() + SHOWN); x++) for (int z = file(e.getZ() - SHOWN); z <= file(e.getZ() + SHOWN); z++)
            if (Math.floorMod(x + z, 2) == colour && shown.add(((long) x << 32) ^ (z & 0xffffffffL))) { Vec3 q = new Vec3((x + .5) * SQUARE, e.getY(), (z + .5) * SQUARE); mark(w, new Vec3(q.x, floor(w, q), q.z), 1.4, lead); }
    }
    private void go(ServerLevel w, int i) {
        playSound(SoundEvents.GENERIC_EXPLODE.value(), 1, 1.1f + i * .1f); shake(w, 1, 0xffc070); var shown = new HashSet<Long>();
        for (LivingEntity e : foes(w, 34)) {
            seen = true;
            for (int x = file(e.getX() - SHOWN); x <= file(e.getX() + SHOWN); x++) for (int z = file(e.getZ() - SHOWN); z <= file(e.getZ() + SHOWN); z++)
                if (Math.floorMod(x + z, 2) == colour && shown.add(((long) x << 32) ^ (z & 0xffffffffL))) { Vec3 q = new Vec3((x + .5) * SQUARE, e.getY(), (z + .5) * SQUARE); w.sendParticles(ParticleTypes.FLAME, q.x, floor(w, q) + .3, q.z, 8, .7, .3, .7, .05); }
            if (bad(e.position()) && harm(w, e, 1.25, Element.FIRE)) hurt = true;
        }
    }
    @Override protected void ended(ServerLevel w, Move m) { if (m == BOARD) clock = tickCount + NEXT; }
    @Override protected void always(ServerLevel w) {
        if (now() != BOARD) { gauge(null, 0, null); return; }
        int k = ticksIn(), from = 20; for (int b : BEATS) { if (k <= b) { gauge("Stand on a square without a circle!", 1 - Mth.clamp((k - from) / (double) (b - from), 0, 1), BossEvent.BossBarColor.YELLOW); return; } from = b; }
    }
    @Override protected void begun(ServerLevel w, LivingEntity by) { clock = tickCount + 120; }
    @Override protected void restart(ServerLevel w) { clock = 0; }
    @Override protected void arriving(ServerLevel w, int k) { if (k == 1) mark(w, position(), 3, 18); if (k == 18) { dust(w, position(), 80, 2); playSound(SoundEvents.ANVIL_LAND, 3, .4f); playSound(SoundEvents.GENERIC_EXPLODE.value(), 1, .6f); } }
}
