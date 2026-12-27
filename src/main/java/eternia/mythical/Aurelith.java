package eternia.mythical;

import eternia.combat.Anatomy;
import eternia.model.Animator;
import eternia.power.Element;
import eternia.power.Hit;
import eternia.vfx.ImpactFrame;
import eternia.vfx.SpellFx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Aurelith, the Living Hoard: a dragon that swallowed so much energy that it began to grow out of its back. Gold is the
 * energy (Light); violet is where it is packed so tightly that it has a pull of its own (Gravity).
 *
 * The whole fight is one bank account. Its energy climbs by itself, faster with every Deposit left standing, and a
 * Withdrawal calls them all home at once. At 100 it goes into Overdraft and, five seconds later, spends everything on
 * one blast that only solid cover softens. Breaking its crystals enough times empties the account instead: Bankrupt, it
 * lies helpless, loses a twentieth of its life outright and takes triple damage.
 *
 * It never breaks blocks. PROVISIONAL BALANCE: every number here is a first draft.
 */
public final class Aurelith extends MythicalBeast {
    enum Move {
        NONE(null, 0), BITE("bite", 28), CLAW("claw", 28), TAIL("tail", 36), SLAM("slam", 44), BREATH("breath", 80), DEPOSIT("cast", 40), WITHDRAW("cast", 40), MARGIN_CALL("roar", 60),
        OVERDRAFT("overdraft", 120), BANKRUPT("bankrupt", 180), EMERGE("emerge", 60), LANDING("landing", 24), ROAR("roar", 60);
        final String clip; final int ticks;
        Move(String clip, int ticks) { this.clip = clip; this.ticks = ticks; }
    }
    static final int GOLD = 0xffc93c, VIOLET = 0xb070ff;
    /** The woven surface that light effects wear. */
    private static final int LIGHT = eternia.power.Vfx.Theme.LIGHT.ordinal();
    public static final double HEALTH = 250_000, ATTACK = 400;
    /** Seconds from the start of Overdraft to the blast, how far it reaches, and how much of it solid cover lets through. */
    static final int FUSE = 100; static final double BLAST = 26; static final float COVERED = .2f;
    /** Crack points that bankrupt it: about 20 solid blows for one player, and half as many again for each ally. */
    static final float CRACKS = 20;
    private static final EntityDataAccessor<Boolean> AIRBORNE = SynchedEntityData.defineId(Aurelith.class, EntityDataSerializers.BOOLEAN);

    private int wait = 40, air, aloft, stuck, steep, alone, quarter = 4;
    float cracks;
    private Vec3 aim;
    private record Planting(Vec3 at, int when) { }
    private final List<Planting> plantings = new ArrayList<>();

    public Aurelith(EntityType<? extends Aurelith> type, Level level) { super(type, level); xpReward = 2000; }

