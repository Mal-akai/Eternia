package eternia.boss;

import eternia.power.Element;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The Final Exam. What no other boss does: he marks you. Each of his four plates breaks to another move of the combat system, and to nothing else. Tests all of it. */
public final class Terry extends Boss {
    private static final Move CLAW = new Move("claw", 32), BITE = new Move("bite", 30), TAIL = new Move("tail", 38), QUAKE = new Move("quake", 42), BREATH = new Move("breath", 52), ROAR = new Move("roar", 44), CHARGE = new Move("charge", 64);
    private static final List<Move> MOVES = List.of(CLAW, BITE, TAIL, QUAKE, BREATH, ROAR, CHARGE);
    /** The four questions, in the order of the plates: red, blue, gold, purple. */
    static final String[] ASKS = {"heavy strike", "parry or guard", "dodge", "plunge"}, COLORS = {"Red", "Blue", "Gold", "Purple"};
    /** How often each move has to be shown; what every plate stops; what each one costs him; how long he goes without them. */
    static final int TIMES = 2, BARE = 500; static final float STOPS = .18f, FAILED = .03f;
    private final int[] shown = new int[4]; private final Set<UUID> rammed = new HashSet<>(); private int bare, combo; private Vec3 way = Vec3.ZERO;

    public Terry(EntityType<? extends Terry> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .24; }
    @Override protected float turn() { return 6; }
    @Override protected double near() { return 4.8; }
    /** Bigger than his bones: nothing on land stands over him. */
    @Override public float modelScale() { return 1.3f; }
    @Override protected int rest() { return 22; }
    @Override public float maxUpStep() { return 2.5f; }
    /** Plates he still wears. */
    int plates() { return 4 - Integer.bitCount(state() & 15); }
    boolean on(int i) { return (state() & 1 << i) == 0; }

