package eternia.boss;

import eternia.power.Element;
import eternia.vfx.SpellFx;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import eternia.power.Vfx;

/** A governess on strings. What no other beast does: she shows a dance, and then you dance it from memory. */
public final class MaryONette extends Boss {
    private static final Move POKE = new Move("poke", 26), TWIRL = new Move("twirl", 50), TEA = new Move("tea", 44), LESSON = new Move("lesson", 340);
    private static final List<Move> MOVES = List.of(POKE, TWIRL, TEA, LESSON);
    enum Order { JUMP("JUMP"), SNEAK("SNEAK"), STAND("STAND STILL"), LOOK("LOOK UP"); final String text; Order(String text) { this.text = text; } }
    /** Steps in a dance (one more from half health), ticks before she shows the first, for each she shows, before your turn, for each of yours, until she looks (both a fifth shorter from half health), and before the next lesson. */
    static final int STEPS = 4, FIRST = 24, SHOWN = 21, TURN = 22, EVERY = 40, LOOKS = 34, NEXT = 380;
    private static final int ROSE = 0xff8fb4;

    private int clock, round, wrong, asked, steps; private Order order;
    private final Order[] plan = new Order[STEPS + 1];
    private final Map<UUID, Vec3> stood = new HashMap<>(); private final Map<UUID, Double> floor = new HashMap<>(); private final Map<UUID, Set<Order>> did = new HashMap<>(); private final Set<UUID> hit = new HashSet<>(); private Vec3 heading = Vec3.ZERO;

