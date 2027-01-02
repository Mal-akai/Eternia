package eternia.boss;

import eternia.power.Element;
import eternia.vfx.SpellFx;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import eternia.power.Vfx;

/** The king of the storm, the last name on the ladder. What no other beast does: he gives everybody a thundercloud of their own, and that cloud is the only thing that can light his rods. */
public final class RainSupreme extends Boss {
    private static final Move SCEPTRE = new Move("sceptre", 34), HAIL = new Move("hail", 50), VOLTS = new Move("volts", 72), REIGN = new Move("reign", 390);
    private static final List<Move> MOVES = List.of(SCEPTRE, HAIL, VOLTS, REIGN);
    /** Ticks: until the rods stand, from bolt to bolt, when a cloud stops, when its bolt falls, until his patience ends, and before the next time. */
    static final int UP = 20, EVERY = 54, STOPS = 32, FALLS = 50, LIMIT = 370, NEXT = 400;
    /** Blocks: from him to a rod, how wide a bolt is, and how far a cloud goes in a tick. */
    static final double WIDE = 6.5, BOLT = 2.4, DRIFT = .34;
    private static final int VOLT = 0x9fe8ff;

    private int clock, rods; private final Prop[] rod = new Prop[4]; private final boolean[] lit = new boolean[4]; private final Map<UUID, Vec3> clouds = new HashMap<>(); private Vec3 mid = Vec3.ZERO; private double turn;

