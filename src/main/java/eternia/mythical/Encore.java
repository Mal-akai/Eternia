package eternia.mythical;

import eternia.text.Voice;
import eternia.combat.Anatomy;
import eternia.model.Animator;
import eternia.power.Element;
import eternia.power.Hit;
import eternia.power.Vfx;
import eternia.text.Emphasis;
import eternia.vfx.SpellFx;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Encore, the Curtain Call: a phoenix that takes death for a costume change. What no other beast can do: it dies and comes
 * back, and it never dies the same way twice. Its life is a play in four acts. Each lost quarter kills it and leaves an egg
 * of coals. Put the coals out in time and it wakes Snuffed, helpless, with nothing learned. Fail, and it is reborn used to
 * whatever hurt it most: blades, arrows or magic. The colour of its fire shows which.
 *
 * Its second bar is the Ovation. It plays to the crowd, so every foe it hits fills it, and a full one brings the
 * Showstopper: the whole stage burns, except in the spotlights.
 *
 * It never breaks blocks. PROVISIONAL BALANCE: every number here is a first draft.
 */
public final class Encore extends MythicalBeast {
    enum Move {
        NONE(null, 0), PECK("peck", 20), FAN("fan", 34), QUILLS("quills", 38), DIVE("fly", 64), SHOWSTOPPER("finale", 104), BOW("bow", 70),
        FALL("fall", 32), ASH("fall", 200), REBIRTH("rebirth", 32), SNUFFED("snuffed", 160), ARRIVE("arrive", 52);
        final String clip; final int ticks;
        Move(String clip, int ticks) { this.clip = clip; this.ticks = ticks; }
    }
    /** What a blow is, as far as a phoenix cares. The order is the order of its glow sheets. */
    enum Harm {
        NONE("nothing", 0xff9a2c), BLADES("blades and fists", 0xbfe0f2), ARROWS("arrows and other shots", 0x7fe07a), MAGIC("magic", 0xb478ff);
        final String word; final int rgb;
        Harm(String word, int rgb) { this.word = word; this.rgb = rgb; }
        static Harm of(DamageSource s) {
            if (Hit.read(s).magical() || s.is(DamageTypes.MAGIC) || s.is(DamageTypes.INDIRECT_MAGIC)) return MAGIC;
            if (s.is(DamageTypeTags.IS_PROJECTILE)) return ARROWS;
            return s.getEntity() != null && s.getDirectEntity() == s.getEntity() ? BLADES : MAGIC;
        }
    }
    static final int ACTS = 4, GOLD = 0xffc24e, STAGE = 0xe2402b;
    /** The part of what it has learned that no longer hurts it, and what a rebirth gives back. */
    static final float USED_TO = .4f, SECOND_WIND = .05f;
    /** Blows it takes to put the coals out: this many, and more for each fighter. Rain and water count double. */
    static final int COALS = 8, COALS_EACH = 4;
    static final double THEATRE = 30, LIGHT = 4;

    private static final EntityDataAccessor<Integer> LEARNED = SynchedEntityData.defineId(Encore.class, EntityDataSerializers.INT);
    private record Lane(Vec3 a, Vec3 b, int until) { }
    private record Feather(Vec3 at, int when) { }
    private final List<Lane> lanes = new ArrayList<>();
    private final List<Feather> feathers = new ArrayList<>();
    private final List<Vec3> lights = new ArrayList<>();
    private final Map<UUID, Integer> poked = new HashMap<>();
    private final Set<UUID> swept = new HashSet<>();
    private final float[] harm = new float[Harm.values().length];
    private Vec3 heading = Vec3.ZERO, trail;
    private int act = 1, wait = 40, aloft, steep, stuck, snuffs;

    public Encore(EntityType<? extends Encore> type, Level level) { super(type, level); xpReward = 2000; }

