package eternia.mythical;

import eternia.combat.Anatomy;
import eternia.model.Animator;
import eternia.power.Element;
import eternia.vfx.SpellFx;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import eternia.power.Vfx;

/** Cindervow, the Forest's Witness. It remembers where its foes have walked, not where they are now.
 * The marks are bounded, transient coordinates, never block edits or extra entities. */
public final class Cindervow extends MythicalBeast {
    enum Move {
        NONE(null, 0), GORE("gore", 30), STAMP("stamp", 38), ROOTWAKE("rootwake", 50),
        WITNESS("witness", 100), SHATTERED("shattered", 160), WINDED("shattered", 60), ARRIVE("arrive", 44);
        final String clip; final int ticks;
        Move(String clip, int ticks) { this.clip = clip; this.ticks = ticks; }
    }
    static final int ORANGE = 0xff801c, LIMIT = 16;
    private final ArrayDeque<Vec3> traces = new ArrayDeque<>();
    private final Map<UUID, Vec3> last = new HashMap<>();
    private List<Vec3> armed = List.of();
    private int wait = 20, quarter = 4, antlerHits, breakWait;

    public Cindervow(EntityType<? extends Cindervow> type, Level level) { super(type, level); xpReward = 2000; }
    static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 1024).add(Attributes.ATTACK_DAMAGE, ATTACK)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.MOVEMENT_SPEED, .32).add(Attributes.FOLLOW_RANGE, 72).add(Attributes.STEP_HEIGHT, 1.6);
    }
    @Override public String beast() { return "cindervow"; }
    @Override public double trueHealth() { return HEALTH; }
    @Override protected Element element() { return Element.EARTH; }
    @Override protected int length(int move) { return Move.values()[move].ticks; }
    @Override Enum<?>[] moves() { return Move.values(); }
    Move now() { return Move.values()[Mth.clamp(move(), 0, Move.values().length - 1)]; }
    void begin(Move m) { begin(m.ordinal()); }
    @Override protected boolean untouchable() { return now() == Move.ARRIVE; }
    @Override protected Part[] parts() {
        return new Part[]{new Part(this, Anatomy.Zone.NECK, 2.2f, 2.7f, 4.3, -2.7),
            new Part(this, Anatomy.Zone.HEAD, 2.0f, 1.9f, 6.8, -4.4),
            new Part(this, Anatomy.Zone.CRYSTAL, 5.8f, 3.2f, 8.0, -3.3),
            new Part(this, Anatomy.Zone.TAIL, 1.3f, 1.4f, 4.4, 3.2)};
    }
    @Override public void animate(Animator.Layer body, float ticks) {
        body.speed(1f, ticks);
        if (deathTime > 0) { body.play("death", ticks); return; }
        if (now() != Move.NONE) { body.play(now().clip, ticks); return; }
        double speed = Math.hypot(getX() - xo, getZ() - zo);
        body.play(speed > .02 ? "walk" : "idle", ticks);
        if (speed > .02) body.speed((float) Mth.clamp(speed / .22, .5, 1.8), ticks);
    }

    /** Record horizontal movement of grounded foes; idle creatures and flyers cannot feed Memory. */
    void remember(ServerLevel w, LivingEntity foe) {
        if (!foe.onGround() || Math.abs(foe.getY() - getY()) > 12) { last.remove(foe.getUUID()); return; }
        Vec3 at = foe.position(), before = last.get(foe.getUUID());
        if (before == null) { last.put(foe.getUUID(), at); return; }
        if (at.subtract(before).horizontalDistance() < 2.0) return;
        last.put(foe.getUUID(), at);
        Vec3 root = ground(w, before);
        if (Math.abs(root.y - before.y) > 2.5 || !eternia.world.Loaded.at(w, net.minecraft.core.BlockPos.containing(root))) return;
        if (traces.size() >= LIMIT) traces.removeFirst();
        traces.addLast(root);
        setEnergy(energy() + 8);
        SpellFx.spawn(w, root.add(0,.1,0), SpellFx.ZONE, ORANGE, .9f, 24, null, 0, Vfx.Theme.FIRE);
    }
    int memories() { return traces.size(); }
    /** Freeze the trace list during the warning. Running now cannot move the warned circles. */
    void arm(ServerLevel w, boolean all) {
        var ordered = List.copyOf(traces);
        armed = all ? ordered : ordered.subList(Math.max(0, ordered.size() - 4), ordered.size());
        if (armed.isEmpty()) return;
        float r = all ? 3.1f : 2.0f;
        for (Vec3 at : armed) SpellFx.spawn(w, at.add(0,.12,0), SpellFx.ZONE, ORANGE, r, all ? 66 : 26, null, 0, Vfx.Theme.FIRE);
        sound(SoundEvents.RAVAGER_ROAR, 4, .65f);
    }
    /** Every foe is hit at most once even if old footsteps overlap; no roots remain after the move. */
    void awaken(ServerLevel w, boolean all) {
        double radius = all ? 3.1 : 2.0;
        var hit = new HashSet<UUID>();
        for (Vec3 at : armed) {
            SpellFx.spawn(w, at, SpellFx.PILLAR, ORANGE, (float)radius, 18, null, 7, Vfx.Theme.FIRE);
            w.sendParticles(ParticleTypes.FLAME, at.x, at.y + .6, at.z, 18, radius*.4, .9, radius*.4, .08);
            for (LivingEntity foe : foes(w, 48)) {
                if (Math.abs(foe.getY()-at.y) > 5 || foe.position().subtract(at).horizontalDistance() > radius || !hit.add(foe.getUUID())) continue;
                if (burn(w, foe, all ? 2.5f : 1.05f)) {
                    foe.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, all ? 100 : 60, 2));
                    fling(foe, at, .5, .25);
                }
            }
        }
        if (!all) traces.removeAll(armed);
        armed = List.of();
        if (all) { traces.clear(); last.clear(); setEnergy(0); begin(Move.WINDED); }
    }
    @Override protected void think(ServerLevel w) {
        if (tickCount % 10 == 0) choose(w, ParticleTypes.FLAME);
        if (isRemoved()) return;
        if (breakWait > 0) breakWait--;
        store.setColor(now() == Move.WITNESS ? BossEvent.BossBarColor.RED : now() == Move.SHATTERED ? BossEvent.BossBarColor.GREEN : BossEvent.BossBarColor.YELLOW);
        store.setName(Component.literal(now() == Move.WITNESS ? "THE FOREST REMEMBERS — leave your old footprints!" :
            now() == Move.SHATTERED ? "Crown shattered" : "Memory " + (int)energy() + "%"));
        LivingEntity foe = getTarget();
        if (foe == null && now() == Move.NONE) { last.clear(); traces.clear(); setEnergy(0); roam(w); return; }
        if (foe != null && tickCount % 8 == 0 && now() != Move.WITNESS && now() != Move.SHATTERED && now() != Move.WINDED) {
            var near = foes(w, 40).stream().filter(e -> e == foe || e instanceof net.minecraft.world.entity.player.Player).toList();
            var present = new HashSet<UUID>();
            for (var e : near) { present.add(e.getUUID()); remember(w, e); }
            last.keySet().retainAll(present);
        }
        if (now() != Move.NONE) {
            halt();
            if (foe != null && moveTicks < 12) face(foe.position(), 5);
            switch (now()) {
                case GORE -> { if (moveTicks == 16) { sound(SoundEvents.RAVAGER_ATTACK,3,.7f); hitAround(w, position().add(Vec3.directionFromRotation(0,getYRot()).scale(5)).add(0,3,0), 4,1f,1.4); } }
                case STAMP -> { if (moveTicks == 22) { quakeDust(w,8); SpellFx.spawn(w,position(),SpellFx.RING,ORANGE,9,20,null,0, Vfx.Theme.FIRE);
                    for (var e : foes(w,10)) if (e.onGround() && burn(w,e,1.1f)) fling(e,position(),1,.45); } }
                case ROOTWAKE -> { if (moveTicks == 6) arm(w,false); if (moveTicks == 32) awaken(w,false); }
                case WITNESS -> { if (moveTicks == 6) { arm(w,true); announce(w,"The forest remembers",ChatFormatting.GOLD,"Leave your old footsteps",ChatFormatting.YELLOW); }
                    if (moveTicks == 72) awaken(w,true); }
                default -> { }
            }
            return;
        }
        if (foe == null) return;
        if (energy() >= 100 && !traces.isEmpty()) { begin(Move.WITNESS); return; }
        int phase = (int)Math.ceil(getHealth()/getMaxHealth()*4);
        if (phase < quarter) { quarter = phase; begin(Move.ROOTWAKE); return; }
        float off = face(foe.position(),5); double d = foe.distanceTo(this);
        if (--wait <= 0 && off < 50) {
            if (d < 7) { begin(random.nextBoolean()?Move.GORE:Move.STAMP); wait=25; return; }
            if (!traces.isEmpty() && d < 42) { begin(Move.ROOTWAKE); wait=35; return; }
        }
        if (d > 5 && off < 60) {
            Vec3 look = Vec3.directionFromRotation(0,getYRot());
            setDeltaMovement(look.x * .34, isInWater() ? .15 : getDeltaMovement().y, look.z * .34);
        } else halt();
        setYHeadRot(getYRot());
    }
    @Override protected float struck(ServerLevel w, Anatomy.Zone zone, float raw) {
        if (now() == Move.SHATTERED) return raw * 2;
        if (zone != Anatomy.Zone.CRYSTAL || raw <= 0) return 0;
        setEnergy(energy()-Mth.clamp(raw/65f,.5f,3f));
        if (breakWait == 0 && (antlerHits += now() == Move.WITNESS ? 2 : 1) >= 18) breakOpen(w);
        return raw*.6f;
    }
    @Override void breakOpen(ServerLevel w) {
        if (now() == Move.SHATTERED) return;
        armed=List.of(); traces.clear(); last.clear(); setEnergy(0); antlerHits=0; breakWait=460;
        setHealth(Math.max(.01f,getHealth()-getMaxHealth()*.05f));
        begin(Move.SHATTERED); sound(SoundEvents.AMETHYST_BLOCK_BREAK,4,.6f);
        spawnAtLocation(w,new ItemStack(Mythical.EMBER_ROOT.get(),2));
    }
    @Override protected void tickDeath() {
        deathTime++;
        if (!(level() instanceof ServerLevel w)) return;
        if (deathTime == 1) { traces.clear(); last.clear(); armed=List.of(); sound(SoundEvents.RAVAGER_DEATH,5,.5f); }
        if (deathTime % 12 == 0 && deathTime < 85)
            w.sendParticles(ParticleTypes.FLAME,getX(),getY()+3,getZ(),50,2,3,2,.12);
        if (deathTime >= 130 && !isRemoved()) remove(RemovalReason.KILLED);
    }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.RAVAGER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource s) { return SoundEvents.RAVAGER_HURT; }
    @Override public float getVoicePitch() { return .65f; }
}
