package eternia.boss;

import eternia.power.Element;
import eternia.vfx.SpellFx;
import java.util.ArrayList;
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

/** A dragon bound like a book. What no other beast does: she turns a page as high as a house over the whole field, and somebody has torn a hole in it. */
public final class PaigeTurner extends Boss {
    private static final Move BITE = new Move("bite", 24), PLANES = new Move("planes", 46), SNAP = new Move("snap", 46), READ = new Move("read", 232);
    private static final List<Move> MOVES = List.of(BITE, PLANES, SNAP, READ);
    /** Ticks: before the first page, how long each one stands there, how long it takes to cross, and before the next time. Blocks: how far from the middle it starts, how wide each strip of it is, and strips to either side of the hole. */
    static final int FIRST = 14, WARN = 28, CROSS = 24, NEXT = 380, STRIPS = 6; static final double FAR = 13, STRIP = 3;
    private static final int GOLD = 0xffdc78;

    private int clock, page = -1, hurt; private Vec3 from = Vec3.ZERO, land = Vec3.ZERO, way = Vec3.ZERO, side = Vec3.ZERO, mid = Vec3.ZERO; private double hole, front; private float aim;
    private final Set<UUID> met = new HashSet<>(); private final List<Prop> sheet = new ArrayList<>();

    public PaigeTurner(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double near() { return 3.6; }
    @Override protected double pace() { return .24; }
    private int pages() { return share() < .5f ? 4 : 3; }
    /** For the launch test: the spot nearest to this one where the page has its hole, or null while no page stands. */
    Vec3 gap(Vec3 at) { return sheet.isEmpty() ? null : at.add(side.scale(hole - at.subtract(mid).dot(side))); }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        if (tickCount > clock && dist < 15) return READ;
        if (dist > near() + 1.5 || up > 2.5) return dist < 15 ? random.nextBoolean() ? PLANES : SNAP : null;
        return switch (random.nextInt(5)) { case 0 -> PLANES; case 1, 2 -> SNAP; default -> BITE; };
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m == SNAP) { snap(w, k, t); return; }
        halt();
        if (m == BITE) { if (t != null && k < 10) face(t.position(), 12); if (k == 4) mark(w, ahead(3), 2.6, 8); if (k == 12) { playSound(SoundEvents.BOOK_PAGE_TURN, 3, .6f); playSound(SoundEvents.EVOKER_FANGS_ATTACK, 1.5f, .8f); sweep(w, 5.4, 55, 1.5, .8); } }
        else if (m == PLANES) planes(w, k, t);
        else read(w, k);
    }
    /** Paper planes, in five rows and then between them. */
    private void planes(ServerLevel w, int k, LivingEntity t) {
        if (k < 4 && t != null) face(t.position(), 40); if (k == 4) aim = getYRot();
        for (int v = 0; v < 2; v++) {
            int at = 4 + v * 18; for (int i = -2; i <= 2; i++) {
                if (k < at || k > at + 20) continue; Vec3 d = Vec3.directionFromRotation(0, aim + i * 26 + v * 13), o = position().add(0, .2, 0);
                if (k == at) line(w, o, d, 15, 13);
                if (k == at + 14) { if (i == 0) playSound(SoundEvents.BOOK_PAGE_TURN, 3, 1.3f); for (LivingEntity e : along(w, o, d, 15, .8)) hit(w, e, .9, .3); }
                if (k >= at + 13 && k <= at + 18) for (int n = 0; n < 3; n++) { Vec3 q = o.add(d.scale(2 + (k - at - 13) * 2.6 + n)); w.sendParticles(ParticleTypes.CLOUD, q.x, q.y + .9, q.z, 1, .05, .05, .05, 0); w.sendParticles(ParticleTypes.ENCHANT, q.x, q.y + 1, q.z, 3, .1, .1, .1, .1); }
            }
        }
    }
    /** She leaps, lands, and shuts. */
    private void snap(ServerLevel w, int k, LivingEntity t) {
        if (k < 10) { halt(); if (t != null) face(t.position(), 14); return; }
        if (k == 10) { from = position(); land = landing(w, from, t == null ? ahead(4) : t.position(), 10); mark(w, land, 3.2, 14); playSound(SoundEvents.ENDER_DRAGON_FLAP, 2, 1.2f); }
        if (k <= 24) { leap(from, land, (k - 10) / 14.0, 4); return; }
        halt(); if (k == 25) { playSound(SoundEvents.GENERIC_EXPLODE.value(), 1.4f, 1); shake(w, 2, 0xe8d8b0); strike(w, position(), 3.2, 1.4, .6); dust(w, position(), 30, 2); if (t != null) face(t.position(), 90); mark(w, ahead(3.4), 2.6, 11); }
        if (k == 36) { playSound(SoundEvents.CHISELED_BOOKSHELF_INSERT, 4, .5f); playSound(SoundEvents.WARDEN_ATTACK_IMPACT, 1.5f, 1.2f); strike(w, ahead(3.4), 2.6, 1.3, 1); }
    }
    private void read(ServerLevel w, int k) {
        if (k == 1) { page = -1; hurt = 0; drop(); playSound(SoundEvents.ENCHANTMENT_TABLE_USE, 3, .7f); }
        int each = WARN + CROSS, n = (k - FIRST) / each, s = (k - FIRST) % each; if (k < FIRST) return;
        gauge("Run through the hole in the page: " + Math.min(n + 1, pages()) + " of " + pages(), 1 - s / (double) each, BossEvent.BossBarColor.YELLOW);
        if (n >= pages()) { drop(); if (hurt == 0 && !foes(w, 20).isEmpty()) { playSound(SoundEvents.CHISELED_BOOKSHELF_BREAK, 3, .6f); stun(112); } else begin(NONE); clock = tickCount + NEXT; return; }
        if (n != page) turn(w, n);
        if (s <= WARN) { front = -FAR; if (s % 7 == 0) { edge(w, -1); edge(w, 1); } }
        else {
            front = -FAR + 2 * FAR * (s - WARN) / CROSS; if (s == WARN + 1) playSound(SoundEvents.BOOK_PAGE_TURN, 4, .5f);
            for (LivingEntity e : foes(w, 30)) {
                Vec3 d = e.position().subtract(mid); double a = d.dot(way) - front, b = d.dot(side); if (Math.abs(a) > .9 || Math.abs(b - hole) > STRIP * (STRIPS + .5) || Math.abs(d.y) > 4.5 || !met.add(e.getUUID())) continue;
                if (Math.abs(b - hole) < STRIP * .5 + .1) { w.playSound(null, e.blockPosition(), SoundEvents.PLAYER_LEVELUP, getSoundSource(), 1, 1.5f); continue; }
                if (harm(w, e, 1.3, Element.NONE)) { hurt++; shove(e, way.scale(1.1).add(0, .3, 0)); }
            }
        }
        place(w, Math.min(1, s / 10.0));
    }
    /** The next page: from another side, with the hole a few steps away from one of those who fight. */
    private void turn(ServerLevel w, int n) {
        page = n; met.clear(); drop(); mid = position(); double a = Math.toRadians(random.nextInt(360)); way = new Vec3(Math.cos(a), 0, Math.sin(a)); side = new Vec3(-way.z, 0, way.x);
        var all = foes(w, 18); double at = all.isEmpty() ? 0 : all.get(n % all.size()).position().subtract(mid).dot(side); double step = 3.2 + random.nextDouble() * 1.8; hole = Math.abs(at + step) > 9 || at - step > -9 && random.nextBoolean() ? at - step : at + step; front = -FAR;
        for (int i = -STRIPS; i <= STRIPS; i++) if (i != 0) { Prop p = prop(w, HighBosses.PAGE, mid); if (p == null) continue; p.setNoGravity(true); p.noPhysics = true; sheet.add(p); }
        place(w, 0); playSound(SoundEvents.BOOK_PAGE_TURN, 4, .8f);
    }
    private void edge(ServerLevel w, int s) { Vec3 q = mid.add(side.scale(hole + s * STRIP * .5)).add(way.scale(-FAR)); SpellFx.spawn(w, q.add(0, .25, 0), SpellFx.PATH, GOLD, .22f, 8, way, (float) (2 * FAR), Vfx.Theme.PHYSICAL); }
    private void place(ServerLevel w, double up) {
        float yaw = (float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90; int i = 0;
        for (int n = -STRIPS; n <= STRIPS; n++) { if (n == 0) continue; if (i >= sheet.size()) return; Prop p = sheet.get(i++); Vec3 q = mid.add(way.scale(front)).add(side.scale(hole + n * STRIP)); double y = Place.floor(w, q.add(0, 1, 0), 2, 5); p.glide(new Vec3(q.x, y - 4.4 * (1 - up), q.z), yaw); }
    }
    private void drop() { for (Prop p : sheet) p.discard(); sheet.clear(); }
    /** Paper this thick can't be cut. */
    @Override protected boolean touched(ServerLevel w, Prop prop, LivingEntity by) { w.playSound(null, prop.blockPosition(), SoundEvents.BOOK_PAGE_TURN, getSoundSource(), 1, 1); return true; }
    @Override protected void always(ServerLevel w) { if (!sheet.isEmpty() && now() != READ) drop(); }
    @Override protected void begun(ServerLevel w, LivingEntity by) { clock = tickCount + 120; }
    @Override protected void restart(ServerLevel w) { clock = 0; drop(); }
}