    static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 1024).add(Attributes.ATTACK_DAMAGE, ATTACK).add(Attributes.KNOCKBACK_RESISTANCE, 1)
            .add(Attributes.MOVEMENT_SPEED, .28).add(Attributes.FOLLOW_RANGE, 72).add(Attributes.STEP_HEIGHT, 2.6);
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(AIRBORNE, false); }
    @Override public String beast() { return "aurelith"; }
    @Override public double trueHealth() { return HEALTH; }
    @Override protected int length(int move) { return Move.values()[move].ticks; }
    Move now() { return Move.values()[Mth.clamp(move(), 0, Move.values().length - 1)]; }
    void begin(Move m) { begin(m.ordinal()); }
    boolean airborne() { return entityData.get(AIRBORNE); }

    /** Heights and distances match the model (tools/generate_mythical_beasts.py), 16 pixels to a block. */
    @Override protected Part[] parts() {
        return new Part[]{new Part(this, Anatomy.Zone.HEAD, 2.4f, 2.2f, 4.7, -9.3), new Part(this, Anatomy.Zone.NECK, 2.2f, 2.6f, 4.4, -5.8), new Part(this, Anatomy.Zone.CRYSTAL, 3.4f, 3.8f, 5.3, -.6),
            new Part(this, Anatomy.Zone.TAIL, 2.2f, 2.2f, 1.7, 5.6), new Part(this, Anatomy.Zone.TAIL, 1.8f, 1.8f, .7, 9), new Part(this, Anatomy.Zone.CRYSTAL, 2.4f, 2.4f, .6, 13)};
    }
    /** Where the jaws are, for the breath: the breath pose carries the head low and forward. */
    Vec3 mouth() { return Anatomy.toWorld(this, 1f, 0, 2.9, -10); }
    Vec3 heart() { return Anatomy.toWorld(this, 1f, 0, now() == Move.BANKRUPT ? 5 : 7.4, -.7); }

    // ---- looks ------------------------------------------------------------------------------------------------
    @Override public void animate(Animator.Layer body, float ticks) {
        body.speed(1f, ticks);
        if (deathTime > 0) { body.play("death", ticks); return; }
        Move m = now();
        if (m != Move.NONE) { body.play(m.clip, ticks); return; }
        double dx = getX() - xo, dz = getZ() - zo, speed = Math.sqrt(dx * dx + dz * dz);
        if (airborne()) body.play(speed > .25 ? "fly" : "hover", ticks);
        else if (speed > .3) body.play("charge", ticks);
        else if (speed > .02) { body.play("walk", ticks); body.speed((float) Mth.clamp(speed / .12, .5, 1.8), ticks); }
        else body.play("idle", ticks);
    }
    @Override public void tick() {
        super.tick();
        if (!level().isClientSide() || deathTime > 0) return;
        // The fuller it is, the more spills out.
        if (random.nextFloat() < .15f + energy() / 130f) {
            Vec3 h = heart().add((random.nextDouble() - .5) * 4, (random.nextDouble() - .7) * 3, (random.nextDouble() - .5) * 5);
            level().addParticle(random.nextInt(3) == 0 ? ParticleTypes.WITCH : ParticleTypes.WAX_ON, h.x, h.y, h.z, 0, .6, 0);
        }
        if (now() == Move.OVERDRAFT) for (int i = 0; i < 5; i++) {   // everything nearby is dragged in
            double a = random.nextDouble() * Math.PI * 2, r = 6 + random.nextDouble() * 14; Vec3 h = heart(), at = h.add(Math.cos(a) * r, -random.nextDouble() * 6, Math.sin(a) * r), in = h.subtract(at).scale(.07);
            level().addParticle(ParticleTypes.END_ROD, at.x, at.y, at.z, in.x, in.y, in.z);
        }
    }

    // ---- behaviour --------------------------------------------------------------------------------------------
    @Override protected boolean untouchable() { return now() == Move.EMERGE; }

    @Override protected void think(ServerLevel w) {
        if (tickCount % 10 == 0) choose(w);
        account(w);
        for (var it = plantings.iterator(); it.hasNext(); ) { var p = it.next(); if (tickCount >= p.when) { it.remove(); erupt(w, p.at); } }
        LivingEntity t = getTarget();
        if (now() != Move.NONE) {
            if (!airborne()) halt();
            act(w, t);
        } else if (airborne()) fly(w, t);
        else walk(w, t);
        setYHeadRot(getYRot());
    }

    private void choose(ServerLevel w) {
        LivingEntity best = null; double near = 72 * 72;
        for (Player p : w.players()) if (fair(p) && p.distanceToSqr(this) < near) { near = p.distanceToSqr(this); best = p; }
        if (best == null && fair(getLastHurtByMob()) && distanceToSqr(getLastHurtByMob()) < 72 * 72) best = getLastHurtByMob();
        setTarget(best);
        alone = best != null ? 0 : alone + 10;
        if (alone >= 6000) {   // five minutes with nobody to collect from: it sinks back into the ground
            w.sendParticles(ParticleTypes.WAX_ON, getX(), getY() + 3, getZ(), 120, 3, 3, 3, 4);
            discard();
        }
    }

    private void account(ServerLevel w) {
        Move m = now();
        store.setColor(m == Move.OVERDRAFT ? BossEvent.BossBarColor.RED : m == Move.BANKRUPT ? BossEvent.BossBarColor.WHITE : BossEvent.BossBarColor.PURPLE);
        store.setName(Component.literal(m == Move.OVERDRAFT ? "OVERDRAFT: get behind something solid, or break its crystals" : m == Move.BANKRUPT ? "Bankrupt" : "Savings " + (int) energy() + "%"));
        if (m == Move.BANKRUPT || m == Move.OVERDRAFT || m == Move.EMERGE || getTarget() == null || tickCount % 20 != 0) return;
        setEnergy(energy() + (.7f + .12f * deposits(w).size()) * (getHealth() < getMaxHealth() / 2 ? 1.4f : 1f));
    }

    private List<Deposit> deposits(ServerLevel w) { return w.getEntitiesOfClass(Deposit.class, getBoundingBox().inflate(48), LivingEntity::isAlive); }

    /** Turns toward a point by at most {@code most} degrees and returns how far off it still is. */
    private float face(Vec3 at, float most) {
        float want = (float) Math.toDegrees(Mth.atan2(at.z - getZ(), at.x - getX())) - 90f, off = Mth.wrapDegrees(want - getYRot());
        setYRot(getYRot() + Mth.clamp(off, -most, most));
        return Math.abs(Mth.wrapDegrees(want - getYRot()));
    }
    private void halt() { setDeltaMovement(getDeltaMovement().multiply(.4, 1, .4)); }

    private void walk(ServerLevel w, LivingEntity t) {
        setNoGravity(false);
        if (t == null) { halt(); return; }
        double dist = Math.sqrt(distanceToSqr(t.getX(), getY(), t.getZ()));
        float off = face(t.position(), 3.5f);
        if (energy() >= 100) { begin(Move.OVERDRAFT); sound(SoundEvents.WARDEN_SONIC_CHARGE, 4, .5f); return; }
        int left = (int) Math.ceil(getHealth() / getMaxHealth() * 4);
        if (left < quarter) { quarter = left; rise(w); return; }          // it takes to the air at each lost quarter
        if (--wait <= 0 && pick(w, t, dist, off)) { wait = energy() > 70 ? 14 : 26; return; }
        if (dist > 8.5 && off < 60) {
            double speed = dist > 26 ? .42 : .2; Vec3 look = Vec3.directionFromRotation(0, getYRot());
            setDeltaMovement(look.x * speed, isInWater() ? .12 : getDeltaMovement().y, look.z * speed);
            stuck = horizontalCollision ? stuck + 1 : Math.max(0, stuck - 1);
            if (stuck > 40) { stuck = 0; rise(w); }
        } else halt();
        // Someone far above or below it can only be reached by air.
        steep = Math.abs(t.getY() - getY()) > 9 ? steep + 1 : 0;
        if (steep > 60) { steep = 0; rise(w); }
    }

    private boolean pick(ServerLevel w, LivingEntity t, double dist, float off) {
        if (off > 110 && dist < 16) { begin(Move.TAIL); return true; }
        if (off > 35) return false;
        int standing = deposits(w).size(), roll = random.nextInt(100);
        if (standing >= 4 && roll < 55) begin(Move.WITHDRAW);
        else if (dist < 12.5 && roll < 70) begin(roll < 25 ? Move.BITE : roll < 48 ? Move.CLAW : Move.SLAM);
        else if (dist < 30 && dist > 7 && roll < 45 && standing < 9) begin(Move.DEPOSIT);
        else if (dist < 28 && roll < 62) begin(Move.MARGIN_CALL);
        else if (dist < 38) begin(Move.BREATH);
        else return false;
        aim = t.getBoundingBox().getCenter();
        return true;
    }

    /** What happens at each moment of the current move. The clips say when the blow should land. */
    private void act(ServerLevel w, LivingEntity t) {
        int k = moveTicks; Vec3 look = Vec3.directionFromRotation(0, getYRot());
        switch (now()) {
            case BITE -> { if (k < 9 && t != null) face(t.position(), 4); if (k == 14) { sound(SoundEvents.RAVAGER_ATTACK, 3, .6f); hitAround(w, position().add(look.scale(10)).add(0, 3, 0), 3.8, 1f, .8); } }
            case CLAW -> { if (k < 9 && t != null) face(t.position(), 4); if (k == 14) { sound(SoundEvents.PLAYER_ATTACK_SWEEP, 3, .5f); hitAround(w, position().add(look.scale(6)).add(0, 1.5, 0), 5, .8f, 1.4);
                SpellFx.spawn(w, position().add(look.scale(5)).add(0, 1.4, 0), SpellFx.SLASH_FAN, GOLD, 5, 10, look, 5); } }
            case TAIL -> { if (k == 18) { sound(SoundEvents.PLAYER_ATTACK_SWEEP, 3, .4f); hitAround(w, position().subtract(look.scale(9)).add(0, 1.5, 0), 7.5, .9f, 2); } }
            case SLAM -> { if (k < 16 && t != null) face(t.position(), 3); if (k == 27) quake(w, position().add(look.scale(3)), 11, 1.1f); }
            case LANDING -> { if (k == 2) quake(w, position(), 10, 1f); }
            case DEPOSIT -> { if (k == 16) { sound(SoundEvents.AMETHYST_BLOCK_CHIME, 4, .5f); invest(w, 3); } }
            case WITHDRAW -> { if (k == 16) withdraw(w); }
            case MARGIN_CALL -> {
                if (k == 14) { sound(SoundEvents.ENDER_DRAGON_GROWL, 5, .6f); SpellFx.spawn(w, position().add(0, .2, 0), SpellFx.VORTEX, VIOLET, 22, 34, null, 0); }
                if (k >= 16 && k <= 46) for (LivingEntity e : foes(w, 28)) {
                    Vec3 in = position().add(look.scale(6)).subtract(e.position()); if (in.length() < 4) continue;
                    Vec3 pull = in.normalize().scale(.13); e.push(pull.x, e.onGround() ? .05 : pull.y * .3, pull.z); shove(e);
                }
                if (k == 50) { begin(Move.SLAM); moveTicks = 6; }
            }
            case BREATH -> breathe(w, t, k);
            case OVERDRAFT -> overdraft(w, k);
            case EMERGE -> {
                if (k % 4 == 0 && k < 34) { quakeDust(w, 5 + k * .12); sound(SoundEvents.WARDEN_EMERGE, 2, .6f); }
                if (k == 30) { sound(SoundEvents.ENDER_DRAGON_GROWL, 8, .5f); SpellFx.spawn(w, position(), SpellFx.RING, GOLD, 22, 24, null, 0); shake(w, 48, 3, GOLD); announce(w); }
            }
            case ROAR -> {
                if (k == 16) { sound(SoundEvents.ENDER_DRAGON_GROWL, 6, .6f); SpellFx.spawn(w, position(), SpellFx.RING, VIOLET, 18, 20, null, 0); }
                if (k == 40) lift();
            }
            default -> { }
        }
    }

    /** A beam of molten gold that chases its target slowly enough to outrun, and leaves a Deposit where it lingers. */
    private void breathe(ServerLevel w, LivingEntity t, int k) {
        if (aim == null) aim = position().add(Vec3.directionFromRotation(0, getYRot()).scale(26));
        if (t != null) {
            Vec3 to = t.getBoundingBox().getCenter().subtract(aim);
            aim = to.length() < .34 ? aim.add(to) : aim.add(to.normalize().scale(.34));
            face(aim, 2.2f);
        }
        if (k == 1) sound(SoundEvents.BEACON_POWER_SELECT, 4, .5f);
        if (k < 22 || k > 70) return;
        Vec3 from = mouth(), dir = aim.subtract(from).normalize(), far = from.add(dir.scale(42));
        Vec3 end = w.clip(new ClipContext(from, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
        if (k % 2 == 0) {
            float len = (float) end.distanceTo(from);
            SpellFx.spawn(w, from, SpellFx.BEAM, GOLD, 1.7f, 5, dir, len);
            SpellFx.spawn(w, from, SpellFx.BEAM, 0xfff0b0, .8f, 5, dir, len);
            w.sendParticles(ParticleTypes.WAX_ON, end.x, end.y, end.z, 6, .6, .4, .6, 3);
        }
        if (k % 10 == 2) sound(SoundEvents.FIRECHARGE_USE, 3, .5f);
        if (k % 5 == 0) for (LivingEntity e : foes(w, 46)) if (gap(e.getBoundingBox(), from, end) < 1.3) burn(w, e, .35f);
        if (k == 34 || k == 58) plantings.add(new Planting(ground(w, end), tickCount + 4));
    }

    /** Distance from the middle of a box to a line, less half the box. */
    static double gap(AABB box, Vec3 a, Vec3 b) {
        Vec3 c = box.getCenter(), ab = b.subtract(a); double s = ab.lengthSqr() < 1e-6 ? 0 : Mth.clamp(c.subtract(a).dot(ab) / ab.lengthSqr(), 0, 1);
        return Math.max(0, c.distanceTo(a.add(ab.scale(s))) - (box.getXsize() + box.getYsize()) / 4);
    }

    // ---- the account --------------------------------------------------------------------------------------------
    /** Marks ground under each foe, and near them, where a Deposit will burst up a second later. */
    private void invest(ServerLevel w, int each) {
        int room = 12 - deposits(w).size() - plantings.size();
        for (LivingEntity e : foes(w, 40)) for (int i = 0; i < each && room-- > 0; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = i == 0 ? 0 : 3 + random.nextDouble() * 5;
            Vec3 at = ground(w, e.position().add(Math.cos(a) * r, 1, Math.sin(a) * r));
            SpellFx.spawn(w, at, SpellFx.CIRCLE, GOLD, 2f, 24, null, 0);
            plantings.add(new Planting(at, tickCount + 22 + i * 3));
        }
    }
    private void erupt(ServerLevel w, Vec3 at) {
        Deposit d = Mythical.DEPOSIT.get().create(w, EntitySpawnReason.MOB_SUMMONED);
        if (d == null) return;
        d.snapTo(at.x, at.y, at.z, random.nextFloat() * 360, 0);
        w.addFreshEntity(d);
        w.playSound(null, d.blockPosition(), SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.HOSTILE, 2f, .5f);
        for (LivingEntity e : foes(w, 60)) if (e.distanceToSqr(at) < 2.4 * 2.4 && burn(w, e, .6f)) { e.push(0, .7, 0); shove(e); }
    }
    /** Calls every Deposit home. The gold flies straight to its heart, through anyone in the way. */
    void withdraw(ServerLevel w) {
        sound(SoundEvents.BEACON_ACTIVATE, 5, .7f);
        for (Deposit d : deposits(w)) {
            Vec3 from = d.position().add(0, 1, 0), to = heart();
            SpellFx.spawn(w, from, SpellFx.BEAM, GOLD, .55f, 14, to.subtract(from), (float) to.distanceTo(from));
            for (LivingEntity e : foes(w, 56)) if (gap(e.getBoundingBox(), from, to) < .8) burn(w, e, .5f);
            d.shatter(w);
            setEnergy(energy() + 8); heal(getMaxHealth() * .005f);
        }
    }
    private void overdraft(ServerLevel w, int k) {
        if (k == 1) SpellFx.spawn(w, position(), SpellFx.CIRCLE, VIOLET, (float) BLAST, FUSE, null, 0);
        if (k % 20 == 0 && k < FUSE) { sound(SoundEvents.WARDEN_HEARTBEAT, 6, .6f + k * .008f); SpellFx.spawn(w, heart(), SpellFx.SPHERE, GOLD, 2.5f + k * .035f, 18, null, 0, LIGHT); }
        if (k != FUSE) return;
        sound(SoundEvents.GENERIC_EXPLODE.value(), 10, .5f); sound(SoundEvents.TRIDENT_THUNDER.value(), 10, .6f);
        SpellFx.spawn(w, heart(), SpellFx.DOME, GOLD, (float) BLAST, 26, null, 0, LIGHT); SpellFx.spawn(w, position(), SpellFx.RING, VIOLET, (float) BLAST * 1.3f, 26, null, 0);
        SpellFx.spawn(w, position(), SpellFx.PILLAR, GOLD, 5, 30, null, 70); SpellFx.spawn(w, heart(), SpellFx.FLASH, GOLD, 9, 16, null, 0);
        shake(w, 64, 3, GOLD);
        for (LivingEntity e : foes(w, BLAST)) {
            boolean open = seen(w, e);
            if (burn(w, e, 4f * (open ? 1 : COVERED))) fling(e, position(), open ? 2.6 : .6, .7);
        }
        setEnergy(0); cracks = 0;
    }
    /** Whether the blast reaches this one: any clear line from the heart to its eyes or its middle. */
    private boolean seen(ServerLevel w, LivingEntity e) {
        for (Vec3 at : new Vec3[]{e.getEyePosition(), e.getBoundingBox().getCenter()})
            if (w.clip(new ClipContext(heart(), at, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == net.minecraft.world.phys.HitResult.Type.MISS) return true;
        return false;
    }

    @Override protected float struck(ServerLevel w, Anatomy.Zone zone, float raw) {
        if (now() == Move.BANKRUPT) return raw * 2;                                   // on top of the blow itself: triple
        if (zone != Anatomy.Zone.CRYSTAL || raw <= 0) return 0;
        // Counted in blows, not in health, so weak and strong fighters can both break it.
        cracks += Mth.clamp(raw / 60f, .3f, 3f) * (now() == Move.OVERDRAFT ? 2 : 1);
        w.sendParticles(ParticleTypes.WAX_ON, heart().x, heart().y, heart().z, 14, 1.4, 1.2, 1.4, 4);
        sound(SoundEvents.AMETHYST_BLOCK_BREAK, 2, .5f + cracks * .03f);
        long allies = w.players().stream().filter(p -> fair(p) && p.distanceToSqr(this) < 48 * 48).count();
        if (cracks >= CRACKS * (1 + .5f * Math.max(0, allies - 1))) bankrupt(w);
        return raw * .6f;                                                              // crystal is a weak spot: 1.6 times
    }
    void bankrupt(ServerLevel w) {
        cracks = 0; setEnergy(0); plantings.clear(); ground();
        begin(Move.BANKRUPT);
        setHealth(Math.max(1, getHealth() - getMaxHealth() * .05f));
        sound(SoundEvents.GLASS_BREAK, 8, .4f); sound(SoundEvents.ENDER_DRAGON_HURT, 6, .5f);
        SpellFx.spawn(w, heart(), SpellFx.FLASH, VIOLET, 6, 14, null, 0); shake(w, 40, 2, VIOLET);
        spawnAtLocation(w, new ItemStack(Mythical.SPARE_CHANGE.get(), 1 + random.nextInt(3)));
    }

    // ---- wings ------------------------------------------------------------------------------------------------
    /** Roars, then takes off at the end of the roar. */
    private void rise(ServerLevel w) { begin(Move.ROAR); }
    private void lift() { begin(Move.NONE); entityData.set(AIRBORNE, true); setNoGravity(true); air = 260; aloft = 0; setDeltaMovement(0, .9, 0); }
    private void ground() { entityData.set(AIRBORNE, false); setNoGravity(false); air = 0; }

    private void fly(ServerLevel w, LivingEntity t) {
        setNoGravity(true); fallDistance = 0; aloft++;
        Vec3 want;
        if (--air > 0 && t != null) {                                                  // circle overhead, sowing Deposits
            double a = Mth.atan2(getZ() - t.getZ(), getX() - t.getX()) + .32;
            want = new Vec3(t.getX() + Math.cos(a) * 19, Math.max(t.getY() + 13, floor(w, position()) + 9), t.getZ() + Math.sin(a) * 19);
            if (air % 45 == 0) invest(w, 2);
        } else {                                                                       // come down beside the target
            Vec3 near = t == null ? position() : t.position().add(position().subtract(t.position()).multiply(1, 0, 1).normalize().scale(7));
            boolean over = position().multiply(1, 0, 1).distanceTo(near.multiply(1, 0, 1)) < 5 || aloft > 700;
            want = new Vec3(near.x, over ? floor(w, position()) - 2 : Math.max(getY(), floor(w, near) + 8), near.z);
            if (over && (onGround() || verticalCollisionBelow || aloft > 900)) { ground(); begin(Move.LANDING); return; }
        }
        Vec3 to = want.subtract(position()); double far = to.length();
        Vec3 push = far < .01 ? Vec3.ZERO : to.scale(Math.min(.62, far * .08) / far);
        setDeltaMovement(getDeltaMovement().scale(.86).add(push.scale(.18)));
        Vec3 v = getDeltaMovement();
        if (v.horizontalDistanceSqr() > .02) face(position().add(v), 5); else if (t != null) face(t.position(), 5);
    }
    private static double floor(ServerLevel w, Vec3 at) { return w.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(at.x), Mth.floor(at.z)); }
    /** The first solid ground under a point, so Deposits grow on floors and not on roofs. */
    private Vec3 ground(ServerLevel w, Vec3 at) {
        return w.clip(new ClipContext(at.add(0, .6, 0), at.subtract(0, 24, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
    }

    // ---- blows ------------------------------------------------------------------------------------------------
    private List<LivingEntity> foes(ServerLevel w, double range) {
        return w.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range), e -> fair(e) && e != this && !(e instanceof Deposit) && !(e instanceof MythicalBeast) && e.distanceTo(this) <= range + getBbWidth() / 2);
    }
    private void hitAround(ServerLevel w, Vec3 at, double r, float times, double knock) {
        for (LivingEntity e : foes(w, 24)) if (e.getBoundingBox().distanceToSqr(at) <= r * r
            && e.hurtServer(w, damageSources().mobAttack(this), (float) (getAttributeValue(Attributes.ATTACK_DAMAGE) * times))) fling(e, position(), knock, .35);
    }
    /** Energy damage: Light, since the gold is its energy. */
    private boolean burn(ServerLevel w, LivingEntity e, float times) {
        var source = damageSources().indirectMagic(this, this); Hit.of(source).element(Element.LIGHT);
        return e.hurtServer(w, source, (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * times);
    }
    private static void fling(LivingEntity e, Vec3 from, double strength, double up) {
        Vec3 away = e.position().subtract(from).multiply(1, 0, 1); away = away.lengthSqr() < .01 ? new Vec3(1, 0, 0) : away.normalize();
        e.push(away.x * strength, up, away.z * strength); shove(e);
    }
    private void quake(ServerLevel w, Vec3 at, double r, float times) {
        sound(SoundEvents.GENERIC_EXPLODE.value(), 5, .6f); quakeDust(w, r * .7);
        SpellFx.spawn(w, at, SpellFx.RING, GOLD, (float) r, 14, null, 0); SpellFx.spawn(w, at, SpellFx.FRACTURE, GOLD, (float) r * .8f, 26, null, 0); shake(w, 20, 2, GOLD);
        for (LivingEntity e : foes(w, r + 4)) if (e.position().distanceTo(at) < r && e.getY() < at.y + 3) {   // jump or fly over it
            if (e.hurtServer(w, damageSources().mobAttack(this), (float) (getAttributeValue(Attributes.ATTACK_DAMAGE) * times))) fling(e, at, .9, .75);
        }
    }
    private void quakeDust(ServerLevel w, double r) {
        var under = w.getBlockState(blockPosition().below());
        if (!under.isAir()) w.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, under), getX(), getY() + .3, getZ(), 90, r * .5, .3, r * .5, .3);
    }
    private void sound(SoundEvent s, float volume, float pitch) { playSound(s, volume, pitch); }
    private void shake(ServerLevel w, double range, int strength, int rgb) {
        for (ServerPlayer p : w.players()) if (p.distanceToSqr(this) < range * range) PacketDistributor.sendToPlayer(p, new ImpactFrame(strength, rgb));
    }
    private void announce(ServerLevel w) {
        for (ServerPlayer p : w.players()) if (p.distanceToSqr(this) < 96 * 96) {
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(Component.literal("The Living Hoard").withStyle(ChatFormatting.LIGHT_PURPLE)));
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(Component.literal("AURELITH").withStyle(ChatFormatting.GOLD)));
        }
    }

    // ---- the end ----------------------------------------------------------------------------------------------
    @Override protected void tickDeath() {
        setNoGravity(false); deathTime++;
        if (!(level() instanceof ServerLevel w)) return;
        if (deathTime == 1) { plantings.clear(); deposits(w).forEach(d -> d.shatter(w)); sound(SoundEvents.ENDER_DRAGON_DEATH, 6, .7f); }
        if (deathTime % 9 == 0 && deathTime < 60) SpellFx.spawn(w, heart(), SpellFx.FLASH, deathTime % 2 == 0 ? GOLD : VIOLET, 2 + deathTime * .07f, 10, null, 0);
        if (deathTime == 62) { SpellFx.spawn(w, position(), SpellFx.PILLAR, GOLD, 4, 40, null, 90); shake(w, 64, 3, GOLD); sound(SoundEvents.GLASS_BREAK, 8, .3f); }
        if (deathTime >= 130 && !isRemoved()) { w.sendParticles(ParticleTypes.WAX_ON, getX(), getY() + 2, getZ(), 200, 4, 1.5, 4, 5); remove(RemovalReason.KILLED); }
    }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENDER_DRAGON_AMBIENT; }
    @Override protected SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource s) { return SoundEvents.DEEPSLATE_HIT; }
    @Override public float getVoicePitch() { return .55f; }
    @Override protected float getSoundVolume() { return 2.5f; }

    @Override protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput out) { super.addAdditionalSaveData(out); out.putFloat("Cracks", cracks); out.putInt("Quarter", quarter); out.putInt("Air", airborne() ? Math.max(1, air) : 0); }
    @Override protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput in) {
        super.readAdditionalSaveData(in); cracks = in.getFloatOr("Cracks", 0f); quarter = in.getIntOr("Quarter", 4); air = in.getIntOr("Air", 0); entityData.set(AIRBORNE, air > 0);
    }
}
