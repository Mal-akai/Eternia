package eternia.boss;

import eternia.model.Animator;
import java.util.List;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import eternia.power.Vfx;

/** The Desert Gunslinger. What no other boss does: he challenges you to a duel and shoots when he feels like it. Tests patience. State 1 = spines gone, flowers open. */
public final class PricklyPete extends Boss {
    private static final Move HUG = new Move("hug", 24), VOLLEY = new Move("volley", 38), DUEL = new Move("duel", 80), DRAW = new Move("draw", 18), TUMBLE = new Move("tumble", 26);
    private static final List<Move> MOVES = List.of(HUG, VOLLEY, DUEL, DRAW, TUMBLE);
    /** Ticks he stays bare after shooting them all, what a blow does before that, and what it costs whoever strikes it. */
    static final int BARE = 120; static final float SPINY = .4f; static final double PRICK = .3;
    private static final int LINES = 8;
    private int bare, since; private double aim; private boolean dodged;

    public PricklyPete(EntityType<? extends PricklyPete> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override public void animateHead(Animator.Layer head, float ticks) { head.play(state() == 0 ? "quills_on" : "quills_off", ticks); }
    @Override protected Component title() { return now() == DUEL ? Component.literal("Wait for it...") : now() == DRAW ? Component.literal("DRAW!") : super.title(); }
    @Override protected double near() { return 2.6; }

    @Override protected void always(ServerLevel w) {
        if (state() == 1 && !stunned() && --bare <= 0) { state(0); playSound(SoundEvents.ARMOR_EQUIP_CHAIN.value(), 1.5f, .8f); w.sendParticles(ParticleTypes.CRIT, getX(), getY() + 2, getZ(), 30, .8, 1, .8, .1); }
        gauge(getTarget() == null ? null : state() == 0 ? "Spines out: don't touch!" : "Bare: hit him now!", state() == 0 ? 1 : bare / (double) BARE, state() == 0 ? BossEvent.BossBarColor.GREEN : BossEvent.BossBarColor.PINK);
    }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        since++;
        if (state() == 0 && since >= 3 && dist < 14) { since = 0; return random.nextInt(5) < 2 && dist > 2 ? DUEL : VOLLEY; }
        if (up > 3 || dist > 9) return TUMBLE;
        if (dist < 3.4) return random.nextInt(3) > 0 ? HUG : TUMBLE;
        return random.nextInt(6) == 0 ? TUMBLE : null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt();
        if (m == HUG) { if (k < 8 && t != null) face(t.position(), 14); if (k == 4) mark(w, position(), 3.4, 9); if (k == 13) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.6f, .6f); strike(w, position().add(0, 1, 0), 3.4, 1.1, 1); } }
        else if (m == VOLLEY) {
            if (k == 2) { aim = random.nextDouble() * Math.PI; for (int i = 0; i < LINES; i++) line(w, position(), ray(i), 13, 18); playSound(SoundEvents.ARMOR_EQUIP_CHAIN.value(), 2, .6f); }
            if (k == 20) {
                playSound(SoundEvents.ARROW_SHOOT, 3, .5f); playSound(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1.5f, 1.2f); state(1); bare = BARE;
                for (int i = 0; i < LINES; i++) { Vec3 d = ray(i); for (double r = 1; r < 13; r += .8) { Vec3 q = position().add(d.scale(r)); w.sendParticles(ParticleTypes.CRIT, q.x, q.y + 1.1, q.z, 2, .1, .3, .1, .1); } for (LivingEntity e : along(w, position(), d, 13, .45)) hit(w, e, 1.1, .5); }
            }
        }
        else if (m == DUEL) {
            if (t != null && k < 70) face(t.position(), 6);
            if (k == 1) { playSound(SoundEvents.NOTE_BLOCK_BELL.value(), 3, .5f); for (LivingEntity e : foes(w, 20)) if (e instanceof ServerPlayer p) p.sendOverlayMessage(Component.literal("A duel! Dodge when he draws. Not before.").withStyle(net.minecraft.ChatFormatting.GOLD)); }
            if (k % 16 == 1 && k > 1) playSound(SoundEvents.NOTE_BLOCK_BELL.value(), 2, .5f);
            if (k >= 34 && random.nextInt(26) == 0) draw(w);
        }
        else if (m == DRAW) {
            if (k == 1) { dodged = false; line(w, position().add(0, .8, 0), look(), 18, 9); playSound(SoundEvents.NOTE_BLOCK_BELL.value(), 3, 1.4f); }
            if (k == 9) {
                playSound(SoundEvents.FIREWORK_ROCKET_BLAST, 3, .6f); shake(w, 1, 0xffe88a); Vec3 d = look();
                eternia.vfx.SpellFx.spawn(w, position().add(0, 1.4, 0), eternia.vfx.SpellFx.BEAM, 0xffe88a, .2f, 5, d, 18, Vfx.Theme.PHYSICAL);
                for (LivingEntity e : along(w, position(), d, 18, .6)) hit(w, e, 1.7, .9);
                if (dodged) { playSound(SoundEvents.VILLAGER_NO, 2, .5f); state(1); bare = BARE; stun(80); }
            }
        }
        else if (m == TUMBLE) {
            if (k < 8 && t != null) face(t.position(), 12);
            if (k == 10) { playSound(SoundEvents.AZALEA_LEAVES_BREAK, 2, .6f); for (int i = -1; i <= 1; i++) weed(w, position(), look().yRot((float) Math.toRadians(i * 24))); if (t != null && t.getY() - getY() > 3) lob(w, t.position(), 1.8, 20, .7, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEAD_BUSH.defaultBlockState()), null); }
        }
    }
    /** A tumbleweed bowls along the ground. Jump or step aside. */
    private void weed(ServerLevel w, Vec3 from, Vec3 d) {
        var hit = new java.util.HashSet<java.util.UUID>(); Vec3[] at = {from.add(d)};
        for (int i = 1; i <= 34; i++) later(i, () -> {
            Vec3 q = at[0].add(d.scale(.5)); q = new Vec3(q.x, floor(w, q), q.z); if (Math.abs(q.y - at[0].y) > 1.3) return; at[0] = q;
            LandBosses.bits(w, q.add(0, .5, 0), Blocks.DEAD_BUSH, 6, .25); w.sendParticles(ParticleTypes.POOF, q.x, q.y + .2, q.z, 1, .1, .05, .1, .01); Vec3 c = q.add(0, .4, 0);
            for (LivingEntity e : foes(w, 22)) if (e.getBoundingBox().distanceToSqr(c) < .5 && hit.add(e.getUUID())) hit(w, e, .7, .5);
        });
    }
    private Vec3 ray(int i) { double a = aim + i * Math.PI * 2 / LINES; return new Vec3(Math.cos(a), 0, Math.sin(a)); }
    private void draw(ServerLevel w) { if (getTarget() != null) face(getTarget().position(), 40); begin(DRAW); }
    @Override protected void ended(ServerLevel w, Move m) { if (m == DUEL) draw(w); }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (now() == DUEL) { draw(w); return amount * SPINY; }
        if (state() == 1 || stunned()) return amount;
        if ((source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK)) && source.getEntity() instanceof LivingEntity by && by.distanceTo(this) < 5) {
            by.hurtServer(w, damageSources().thorns(this), (float) (getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) * PRICK)); playSound(SoundEvents.THORNS_HIT, 1.4f, .8f);
        }
        return amount * SPINY;
    }
    @Override protected void answered(ServerPlayer p, String how) { if (now() == DRAW && (how.equals("dodge") || how.equals("parry"))) dodged = true; }
    @Override protected void restart(ServerLevel w) { state(0); since = 0; }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return SoundEvents.CACTUS_FLOWER_BREAK; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.VILLAGER_DEATH; }
    @Override public float getVoicePitch() { return .5f; }
}
