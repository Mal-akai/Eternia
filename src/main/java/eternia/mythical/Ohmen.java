package eternia.mythical;

import eternia.combat.Anatomy;
import eternia.model.Animator;
import eternia.power.Element;
import eternia.power.Vfx;
import eternia.vfx.SpellFx;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LightningRodBlock;
import net.minecraft.world.phys.Vec3;

/**
 * Ohmen, the Short Circuit: a bull struck by so much lightning that it kept some. It turns running into electricity, which
 * no other beast can. Every block it charges adds to its Current, and its lightning shifts with the heat of it: purple,
 * blue, yellow, white (docs/EFFECT_RULES.md).
 *
 * At 100 it goes into Blackout: it stops being a bull, crosses the field six times as a bolt, and lands. The way to beat
 * it is a lightning rod. Lure a charge, or a landing, past one and everything it saved runs into the ground: Grounded,
 * it lies helpless, loses a twentieth of its life outright and takes triple damage.
 *
 * It never breaks blocks. PROVISIONAL BALANCE: every number here is a first draft.
 */
public final class Ohmen extends MythicalBeast {
    enum Move {
        NONE(null, 0), GORE("gore", 24), KICK("kick", 28), STOMP("stomp", 36), PAW("paw", 26), RUSH("rush", 50), SKID("skid", 16), WHIP("whip", 36), FORECAST("call", 40),
        BLACKOUT("overload", 62), BOLT("bolt", 130), LEAP("bolt", 24), GROUNDED("grounded", 160), DAZED("grounded", 60), ARRIVE("arrive", 44);
        final String clip; final int ticks;
        Move(String clip, int ticks) { this.clip = clip; this.ticks = ticks; }
    }
    /** Lightning by heat, one for each glow level. */
    static final int[] HEAT = {0x8a5cff, 0x3f8cff, 0xffd92e, 0xf4f6ff};
    /** How close a rod must be, the Current it needs before a rod can take it, ticks a used rod rests, and ticks before another one works. */
    static final double ROD_REACH = 4.5; static final float ROD_NEEDS = 25; static final int ROD_REST = 1200, INSULATED = 300;
    /** Blackout: this many crossings, one every GAP ticks, each marked LEAD ticks ahead; the landing gets longer. */
    static final int HOPS = 6, GAP = 16, LEAD = 24, LANDING = 118;

    private record Wire(Vec3 a, Vec3 b, int until) { }
    private record Strike(Vec3 at, int when) { }
    private final List<Wire> wires = new ArrayList<>();
    private final List<Strike> strikes = new ArrayList<>();
    private final List<Vec3> marks = new ArrayList<>();
    private final Map<BlockPos, Integer> spent = new HashMap<>();
    private final Set<UUID> trampled = new HashSet<>();
    private Vec3 heading = Vec3.ZERO, last, wire;
    private int wait = 40, rushes, stuck, steep, insulated, quarter = 4;

    public Ohmen(EntityType<? extends Ohmen> type, Level level) { super(type, level); xpReward = 2000; }