    static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 1024).add(Attributes.ATTACK_DAMAGE, ATTACK).add(Attributes.KNOCKBACK_RESISTANCE, 1)
            .add(Attributes.MOVEMENT_SPEED, .3).add(Attributes.FOLLOW_RANGE, 72).add(Attributes.STEP_HEIGHT, 2.1);
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(LEARNED, 0); }
    @Override public String beast() { return "encore"; }
    @Override public double trueHealth() { return HEALTH; }
    @Override protected Element element() { return Element.FIRE; }
    @Override protected int length(int move) { return Move.values()[move].ticks; }
    @Override Enum<?>[] moves() { return Move.values(); }
    @Override void breakOpen(ServerLevel w) { snuff(w); }
    Move now() { return Move.values()[Mth.clamp(move(), 0, Move.values().length - 1)]; }
    void begin(Move m) { begin(m.ordinal()); }
    Harm learned() { return Harm.values()[Mth.clamp(entityData.get(LEARNED), 0, Harm.values().length - 1)]; }
    int act() { return act; }
    /** The health at which this act ends. */
    private float curtain() { return getMaxHealth() * (ACTS - act) / ACTS; }

    /** Heights and distances match the model (tools/generate_mythical_fire.py), 16 pixels to a block. */
    @Override protected Part[] parts() {
        var row = new Part[]{new Part(this, Anatomy.Zone.HEAD, 1.8f, 1.8f, 6.3, -2.9), new Part(this, Anatomy.Zone.NECK, 1.6f, 1.9f, 4.7, -2), new Part(this, Anatomy.Zone.CRYSTAL, 1.4f, 1.5f, 3, -2.1),
            new Part(this, Anatomy.Zone.TAIL, 2.6f, 1.6f, 2.8, 3), new Part(this, Anatomy.Zone.TAIL, 2.6f, 1.6f, 2.1, 5.4), new Part(this, Anatomy.Zone.WING_L, 1.8f, 4f, 1.6, .8), new Part(this, Anatomy.Zone.WING_R, 1.8f, 4f, 1.6, .8)};
        row[5].x = 2.7; row[6].x = -2.7; return row;
    }
    Vec3 heart() { return Anatomy.toWorld(this, 1f, 0, now() == Move.ASH || now() == Move.SNUFFED ? 1.5 : 3.8, now() == Move.ASH ? 0 : -1.8); }

    // ---- looks ------------------------------------------------------------------------------------------------
    /** Its fire takes the colour of what it has learned. */
    @Override public String glowPath() { return "textures/entity/mythical/encore_glow_" + learned().ordinal() + ".png"; }
    @Override public void animate(Animator.Layer body, float ticks) {
        body.speed(1f, ticks);
        if (deathTime > 0) { body.play("death", ticks); return; }
        Move m = now();
        double dx = getX() - xo, dz = getZ() - zo, speed = Math.sqrt(dx * dx + dz * dz);
        if (m != Move.NONE && m != Move.DIVE) { body.play(m.clip, ticks); return; }
        if (isNoGravity()) body.play(speed > .3 ? "fly" : "hover", ticks);
        else if (speed > .3) body.play("dash", ticks);
        else if (speed > .02) { body.play("walk", ticks); body.speed((float) Mth.clamp(speed / .16, .5, 1.7), ticks); }
        else body.play("idle", ticks);
    }
    /** The second layer swaps the bird for the egg. */
    @Override public void animateHead(Animator.Layer shape, float ticks) { shape.play(now() == Move.ASH ? "egg" : "whole", ticks); }
    @Override public void tick() {
        super.tick();
        if (!level().isClientSide()) return;
        boolean ash = now() == Move.ASH; Harm h = learned();
        if (random.nextInt(ash ? 1 : 2) == 0) {
            Vec3 at = ash ? position().add((random.nextDouble() - .5) * 2.4, 1 + random.nextDouble() * 1.8, (random.nextDouble() - .5) * 2.4)
                : random.nextBoolean() ? Anatomy.toWorld(this, 1f, (random.nextDouble() - .5) * .8, 8.2, -1.8) : Anatomy.toWorld(this, 1f, (random.nextDouble() - .5) * 5, 2.4 + random.nextDouble(), 3 + random.nextDouble() * 4);
            level().addParticle(h == Harm.NONE ? ParticleTypes.FLAME : new DustParticleOptions(h.rgb, 1.3f), at.x, at.y, at.z, 0, .04, 0);
            if (random.nextInt(3) == 0) level().addParticle(ash ? ParticleTypes.LARGE_SMOKE : ParticleTypes.SMALL_FLAME, at.x, at.y, at.z, 0, .05, 0);
        }
    }

    // ---- behaviour --------------------------------------------------------------------------------------------
    @Override protected boolean untouchable() { return now() == Move.ARRIVE || now() == Move.FALL || now() == Move.REBIRTH; }

    @Override protected void think(ServerLevel w) {
        if (tickCount % 10 == 0) choose(w, ParticleTypes.FLAME);
        if (isRemoved()) return;
        bars(w);
        smoulder(w);
        for (var it = feathers.iterator(); it.hasNext(); ) { var f = it.next(); if (tickCount >= f.when) { it.remove(); burst(w, f.at); } }
        LivingEntity t = getTarget();
        if (now() == Move.NONE && act < ACTS && getHealth() <= curtain() + .01f) { fall(w); return; }
        if (now() != Move.NONE) { if (now() != Move.DIVE) { if (!isNoGravity()) halt(); else setDeltaMovement(getDeltaMovement().scale(.8)); } act(w, t); }
        else if (isNoGravity()) fly(w, t);
        else walk(w, t);
        setYHeadRot(getYRot());
    }

    private void bars(ServerLevel w) {
        Move m = now(); Harm h = learned();
        life.setName(Component.literal("Encore, act " + act + " of " + ACTS + (h == Harm.NONE ? "" : ": used to " + h.word)));
        store.setColor(m == Move.SHOWSTOPPER || m == Move.ASH ? BossEvent.BossBarColor.RED : m == Move.SNUFFED ? BossEvent.BossBarColor.GREEN : BossEvent.BossBarColor.YELLOW);
        int left = coals(w) - snuffs;
        store.setName(Component.literal(m == Move.SHOWSTOPPER ? "SHOWSTOPPER: get into a spotlight!" : m == Move.ASH ? "Put out the coals: " + left + (left == 1 ? " blow" : " blows") + " left" : m == Move.SNUFFED ? "Snuffed" : m == Move.BOW ? "Taking a bow" : "Ovation " + (int) energy() + "%"));
        if (m == Move.ASH) store.setProgress(Mth.clamp(left / (float) coals(w), 0, 1));
        if (tickCount % 20 == 0 && getTarget() != null && m.ordinal() <= Move.DIVE.ordinal()) setEnergy(energy() + (act >= 3 ? 1.5f : 1f));
    }
    private int coals(ServerLevel w) { return COALS + COALS_EACH * (int) Mth.clamp(w.players().stream().filter(p -> fair(p) && p.distanceToSqr(this) < 48 * 48).count(), 1, 8); }

    private void walk(ServerLevel w, LivingEntity t) {
        if (t == null) { roam(w); return; }
        double dist = Math.sqrt(distanceToSqr(t.getX(), getY(), t.getZ()));
        float off = face(t.position(), 7f);
        if (energy() >= 100) { begin(Move.SHOWSTOPPER); return; }
        steep = Math.abs(t.getY() - getY()) > 6 && t.onGround() ? steep + 1 : 0;
        if (steep > 60 || stuck > 30 || dist > 40) { steep = stuck = 0; begin(Move.DIVE); return; }
        if (--wait <= 0 && off < 40) {
            int roll = random.nextInt(100); wait = act >= 3 ? 14 : 24;
            begin(dist < 6.5 ? roll < 45 ? Move.PECK : roll < 80 ? Move.FAN : Move.QUILLS : dist < 13 && roll < 35 ? Move.FAN : roll < 65 ? Move.QUILLS : Move.DIVE);
            return;
        }
        if (dist > 5 && off < 60) {
            double speed = dist > 16 ? .44 : .26; Vec3 look = Vec3.directionFromRotation(0, getYRot());
            setDeltaMovement(look.x * speed, isInWater() ? .14 : getDeltaMovement().y, look.z * speed);
            stuck = horizontalCollision ? stuck + 1 : Math.max(0, stuck - 1);
        } else halt();
    }
    /** After a rebirth it circles overhead for a while, shedding feathers, then dives. */
    private void fly(ServerLevel w, LivingEntity t) {
        fallDistance = 0;
        if (t == null || --aloft <= 0) { if (t != null) begin(Move.DIVE); else { setNoGravity(false); setDeltaMovement(0, -.2, 0); } return; }
        double a = Mth.atan2(getZ() - t.getZ(), getX() - t.getX()) + .35;
        Vec3 to = new Vec3(t.getX() + Math.cos(a) * 13, Math.max(t.getY() + 7, floor(w, position()) + 5), t.getZ() + Math.sin(a) * 13).subtract(position()); double far = to.length();
        setDeltaMovement(getDeltaMovement().scale(.84).add(far < .01 ? Vec3.ZERO : to.scale(Math.min(.55, far * .08) / far * .2)));
        face(position().add(getDeltaMovement()), 8);
        if (aloft % 34 == 0) for (LivingEntity e : foes(w, 40)) shed(w, ground(w, e.position().add(e.getDeltaMovement().multiply(8, 0, 8))), 26);
    }

    /** What happens at each moment of the current move. The clips say when the blow should land. */
    private void act(ServerLevel w, LivingEntity t) {
        int k = moveTicks; Vec3 look = Vec3.directionFromRotation(0, getYRot());
        switch (now()) {
            case PECK -> { if (k < 6 && t != null) face(t.position(), 9); if (k == 10) { sound(SoundEvents.PHANTOM_BITE, 3, .6f); applaud(peck(w, position().add(look.scale(5)).add(0, 1.6, 0))); } }
            case FAN -> { if (k < 12 && t != null) face(t.position(), 6); if (k == 16) fan(w, look); }
            case QUILLS -> { if (k < 12 && t != null) face(t.position(), 8); if (k == 14) quills(w, look); }
            case DIVE -> dive(w, t, k);
            case SHOWSTOPPER -> showstopper(w, k);
            case ASH -> {
                if (k % 20 == 0) sound(SoundEvents.WARDEN_HEARTBEAT, 4, .7f + k * .005f);
                if (k == 150) SpellFx.spawn(w, position().add(0, .1, 0), SpellFx.ZONE, STAGE, 9, 48, null, 0, Vfx.Theme.LIGHT);
                if (k >= 198) rebirth(w);
            }
            case REBIRTH -> {
                if (k == 4) {
                    sound(SoundEvents.GENERIC_EXPLODE.value(), 6, .8f); sound(SoundEvents.ENDER_DRAGON_GROWL, 5, 1.6f);
                    SpellFx.spawn(w, position(), SpellFx.PILLAR, learned().rgb, 4, 30, null, 50, Vfx.Theme.FIRE); SpellFx.spawn(w, position().add(0, 1, 0), SpellFx.DOME, learned().rgb, 9, 16, null, 0, Vfx.Theme.FIRE.ordinal()); shake(w, 40, 2, learned().rgb);
                    for (LivingEntity e : foes(w, 9)) if (burn(w, e, 1.6f)) fling(e, position(), 1.6, .6);
                }
                if (k >= 30) { setNoGravity(true); setDeltaMovement(0, .5, 0); aloft = 170; begin(Move.NONE); }
            }
            case ARRIVE -> {
                if (k % 3 == 0 && k < 18) w.sendParticles(ParticleTypes.FLAME, getX(), getY() + 8 - k * .4, getZ(), 30, 2, 1, 2, .05);
                if (k == 18) { quakeDust(w, 5); hitAround(w, position(), 5, .5f, 1.4); SpellFx.spawn(w, position(), SpellFx.RING, GOLD, 18, 22, null, 0, Vfx.Theme.FIRE); sound(SoundEvents.FIRECHARGE_USE, 5, .5f); }
                if (k == 28) { sound(SoundEvents.ENDER_DRAGON_GROWL, 6, 1.7f); shake(w, 48, 2, GOLD); announce(w, "ENCORE", ChatFormatting.GOLD, "The Curtain Call", ChatFormatting.RED); }
            }
            default -> { }
        }
    }

    // ---- the show ---------------------------------------------------------------------------------------------
    private int peck(ServerLevel w, Vec3 at) {
        int n = 0;
        for (LivingEntity e : foes(w, 12)) if (e.getBoundingBox().distanceToSqr(at) <= 9 && e.hurtServer(w, damageSources().mobAttack(this), (float) ATTACK * 1.1f)) { fling(e, position(), .8, .35); n++; }
        return n;
    }
    private void applaud(int foes) { setEnergy(energy() + 6 * Math.max(0, foes)); }
    private int colour() { return learned().rgb; }

    private void fan(ServerLevel w, Vec3 look) {
        sound(SoundEvents.ENDER_DRAGON_FLAP, 5, .7f); sound(SoundEvents.FIRECHARGE_USE, 3, .7f);
        Vec3 from = position().add(0, 2, 0); SpellFx.spawn(w, from.add(look), SpellFx.FAN, colour(), 12, 14, look, 12, Vfx.Theme.FIRE);
        for (int i = 0; i < 40; i++) { double a = (random.nextDouble() - .5) * 1.1, r = 2 + random.nextDouble() * 9; Vec3 d = look.yRot((float) a); w.sendParticles(ParticleTypes.FLAME, from.x + d.x * r, from.y - .8 + random.nextDouble() * 1.6, from.z + d.z * r, 0, d.x, .1, d.z, .5); }
        int n = 0;
        for (LivingEntity e : foes(w, 13)) { Vec3 to = e.position().subtract(position()).multiply(1, 0, 1); if (e.getY() < getY() + 5 && (to.length() < 3 || to.normalize().dot(look) > .78) && burn(w, e, .9f)) { fling(e, position(), 1.9, .45); n++; } }
        applaud(n);
    }
    /** Five rows of burning feathers, planted outward from it. They go off in order, so the way out is between the rows. */
    private void quills(ServerLevel w, Vec3 look) {
        sound(SoundEvents.TRIDENT_THROW.value(), 4, .6f);
        for (int row = -2; row <= 2; row++) for (int i = 0; i < 4; i++) {
            Vec3 d = look.yRot((float) Math.toRadians(row * 19)); shed(w, ground(w, position().add(d.scale(6 + i * 5)).add(0, 3, 0)), 20 + i * 6);
        }
    }
    private void shed(ServerLevel w, Vec3 at, int fuse) {
        if (feathers.size() >= 40) return;
        Vec3 from = heart().add(0, 2, 0); feathers.add(new Feather(at, tickCount + fuse));
        SpellFx.spawn(w, from, SpellFx.DART, colour(), .6f, 8, at.subtract(from), (float) at.distanceTo(from), Vfx.Theme.FIRE); SpellFx.spawn(w, at.add(0, .1, 0), SpellFx.ZONE, colour(), 2f, fuse, null, 0, Vfx.Theme.FIRE);
    }
    private void burst(ServerLevel w, Vec3 at) {
        SpellFx.spawn(w, at, SpellFx.FLAME, colour(), 2f, 14, null, 0, Vfx.Theme.FIRE); w.sendParticles(ParticleTypes.FLAME, at.x, at.y + .4, at.z, 14, .7, .5, .7, .06);
        w.playSound(null, at.x, at.y, at.z, SoundEvents.FIRECHARGE_USE, getSoundSource(), 1.2f, 1.1f); int n = 0;
        for (LivingEntity e : foes(w, 60)) if (e.distanceToSqr(at) < 2.2 * 2.2 && burn(w, e, .7f)) n++;
        applaud(n);
    }
    /** Up, a line on the ground, then along it with the curtain on fire behind it. */
    private void dive(ServerLevel w, LivingEntity t, int k) {
        setNoGravity(true); fallDistance = 0;
        if (k < 20) { if (t != null) face(t.position(), 12); setDeltaMovement(getDeltaMovement().x * .7, k < 14 ? .42 : 0, getDeltaMovement().z * .7); return; }
        if (k == 20) {
            Vec3 to = t == null ? position().add(Vec3.directionFromRotation(20, getYRot()).scale(16)) : t.position(); heading = to.add(0, .4, 0).subtract(position()); heading = heading.lengthSqr() < 1 ? new Vec3(0, -1, 0) : heading.normalize();
            sound(SoundEvents.ENDER_DRAGON_GROWL, 4, 1.9f); swept.clear(); trail = null; Vec3 flat = heading.multiply(1, 0, 1);
            SpellFx.spawn(w, ground(w, to.subtract(flat.scale(8)).add(0, 1, 0)).add(0, .4, 0), SpellFx.BEAM, colour(), .5f, 12, flat.lengthSqr() < .01 ? look() : flat, 24, Vfx.Theme.FIRE);
        }
        if (k < 30) { setDeltaMovement(getDeltaMovement().scale(.5)); return; }
        double low = floor(w, position()) + .3; boolean level = getY() <= low + .6 || heading.y > -.05;
        Vec3 go = level ? heading.multiply(1, 0, 1).normalize() : heading; setDeltaMovement(go.scale(1.25)); if (level && getY() < low) setDeltaMovement(getDeltaMovement().add(0, .3, 0));
        if (go.horizontalDistanceSqr() > .01) setYRot((float) Math.toDegrees(Mth.atan2(go.z, go.x)) - 90);
        int n = 0;
        for (LivingEntity e : foes(w, 5)) if (e.getBoundingBox().intersects(getBoundingBox().inflate(1.2, .4, 1.2)) && swept.add(e.getUUID()) && e.hurtServer(w, damageSources().mobAttack(this), (float) ATTACK * 1.25f)) { fling(e, position().subtract(go.scale(3)), 1.8, .7); n++; }
        applaud(n);
        if (level) {
            Vec3 at = ground(w, position().add(0, 1, 0)).add(0, .15, 0);
            if (trail == null) trail = at; else if (trail.distanceTo(at) > 4) { lanes.add(new Lane(trail, at, tickCount + 90)); trail = at; }
        }
        if (horizontalCollision || k >= 60 || level && k > 52) { setNoGravity(false); setDeltaMovement(go.x * .3, 0, go.z * .3); begin(Move.NONE); wait = Math.max(wait, 16); }
    }
    private Vec3 look() { return Vec3.directionFromRotation(0, getYRot()); }
    private void smoulder(ServerLevel w) {
        lanes.removeIf(l -> tickCount >= l.until);
        if (lanes.isEmpty()) return;
        if (tickCount % 3 == 0) for (Lane l : lanes) for (int i = 0; i < 5; i++) { Vec3 at = l.a.lerp(l.b, random.nextDouble()); w.sendParticles(random.nextInt(3) == 0 ? ParticleTypes.LAVA : ParticleTypes.FLAME, at.x, at.y, at.z, 2, .5, .12, .5, .01); }
        if (tickCount % 10 == 0) for (LivingEntity e : foes(w, 60)) for (Lane l : lanes) if (gap(e.getBoundingBox(), l.a, l.b) < .8) { burn(w, e, .25f); break; }
    }
    /** Everything burns but the spotlights, which is the one time a circle on the ground is good news. */
    private void showstopper(ServerLevel w, int k) {
        if (k == 1) {
            lights.clear(); sound(SoundEvents.WARDEN_SONIC_CHARGE, 5, .8f); SpellFx.spawn(w, position().add(0, .1, 0), SpellFx.ZONE, STAGE, (float) THEATRE, 100, null, 0, Vfx.Theme.LIGHT);
            var crowd = foes(w, THEATRE + 6); double a = random.nextDouble() * Math.PI * 2;
            for (int i = 0; i < Mth.clamp(crowd.size(), 3, 6); i++) {
                Vec3 by = i < crowd.size() ? crowd.get(i).position() : position(); double r = i < crowd.size() ? 7 : 14, turn = a + i * 2.1; Vec3 at = by.add(Math.cos(turn) * r, 1, Math.sin(turn) * r), in = at.subtract(position());
                if (in.horizontalDistance() > THEATRE - LIGHT) at = position().add(in.normalize().scale(THEATRE - LIGHT - 1)); at = ground(w, at); lights.add(at);
                SpellFx.spawn(w, at.add(0, .15, 0), SpellFx.ZONE, 0xffe04a, (float) LIGHT, 100, null, 0, Vfx.Theme.LIGHT); SpellFx.spawn(w, at.add(0, .2, 0), SpellFx.FIELD, 0xfff0a8, (float) LIGHT, 100, null, 0, Vfx.Theme.LIGHT); SpellFx.spawn(w, at, SpellFx.PILLAR, 0xffe27a, 2.2f, 100, null, 34, Vfx.Theme.LIGHT);
            }
            for (LivingEntity e : crowd) if (e instanceof net.minecraft.server.level.ServerPlayer p) p.sendSystemMessage(Emphasis.CHAT.of("{+Get into a spotlight!} Everything else is about to burn."), true);
        }
        if (k % 20 == 0 && k < 90) { sound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 6, .6f + k * .008f); SpellFx.spawn(w, heart(), SpellFx.SPHERE, colour(), 2 + k * .03f, 18, null, 0, Vfx.Theme.FIRE.ordinal()); }
        if (k != 100) return;
        sound(SoundEvents.GENERIC_EXPLODE.value(), 8, .5f); sound(SoundEvents.FIRECHARGE_USE, 8, .4f); shake(w, 64, 2, STAGE);
        SpellFx.spawn(w, position(), SpellFx.RING, colour(), (float) THEATRE, 18, null, 0, Vfx.Theme.FIRE); SpellFx.spawn(w, position(), SpellFx.PILLAR, colour(), 5, 28, null, 60, Vfx.Theme.FIRE);
        for (int i = 0; i < 26; i++) { double a = random.nextDouble() * Math.PI * 2, r = Math.sqrt(random.nextDouble()) * THEATRE; Vec3 at = position().add(Math.cos(a) * r, 2, Math.sin(a) * r); if (!lit(at)) SpellFx.spawn(w, ground(w, at), SpellFx.FLAME, colour(), 4, 22, null, 0, Vfx.Theme.FIRE); }
        for (LivingEntity e : foes(w, THEATRE)) if (!lit(e.position()) && burn(w, e, 3f)) fling(e, position(), 1.6, .6);
        setEnergy(0); begin(Move.BOW);
    }
    List<Vec3> lights() { return lights; }
    boolean lit(Vec3 at) { return lights.stream().anyMatch(l -> l.subtract(at).horizontalDistance() < LIGHT + .4); }

    // ---- dying, and what comes after ----------------------------------------------------------------------------
    /** Damage that nothing survives: /kill, and the void. */
    private boolean absolute(DamageSource s) { return s.is(DamageTypes.GENERIC_KILL) || s.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && level() instanceof ServerLevel w && getY() < w.getMinY(); }
    @Override public boolean hurtPart(ServerLevel w, Anatomy.Zone zone, DamageSource source, float amount) {
        if (absolute(source)) return super.hurtPart(w, zone, source, amount);
        if (now() == Move.ASH) return poke(w, source, amount);
        Harm kind = Harm.of(source); float before = getHealth();
        boolean hit = super.hurtPart(w, zone, source, kind != Harm.NONE && kind == learned() ? amount * (1 - USED_TO) : amount);
        if (hit) { harm[kind.ordinal()] += Math.max(0, before - getHealth()); close(w); }
        return hit;
    }
    /** An act ends at its quarter, however hard the last blow was. */
    private void close(ServerLevel w) {
        if (act >= ACTS || getHealth() > curtain()) return;
        setHealth(curtain());
        if (now() != Move.SNUFFED) fall(w);
    }
    @Override public void die(DamageSource source) {
        if (act < ACTS && !absolute(source) && level() instanceof ServerLevel w) { setHealth(1); close(w); return; }
        super.die(source);
    }
    private void fall(ServerLevel w) {
        if (now() == Move.FALL || now() == Move.ASH) return;
        lanes.clear(); feathers.clear(); lights.clear(); snuffs = 0; poked.clear(); setNoGravity(false); setDeltaMovement(0, -.3, 0);
        act++; begin(Move.FALL); sound(SoundEvents.ENDER_DRAGON_DEATH, 4, 1.8f); shake(w, 32, 1, colour());
        for (var p : w.players()) if (p.distanceToSqr(this) < 72 * 72) p.sendSystemMessage(Emphasis.CHAT.of("It is **not dead yet**. {+Hit the coals} until they go out, or it comes back stronger."), true);
    }
    @Override protected void begin(int move) {
        // The fall leads into the egg, whoever ends it.
        super.begin(move == 0 && now() == Move.FALL ? Move.ASH.ordinal() : move);
        if (now() == Move.ASH) sound(SoundEvents.FIRE_EXTINGUISH, 4, .6f);
    }
    /** A blow on the coals. What counts is how often, not how hard, so anyone can help. */
    private boolean poke(ServerLevel w, DamageSource source, float amount) {
        if (!(source.getEntity() instanceof LivingEntity by) || by == this || amount <= 0 || poked.getOrDefault(by.getUUID(), 0) > tickCount) return false;
        poked.put(by.getUUID(), tickCount + 6); snuffs += isInWaterOrRain() ? 2 : 1; hurtTime = hurtDuration = 6; w.broadcastEntityEvent(this, (byte) 2);
        w.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1.8, getZ(), 14, .8, .6, .8, .03); w.sendParticles(ParticleTypes.LAVA, getX(), getY() + 1.6, getZ(), 5, .8, .5, .8, 0); sound(SoundEvents.FIRE_EXTINGUISH, 1.6f, 1.2f + snuffs * .04f);
        if (snuffs >= coals(w)) snuff(w);
        return true;
    }
    /** The coals are out: it wakes with nothing learned, and helpless. */
    void snuff(ServerLevel w) {
        lanes.clear(); feathers.clear(); lights.clear(); java.util.Arrays.fill(harm, 0); entityData.set(LEARNED, 0); setEnergy(0); setNoGravity(false);
        begin(Move.SNUFFED); setHealth(Math.max(Math.max(1, act < ACTS ? curtain() : 0), getHealth() - getMaxHealth() * .05f));
        sound(SoundEvents.FIRE_EXTINGUISH, 8, .5f); sound(SoundEvents.ENDER_DRAGON_HURT, 5, 1.6f); shake(w, 40, 2, 0xa39d9f); w.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 2, getZ(), 90, 1.6, 1.4, 1.6, .05);
        spawnAtLocation(w, new ItemStack(Mythical.STAGE_PLUME.get(), 1 + random.nextInt(3)));
    }
    private void rebirth(ServerLevel w) {
        int most = 0; for (int i = 1; i < harm.length; i++) if (harm[i] > harm[most]) most = i;
        java.util.Arrays.fill(harm, 0); if (most > 0) entityData.set(LEARNED, most);
        begin(Move.REBIRTH); setEnergy(energy() + 20); setHealth(Math.min(getMaxHealth(), getHealth() + getMaxHealth() * SECOND_WIND));
        if (most > 0) for (var p : w.players()) if (p.distanceToSqr(this) < 72 * 72) Voice.DANGER.say("It learned", "Encore is used to {-" + learned().word + "} now: they do **" + (int) (USED_TO * 100) + "% less**. {+Hit it with something else.}").from("Encore is reborn").to(p);
    }

    @Override protected float struck(ServerLevel w, Anatomy.Zone zone, float raw) {
        if (now() == Move.SNUFFED) return raw * 2;                                         // on top of the blow itself: triple
        float more = now() == Move.BOW ? raw * .5f : 0;
        if (zone != Anatomy.Zone.CRYSTAL || raw <= 0) return more;
        setEnergy(energy() - .5f); w.sendParticles(ParticleTypes.LAVA, heart().x, heart().y, heart().z, 4, .4, .4, .4, 0);
        return more + raw * .6f;                                                           // its heart is a weak spot: 1.6 times
    }

    @Override protected void tickDeath() {
        setNoGravity(false); deathTime++;
        if (!(level() instanceof ServerLevel w)) return;
        if (deathTime == 1) { lanes.clear(); feathers.clear(); lights.clear(); sound(SoundEvents.ENDER_DRAGON_DEATH, 6, 1.4f); }
        if (deathTime % 10 == 0 && deathTime < 90) w.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 2.5, getZ(), 24, 1.6, 1.4, 1.6, .02);
        if (deathTime == 96) { SpellFx.spawn(w, position(), SpellFx.PILLAR, GOLD, 3, 36, null, 80, Vfx.Theme.FIRE); shake(w, 64, 2, GOLD); sound(SoundEvents.FIRE_EXTINGUISH, 8, .4f); }
        if (deathTime >= 130 && !isRemoved()) { w.sendParticles(ParticleTypes.FLAME, getX(), getY() + 2, getZ(), 200, 3, 1.5, 3, .1); remove(RemovalReason.KILLED); }
    }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.PARROT_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.PHANTOM_HURT; }
    @Override public float getVoicePitch() { return .5f; }
    @Override protected float getSoundVolume() { return 2.5f; }

    @Override protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput out) { super.addAdditionalSaveData(out); out.putInt("Act", act); out.putInt("Learned", learned().ordinal()); }
    /** Saved in the air or as an egg, it is standing on its feet when the land loads again. */
    @Override protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput in) { super.readAdditionalSaveData(in); act = Mth.clamp(in.getIntOr("Act", 1), 1, ACTS); entityData.set(LEARNED, in.getIntOr("Learned", 0)); setNoGravity(false); }
}