    @Override protected void always(ServerLevel w) {
        if (plates() == 0 && !stunned() && ++bare > BARE) { bare = 0; state(0); java.util.Arrays.fill(shown, 0); playSound(SoundEvents.ANVIL_LAND, 3, .5f); w.sendParticles(ParticleTypes.CRIT, getX(), getY() + 3, getZ(), 80, 2, 1.4, 2, .2); }
        if (getTarget() == null || stunned()) { gauge(null, 0, BossEvent.BossBarColor.WHITE); return; }
        if (plates() == 0) { gauge("No plates! Hit him with everything", 1 - (double) bare / BARE, BossEvent.BossBarColor.WHITE); return; }
        // One question after another on the bar, so nobody has to remember the list.
        int i = tickCount / 50 % 4; while (!on(i)) i = (i + 1) % 4;
        gauge(COLORS[i] + " plate: " + ASKS[i] + " (" + shown[i] + " of " + TIMES + ")", (double) shown[i] / TIMES, new BossEvent.BossBarColor[]{BossEvent.BossBarColor.RED, BossEvent.BossBarColor.BLUE, BossEvent.BossBarColor.YELLOW, BossEvent.BossBarColor.PURPLE}[i]);
    }
    /** One of his own blows was met. */
    @Override protected void answered(ServerPlayer p, String how) { if (how.equals("dodge")) show(2); else if (how.equals("parry")) { show(1); show(1); } else if (how.equals("guard")) show(1); }
    /** And these two are blows of the player's own, so they only count close to him. */
    @Override protected void watched(ServerPlayer p, String move) { if (p.distanceTo(this) < 8) { if (move.equals("heavy")) show(0); else if (move.equals("plunge")) { show(3); show(3); } } }
    void show(int i) {
        if (!on(i) || stunned() || getTarget() == null || !(level() instanceof ServerLevel w)) return;
        playSound(SoundEvents.ANVIL_PLACE, 1.6f, 1.2f + .2f * shown[i]); if (++shown[i] < TIMES) return;
        state(state() | 1 << i); playSound(SoundEvents.ITEM_BREAK.value(), 3, .5f); playSound(SoundEvents.PLAYER_LEVELUP, 2, 1.2f); LandBosses.bits(w, position().add(0, 3, 0), new net.minecraft.world.level.block.Block[]{net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK, net.minecraft.world.level.block.Blocks.LAPIS_BLOCK, net.minecraft.world.level.block.Blocks.GOLD_BLOCK, net.minecraft.world.level.block.Blocks.AMETHYST_BLOCK}[i], 90, 1.2);
        later(1, () -> { hurtServer(w, w.damageSources().magic(), getMaxHealth() * FAILED); if (plates() == 0) { bare = 0; stun(180); } });
    }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) { return stunned() || source.getEntity() == null ? amount : amount * (1 - STOPS * plates()); }
    @Override public void bend(eternia.model.Pose pose, float partial) { for (int i = 0; i < 4; i++) if (!on(i)) { int b = pose.bone("plate" + i); if (b >= 0) pose.setScale(b, 0, 0, 0); } }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100); double behind = t.position().subtract(position()).multiply(1, 0, 1).normalize().dot(look());
        if (dist < 9 && behind < -.1) return TAIL;
        if (dist < 7) return roll < 34 ? CLAW : roll < 60 ? BITE : roll < 76 ? QUAKE : roll < 90 ? BREATH : TAIL;
        return dist < 15 ? roll < 50 ? BREATH : roll < 75 ? CHARGE : ROAR : dist < 28 ? roll < 60 ? CHARGE : ROAR : null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != CHARGE) halt(); if (t != null && k < 12 && m != CHARGE) face(t.position(), 8);
        if (m == CLAW) { if (k == 5) mark(w, ahead(4.6), 3.6, 12); if (k == 17) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3, .4f); dust(w, ahead(4.6), 50, 1.6); sweep(w, 8.4, 62, 1.3, .9); } }
        else if (m == BITE) { if (k == 3) { line(w, position(), look(), 8, 12); playSound(SoundEvents.RAVAGER_ROAR, 2, .6f); } if (k == 15) { playSound(SoundEvents.EVOKER_FANGS_ATTACK, 3, .4f); for (LivingEntity e : along(w, position(), look(), 8, 1.9)) crush(w, e, 1.5, .7); } }
        else if (m == TAIL) { if (k == 4) mark(w, position(), 8, 15); if (k == 19) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3, .3f); dust(w, ahead(-3), 90, 3); for (LivingEntity e : foes(w, 10)) if (e.position().subtract(position()).horizontalDistance() < 8.2 && e.getY() - getY() < 2 && hit(w, e, 1.2, 1.2)) shove(e, new Vec3(0, .4, 0)); } }
        else if (m == QUAKE) { if (k == 5) mark(w, ahead(2.5), 5.5, 17); if (k == 23) { playSound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 4, .4f); shake(w, 2, 0xffa050); dust(w, ahead(2.5), 140, 3); for (LivingEntity e : foes(w, 9)) if (e.position().subtract(ahead(2.5)).horizontalDistance() < 5.6 && e.getY() - getY() < 1) crush(w, e, 1.6, 1); for (int i = 0; i < (share() < .5f ? 3 : 2); i++) later(1 + 12 * i, () -> ring(position(), .55, 18, .9, ParticleTypes.LAVA)); } }
        else if (m == BREATH) {
            if (k == 3) playSound(SoundEvents.ENDER_DRAGON_GROWL, 3, .5f); if (k < 21 || k > 42) return; if (t != null) face(t.position(), 1.8f); if (k % 4 == 1) playSound(SoundEvents.BLAZE_SHOOT, 2, .4f); Vec3 q = position().add(look().scale(4.4)).add(0, 4.2, 0);
            for (int i = 0; i < 20; i++) { Vec3 v = look().yRot((random.nextFloat() - .5f) * .9f).add(0, -.2 + random.nextDouble() * .12, 0); w.sendParticles(i % 5 == 0 ? ParticleTypes.LAVA : ParticleTypes.FLAME, q.x, q.y, q.z, 0, v.x, v.y, v.z, .9 + random.nextDouble() * .5); }
            if (k % 7 == 0) for (LivingEntity e : foes(w, 18)) { Vec3 d = e.position().subtract(position()).multiply(1, 0, 1); if (d.length() < 16 && d.normalize().dot(look()) > .88 && hasLineOfSight(e) && harm(w, e, .7, Element.FIRE)) e.igniteForSeconds(4); }
        }
        else if (m == ROAR) { if (k == 9) { playSound(SoundEvents.ENDER_DRAGON_GROWL, 4, .4f); shake(w, 2, 0xffc080); } if (k >= 12 && k <= 32 && k % 5 == 2) for (LivingEntity e : foes(w, 34)) lob(w, new Vec3(e.getX(), floor(w, e.position()), e.getZ()).add(k == 12 ? Vec3.ZERO : scatter(5)), 2.2, 20, 1, ParticleTypes.LAVA, null); }
        else if (m == CHARGE) {
            if (k < 18) { halt(); if (k == 1) { rammed.clear(); playSound(SoundEvents.RAVAGER_ROAR, 3, .4f); } if (k < 12 && t != null) face(t.position(), 16); if (k == 12) { way = look(); line(w, position(), way, 24, 8); } return; }
            if (k > 50 || cliff(w, position().add(way.scale(4))) || horizontalCollision && k > 22) { halt(); if (k > 22) { begin(NONE); wait = 16; } return; }
            rush(way, .62); if (k % 5 == 0) { playSound(SoundEvents.RAVAGER_STEP, 3, .4f); dust(w, position(), 20, 2); } ram(w, rammed, 1.5, 1.4);
        }
    }
    /** Below half he doesn't wait for the ink to dry. */
    @Override protected void ended(ServerLevel w, Move m) { if (share() < .5f && (m == CLAW || m == TAIL) && ++combo % 2 == 1 && getTarget() != null) begin(m == CLAW ? BITE : QUAKE); }
    @Override protected void restart(ServerLevel w) { state(0); java.util.Arrays.fill(shown, 0); bare = 0; }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return SoundEvents.RAVAGER_HURT; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.ENDER_DRAGON_DEATH; }
    @Override public float getVoicePitch() { return .45f; }
}
