package eternia.science;

import eternia.text.Voice;
import eternia.artisans.PlayerPoints;
import eternia.text.Emphasis;
import eternia.vfx.SpellFx;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import eternia.power.Vfx;

/**
 * The Xenari. They have no magikas and never had any, so everything they do they do with energy. They came to see who
 * split the atom. They harm nobody who does not harm them.
 */
public final class Xenari extends PathfinderMob implements RangedAttackMob {
    /** What their shield holds, how long after a hit it starts to fill again (ticks), what one shot does and how far. */
    static final float SHIELD = 40, SHOT = 9;
    static final int CALM = 160;
    static final double REACH = 20;
    float shield = SHIELD;
    /** Whether it came down for one night and goes home in the morning. */
    boolean visitor;
    private int hit;

    public Xenari(EntityType<? extends Xenari> type, Level level) { super(type, level); }
    static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 60).add(Attributes.ARMOR, 6).add(Attributes.MOVEMENT_SPEED, .27).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.FOLLOW_RANGE, 40).add(Attributes.SAFE_FALL_DISTANCE, 20);
    }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new RangedAttackGoal(this, 1.1, 40, (float) REACH));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, .8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
    }

    // ---- energy ----

    @Override public boolean hurtServer(ServerLevel l, DamageSource s, float damage) {
        boolean asleep = Stars.Dormancy.sleeps(this);
        hit = CALM;
        if (!asleep && shield > 0 && damage > 0 && !s.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            float took = Math.min(shield, damage);
            shield -= took;
            SpellFx.spawn(l, position().add(0, 1.2, 0), SpellFx.SPHERE, 0x7fe9ff, 1.5f, 6, null, 0, Vfx.Theme.LIGHT);
            l.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_HIT, getSoundSource(), 1, 1.6f);
            if (damage <= took) { if (s.getEntity() instanceof LivingEntity by && by != this && !(by instanceof Player p && p.isCreative())) setLastHurtByMob(by); return false; }
            damage -= took;
        }
        return super.hurtServer(l, s, damage);
    }
    @Override public void performRangedAttack(LivingEntity target, float power) {
        if (!(level() instanceof ServerLevel l) || Stars.Dormancy.sleeps(this)) return;   // the weapon only clicks
        var from = getEyePosition().add(0, -.4, 0);
        var way = target.position().add(0, target.getBbHeight() * .6, 0).subtract(from);
        SpellFx.spawn(l, from, SpellFx.BEAM, 0x7fe9ff, .12f, 6, way, (float) way.length(), Vfx.Theme.LIGHT);
        l.playSound(null, blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), getSoundSource(), .5f, 2);
        if (target.hurtServer(l, l.damageSources().mobProjectile(this, this), SHOT) && target instanceof ServerPlayer p && !eternia.dev.Mock.is(p)) Research.quest(p, "f8");
    }
    @Override protected void customServerAiStep(ServerLevel l) {
        super.customServerAiStep(l);
        if (hit > 0) hit--;
        else if (shield < SHIELD && !Stars.Dormancy.sleeps(this)) shield = Math.min(SHIELD, shield + 1);
        if (tickCount % 20 != 0) return;
        if (Stars.Dormancy.mode(this) == 2) super.hurtServer(l, l.damageSources().generic(), 4);   // their bodies run on energy too
        if (visitor && l.isBrightOutside() && getTarget() == null) leave(l);
    }
    private void leave(ServerLevel l) {
        beam(l, position());
        discard();
    }
    static void beam(ServerLevel l, Vec3 at) {
        SpellFx.spawn(l, at, SpellFx.PILLAR, 0x9ff4ff, 1.6f, 50, new Vec3(0, 1, 0), 48, Vfx.Theme.LIGHT);
        l.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 1, at.z, 40, .4, 1, .4, .05);
        l.playSound(null, net.minecraft.core.BlockPos.containing(at), SoundEvents.BEACON_ACTIVATE, net.minecraft.sounds.SoundSource.NEUTRAL, 3, 1.7f);
    }

    // ---- company ----

    private static final List<String> HELLO = List.of("You split the smallest thing there is. We heard it from home.", "There is something in your air that our machines can't see. You call it Mana?",
        "We have no magic. We have never needed it. We would still like to know how it feels.", "Your sun is young. Good. You have time to build around it.", "Bring us **Star Metal** or **Mythril**. We have nothing like them.");
    @Override protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        if (getTarget() == p) { p.sendOverlayMessage(Emphasis.CHAT.of("{-It is angry with you.}")); return InteractionResult.FAIL; }
        var held = p.getItemInHand(hand);
        int parts = held.is(eternia.forging.Forging.ORICHALCUM.get()) ? 2 : held.is(eternia.forging.Forging.MAGISTEEL.get()) ? 1 : 0;
        if (parts > 0) {
            held.consume(1, p);
            give(p, parts);
            level().playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, getSoundSource(), 1, 1.4f);
            p.sendOverlayMessage(Emphasis.CHAT.of("{+" + parts + " Xenari Part" + (parts > 1 ? "s" : "") + "} for your metal."));
            return InteractionResult.SUCCESS;
        }
        greet(p);
        return InteractionResult.SUCCESS;
    }
    private static void give(ServerPlayer p, int n) { eternia.rewards.Rewards.give(p, new ItemStack(Science.PART.get(), n)); }
    /** A first meeting ends with a present. */
    void greet(ServerPlayer p) {
        Voice.SCIENCE.say("", HELLO.get(getRandom().nextInt(HELLO.size()))).from("Xenari, translated").to(p);
        if (!eternia.dev.Mock.is(p)) Research.quest(p, "b8");
        var j = PlayerPoints.journal(p);
        if (j.getBooleanOr("sciXenari", false)) return;
        j.putBoolean("sciXenari", true);
        PlayerPoints.save(p);
        give(p, 1);
        Voice.SCIENCE.say("It gives you a Xenari Part", "**Right-click** it while you study something to {+learn faster}.").from("Xenari").to(p);
    }
    @Override protected void dropCustomDeathLoot(ServerLevel l, DamageSource s, boolean byPlayer) { super.dropCustomDeathLoot(l, s, byPlayer); if (byPlayer && getRandom().nextInt(2) == 0) spawnAtLocation(l, new ItemStack(Science.PART.get())); }
    @Override public boolean removeWhenFarAway(double d) { return !visitor && level().dimension() != Stars.XENAR; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.AMETHYST_BLOCK_RESONATE; }
    @Override public int getAmbientSoundInterval() { return 300; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.BEACON_DEACTIVATE; }
    @Override protected void addAdditionalSaveData(ValueOutput o) { super.addAdditionalSaveData(o); o.putFloat("shield", shield); o.putBoolean("visitor", visitor); }
    @Override protected void readAdditionalSaveData(ValueInput i) { super.readAdditionalSaveData(i); shield = i.getFloatOr("shield", SHIELD); visitor = i.getBooleanOr("visitor", false); }

    /**
     * Once a minute for each player: one night in two, somebody comes down to look at whoever has got as far as the Atom Age.
     */
    static void visit(ServerPlayer p) {
        var l = p.level();
        if (l.dimension() != Level.OVERWORLD || !l.isDarkOutside() || p.isSpectator() || l.getRandom().nextInt(14) != 0) return;
        if (Research.list(PlayerPoints.journal(p), "sciKnown").stream().noneMatch(id -> Tech.ALL.containsKey(id) && Tech.ALL.get(id).age() >= 5)) return;
        if (l.getEntitiesOfClass(Xenari.class, new AABB(p.blockPosition()).inflate(128)).isEmpty()) land(l, p);
    }
    static Xenari land(ServerLevel l, ServerPlayer p) {
        double turn = l.getRandom().nextDouble() * Math.PI * 2, far = 20 + l.getRandom().nextInt(12);
        var at = l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.blockPosition().offset((int) (Math.cos(turn) * far), 0, (int) (Math.sin(turn) * far)));
        if (!eternia.world.Loaded.at(l, at) || !l.getFluidState(at.below()).isEmpty()) return null;
        var x = Science.XENARI.get().create(l, EntitySpawnReason.EVENT);
        x.visitor = true;
        x.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5, p.getYRot() + 180, 0);
        l.addFreshEntity(x);
        beam(l, x.position());
        Voice.WORLD.say("A light comes down from the sky", "Somebody wants to see who split the atom. {+They are friendly. Say hello with an empty hand.}").to(p);
        return x;
    }

    /** A machine from another world, to take apart and learn from. */
    static final class Part extends Item {
        static final int LEARNS = 10 * 1200;
        Part(Properties p) { super(p); }
        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
            String now = Research.hurry(p, LEARNS);
            p.sendOverlayMessage(Emphasis.CHAT.of(now == null ? "Start studying something at a **Research Desk** first." : "{+You learn from how it is built.} **" + now + "** goes **10 minutes** faster."));
            if (now == null) return InteractionResult.FAIL;
            p.getItemInHand(hand).consume(1, p);
            p.level().playSound(null, p.blockPosition(), SoundEvents.ANVIL_USE, net.minecraft.sounds.SoundSource.PLAYERS, .4f, 1.8f);
            return InteractionResult.SUCCESS;
        }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) { out.accept(Emphasis.CHAT.of("**Right-click** while you study something: {+10 minutes less}. The **Xenari** give 2 for Star Metal, 1 for Mythril.")); }
    }
}