    public RainSupreme(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double near() { return 4.2; }
    @Override protected double pace() { return .25; }
    /** For the launch test. */
    Prop rod(int i) { return rod[i]; }
    boolean lit(int i) { return lit[i]; }
    int rods() { return rods; }
    int burning() { int n = 0; for (boolean b : lit) if (b) n++; return n; }
    /** Whether the clouds have stopped and the bolts are on their way. */
    boolean falling() { int s = (ticksIn() - UP) % EVERY; return now() == REIGN && ticksIn() > UP && s >= STOPS && s < FALLS; }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        if (tickCount > clock && dist < 15) return REIGN;
        if (dist > near() + 1.5 || up > 2.5) return dist < 16 ? random.nextBoolean() ? HAIL : VOLTS : null;
        return switch (random.nextInt(5)) { case 0 -> HAIL; case 1 -> VOLTS; default -> SCEPTRE; };
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt();
        if (m == SCEPTRE) { if (t != null && k < 12) face(t.position(), 12); if (k == 4) mark(w, ahead(3.8), 3.3, 13); if (k == 17) { Vec3 at = ahead(3.8); bolt(w, at); playSound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 2, .8f); strike(w, at, 3.3, 1.7, 1); dust(w, at, 30, 1.6); shake(w, 2, VOLT); ring(at, .46, 9, .8, ParticleTypes.ELECTRIC_SPARK); } }
        else if (m == HAIL) {
            if (k == 6) playSound(SoundEvents.TRIDENT_THUNDER.value(), 2, 1.4f);
            if (k >= 10 && k <= 40 && k % 5 == 0) { var all = foes(w, 22); Vec3 at = all.isEmpty() ? ahead(5) : all.get(k / 5 % all.size()).position(); if (k % 10 == 0) at = at.add(scatter(4)); lob(w, new Vec3(at.x, floor(w, at), at.z), 2.1, 20, 1, ParticleTypes.SNOWFLAKE, q -> { w.sendParticles(ParticleTypes.ITEM_SNOWBALL, q.x, q.y + .3, q.z, 24, .8, .3, .8, .1); w.playSound(null, net.minecraft.core.BlockPos.containing(q), SoundEvents.GLASS_BREAK, getSoundSource(), 1.5f, .8f); }); }
        } else if (m == VOLTS) {
            // A cross of lightning, then the same cross turned between its own arms, and a third time once he is angry.
            if (k == 52 && share() > .5f) { begin(NONE); return; } int s = (k - 6) % 20, n = (k - 6) / 20; if (k < 6 || n > 2) return; if (k == 6 && t != null) face(t.position(), 90);
            for (int i = 0; i < 4; i++) {
                Vec3 d = Vec3.directionFromRotation(0, getYRot() + 90 * i + 45 * n); if (s == 0) line(w, position().add(0, .2, 0), d, 13, 14);
                if (s == 14) { SpellFx.spawn(w, position().add(0, .8, 0), SpellFx.BEAM, 0xffffff, .9f, 6, d, 13, Vfx.Theme.LIGHTNING); for (double x = 1; x < 13; x += .8) { Vec3 q = position().add(d.scale(x)); w.sendParticles(ParticleTypes.ELECTRIC_SPARK, q.x, q.y + .5, q.z, 3, .2, .4, .2, .1); } for (LivingEntity e : along(w, position(), d, 13, .9)) harm(w, e, 1.3, Element.LIGHTNING); }
            }
            if (s == 0) playSound(SoundEvents.BEACON_ACTIVATE, 2, 1.6f); if (s == 14) { playSound(SoundEvents.TRIDENT_THUNDER.value(), 2, 1.1f); shake(w, 1, VOLT); }
        } else reign(w, k);
    }
    private void bolt(ServerLevel w, Vec3 at) { Kettledrum.bolt(w, at); SpellFx.spawn(w, at.add(0, 14, 0), SpellFx.BEAM, VOLT, .45f, 7, new Vec3(0, -1, 0), 14, Vfx.Theme.LIGHTNING); w.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y + .5, at.z, 40, .8, .5, .8, .3); }
    private Vec3 stand(ServerLevel w, int i) { double a = turn + Math.PI * 2 / rods * i; Vec3 q = mid.add(Math.cos(a) * WIDE, 0, Math.sin(a) * WIDE); return new Vec3(q.x, floor(w, q), q.z); }
    private void put(ServerLevel w, int i, boolean on) { if (rod[i] != null) rod[i].discard(); lit[i] = on; rod[i] = prop(w, on ? HighBosses.ROD_LIT : HighBosses.ROD, stand(w, i)); if (rod[i] != null) rod[i].glide(rod[i].position(), 0); }
    private void reign(ServerLevel w, int k) {
        if (k == 1) { gone(); mid = position(); turn = random.nextDouble() * Math.PI * 2; rods = share() > .5f ? 3 : 4; playSound(SoundEvents.ENDER_DRAGON_GROWL, 3, .7f); for (int i = 0; i < rods; i++) mark(w, stand(w, i), 1, UP); }
        if (k == UP) for (int i = 0; i < rods; i++) { put(w, i, false); dust(w, stand(w, i), 16, .6); w.playSound(null, blockPosition(), SoundEvents.COPPER_PLACE, getSoundSource(), 3, .6f); } if (k < UP) return;
        int s = (k - UP) % EVERY; gauge("Lead your cloud to the rods: " + burning() + " of " + rods, 1 - (k - UP) / (double) (LIMIT - UP), BossEvent.BossBarColor.BLUE);
        var all = foes(w, 26); clouds.keySet().removeIf(id -> all.stream().noneMatch(e -> e.getUUID().equals(id)));
        for (LivingEntity e : all) {
            Vec3 at = clouds.computeIfAbsent(e.getUUID(), x -> e.position().add(position().subtract(e.position()).scale(.4)));
            if (s < STOPS) { Vec3 d = e.position().subtract(at).multiply(1, 0, 1); at = at.add(d.length() <= DRIFT ? d : d.normalize().scale(DRIFT)); at = new Vec3(at.x, floor(w, new Vec3(at.x, e.getY(), at.z)), at.z); clouds.put(e.getUUID(), at); }
            if (k % 2 == 0) { w.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + 4.6, at.z, 5, .6, .12, .6, 0); w.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 4.9, at.z, 3, .5, .1, .5, 0); w.sendParticles(s < STOPS ? ParticleTypes.FALLING_WATER : ParticleTypes.ELECTRIC_SPARK, at.x, at.y + 4.3, at.z, 4, .6, .1, .6, 0); }
            // Its shadow on the ground, because nobody looks up in a fight.
            if (s < STOPS && k % 6 == 0) SpellFx.spawn(w, at.add(0, .1, 0), SpellFx.RING, 0x6c8cd8, 1.3f, 9, null, 0, Vfx.Theme.WATER);
            if (s == STOPS) { mark(w, at, BOLT, FALLS - STOPS); w.playSound(null, e.blockPosition(), SoundEvents.CREEPER_PRIMED, getSoundSource(), 1.5f, .7f); }
            if (s == FALLS) strikes(w, at);
            if (now() != REIGN) return;
        }
        if (k % (2 * EVERY) == UP + 8 && k > UP + 20) { playSound(SoundEvents.MACE_SMASH_GROUND, 2, .6f); ring(position(), .42, 13, .8, ParticleTypes.ELECTRIC_SPARK); }
        if (k == LIMIT - 28) { mark(w, mid, 10, 28); playSound(SoundEvents.WARDEN_SONIC_CHARGE, 3, .6f); }
        if (k == LIMIT) { gone(); for (int i = 0; i < 6; i++) bolt(w, mid.add(Math.cos(i * 1.05) * 6, 0, Math.sin(i * 1.05) * 6)); shake(w, 4, VOLT); strike(w, mid, 10, 1.8, 1.2); heal(getMaxHealth() * .03f); begin(NONE); clock = tickCount + NEXT; }
    }
    private void strikes(ServerLevel w, Vec3 at) {
        bolt(w, at); for (LivingEntity q : foes(w, 30)) if (q.position().multiply(1, 0, 1).distanceTo(at.multiply(1, 0, 1)) < BOLT && Math.abs(q.getY() - at.y) < 5) harm(w, q, 1.5, Element.LIGHTNING);
        for (int i = 0; i < rods; i++) if (rod[i] != null && !lit[i] && stand(w, i).multiply(1, 0, 1).distanceTo(at.multiply(1, 0, 1)) < BOLT) { put(w, i, true); playSound(SoundEvents.BEACON_POWER_SELECT, 4, .7f + .2f * burning()); }
        if (rods == 0 || burning() < rods) return;
        for (int i = 0; i < rods; i++) { Vec3 a = stand(w, i).add(0, 3, 0), d = position().add(0, 4, 0).subtract(a); SpellFx.spawn(w, a, SpellFx.BEAM, VOLT, .7f, 18, d.normalize(), (float) d.length(), Vfx.Theme.LIGHTNING); }
        playSound(SoundEvents.LIGHTNING_BOLT_THUNDER, 4, .6f); playSound(SoundEvents.BEACON_DEACTIVATE, 4, .5f); w.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 3, getZ(), 150, 1.6, 2.4, 1.6, .5); shake(w, 4, VOLT); gone(); clock = tickCount + NEXT; stun(136);
    }
    /** The king of storms does not mind lightning. */
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) { return source.is(DamageTypeTags.IS_LIGHTNING) ? 0 : amount; }
    /** A rod is copper as thick as a leg. Only lightning does anything to it. */
    @Override protected boolean touched(ServerLevel w, Prop p, LivingEntity by) { w.playSound(null, p.blockPosition(), SoundEvents.COPPER_HIT, getSoundSource(), 2, .7f); return true; }
    private void gone() { for (int i = 0; i < 4; i++) { if (rod[i] != null) rod[i].discard(); rod[i] = null; lit[i] = false; } rods = 0; clouds.clear(); }
    @Override protected void always(ServerLevel w) { if (now() != REIGN && rod[0] != null) gone(); if (tickCount % 4 == 0 && !stunned()) { w.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 6.2, getZ(), 2, .4, .3, .4, .05); w.sendParticles(ParticleTypes.FALLING_WATER, getX(), getY() + .9, getZ(), 3, 1, .2, 1, 0); } }
    @Override protected void ended(ServerLevel w, Move m) { if (m == REIGN) { clock = tickCount + NEXT; gone(); } }
    @Override protected void begun(ServerLevel w, LivingEntity by) { clock = tickCount + 140; }
    @Override protected void restart(ServerLevel w) { clock = 0; gone(); }
}