    public MaryONette(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double near() { return 3.4; }
    @Override protected double pace() { return .23; }
    private double quick() { return share() < .5f ? .8 : 1; }
    /** For the launch test: the step she waits for right now, or null. */
    Order order() { return order; }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        if (tickCount > clock && dist < 14) return LESSON;
        if (dist > near() + 2 || up > 2.5) return dist < 15 ? random.nextBoolean() ? TEA : TWIRL : null;
        return switch (random.nextInt(5)) { case 0 -> TEA; case 1 -> TWIRL; default -> POKE; };
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m == TWIRL) { twirl(w, k, t); return; }
        halt();
        if (m == POKE) {
            if (t != null && k < 10) face(t.position(), 14); if (k == 6) line(w, position().add(0, .2, 0), look(), 7.5, 8);
            if (k == 14) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, .7f); for (LivingEntity e : along(w, position(), look(), 7.5, 1)) hit(w, e, 1.5, .9); for (int i = 2; i < 8; i++) { Vec3 q = position().add(look().scale(i)); w.sendParticles(ParticleTypes.CRIT, q.x, q.y + 1.4, q.z, 3, .1, .1, .1, .05); } }
        } else if (m == TEA) {
            if (t != null && k < 30) face(t.position(), 9); if (k == 2) playSound(SoundEvents.BOTTLE_FILL, 2, .8f);
            if (k >= 8 && k <= 32 && k % 6 == 2) { var all = foes(w, 18); Vec3 at = all.isEmpty() ? ahead(5) : all.get(k / 6 % all.size()).position(); at = k % 12 == 2 ? at.add(scatter(3.4)) : at; playSound(SoundEvents.DECORATED_POT_PLACE, 1.5f, 1.4f); lob(w, new Vec3(at.x, floor(w, at), at.z), 2, 22, 1, ParticleTypes.FALLING_HONEY, q -> w.playSound(null, net.minecraft.core.BlockPos.containing(q), SoundEvents.DECORATED_POT_SHATTER, getSoundSource(), 1.5f, 1.2f)); }
        } else lesson(w, k);
    }
    /** A waltz with whoever is in the way. */
    private void twirl(ServerLevel w, int k, LivingEntity t) {
        if (k < 14) { halt(); if (t != null) face(t.position(), 16); if (k == 4) { heading = look(); line(w, position().add(0, .2, 0), heading, 11, 12); } if (k == 13) { heading = t == null ? look() : heading; hit.clear(); playSound(SoundEvents.NOTE_BLOCK_HARP.value(), 3, 1.2f); } return; }
        if (k > 40) { halt(); return; }
        if (k == 28) { hit.clear(); if (t != null) heading = t.position().subtract(position()).multiply(1, 0, 1).normalize(); }
        if (cliff(w, position().add(heading.scale(2)))) { halt(); return; } rush(heading, .46); ram(w, hit, 1.3, .8); if (k % 4 == 0) w.sendParticles(ParticleTypes.CHERRY_LEAVES, getX(), getY() + 1, getZ(), 6, 1.4, .8, 1.4, 0);
        if (k % 7 == 0) playSound(SoundEvents.NOTE_BLOCK_HARP.value(), 2, .8f + k % 3 * .3f);
    }
    private List<LivingEntity> pupils(ServerLevel w) { var all = foes(w, 26); var people = all.stream().filter(e -> e instanceof Player).toList(); return people.isEmpty() ? all : people; }
    private void lesson(ServerLevel w, int k) {
        if (k == 1) { plan(); round = -1; wrong = asked = 0; order = null; playSound(SoundEvents.BELL_BLOCK, 3, 1.3f); say(w, "Watch my dance!", "Remember every step", ChatFormatting.GOLD); gauge("Remember her steps", 1, BossEvent.BossBarColor.YELLOW); }
        if (k < FIRST) return; int yours = FIRST + steps * SHOWN;
        if (k < yours) { int n = (k - FIRST) / SHOWN; if ((k - FIRST) % SHOWN == 0) { show(w, n); gauge("Remember: step " + (n + 1) + " of " + steps, 1, BossEvent.BossBarColor.YELLOW); } return; }
        if (k == yours) { playSound(SoundEvents.BELL_BLOCK, 3, 1.7f); say(w, "Your turn, please!", "", ChatFormatting.LIGHT_PURPLE); }
        yours += TURN; if (k < yours) return; int every = (int) (EVERY * quick()), looks = (int) (LOOKS * quick()), n = (k - yours) / every, s = (k - yours) % every;
        if (n >= steps) { order = null; boolean good = asked > 0 && wrong <= Math.max(1, asked / steps); clock = tickCount + NEXT; if (good) { playSound(SoundEvents.CHAIN_BREAK, 4, .6f); stun(112); } else { playSound(SoundEvents.VILLAGER_NO, 3, 1.3f); begin(NONE); } return; }
        if (n != round) { round = n; order = plan[n]; did.clear(); stood.clear(); floor.clear(); for (LivingEntity e : pupils(w)) floor.put(e.getUUID(), e.getY()); playSound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 3, 1.2f); say(w, "Step " + (n + 1), "", ChatFormatting.LIGHT_PURPLE); }
        if (order == null) return; gauge("Your turn: step " + (n + 1) + " of " + steps, 1 - Math.min(s, looks) / (double) looks, BossEvent.BossBarColor.PINK);
        for (LivingEntity e : pupils(w)) {
            // The first half second still belongs to the step before, unless it is already the right one.
            if (s == looks / 2) stood.put(e.getUUID(), e.position()); if (s < 3 || s > looks) continue;
            for (Order o : Order.values()) if ((s >= 11 || o == order) && does(e, o) && (o != Order.STAND || order == Order.STAND)) did.computeIfAbsent(e.getUUID(), x -> new HashSet<>()).add(o);
        }
        if (s != looks) return;
        for (LivingEntity e : pupils(w)) {
            asked++;
            if (did.getOrDefault(e.getUUID(), Set.of()).equals(order == Order.STAND ? Set.of() : Set.of(order))) { e.heal(1); w.sendParticles(ParticleTypes.HEART, e.getX(), e.getY() + 2.2, e.getZ(), 3, .3, .2, .3, 0); w.playSound(null, e.blockPosition(), SoundEvents.PLAYER_LEVELUP, getSoundSource(), 1, 1.2f + n * .1f); }
            else { wrong++; SpellFx.spawn(w, e.position().add(0, 13, 0), SpellFx.CORD, ROSE, .1f, 12, new Vec3(0, -1, 0), 6, Vfx.Theme.PHYSICAL); w.playSound(null, e.blockPosition(), SoundEvents.CROSSBOW_SHOOT, getSoundSource(), 2, .6f); harm(w, e, 1.3, Element.NONE); shove(e, new Vec3(0, .7, 0)); if (e instanceof ServerPlayer p) p.sendOverlayMessage(Component.literal("No! It was: " + order.text).withStyle(ChatFormatting.RED, ChatFormatting.BOLD)); }
        }
    }
    /** Whether somebody does this step right now. For standing still: whether they have moved since the middle of it. */
    private boolean does(LivingEntity e, Order o) {
        return switch (o) { case JUMP -> !e.onGround() && e.getY() > floor.getOrDefault(e.getUUID(), 1e9) + .35; case SNEAK -> e.isShiftKeyDown(); case LOOK -> e.getXRot() < -50; case STAND -> stood.containsKey(e.getUUID()) && e.position().subtract(stood.get(e.getUUID())).horizontalDistance() > .7; };
    }
    /** She shows a step: each has its own word, colour and note, so it can be learned by eye or by ear. */
    private void show(ServerLevel w, int n) {
        Order o = plan[n]; playSound(SoundEvents.NOTE_BLOCK_HARP.value(), 4, new float[] {1.6f, .7f, 1, 2}[o.ordinal()]); say(w, o.text, (n + 1) + " of " + steps, new ChatFormatting[] {ChatFormatting.GREEN, ChatFormatting.BLUE, ChatFormatting.RED, ChatFormatting.YELLOW}[o.ordinal()]);
        if (o == Order.JUMP) setDeltaMovement(0, .42, 0); w.sendParticles(ParticleTypes.NOTE, getX(), getY() + 5.6, getZ(), 3, .6, .2, .6, 1);
    }
    /** Never the same step twice in a row, and one to stand still at most, so that doing nothing is not enough. */
    private void plan() {
        steps = share() < .5f ? STEPS + 1 : STEPS; boolean still = false;
        for (int i = 0; i < steps; i++) { do plan[i] = Order.values()[random.nextInt(4)]; while (i > 0 && plan[i] == plan[i - 1] || plan[i] == Order.STAND && still); still |= plan[i] == Order.STAND; }
    }
    private void say(ServerLevel w, String big, String small, ChatFormatting color) {
        for (LivingEntity e : pupils(w)) if (e instanceof ServerPlayer p) { p.connection.send(new ClientboundSetTitlesAnimationPacket(1, 15, 3)); p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(small))); p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(big).withStyle(color, ChatFormatting.BOLD))); }
    }
    @Override protected void ended(ServerLevel w, Move m) { if (m == LESSON) { clock = tickCount + NEXT; order = null; } }
    @Override public void stun(int ticks) { order = null; super.stun(ticks); }
    @Override protected void begun(ServerLevel w, LivingEntity by) { clock = tickCount + 130; }
    @Override protected void restart(ServerLevel w) { clock = 0; order = null; }
}