    static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 1024).add(Attributes.ATTACK_DAMAGE, ATTACK).add(Attributes.KNOCKBACK_RESISTANCE, 1)
            .add(Attributes.MOVEMENT_SPEED, .3).add(Attributes.FOLLOW_RANGE, 72).add(Attributes.STEP_HEIGHT, 2.1);
    }
    @Override public String beast() { return "ohmen"; }
    @Override public double trueHealth() { return HEALTH; }
    @Override protected Element element() { return Element.LIGHTNING; }
    @Override protected int length(int move) { return Move.values()[move].ticks; }
    @Override Enum<?>[] moves() { return Move.values(); }
    @Override void breakOpen(ServerLevel w) { discharge(w, null); }
    Move now() { return Move.values()[Mth.clamp(move(), 0, Move.values().length - 1)]; }
    void begin(Move m) { begin(m.ordinal()); }
    int colour() { return HEAT[glowLevel(energy())]; }
    private boolean bolt() { return now() == Move.BOLT || now() == Move.LEAP; }

    /** Heights and distances match the model (tools/generate_mythical_beasts.py), 16 pixels to a block. */
    @Override protected Part[] parts() {
        return new Part[]{new Part(this, Anatomy.Zone.HEAD, 3f, 3.2f, 1.8, -6), new Part(this, Anatomy.Zone.NECK, 2.6f, 3f, 2.8, -3.6), new Part(this, Anatomy.Zone.CRYSTAL, 3.6f, 2.9f, 6.2, -1.2),
            new Part(this, Anatomy.Zone.TAIL, 1.6f, 1.8f, 4.2, 4.8), new Part(this, Anatomy.Zone.TAIL, 1.6f, 1.6f, 3.3, 8), new Part(this, Anatomy.Zone.CRYSTAL, 2.2f, 5.4f, 4.5, 10.4)};
    }
    Vec3 heart() { return Anatomy.toWorld(this, 1f, 0, now() == Move.GROUNDED || now() == Move.DAZED ? 5 : 7, -1.2); }
    private Vec3 tip() { return Anatomy.toWorld(this, 1f, 0, 7, 10); }

    // ---- looks ------------------------------------------------------------------------------------------------
    @Override public void animate(Animator.Layer body, float ticks) {
        body.speed(1f, ticks);
        if (deathTime > 0) { body.play("death", ticks); return; }
        Move m = now();
        if (m != Move.NONE) { body.play(m.clip, ticks); return; }
        double dx = getX() - xo, dz = getZ() - zo, speed = Math.sqrt(dx * dx + dz * dz);
        if (speed > .34) { body.play("rush", ticks); body.speed(.75f, ticks); }
        else if (speed > .02) { body.play("walk", ticks); body.speed((float) Mth.clamp(speed / .2, .5, 1.6), ticks); }
        else body.play("idle", ticks);
    }
    @Override public void tick() {
        super.tick();
        if (!level().isClientSide() || deathTime > 0 || bolt()) return;
        if (random.nextFloat() < .2f + energy() / 90f) {
            Vec3 h = (random.nextInt(3) == 0 ? tip() : heart()).add((random.nextDouble() - .5) * 4, (random.nextDouble() - .6) * 3, (random.nextDouble() - .5) * 4);
            level().addParticle(ParticleTypes.ELECTRIC_SPARK, h.x, h.y, h.z, (random.nextDouble() - .5) * 2, random.nextDouble(), (random.nextDouble() - .5) * 2);
        }
        if (now() == Move.RUSH) for (int i = 0; i < 4; i++) level().addParticle(ParticleTypes.CLOUD, getX() + (random.nextDouble() - .5) * 4, getY() + .2, getZ() + (random.nextDouble() - .5) * 4, 0, .05, 0);
    }

    // ---- behaviour --------------------------------------------------------------------------------------------
    @Override protected boolean untouchable() { return now() == Move.ARRIVE || bolt(); }

    @Override protected void think(ServerLevel w) {
        if (tickCount % 10 == 0) choose(w, ParticleTypes.ELECTRIC_SPARK);
        if (isRemoved()) return;
        account();
        burnWires(w);
        for (var it = strikes.iterator(); it.hasNext(); ) { var s = it.next(); if (tickCount >= s.when) { it.remove(); strike(w, s.at, 2.8, .8f); } }
        LivingEntity t = getTarget();
        if (now() != Move.NONE) { if (now() != Move.RUSH) halt(); act(w, t); }
        else walk(w, t);
        last = position();
        setYHeadRot(getYRot());
    }

    private void account() {
        Move m = now();
        boolean loud = m == Move.BLACKOUT || m == Move.BOLT;
        store.setColor(loud ? BossEvent.BossBarColor.RED : m == Move.GROUNDED ? BossEvent.BossBarColor.GREEN : new BossEvent.BossBarColor[]{BossEvent.BossBarColor.PURPLE, BossEvent.BossBarColor.BLUE, BossEvent.BossBarColor.YELLOW, BossEvent.BossBarColor.WHITE}[glowLevel(energy())]);
        store.setName(Component.literal(loud ? "BLACKOUT: leave the circles, or put a lightning rod in one" : m == Move.GROUNDED ? "Grounded" : m == Move.DAZED ? "Winded" : "Current " + (int) energy() + "%"));
        if (tickCount % 20 == 0 && getTarget() != null && (m == Move.NONE || m == Move.GORE || m == Move.STOMP || m == Move.WHIP || m == Move.FORECAST)) setEnergy(energy() + (getHealth() < getMaxHealth() / 2 ? .8f : .4f));
    }
    /** Running is what charges it: so much Current for each block covered. */
    private void earn(float each) { if (last != null) setEnergy(energy() + (float) Math.min(3, position().subtract(last).horizontalDistance()) * each); }

    private void walk(ServerLevel w, LivingEntity t) {
        if (t == null) { roam(w); return; }
        double dist = Math.sqrt(distanceToSqr(t.getX(), getY(), t.getZ()));
        float off = face(t.position(), 5f);
        if (energy() >= 100) { begin(Move.BLACKOUT); sound(SoundEvents.WARDEN_SONIC_CHARGE, 4, .8f); return; }
        int left = (int) Math.ceil(getHealth() / getMaxHealth() * 4);
        if (left < quarter) { quarter = left; setEnergy(energy() + 25); rushes = 4; begin(Move.PAW); sound(SoundEvents.RAVAGER_ROAR, 5, .5f); return; }     // each lost quarter sets off a stampede
        // Somewhere hooves cannot take it: it goes as lightning instead.
        steep = Math.abs(t.getY() - getY()) > 9 && t.onGround() ? steep + 1 : 0;
        if (steep > 60 || stuck > 30 || dist > 46) { steep = stuck = 0; begin(Move.LEAP); return; }
        if (--wait <= 0 && pick(t, dist, off)) { wait = energy() > 70 ? 10 : 20; return; }
        if (dist > 6.5 && off < 60) {
            double speed = dist > 20 ? .46 : .24; Vec3 look = Vec3.directionFromRotation(0, getYRot());
            setDeltaMovement(look.x * speed, isInWater() ? .14 : getDeltaMovement().y, look.z * speed);
            stuck = horizontalCollision ? stuck + 1 : Math.max(0, stuck - 1);
            earn(.1f);
        } else halt();
    }

    private boolean pick(LivingEntity t, double dist, float off) {
        if (off > 110 && dist < 9) { begin(Move.KICK); return true; }
        if (off > 30) return false;
        int roll = random.nextInt(100);
        if (dist < 9 && roll < 62) begin(roll < 24 ? Move.GORE : roll < 44 ? Move.STOMP : Move.WHIP);
        else if (dist < 18 && roll < 24) begin(Move.WHIP);
        else if (roll < 46) begin(Move.FORECAST);
        else { rushes = energy() > 70 ? 3 : energy() > 35 ? 2 : 1; begin(Move.PAW); }
        return true;
    }

    /** What happens at each moment of the current move. The clips say when the blow should land. */
    private void act(ServerLevel w, LivingEntity t) {
        int k = moveTicks; Vec3 look = Vec3.directionFromRotation(0, getYRot());
        switch (now()) {
            case GORE -> { if (k < 8 && t != null) face(t.position(), 6); if (k == 12) { sound(SoundEvents.RAVAGER_ATTACK, 3, .6f); hitAround(w, position().add(look.scale(7)).add(0, 2.5, 0), 4, 1f, 1.6); } }
            case KICK -> { if (k == 14) { sound(SoundEvents.PLAYER_ATTACK_SWEEP, 3, .5f); hitAround(w, position().subtract(look.scale(5)).add(0, 2.5, 0), 4.5, 1f, 2.4); } }
            case STOMP -> { if (k < 14 && t != null) face(t.position(), 4); if (k == 22) stomp(w, position().add(look.scale(3))); }
            case PAW -> paw(w, t, k);
            case RUSH -> rush(w, t, k);
            case SKID -> { if (k >= 14 && --rushes > 0) { begin(Move.PAW); moveTicks = 8; } }
            case WHIP -> { if (k < 14 && t != null) face(t.position(), 4); if (k == 20) whip(w, look); }
            case FORECAST -> { if (k == 2) sound(SoundEvents.RAVAGER_ROAR, 4, .6f); if (k == 12) forecast(w); }
            case BLACKOUT -> {
                if (k % 12 == 0) SpellFx.spawn(w, heart(), SpellFx.SPHERE, colour(), 3 + k * .06f, 14, null, 0, Vfx.Theme.LIGHTNING.ordinal());
                if (k == 2) sound(SoundEvents.RAVAGER_STUNNED, 5, .5f);
                if (k >= 60) { SpellFx.spawn(w, heart(), SpellFx.FLASH, colour(), 7, 12, null, 0, Vfx.Theme.LIGHTNING); marks.clear(); begin(Move.BOLT); }
            }
            case BOLT -> cross(w, t, k);
            case LEAP -> {
                if (k == 1) { marks.clear(); Vec3 at = t == null ? position() : ground(w, t.position()); mark(w, at, 5, 20); }
                if (k == 20) { travel(w, marks.getFirst()); if (now() == Move.LEAP) { land(w, 5, 1f); begin(Move.NONE); } }
            }
            case ARRIVE -> {
                if (k == 2) { thunder(w, position(), 3f); quakeDust(w, 6); hitAround(w, position(), 6, .5f, 1.6); }
                if (k == 22) { sound(SoundEvents.RAVAGER_ROAR, 8, .5f); SpellFx.spawn(w, position(), SpellFx.RING, HEAT[1], 22, 24, null, 0, Vfx.Theme.LIGHTNING); shake(w, 48, 3, HEAT[1]); announce(w, "OHMEN", ChatFormatting.AQUA, "The Short Circuit", ChatFormatting.BLUE); }
            }
            default -> { }
        }
    }

    // ---- the charge -------------------------------------------------------------------------------------------
    private void paw(ServerLevel w, LivingEntity t, int k) {
        if (k % 8 == 2) { sound(SoundEvents.HOGLIN_STEP, 3, .5f); quakeDust(w, 2); }
        if (k < 18) { if (t != null) face(t.position(), 9); return; }
        if (k == 18) {                                                                     // this line, and no other: step off it
            heading = Vec3.directionFromRotation(0, getYRot()); sound(SoundEvents.GOAT_SCREAMING_PREPARE_RAM, 4, .5f);
            SpellFx.spawn(w, position().add(heading.scale(5)).add(0, .4, 0), SpellFx.BEAM, colour(), .5f, 10, heading, 34, Vfx.Theme.LIGHTNING);
        }
        if (k >= 24) { begin(Move.RUSH); trampled.clear(); wire = position(); }
    }
    private void rush(ServerLevel w, LivingEntity t, int k) {
        double speed = 1 + energy() * .004;
        setDeltaMovement(heading.x * speed, getDeltaMovement().y, heading.z * speed);
        earn(.5f);
        if (k % 3 == 0) sound(SoundEvents.RAVAGER_STEP, 3, .6f);
        for (LivingEntity e : foes(w, 5)) if (e.getBoundingBox().intersects(getBoundingBox().inflate(.9).expandTowards(heading.scale(4))) && trampled.add(e.getUUID())
            && e.hurtServer(w, damageSources().mobAttack(this), (float) ATTACK * 1.3f)) fling(e, position().subtract(heading.scale(3)), 2.2, .8);
        if (position().distanceTo(wire) > 4) { wires.add(new Wire(wire.add(0, .2, 0), position().add(0, .2, 0), tickCount + 80)); arc(w, wire.add(0, .2, 0), position().add(0, .2, 0), .9f, 80); wire = position(); }
        BlockPos rod = rod(w, position().add(heading.scale(3)));
        if (rod != null) { discharge(w, rod); return; }
        if (horizontalCollision && k > 3) {                                                // head first into a wall
            setEnergy(energy() - 15); rushes = 0; sound(SoundEvents.GOAT_RAM_IMPACT, 6, .5f); shake(w, 24, 2, colour()); quakeDust(w, 5); begin(Move.DAZED); return;
        }
        boolean past = t != null && t.position().subtract(position()).dot(heading) < -9;
        if (past && k > 8 || k >= 46) begin(Move.SKID);
    }
    private void burnWires(ServerLevel w) {
        wires.removeIf(x -> tickCount >= x.until);
        if (wires.isEmpty() || tickCount % 10 != 0) return;
        for (LivingEntity e : foes(w, 60)) for (Wire x : wires) if (gap(e.getBoundingBox(), x.a, x.b) < .7) { burn(w, e, .25f); break; }
    }
    private static void arc(ServerLevel w, Vec3 a, Vec3 b, float size, int life, int rgb) { SpellFx.spawn(w, a, SpellFx.ARC, rgb, size, life, b.subtract(a), (float) b.distanceTo(a), Vfx.Theme.LIGHTNING); }
    private void arc(ServerLevel w, Vec3 a, Vec3 b, float size, int life) { arc(w, a, b, size, life, colour()); }

    /** The nearest lightning rod that could take its Current from here, or null. */
    private BlockPos rod(ServerLevel w, Vec3 at) {
        if (energy() < ROD_NEEDS || tickCount < insulated) return null;
        BlockPos best = null; double near = ROD_REACH * ROD_REACH; int r = Mth.ceil(ROD_REACH);
        for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(at).offset(-r, -2, -r), BlockPos.containing(at).offset(r, 7, r))) {
            double d = Vec3.atCenterOf(p).subtract(at).horizontalDistanceSqr();
            if (d < near && w.getBlockState(p).is(BlockTags.LIGHTNING_RODS) && spent.getOrDefault(p, 0) <= tickCount) { near = d; best = p.immutable(); }
        }
        return best;
    }
    /** Everything it saved runs into the ground. The rod is left standing but needs a minute to cool. */
    void discharge(ServerLevel w, BlockPos rod) {
        if (rod != null) {
            spent.put(rod, tickCount + ROD_REST);
            Vec3 to = Vec3.atCenterOf(rod); for (int i = 0; i < 3; i++) arc(w, heart().add(i - 1, 0, 0), to, 1.6f, 14 + i * 5);
            var state = w.getBlockState(rod); if (state.getBlock() instanceof LightningRodBlock b) b.onLightningStrike(state, w, rod);
            w.sendParticles(ParticleTypes.ELECTRIC_SPARK, to.x, to.y, to.z, 80, .4, .8, .4, 1.5);
        }
        insulated = tickCount + Move.GROUNDED.ticks + INSULATED; rushes = 0; strikes.clear(); marks.clear(); wires.clear();
        setEnergy(0); setDeltaMovement(0, 0, 0); begin(Move.GROUNDED);
        setHealth(Math.max(1, getHealth() - getMaxHealth() * .05f));
        sound(SoundEvents.LIGHTNING_BOLT_IMPACT, 8, .5f); sound(SoundEvents.RAVAGER_STUNNED, 6, .5f); shake(w, 40, 2, HEAT[3]);
        spawnAtLocation(w, new ItemStack(Mythical.LOOSE_WIRE.get(), 1 + random.nextInt(3)));
    }

    // ---- lightning --------------------------------------------------------------------------------------------
    private void stomp(ServerLevel w, Vec3 at) {
        sound(SoundEvents.GENERIC_EXPLODE.value(), 5, .7f); quakeDust(w, 7); shake(w, 20, 2, colour());
        SpellFx.spawn(w, at, SpellFx.RING, colour(), 11, 14, null, 0, Vfx.Theme.LIGHTNING); SpellFx.spawn(w, at, SpellFx.FRACTURE, colour(), 8, 26, null, 0, Vfx.Theme.EARTH);
        for (LivingEntity e : foes(w, 14)) if (e.onGround() && e.position().distanceTo(at) < 11 && burn(w, e, 1.1f)) fling(e, at, .7, .75);   // it runs through the floor: jump
    }
    /** Jumps from one foe to the next while they stand close together, harder each time. */
    private void whip(ServerLevel w, Vec3 look) {
        sound(SoundEvents.TRIDENT_THUNDER.value(), 3, 1.5f);
        List<LivingEntity> left = new ArrayList<>(foes(w, 24)); Vec3 from = tip(); float times = .7f; double reach = 28;
        left.removeIf(e -> e.position().subtract(position()).normalize().dot(look) < .2);
        while (!left.isEmpty()) {
            Vec3 at = from; LivingEntity next = left.stream().min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(at))).get();
            Vec3 to = next.getBoundingBox().getCenter(); if (to.distanceTo(from) > reach) break;
            arc(w, from, to, 1.2f, 12); burn(w, next, times);
            left.remove(next); from = to; times *= 1.2f; reach = 7;
        }
        if (reach > 7) arc(w, from, from.add(look.scale(16)).subtract(0, 5, 0), 1.2f, 12);
    }
    private void forecast(ServerLevel w) {
        for (LivingEntity e : foes(w, 40)) for (int i = 0; i < 3 && strikes.size() < 18; i++) {
            Vec3 at = ground(w, e.position().add(i == 0 ? 0 : (random.nextDouble() - .5) * 11, 0, i == 0 ? 0 : (random.nextDouble() - .5) * 11));
            strikes.add(new Strike(at, tickCount + 26 + i * 6)); SpellFx.spawn(w, at.add(0, .1, 0), SpellFx.ZONE, colour(), 2.8f, 28 + i * 6, null, 0, Vfx.Theme.LIGHTNING);
        }
    }
    /** A bolt down one column of air, so hovering above a circle does not help. */
    private void strike(ServerLevel w, Vec3 at, double r, float times) {
        thunder(w, at, 1.4f);
        for (LivingEntity e : foes(w, 80)) if (e.position().subtract(at).horizontalDistance() < r && e.getY() > at.y - 3 && e.getY() < at.y + 26) burn(w, e, times);
    }
    private void thunder(ServerLevel w, Vec3 at, float size) {
        arc(w, at.add((random.nextDouble() - .5) * 8, 28, (random.nextDouble() - .5) * 8), at, size * 1.6f, 10); SpellFx.spawn(w, at.add(0, .5, 0), SpellFx.FLASH, colour(), size * 1.6f, 9, null, 0, Vfx.Theme.LIGHTNING);
        w.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y + .5, at.z, 40, size * .6, .5, size * .6, 1);
        w.playSound(null, at.x, at.y, at.z, SoundEvents.LIGHTNING_BOLT_IMPACT, getSoundSource(), 2 + size, 1.1f - size * .15f);
    }

    // ---- being a bolt -----------------------------------------------------------------------------------------
    private void mark(ServerLevel w, Vec3 at, double r, int lead) { marks.add(at); SpellFx.spawn(w, at.add(0, .1, 0), SpellFx.ZONE, colour(), (float) r, lead, null, 0, Vfx.Theme.LIGHTNING); }
    private void cross(ServerLevel w, LivingEntity t, int k) {
        List<LivingEntity> all = foes(w, 60); int n = (k - 1) / GAP;
        if ((k - 1) % GAP == 0 && n < HOPS) {                                              // the next circle: under someone, taking turns
            Vec3 at = all.isEmpty() ? position() : all.get(n % all.size()).position(); double a = random.nextDouble() * Math.PI * 2, r = n == HOPS - 1 ? 0 : random.nextDouble() * 5;
            boolean end = n == HOPS - 1; mark(w, ground(w, at.add(Math.cos(a) * r, 0, Math.sin(a) * r)), end ? 11 : 5, end ? LANDING - k : LEAD);
        }
        int hop = (k - 1 - LEAD) / GAP;
        if (k > LEAD && (k - 1 - LEAD) % GAP == 0 && hop < HOPS - 1) { travel(w, marks.get(hop)); if (now() == Move.BOLT) land(w, 5, 1.2f); }
        if (k == LANDING) {
            travel(w, marks.getLast()); if (now() != Move.BOLT) return;
            SpellFx.spawn(w, position(), SpellFx.PILLAR, colour(), 4, 24, null, 70, Vfx.Theme.LIGHTNING); shake(w, 64, 2, HEAT[1]); land(w, 11, 3f);
            setEnergy(0); begin(Move.DAZED);                                               // out of breath, with nothing left
        }
    }
    /** Goes there as lightning, unless a rod by the landing catches it. */
    private void travel(ServerLevel w, Vec3 to) {
        Vec3 from = heart(), at = to;
        for (int i = 0; i < 6 && !w.noCollision(this, getDimensions(getPose()).makeBoundingBox(at)); i++) at = at.add(0, 1, 0);
        if (w.noCollision(this, getDimensions(getPose()).makeBoundingBox(at))) teleportTo(at.x, at.y, at.z);
        setDeltaMovement(0, 0, 0); last = position();
        arc(w, from, heart(), 2.4f, 14); arc(w, from.add(0, 1, 0), heart(), 1.4f, 10);
        BlockPos rod = rod(w, to); if (rod != null) discharge(w, rod);
    }
    private void land(ServerLevel w, double r, float times) {
        thunder(w, position(), (float) r * .3f); quakeDust(w, r * .6); SpellFx.spawn(w, position(), SpellFx.RING, colour(), (float) r, 12, null, 0, Vfx.Theme.LIGHTNING);
        for (LivingEntity e : foes(w, r + 2)) if (e.position().distanceTo(position()) < r && burn(w, e, times)) fling(e, position(), 1.1, .6);
    }

    @Override protected float struck(ServerLevel w, Anatomy.Zone zone, float raw) {
        if (now() == Move.GROUNDED) return raw * 2;                                        // on top of the blow itself: triple
        float more = now() == Move.DAZED ? raw * .5f : 0;
        if (zone != Anatomy.Zone.CRYSTAL || raw <= 0) return more;
        // Chipping the glass lets Current leak. Counted in blows, not in health, so anyone can help.
        setEnergy(energy() - Mth.clamp(raw / 60f, .3f, 3f)); sound(SoundEvents.AMETHYST_BLOCK_BREAK, 2, 1.3f);
        w.sendParticles(ParticleTypes.ELECTRIC_SPARK, heart().x, heart().y, heart().z, 14, 1.4, 1.2, 1.4, 1);
        return more + raw * .6f;                                                           // glass is a weak spot: 1.6 times
    }

    // ---- the end ----------------------------------------------------------------------------------------------
    @Override protected void tickDeath() {
        deathTime++;
        if (!(level() instanceof ServerLevel w)) return;
        if (deathTime == 1) { wires.clear(); strikes.clear(); sound(SoundEvents.RAVAGER_DEATH, 6, .4f); }
        if (deathTime % 12 == 0 && deathTime < 70) thunder(w, position().add((random.nextDouble() - .5) * 6, 0, (random.nextDouble() - .5) * 6), 1);
        if (deathTime == 84) { SpellFx.spawn(w, position(), SpellFx.PILLAR, HEAT[3], 3, 36, null, 90, Vfx.Theme.LIGHTNING); shake(w, 64, 3, HEAT[1]); sound(SoundEvents.LIGHTNING_BOLT_THUNDER, 8, .5f); }
        if (deathTime >= 130 && !isRemoved()) { w.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 2, getZ(), 200, 3, 1.5, 3, 2); remove(RemovalReason.KILLED); }
    }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.RAVAGER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource s) { return SoundEvents.RAVAGER_HURT; }
    @Override public float getVoicePitch() { return .5f; }
    @Override protected float getSoundVolume() { return 2.5f; }

    @Override protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput out) { super.addAdditionalSaveData(out); out.putInt("Quarter", quarter); }
    @Override protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput in) { super.readAdditionalSaveData(in); quarter = in.getIntOr("Quarter", 4); }
}
