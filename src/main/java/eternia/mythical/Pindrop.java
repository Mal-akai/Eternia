package eternia.mythical;

import eternia.combat.Anatomy;
import eternia.model.Animator;
import eternia.power.Element;
import eternia.text.Emphasis;
import eternia.vfx.SpellFx;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.GameEventTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import eternia.power.Vfx;

/**
 * Pindrop, the Big Quiet: a giant of sculk and old bones with ears like sails and no eyes at all. What no other beast can
 * do: it fights by ear. It never knows where anyone is, only where it last heard them, and it strikes there. Sneaking,
 * wool underfoot and standing still make no sound. A snowball that lands somewhere else does.
 *
 * Its second bar is the Racket it has had to listen to. A full one means The Hush: it takes every sound out of the air and
 * listens for eight seconds, and whatever still makes a noise is shrieked at. But its ears are wide open then, and a real
 * din (bells, note blocks, explosions, everybody at once) deafens it.
 *
 * PROVISIONAL BALANCE: every number here is a first draft.
 */
public final class Pindrop extends MythicalBeast {
    enum Move {
        NONE(null, 0), KNUCKLE("knuckle", 26), CLAP("clap", 32), POUNCE("pounce", 44), CAGE("cage", 36), PING("ping", 32), SHRIEK("shriek", 24),
        HUSH("hush", 160), DEAF("deaf", 160), WAIL("dark", 40), ARRIVE("arrive", 64);
        final String clip; final int ticks;
        Move(String clip, int ticks) { this.clip = clip; this.ticks = ticks; }
    }
    static final int SOUL = 0x48e0cc, VEIL = 0x9f84c6, WARN = 0xe2402b, BONE = 0xd6c8a2;
    /** How far it hears, how long it remembers where a noise was, and how much of a noise becomes Racket. */
    static final double EARSHOT = 48; static final int FRESH = 60; static final float RACKET = .2f;
    /** The Hush: how far sound is gone, the first moments that are free, and how much noise in one Hush deafens it. */
    static final double STILL = 32; static final int GRACE = 30; static final float DIN = 40;
    /** After being deafened its ears still ring: no Racket and no Hush for this many ticks. */
    static final int RINGING = 500;
    /** How loud things are. A step is 1. */
    private static final float BLOW = 3, SPELL = 4;

    private record Heard(Vec3 at, int when) { }
    private record Later(Vec3 at, int when) { }
    private final Map<UUID, Heard> heard = new HashMap<>();
    private final Map<Object, Integer> quiet = new HashMap<>(), rung = new HashMap<>(), shrieked = new HashMap<>();
    private final List<Later> shrieks = new ArrayList<>(), cages = new ArrayList<>();
    private Vec3 lure, mark, from;
    private int lured, wait = 40, silent, stuck, outbursts, ringing;
    private float din;

    public Pindrop(EntityType<? extends Pindrop> type, Level level) { super(type, level); xpReward = 2000; }

