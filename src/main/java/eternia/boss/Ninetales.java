package eternia.boss;

import eternia.power.Element;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import eternia.power.Vfx;

/** The Sphinx. What no other boss does: she asks. Three stones come up, each with an answer, and only one is right. Tests what is between your ears. */
public final class Ninetales extends Boss {
    private static final Move RIDDLE = new Move("riddle", 48), CLAW = new Move("claw", 24), WHIP = new Move("whip", 36), GALE = new Move("gale", 40), POUNCE = new Move("pounce", 32);
    private static final List<Move> MOVES = List.of(RIDDLE, CLAW, WHIP, GALE, POUNCE);
    /** The question, the right answer, and two that are not. */
    record Riddle(String asks, String right, String one, String two) { }
    static final List<Riddle> RIDDLES = List.of(
        new Riddle("What gets wetter the more it dries?", "A towel", "The sea", "A fish"), new Riddle("What has teeth and never bites?", "A comb", "A wolf", "A chest"),
        new Riddle("What can you catch and never throw?", "A cold", "A ball", "A chicken"), new Riddle("The more you take, the more you leave behind.", "Footsteps", "Gold", "Cake"),
        new Riddle("What has a neck and no head?", "A bottle", "A giraffe", "A king"), new Riddle("What goes up and never comes down?", "Your age", "A bird", "An arrow"),
        new Riddle("What is full of holes and still holds water?", "A sponge", "A bucket", "A net"), new Riddle("What has hands and cannot clap?", "A clock", "A villager", "A bear"),
        new Riddle("What breaks as soon as you say its name?", "Silence", "Glass", "A horse"), new Riddle("What is yours, but others use it more?", "Your name", "Your bed", "Your sword"),
        new Riddle("What runs all day and never gets tired?", "A river", "A wolf", "A zombie"), new Riddle("What has one eye and cannot see?", "A needle", "A cyclops", "A potato"),
        new Riddle("What eats all it is given and dies when it drinks?", "Fire", "A pig", "A cactus"), new Riddle("What grows when you take something away from it?", "A hole", "A tree", "A debt"));
    /** Ticks to answer; what a right answer costs her; what gets through her at first, and how much more with every tale she loses. */
    static final int THINK = 240; static final float RIGHT = .05f, CALM = .6f, TALE = .05f; private static final int TALES = 9;
    private Riddle asked; private Prop right; private int left, since = 220, last = -1; private Vec3 from = Vec3.ZERO, to = Vec3.ZERO;

    public Ninetales(EntityType<? extends Ninetales> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .3; }
    @Override protected int rest() { return 16; }
    /** The stone that is right, while she waits for an answer. */
    Prop right() { return right; }