    static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 1024).add(Attributes.ATTACK_DAMAGE, ATTACK).add(Attributes.KNOCKBACK_RESISTANCE, 1)
            .add(Attributes.MOVEMENT_SPEED, .3).add(Attributes.FOLLOW_RANGE, 72).add(Attributes.STEP_HEIGHT, 2.1);
    }
    @Override public String beast() { return "pindrop"; }
    @Override public double trueHealth() { return HEALTH; }
    @Override protected Element element() { return Element.SOUND; }
    @Override protected int length(int move) { return Move.values()[move].ticks; }
    @Override Enum<?>[] moves() { return Move.values(); }
    @Override void breakOpen(ServerLevel w) { deafen(w); }
    Move now() { return Move.values()[Mth.clamp(move(), 0, Move.values().length - 1)]; }
    void begin(Move m) { begin(m.ordinal()); }
    int outbursts() { return outbursts; }
    float din() { return din; }
    /** Where it thinks this one is, or null. */
    Vec3 thinks(Entity e) { var h = heard.get(e.getUUID()); return h == null ? null : h.at; }

    /** Heights and distances match the model (tools/generate_mythical_bone.py), 16 pixels to a block. */
    @Override protected Part[] parts() {
        Part[] row = {new Part(this, Anatomy.Zone.HEAD, 2.3f, 2.5f, 4.1, -2.6), new Part(this, Anatomy.Zone.CRYSTAL, 1.9f, 1.7f, 2.4, -1.75),
            new Part(this, Anatomy.Zone.LEGS, 1.9f, 3.4f, 0, -1.6), new Part(this, Anatomy.Zone.LEGS, 1.9f, 3.4f, 0, -1.6), new Part(this, Anatomy.Zone.TAIL, 1.6f, 1.6f, 1.2, 3.8)};
        row[2].x = 2.9; row[3].x = -2.9; return row;                                       // made in this order, or their ids do not match
    }
    private Vec3 mouth() { return Anatomy.toWorld(this, 1f, 0, 4.4, -3.2); }
    private Vec3 drum() { return Anatomy.toWorld(this, 1f, 0, 3.6, -2.4); }

    // ---- hearing ----------------------------------------------------------------------------------------------
    private static final Set<Pindrop> LISTENING = ConcurrentHashMap.newKeySet();
    static void install() {
        NeoForge.EVENT_BUS.addListener((VanillaGameEvent e) -> { if (!LISTENING.isEmpty() && !e.isCanceled() && e.getLevel() instanceof ServerLevel w) sounded(w, e); });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> LISTENING.clear());
    }
    @Override public void onAddedToLevel() { super.onAddedToLevel(); if (!level().isClientSide()) LISTENING.add(this); }
    @Override public void onRemovedFromLevel() { super.onRemovedFromLevel(); LISTENING.remove(this); }

    /** How loud something is that happened in the world, or 0 for what makes no sound. */
    static float loudness(ServerLevel w, Holder<GameEvent> what, Vec3 at) {
        if (what.is(GameEvent.BLOCK_CHANGE) && w.getBlockState(BlockPos.containing(at)).getBlock() instanceof BellBlock || what.is(GameEvent.INSTRUMENT_PLAY)) return 14;
        if (what.is(GameEvent.EXPLODE) || what.is(GameEvent.LIGHTNING_STRIKE)) return 12;
        if (what.is(GameEvent.NOTE_BLOCK_PLAY)) return 8;
        if (what.is(GameEvent.JUKEBOX_PLAY)) return 4;
        if (what.is(GameEvent.STEP) || what.is(GameEvent.SWIM)) return 1;
        return what.is(GameEventTags.VIBRATIONS) ? 2 : 0;
    }
    private static void sounded(ServerLevel w, VanillaGameEvent e) {
        float loud = loudness(w, e.getVanillaEvent(), e.getEventPosition()); Entity by = e.getCause(); if (loud <= 0) return;
        if (by != null && (by.dampensVibrations() || by.isSteppingCarefully() && e.getVanillaEvent().is(GameEventTags.IGNORE_VIBRATIONS_SNEAKING))) return;
        var under = e.getContext().affectedState(); if (under != null && under.is(net.minecraft.tags.BlockTags.DAMPENS_VIBRATIONS)) return;
        if (by instanceof ServerPlayer p && Quiet.hushed(p) && (e.getVanillaEvent().is(GameEvent.STEP) || e.getVanillaEvent().is(GameEvent.HIT_GROUND))) return;
        // A bell or a note block is heard where it hangs, not where whoever rang it stands.
        boolean thing = loud >= 4 && !e.getVanillaEvent().is(GameEvent.INSTRUMENT_PLAY) || by instanceof Projectile || by instanceof PrimedTnt;
        if (!thing && !(by instanceof LivingEntity)) return;
        for (Pindrop b : LISTENING) if (b.level() == w && b.distanceToSqr(e.getEventPosition()) < EARSHOT * EARSHOT) b.hear(w, thing ? null : (LivingEntity) by, e.getEventPosition(), loud);
    }
    /** A player used a skill. That is never quiet. */
    public static void overhear(ServerPlayer p) { for (Pindrop b : LISTENING) if (b.level() == p.level() && b.distanceToSqr(p) < EARSHOT * EARSHOT) b.hear(p.level(), p, p.position(), SPELL); }

    /** One noise: by someone, or by a thing when {@code by} is null. */
    void hear(ServerLevel w, LivingEntity by, Vec3 at, float loud) {
        Move m = now(); if (m == Move.DEAF || m == Move.ARRIVE || isDeadOrDying() || isRemoved()) return;
        if (by != null && (by == this || ranked(by) || !fair(by) || !(by instanceof Player || by == getLastHurtByMob() || by instanceof OwnableEntity pet && pet.getOwner() instanceof Player))) return;
        Object key = by != null ? by.getUUID() : BlockPos.containing(at);
        if (by != null) heard.put(by.getUUID(), new Heard(at, tickCount));          // it always knows where; it only minds how much now and then
        else { lure = at; lured = tickCount + 100; }
        String beat = key + (loud <= 1 ? " step" : "");
        if (quiet.getOrDefault(beat, 0) > tickCount) return;
        quiet.put(beat, tickCount + (by == null ? 10 : loud <= 1 ? 8 : 5));
        if (m == Move.HUSH) { if (moveTicks > GRACE) disturb(w, key, at, loud, by == null); return; }
        if (getTarget() != null && ringing <= 0) setEnergy(energy() + loud * RACKET / share(w));
    }
    /** Everyone in a group is a little less loud, so a crowd does not drown it in seconds. */
    private float share(ServerLevel w) { return 1 + .3f * (fighters(w) - 1); }
    /** A noise in the Hush: it answers, and it hurts its ears. The same bell counts half as much each time. */
    private void disturb(ServerLevel w, Object key, Vec3 at, float loud, boolean thing) {
        int times = thing ? rung.merge(key, 1, Integer::sum) - 1 : 0;
        din += loud / (1 << Math.min(times, 8)) / share(w);
        if (loud >= 4) { Vec3 d = drum(); w.sendParticles(ParticleTypes.SCULK_SOUL, d.x, d.y, d.z, (int) loud, .8, .8, .8, .05); }
        if (din >= DIN) { deafen(w); return; }
        if (shrieked.getOrDefault(key, 0) <= tickCount) { shrieked.put(key, tickCount + 20); aimShriek(w, at, 12); }
    }
    @Override protected boolean notices(Player p) { var h = heard.get(p.getUUID()); return h != null && tickCount - h.when < 40; }

    /** The place it would strike now: the newest odd noise, or the nearest one it has heard lately. */
    private Vec3 ear() {
        if (lure != null && tickCount < lured) return lure;
        Vec3 best = null; for (Heard h : heard.values()) if (tickCount - h.when <= FRESH && (best == null || h.at.distanceToSqr(position()) < best.distanceToSqr(position()))) best = h.at;
        return best;
    }
    private List<Vec3> ears(int most) { return heard.values().stream().filter(h -> tickCount - h.when <= FRESH).sorted(java.util.Comparator.comparingInt((Heard h) -> -h.when)).limit(most).map(Heard::at).toList(); }
    /** Struck where the noise was: whatever it was, it is not there any more. */
    private void forget(Vec3 at, double r) { if (lure != null && lure.distanceTo(at) < r + 2) lure = null; heard.values().removeIf(h -> tickCount - h.when > 14 && h.at.distanceTo(at) < r); }

    // ---- looks ------------------------------------------------------------------------------------------------
    @Override public String glowPath() { return now() == Move.DEAF ? "textures/entity/mythical/pindrop_glow_0.png" : now() == Move.HUSH ? "textures/entity/mythical/pindrop_glow_3.png" : super.glowPath(); }
    @Override public void animate(Animator.Layer body, float ticks) {
        body.speed(1f, ticks);
        if (deathTime > 0) { body.play("death", ticks); return; }
        if (now() != Move.NONE) { body.play(now().clip, ticks); return; }
        double dx = getX() - xo, dz = getZ() - zo, speed = Math.sqrt(dx * dx + dz * dz);
        if (speed > .32) body.play("dash", ticks);
        else if (speed > .02) { body.play("walk", ticks); body.speed((float) Mth.clamp(speed / .2, .5, 1.6), ticks); }
        else body.play("idle", ticks);
    }
    @Override public void tick() {
        super.tick();
        if (!level().isClientSide()) return;
        if (now() == Move.DEAF && random.nextInt(3) == 0) level().addParticle(ParticleTypes.NOTE, getRandomX(1), getY() + 6 + random.nextDouble() * 2, getRandomZ(1), random.nextDouble(), 0, 0);
        else if (random.nextInt(now() == Move.HUSH ? 2 : 8) == 0) level().addParticle(ParticleTypes.SCULK_SOUL, getRandomX(1), getY() + 1 + random.nextDouble() * 5, getRandomZ(1), 0, .04, 0);
    }

    // ---- behaviour --------------------------------------------------------------------------------------------
    @Override protected boolean untouchable() { return now() == Move.ARRIVE; }

    @Override protected void think(ServerLevel w) {
        if (tickCount % 10 == 0) choose(w, ParticleTypes.SCULK_SOUL);
        if (isRemoved()) return;
        if (ringing > 0) ringing--;
        if (tickCount % 100 == 0) { heard.values().removeIf(h -> tickCount - h.when > 200); quiet.values().removeIf(t -> t <= tickCount); shrieked.values().removeIf(t -> t <= tickCount); }
        bars(); due(w);
        LivingEntity t = getTarget(); Move m = now();
        if (outbursts < 3 && m != Move.DEAF && m != Move.ARRIVE && m != Move.POUNCE && m != Move.WAIL && m != Move.HUSH && getHealth() <= getMaxHealth() * (3 - outbursts) / 4f) { outbursts++; begin(Move.WAIL); }
        if (now() == Move.NONE) walk(w, t);
        else { if (now() != Move.POUNCE) halt(); act(w); }
        setYHeadRot(getYRot());
    }
    @Override protected void begin(int move) {
        super.begin(move);
        if (level().isClientSide()) return;
        noPhysics = false; setNoGravity(false);
        if (now() == Move.HUSH) { din = 0; rung.clear(); shrieked.clear(); }
    }
    private void bars() {
        Move m = now(); life.setName(getDisplayName());
        store.setColor(m == Move.DEAF ? BossEvent.BossBarColor.GREEN : m == Move.HUSH ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.BLUE);
        store.setName(Component.literal(m == Move.DEAF ? "Deafened: hit it now!" : m == Move.HUSH ? "SHHH! Not a sound, or a LOT of it" : ringing > 0 ? "Its ears are ringing" : "Racket " + (int) energy() + "%"));
        if (m == Move.HUSH) store.setProgress(1 - (float) moveTicks / m.ticks);
    }
    /** What was only a circle on the ground a moment ago. */
    private void due(ServerLevel w) {
        for (Iterator<Later> it = shrieks.iterator(); it.hasNext(); ) { var s = it.next(); if (tickCount >= s.when) { it.remove(); shriek(w, s.at); } }
        for (Iterator<Later> it = cages.iterator(); it.hasNext(); ) { var c = it.next(); if (tickCount >= c.when) { it.remove(); cage(w, c.at); } else if (tickCount % 4 == 0) w.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BONE_BLOCK.defaultBlockState()), c.at.x, c.at.y + .1, c.at.z, 6, 1, .05, 1, .05); }
    }

    private void walk(ServerLevel w, LivingEntity t) {
        if (t == null) { silent = 0; roam(w); return; }
        if (energy() >= 100 && ringing <= 0) { begin(Move.HUSH); return; }
        Vec3 at = ear();
        if (at == null) {                                                                   // where did everybody go?
            halt(); if (energy() > 0 && tickCount % 10 == 0) setEnergy(energy() - 1);
            if (++silent > 50) { silent = 0; begin(Move.PING); }
            return;
        }
        silent = 0; double dist = at.subtract(position()).horizontalDistance(); boolean aloft = at.y - surface(at) > 5 || at.y - getY() > 9; float off = face(at, 5f);
        if (stuck > 24 && !aloft) { stuck = 0; leap(at); return; }
        if (--wait <= 0) {
            int roll = random.nextInt(100); wait = outbursts >= 2 ? 14 : 24; mark = at;
            if (aloft) begin(Move.SHRIEK);
            else if (dist < 8) begin(roll < 45 ? Move.KNUCKLE : roll < 72 ? Move.CLAP : Move.CAGE);
            else if (dist < 34 && roll < 40) leap(at);
            else begin(roll < 75 ? Move.CAGE : Move.SHRIEK);
            return;
        }
        if (dist > 6 && off < 50) {
            double speed = dist > 14 ? .42 : .24; Vec3 look = look();
            setDeltaMovement(look.x * speed, isInWater() ? .14 : getDeltaMovement().y, look.z * speed);
            stuck = horizontalCollision ? stuck + 1 : Math.max(0, stuck - 1);
            if (tickCount % (dist > 14 ? 9 : 18) == 0) sound(SoundEvents.WARDEN_STEP, 3, .6f);
        } else { halt(); if (dist < 3) forget(at, 3); }
    }
    private Vec3 look() { return Vec3.directionFromRotation(0, getYRot()); }
    void leap(Vec3 at) { mark = at; begin(Move.POUNCE); }

    /** What happens at each moment of the current move. The clips say when the blow should land. */
    private void act(ServerLevel w) {
        int k = moveTicks; if (mark == null) mark = position().add(look().scale(6));
        switch (now()) {
            case KNUCKLE -> {
                if (k < 8) { Vec3 at = ear(); if (at != null) mark = at; face(mark, 7); }
                if (k == 14) {
                    Vec3 way = mark.subtract(position()).multiply(1, 0, 1), at = position().add(way.length() < .5 ? look().scale(4) : way.normalize().scale(Mth.clamp(way.length(), 4, 8)));
                    slam(w, new Vec3(at.x, surface(at), at.z), 3.6, 1.1f, .8);
                }
            }
            case CLAP -> {
                if (k < 10) face(mark, 7);
                if (k == 15) {
                    Vec3 look = look(); sound(SoundEvents.WARDEN_SONIC_BOOM, 5, 1.3f); sound(SoundEvents.BONE_BLOCK_BREAK, 5, .5f);
                    for (int i = 0; i < 3; i++) SpellFx.spawn(w, position().add(look.scale(4 + i * 3.5)).add(0, 2.5, 0), SpellFx.RING, i == 1 ? VEIL : SOUL, 2 + i * 1.6f, 12, null, 0, Vfx.Theme.SOUND);
                    strike(w, 15, .9f, 2.4, .45, e -> { Vec3 to = e.position().subtract(position()).multiply(1, 0, 1); return to.length() < 3.5 || to.length() < 15 && to.normalize().dot(look) > .6; });
                }
            }
            case CAGE -> {
                if (k == 13) {
                    sound(SoundEvents.WARDEN_ATTACK_IMPACT, 5, .6f); quakeDust(w, 6); var at = new ArrayList<>(ears(5)); if (at.isEmpty()) at.add(mark);
                    for (int i = 0; i < (outbursts >= 1 ? 4 : 2); i++) { double a = random.nextDouble() * Math.PI * 2; at.add(at.getFirst().add(Math.cos(a) * 5.5, 0, Math.sin(a) * 5.5)); }
                    for (Vec3 q : at) plant(w, q, 24);
                }
            }
            case PING -> { if (k == 1) sound(SoundEvents.WARDEN_LISTENING, 4, .8f); if (k == 10) ping(w); }
            case SHRIEK -> {
                if (k == 2) { sound(SoundEvents.WARDEN_SONIC_CHARGE, 4, 1.5f); var at = ears(6); for (Vec3 q : at.isEmpty() ? List.of(mark) : at) aimShriek(w, q, 13); }
                if (k < 12) face(mark, 7);
            }
            case POUNCE -> pounce(w, k);
            case HUSH -> hush(w, k);
            case DEAF -> { if (k % 12 == 0) sound(SoundEvents.BELL_RESONATE, 2, .6f); if (k >= Move.DEAF.ticks - 1) { ringing = RINGING; wait = 20; sound(SoundEvents.WARDEN_ANGRY, 5, .7f); } }
            case WAIL -> {
                if (k == 2) sound(SoundEvents.WARDEN_ROAR, 6, .7f);
                if (k == 15) { shake(w, 40, 1, VEIL); quakeDust(w, 8); SpellFx.spawn(w, position().add(0, .3, 0), SpellFx.RING, VEIL, 12, 16, null, 0, Vfx.Theme.SOUND); strike(w, 8, .6f, 2, .5, e -> true); spawnAtLocation(w, new ItemStack(Mythical.INSIDE_VOICE.get(), 1 + random.nextInt(2))); }
                if (k == 15 || k == 24 || k == 33) for (LivingEntity e : foes(w, 40)) if (e instanceof Player || e == getLastHurtByMob()) plant(w, e.position(), 22);
            }
            case ARRIVE -> {
                if (k % 6 == 0 && k < 36) { quakeDust(w, 6); sound(SoundEvents.BONE_BLOCK_BREAK, 5, .4f); }
                if (k == 36) { hitAround(w, position(), 5, .5f, 1.4); SpellFx.spawn(w, position(), SpellFx.RING, SOUL, 16, 22, null, 0, Vfx.Theme.SOUND); }
                if (k == 46) { sound(SoundEvents.WARDEN_HEARTBEAT, 8, .5f); shake(w, 48, 1, SOUL); announce(w, "PINDROP", ChatFormatting.AQUA, "The Big Quiet", ChatFormatting.DARK_AQUA); }
            }
            default -> { }
        }
    }
    private void slam(ServerLevel w, Vec3 at, double r, float times, double knock) {
        sound(SoundEvents.WARDEN_ATTACK_IMPACT, 5, .6f); SpellFx.spawn(w, at.add(0, .1, 0), SpellFx.RING, SOUL, (float) r + 1.5f, 12, null, 0, Vfx.Theme.SOUND);
        var under = w.getBlockState(BlockPos.containing(at.x, at.y - .5, at.z)); if (!under.isAir()) w.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, under), at.x, at.y + .3, at.z, 70, r * .4, .3, r * .4, .3);
        strike(w, 24, times, knock, .45, e -> e.getBoundingBox().distanceToSqr(at) <= r * r); forget(at, r + 1);
    }
    /** Off the ground, over whatever is in the way, onto where the noise was. */
    private void pounce(ServerLevel w, int k) {
        fallDistance = 0;
        if (k < 11) { halt(); face(mark, 9); return; }
        if (k == 11) {
            Vec3 way = mark.subtract(position()).multiply(1, 0, 1); if (way.length() > 32) way = way.normalize().scale(32);
            from = position(); Vec3 at = from.add(way); mark = new Vec3(at.x, surface(new Vec3(at.x, mark.y, at.z)), at.z);
            if (!eternia.world.Loaded.at(w, BlockPos.containing(mark))) { begin(Move.NONE); return; }
            sound(SoundEvents.WARDEN_ROAR, 4, .9f); quakeDust(w, 6); SpellFx.spawn(w, mark.add(0, .1, 0), SpellFx.ZONE, WARN, 6, 18, null, 0, Vfx.Theme.SOUND);
        }
        if (from == null) { begin(Move.NONE); return; }
        if (k <= 29) {
            noPhysics = true; setNoGravity(true); double s = (k - 11) / 18d, high = 4 + from.distanceTo(mark) * .22; Vec3 to = from.lerp(mark, s).add(0, 4 * high * s * (1 - s), 0); setDeltaMovement(to.subtract(position()));
        }
        if (k == 30) { noPhysics = false; setNoGravity(false); setDeltaMovement(Vec3.ZERO); setPos(mark); from = null; quakeDust(w, 8); shake(w, 32, 1, SOUL); slam(w, mark, 6, 1.4f, 1.2); }
    }
    /** One click of its teeth, and it knows. Only something solid in between hides from that. */
    private void ping(ServerLevel w) {
        sound(SoundEvents.WARDEN_TENDRIL_CLICKS, 6, .6f); SpellFx.spawn(w, position().add(0, 1.2, 0), SpellFx.RING, VEIL, 40, 24, null, 0, Vfx.Theme.SOUND);
        for (ServerPlayer p : w.players()) if (fair(p) && p.distanceToSqr(this) < 40 * 40 && hasLineOfSight(p)) { heard.put(p.getUUID(), new Heard(p.position(), tickCount)); p.sendSystemMessage(Emphasis.CHAT.of("{-Its echo found you!} **Move**, or hide behind something next time."), true); }
    }

    // ---- bones ------------------------------------------------------------------------------------------------
    private void plant(ServerLevel w, Vec3 near, int fuse) {
        if (cages.size() >= 40) return;
        Vec3 at = new Vec3(near.x, surface(near), near.z); cages.add(new Later(at, tickCount + fuse)); SpellFx.spawn(w, at.add(0, .1, 0), SpellFx.ZONE, WARN, 2.6f, fuse, null, 0, Vfx.Theme.SOUND);
    }
    /** Ribs come up around the spot and close over it. */
    private void cage(ServerLevel w, Vec3 at) {
        RibCage ribs = Mythical.RIB_CAGE.get().create(w, EntitySpawnReason.MOB_SUMMONED); if (ribs != null) { ribs.snapTo(at.x, at.y, at.z, random.nextInt(360), 0); w.addFreshEntity(ribs); }
        w.playSound(null, at.x, at.y, at.z, SoundEvents.BONE_BLOCK_BREAK, getSoundSource(), 2.5f, .5f);
        for (LivingEntity e : foes(w, 80)) if (e.getY() < at.y + 3.2 && e.getY() > at.y - 1.5 && e.position().subtract(at).horizontalDistance() < 2.6 && e.hurtServer(w, damageSources().mobAttack(this), (float) ATTACK * .8f)) { e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 3)); fling(e, e.position(), 0, .2); }
    }

    // ---- sound ------------------------------------------------------------------------------------------------
    private void aimShriek(ServerLevel w, Vec3 at, int fuse) { if (shrieks.size() < 32) { shrieks.add(new Later(at, tickCount + fuse)); SpellFx.spawn(w, at.add(0, .1, 0), SpellFx.ZONE, WARN, 2.2f, fuse, null, 0, Vfx.Theme.SOUND); } }
    /** Straight through anything, but only at the place the noise came from. */
    private void shriek(ServerLevel w, Vec3 at) {
        Vec3 m = mouth(), to = at.add(0, .9, 0).subtract(m); SpellFx.spawn(w, m, SpellFx.BEAM, SOUL, .5f, 8, to, (float) to.length(), Vfx.Theme.SOUND); SpellFx.spawn(w, at.add(0, .2, 0), SpellFx.RING, VEIL, 2.6f, 10, null, 0, Vfx.Theme.SOUND);
        w.playSound(null, at.x, at.y, at.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 1.6f, 1.5f);
        for (LivingEntity e : foes(w, 80)) if (e.getBoundingBox().distanceToSqr(at.add(0, .9, 0)) < 2.2 * 2.2) burn(w, e, 1);
    }
    private void hush(ServerLevel w, int k) {
        if (k == 1) {
            SpellFx.spawn(w, position().add(0, .1, 0), SpellFx.ZONE, VEIL, (float) STILL, Move.HUSH.ticks, null, 0, Vfx.Theme.SOUND); SpellFx.spawn(w, position().add(0, .5, 0), SpellFx.RING, VEIL, (float) STILL, 24, null, 0, Vfx.Theme.SOUND);
            tell(w, "**Shhh.** {+Sneak or stand still}: no running, jumping or fighting. Or {+ring bells until it can't stand it}.");
        }
        // Real silence: everything but the beast itself stops for whoever stands close.
        if (k % 4 == 0) for (ServerPlayer p : w.players()) if (p.distanceToSqr(this) < STILL * STILL) for (SoundSource s : SoundSource.values()) if (s != SoundSource.HOSTILE && s != SoundSource.UI && s != SoundSource.MASTER) p.connection.send(new ClientboundStopSoundPacket(null, s));
        if (k == 1 || k % 28 == 0) sound(SoundEvents.WARDEN_HEARTBEAT, 4, .6f);
        if (k >= Move.HUSH.ticks - 1) { setEnergy(20); wait = 30; heard.clear(); lure = null; sound(SoundEvents.WARDEN_SNIFF, 4, .6f); }
    }
    /** Too much, much too loud. */
    void deafen(ServerLevel w) {
        shrieks.clear(); cages.clear(); heard.clear(); lure = null; setEnergy(0); begin(Move.DEAF); setDeltaMovement(0, -.2, 0);
        setHealth(Math.max(1, getHealth() - getMaxHealth() * .05f)); tell(w, "**Pindrop can't hear a thing.** {+Hit it now!}");
        sound(SoundEvents.BELL_RESONATE, 8, .5f); sound(SoundEvents.WARDEN_HURT, 6, .6f); shake(w, 40, 1, SOUL); spawnAtLocation(w, new ItemStack(Mythical.INSIDE_VOICE.get(), 1 + random.nextInt(3)));
    }

    // ---- being hit --------------------------------------------------------------------------------------------
    @Override public boolean hurtPart(ServerLevel w, Anatomy.Zone zone, DamageSource source, float amount) {
        if (source.is(DamageTypes.DROWN) || source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.CACTUS) || source.is(DamageTypes.SWEET_BERRY_BUSH)) return false;
        boolean hit = super.hurtPart(w, zone, source, amount);
        if (hit && source.getEntity() instanceof LivingEntity by) hear(w, by, by.position(), BLOW);
        return hit;
    }
    @Override protected float struck(ServerLevel w, Anatomy.Zone zone, float raw) {
        if (now() == Move.DEAF) return raw * 2;                                             // on top of the blow itself: triple
        if (zone != Anatomy.Zone.CRYSTAL || raw <= 0) return 0;
        Vec3 at = drum(); w.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y, at.z, 4, .4, .4, .4, .02);
        return raw * .6f;                                                                   // the drum behind its ribs is a weak spot: 1.6 times
    }
    @Override protected void tickDeath() {
        if (deathTime == 0) { noPhysics = false; setNoGravity(false); shrieks.clear(); cages.clear(); }
        deathTime++;
        if (!(level() instanceof ServerLevel w)) return;
        if (deathTime == 1) sound(SoundEvents.WARDEN_DEATH, 6, .6f);
        if (deathTime < 80 && deathTime % (12 + deathTime / 5) == 0) sound(SoundEvents.WARDEN_HEARTBEAT, 5, .7f - deathTime * .004f);
        if (deathTime % 10 == 0) w.sendParticles(ParticleTypes.SCULK_SOUL, getX(), getY() + 1.5, getZ(), 14, 2, 1, 2, .03);
        if (deathTime >= 130 && !isRemoved()) { sound(SoundEvents.SCULK_CATALYST_BLOOM, 6, .5f); w.sendParticles(ParticleTypes.SCULK_SOUL, getX(), getY() + .5, getZ(), 80, 2, .5, 2, .08); remove(RemovalReason.KILLED); }
    }
    /** Calm, it makes no sound at all. */
    @Override protected SoundEvent getAmbientSound() { return getTarget() == null || now() == Move.HUSH ? null : SoundEvents.WARDEN_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.WARDEN_HURT; }
    @Override public float getVoicePitch() { return .6f; }
    @Override protected float getSoundVolume() { return 2.5f; }

    @Override protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput out) { super.addAdditionalSaveData(out); out.putInt("Outbursts", outbursts); out.putInt("Ringing", ringing); }
    @Override protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput in) { super.readAdditionalSaveData(in); outbursts = Mth.clamp(in.getIntOr("Outbursts", 0), 0, 3); ringing = in.getIntOr("Ringing", 0); setNoGravity(false); }
}