    @Override protected void always(ServerLevel w) {
        since++; gauge(asked == null || stunned() ? null : asked.asks, (double) left / THINK, BossEvent.BossBarColor.BLUE);
        if (asked != null) { since = 0; if (--left <= 0) wrong(w, null); }
    }
    void ask(ServerLevel w) {
        stones(w); int i; do i = random.nextInt(RIDDLES.size()); while (i == last); last = i; asked = RIDDLES.get(i); left = THINK; var says = new ArrayList<>(List.of(asked.right, asked.one, asked.two)); double turn = random.nextDouble() * Math.PI * 2; java.util.Collections.shuffle(says, new java.util.Random(random.nextLong()));
        for (int k = 0; k < 3; k++) { double a = turn + k * Math.PI * 2 / 3; Vec3 q = position().add(Math.cos(a) * 8, 0, Math.sin(a) * 8); Prop p = prop(w, LandBosses.tablet, new Vec3(q.x, floor(w, q), q.z)); if (p == null) continue; p.glide(p.position(), (float) Math.toDegrees(a) + 90); p.setCustomName(net.minecraft.network.chat.Component.literal(says.get(k)).withStyle(net.minecraft.ChatFormatting.GOLD, net.minecraft.ChatFormatting.BOLD)); p.setCustomNameVisible(true); if (says.get(k).equals(asked.right)) right = p; dust(w, p.position(), 30, .7); }
        playSound(SoundEvents.ENCHANTMENT_TABLE_USE, 3, .6f);
    }
    private void stones(ServerLevel w) { for (Prop p : props(w)) { w.sendParticles(ParticleTypes.POOF, p.getX(), p.getY() + 1, p.getZ(), 14, .4, .7, .4, .02); p.discard(); } asked = null; right = null; }
    /** One blow on a stone is an answer. */
    @Override protected boolean touched(ServerLevel w, Prop prop, LivingEntity by) { if (asked == null) return true; if (prop == right) answered(w); else wrong(w, by); return true; }
    void answered(ServerLevel w) { stones(w); if (state() < TALES - 1) state(state() + 1); playSound(SoundEvents.PLAYER_LEVELUP, 3, .8f); playSound(SoundEvents.OCELOT_HURT, 3, .5f); w.sendParticles(ParticleTypes.ENCHANT, getX(), getY() + 3, getZ(), 120, 1.4, 1.2, 1.4, .4); hurtServer(w, w.damageSources().magic(), getMaxHealth() * RIGHT); stun(140); }
    /** Whoever guessed pays for it. When nobody did, everybody does. */
    void wrong(ServerLevel w, LivingEntity by) {
        stones(w); playSound(SoundEvents.ELDER_GUARDIAN_CURSE, 2, 1.2f);
        for (LivingEntity e : foes(w, 30)) if (by == null || e == by) { eternia.vfx.SpellFx.spawn(w, position().add(0, 3.4, 0), eternia.vfx.SpellFx.BEAM, 0x40e0d0, .3f, 9, e.position().add(0, 1, 0).subtract(position().add(0, 3.4, 0)), (float) e.distanceTo(this), Vfx.Theme.LIGHT); if (harm(w, e, 1.5, Element.LIGHT)) { e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 0)); e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 1)); } }
    }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) { return stunned() || source.getEntity() == null ? amount : amount * (CALM + TALE * state()); }
    @Override public void bend(eternia.model.Pose pose, float partial) { int n = state(); for (int i = 0; i < n; i++) { int b = pose.bone("tail" + (i % 2 == 0 ? i / 2 : TALES - 1 - i / 2)); if (b >= 0) pose.setScale(b, 0, 0, 0); } }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100); if (asked == null && since > (share() < .5f ? 220 : 300) && dist < 16) return RIDDLE;
        if (dist < 4.8) return roll < 50 ? CLAW : roll < 80 ? WHIP : GALE;
        return dist < 9 && roll < 40 ? GALE : dist < 20 && roll < 65 ? POUNCE : null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != POUNCE) halt(); if (t != null && k < 9) face(t.position(), 12);
        if (m == RIDDLE) { if (k == 6) playSound(SoundEvents.OCELOT_AMBIENT, 3, .5f); if (k == 16) ask(w); }
        else if (m == CLAW) { if (k == 2) mark(w, ahead(2.8), 2.2, 9); if (k == 11) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, .8f); sweep(w, 5.2, 60, 1.2, .5); } }
        else if (m == WHIP) { if (k == 4) mark(w, position(), 6, 14); if (k == 19) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3, .6f); for (int i = 0; i < 9; i++) { double a = i * Math.PI * 2 / 9; w.sendParticles(ParticleTypes.SWEEP_ATTACK, getX() + Math.cos(a) * 4.5, getY() + 1, getZ() + Math.sin(a) * 4.5, 1, 0, 0, 0, 0); } for (LivingEntity e : foes(w, 8)) if (e.position().subtract(position()).horizontalDistance() < 6.2 && Math.abs(e.getY() - getY()) < 3) hit(w, e, 1.4, 1); } }
        else if (m == GALE) { if (k == 4) line(w, position(), look(), 15, 14); if (k < 17 || k > 32) return; if (k % 4 == 1) playSound(SoundEvents.ENDER_DRAGON_FLAP, 2, .9f); for (int i = 0; i < 14; i++) { Vec3 v = look().yRot((random.nextFloat() - .5f) * .9f); w.sendParticles(ParticleTypes.CLOUD, getX() + v.x * 2, getY() + .6 + random.nextDouble() * 1.6, getZ() + v.z * 2, 0, v.x, .03, v.z, .9); } for (LivingEntity e : along(w, position(), look(), 15, 2.6)) { shove(e, look().scale(.3).add(0, .04, 0)); if (k % 8 == 1) harm(w, e, .6, Element.WIND); } }
        else if (m == POUNCE) { if (k < 11) { halt(); if (k == 10) { from = position(); to = landing(w, from, t == null ? ahead(6) : t.position(), 20); mark(w, to, 3.4, 12); playSound(SoundEvents.ENDER_DRAGON_FLAP, 2, 1); } } else if (k <= 22) { leap(from, to, (k - 10) / 12., 5); if (k == 22) { playSound(SoundEvents.MACE_SMASH_GROUND, 2, .9f); shake(w, 2, 0xf0d080); dust(w, position(), 70, 2); for (LivingEntity e : foes(w, 5)) if (e.distanceTo(this) < 3.7) crush(w, e, 1.6, .8); if (share() < .5f) ring(position(), .55, 12, .9, ParticleTypes.CLOUD); } } else halt(); }
    }
    @Override protected void restart(ServerLevel w) { state(0); stones(w); since = 220; }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return SoundEvents.OCELOT_HURT; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.OCELOT_DEATH; }
    @Override public float getVoicePitch() { return .55f; }
}
