package eternia.combat;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * The two moves that make a fight a guessing game (GOD/Noxys, 1 Jan 2027): the dodge, a quick step during which nothing
 * touches you, and the heavy strike, wound up by holding the attack button. Quick beats heavy, heavy beats guard, guard
 * beats quick; a dodge beats all three if it is in time, and letting go of a wind-up is the bait for it. The same rules
 * hold against monsters. The player's own client moves the player; the server decides what hits. Numbers are provisional.
 */
public final class Moves {
    private Moves() {}
    public static final String KEY = "key.eternia.dodge";

    /** What a dodge costs, the least that must be left for it (the client knows the bar in steps of five), and ticks between two. */
    static final float DASH = 28, LEAST = 25;
    static final int DASH_WAIT = 14;
    /** Ticks in which nothing touches the dodger, and blocks a tick at the start of the step. */
    static final int SAFE = 7;
    static final double SPEED = 1.1;
    /** Given back for a dodge that something would have hit. */
    static final float GAIN = 20;

    /** Ticks the button is held before a wind-up begins, the shortest wind-up, the longest, and how long one can be held ready. */
    static final int HOLD = 4, WIND = 12, WIND_MOST = 30, READY = 40;
    /** What the heavy strike does to a quick blow's damage, what it costs, and what calling it off costs. */
    static final float HEAVY = 1.4f, COST = 14, FEINT = 6;
    private static final double SLOW = -.35;
    private static final Identifier SLOWED = Identifier.fromNamespaceAndPath("eternia", "winding_up");

    public record Dash(float x, float z) implements CustomPacketPayload {
        public static final Type<Dash> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "dodge"));
        static final StreamCodec<RegistryFriendlyByteBuf, Dash> CODEC = StreamCodec.composite(ByteBufCodecs.FLOAT, Dash::x, ByteBufCodecs.FLOAT, Dash::z, Dash::new);
        @Override public Type<Dash> type() { return TYPE; }
    }
    static final int WINDUP = 0, STRIKE = 1, LET_GO = 2, MISS = 3;
    public record Wind(int what, int target) implements CustomPacketPayload {
        public static final Type<Wind> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "heavy"));
        static final StreamCodec<RegistryFriendlyByteBuf, Wind> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Wind::what, ByteBufCodecs.VAR_INT, Wind::target, Wind::new);
        @Override public Type<Wind> type() { return TYPE; }
    }

    private static final class Step { int at; boolean used; }
    private static final class Windup { int at, need, slot; ItemStack with; boolean held(ServerPlayer p) { return p.getInventory().getSelectedSlot() == slot && p.getMainHandItem().is(with.getItem()); } }
    /** A blow that just landed, in case the dodge that should have met it is still on its way. */
    private record Late(DamageSource src, float hurt, int at) {}
    private static final Map<ServerPlayer, Step> STEPS = new WeakHashMap<>();
    private static final Map<ServerPlayer, Windup> WINDUPS = new WeakHashMap<>();
    private static final Map<ServerPlayer, Late> LATE = new WeakHashMap<>();
    /** Whose heavy strike is landing at this moment, and on whom (null: something that is not alive). */
    private static ServerPlayer striking; private static Entity struck;

    static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(EventPriority.HIGHEST, Moves::dodge);
        bus.addListener(EventPriority.HIGH, (LivingIncomingDamageEvent e) -> { if (heavy(e.getSource()) && e.getEntity() == struck) e.setAmount(e.getAmount() * HEAVY); });
        bus.addListener((CriticalHitEvent e) -> { if (striking == e.getEntity()) e.setCriticalHit(false); });
        bus.addListener(Moves::hurt);
        bus.addListener(Moves::tick);
    }
    static void payloads(RegisterPayloadHandlersEvent e) {
        var r = e.registrar("1");
        r.playToServer(Dash.TYPE, Dash.CODEC, (m, c) -> { if (c.player() instanceof ServerPlayer p) dash(p); });
        r.playToServer(Wind.TYPE, Wind.CODEC, (m, c) -> {
            if (!(c.player() instanceof ServerPlayer p)) return;
            switch (m.what) { case WINDUP -> wind(p); case STRIKE -> strike(p, p.level().getEntityOrPart(m.target)); case LET_GO -> letGo(p, true); case MISS -> Clash.missed(p); default -> {} }
        });
    }

    static ServerPlayer striking() { return striking; }
    /** Whether this is a heavy strike landing. */
    static boolean heavy(DamageSource s) { return striking != null && s.getDirectEntity() == striking; }
    static boolean winding(ServerPlayer p) { return WINDUPS.containsKey(p); }
    static boolean stepping(ServerPlayer p) { var s = STEPS.get(p); return s != null && p.tickCount - s.at < SAFE; }

    // ---- dodge -----------------------------------------------------------------------------------------------------

    /** Known on both sides: whether the body could leap aside now. */
    static boolean nimble(Player p) {
        return p.isAlive() && !p.isSpectator() && !p.getAbilities().flying && !p.isFallFlying() && !p.isPassenger() && !p.isInWater() && !p.isInLava() && !p.onClimbable() && !p.isSleeping();
    }

    static boolean dash(ServerPlayer p) {
        var s = STEPS.get(p);
        // The client has checked this too; two ticks of grace for what lag bunches up.
        if (!nimble(p) || Guard.reeling(p) || Guard.down(p) || Guard.poise(p) < LEAST || s != null && p.tickCount - s.at < DASH_WAIT - 2) return false;
        STEPS.put(p, s = new Step()); s.at = p.tickCount;
        letGo(p, false);
        if (Clash.fighting(p)) p.removeEffect(eternia.power.Status.PARALYSIS);   // a way out of every hold, paid for in breath
        if (p.isUsingItem()) p.stopUsingItem();
        Guard.spend(p, Math.min(DASH, Guard.poise(p) - 1));   // a dodge never leaves you out of breath by itself
        Guard.sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, .5f, 1.7f);
        dust(p, 10);
        // To this player, a blow that landed within their delay had not landed yet when they jumped.
        var late = LATE.remove(p);
        if (late == null || p.tickCount - late.at > Guard.lag(p) || !p.isAlive()) return true;
        p.setHealth(Math.min(p.getMaxHealth(), p.getHealth() + late.hurt));
        Guard.undone(p);
        untouched(p, s, late.src);
        return true;
    }

    private static void dodge(LivingIncomingDamageEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        var s = STEPS.get(p);
        if (s == null) return;
        int age = p.tickCount - s.at + Math.max(0, Guard.lag(p) - Guard.JITTER);
        var src = e.getSource();
        if (age < 0 || age >= SAFE || !(src.getEntity() instanceof LivingEntity by) || by == p || src.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || eternia.power.Hit.read(src).isUndodgeable()) return;
        if (by instanceof ServerPlayer o && !eternia.death.Zones.fair(p, o)) return;   // they could not have hurt them anyway
        e.setCanceled(true);
        untouched(p, s, src);
    }

    /** A spell without a blow would have caught them. */
    static void slipped(ServerPlayer p, LivingEntity by) { var s = STEPS.get(p); if (s != null) untouched(p, s, p.damageSources().indirectMagic(by, by)); }

    /** Something would have hit. Once per dodge that gives breath back and opens whoever struck to one harder blow. */
    private static void untouched(ServerPlayer p, Step s, DamageSource src) {
        if (src.getEntity() instanceof ServerPlayer by) Clash.meet(p, by);
        if (s.used) return;
        s.used = true;
        Guard.gain(p, GAIN);
        Guard.did(p, "dodge");
        Guard.sound(p, SoundEvents.PLAYER_ATTACK_NODAMAGE, .8f, 1.5f); Guard.sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.3f);
        p.level().sendParticles(ParticleTypes.ENCHANTED_HIT, p.getX(), p.getY(.6), p.getZ(), 12, .35, .5, .35, .2);
        shake(p);
        boolean open = src.getDirectEntity() instanceof LivingEntity foe && Guard.expose(foe, p);
        Guard.say(p, open ? "**Dodged!** Hit them now" : "**Dodged!**", 0xff9ee8ff);
    }

    private static void hurt(LivingDamageEvent.Post e) {
        var src = e.getSource();
        if (e.getHealthDamage() <= 0 && !Spar.practice(src)) return;
        // A quick blow in earnest stops a wind-up; a rushed one does not.
        if (e.getEntity() instanceof ServerPlayer p && winding(p) && !Spar.practice(src) && src.getDirectEntity() instanceof LivingEntity by && by == src.getEntity() && by != p && Guard.strength(src) >= .85f) {
            letGo(p, false); stall(p);
            Guard.say(p, "**Too slow!** They hit first", 0xffe07060); Guard.did(p, "stopped");
            if (by instanceof ServerPlayer o) { Guard.say(o, "**Stopped them!**", 0xffeac27c); Guard.did(o, "interrupt"); }
        }
        if (e.getEntity() instanceof ServerPlayer p && Guard.lag(p) > 0 && src.getEntity() instanceof LivingEntity by && by != p && (src.getDirectEntity() == by || src.getDirectEntity() instanceof Projectile)
            && !src.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !eternia.power.Hit.read(src).isUndodgeable()) LATE.put(p, new Late(src, e.getHealthDamage(), p.tickCount));
    }
    /** That blow was met by a raised sword after all. */
    static void undone(ServerPlayer p) { LATE.remove(p); }

    // ---- heavy strike ----------------------------------------------------------------------------------------------

    /** Known on both sides: a weapon to swing, not a spear, which has a thrust of its own. */
    static boolean weapon(Player p) { var s = p.getMainHandItem(); return s.has(DataComponents.WEAPON) && !s.has(DataComponents.PIERCING_WEAPON) && !s.has(DataComponents.KINETIC_WEAPON); }
    /** Ticks of winding up for this weapon: heavy ones take longer. */
    static int need(Player p) { return Mth.clamp(Mth.ceil(p.getCurrentItemAttackStrengthDelay()) - HOLD, WIND, WIND_MOST); }

    static boolean wind(ServerPlayer p) {
        if (winding(p) || !p.isAlive() || p.isSpectator() || !weapon(p) || p.isUsingItem() || Guard.reeling(p) || Guard.down(p)) return false;
        var w = new Windup(); w.at = p.tickCount; w.need = need(p); w.with = p.getMainHandItem(); w.slot = p.getInventory().getSelectedSlot();
        WINDUPS.put(p, w);
        var speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.addOrUpdateTransientModifier(new AttributeModifier(SLOWED, SLOW, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        Guard.sound(p, SoundEvents.TRIDENT_RETURN, .7f, .6f);
        return true;
    }
    /** Lowers the weapon again. {@code pay}: of their own will, which costs a little in a fight between players. */
    static void letGo(ServerPlayer p, boolean pay) {
        if (WINDUPS.remove(p) == null) return;
        var speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(SLOWED);
        if (pay && Clash.fighting(p)) Guard.spend(p, FEINT);
    }
    /** Their wind-up was stopped. */
    static void halt(ServerPlayer p) { letGo(p, false); stall(p); }
    /** Tells their client that the wind-up is over, which it can't know by itself. */
    private static void stall(ServerPlayer p) { p.resetAttackStrengthTicker(); }

    static boolean strike(ServerPlayer p, Entity at) {
        var w = WINDUPS.get(p);
        if (w == null) return false;
        boolean ripe = p.tickCount - w.at >= w.need - 2;
        letGo(p, !ripe);
        if (!ripe || Guard.reeling(p) || !w.held(p)) return false;
        boolean hits = at != null && at != p && at.isAttackable() && at.isAlive() && (at instanceof LivingEntity || at.isPickable()) && !(at instanceof net.minecraft.world.entity.item.ItemEntity)
            && !(at instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow) && p.isWithinAttackRange(w.with, at.getBoundingBox(), 3) && p.hasLineOfSight(at);
        if (Clash.fighting(p) || hits && at instanceof ServerPlayer o && eternia.death.Zones.fair(p, o)) Guard.spend(p, hits ? COST : COST + Clash.WHIFF);
        p.swing(InteractionHand.MAIN_HAND, w.with.getAttackAnimation(), false);
        var from = p.getEyePosition().add(0, -.35, 0).add(p.getLookAngle().scale(.5));
        eternia.vfx.SpellFx.spawn(p.level(), from, eternia.vfx.SpellFx.SLASH_FAN, 0xffe2a8, 1.7f, 7, p.getLookAngle(), 0, eternia.power.Vfx.Theme.PHYSICAL.ordinal());
        Guard.sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 1, .6f);
        if (!hits) { p.resetAttackStrengthTicker(); return true; }
        striking = p; struck = at instanceof LivingEntity ? at : null;
        try { p.attack(at); } finally { striking = null; struck = null; }
        Guard.did(p, "heavy");
        Guard.sound(at, SoundEvents.PLAYER_ATTACK_CRIT, 1, .6f);
        shake(p); if (at instanceof ServerPlayer o) shake(o);
        return true;
    }

    private static void tick(ServerTickEvent.Post e) {
        if (WINDUPS.isEmpty()) return;
        for (var x : java.util.List.copyOf(WINDUPS.entrySet())) {
            var p = x.getKey(); var w = x.getValue();
            int age = p.tickCount - w.at;
            if (p.isRemoved() || !p.isAlive() || Guard.reeling(p) || p.isUsingItem() || !w.held(p) || age > w.need + READY) { letGo(p, false); continue; }
            if (age == w.need) { Guard.sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, .8f); Guard.sound(p, SoundEvents.TRIDENT_HIT_GROUND, .4f, 1.8f); }
            if (age >= w.need ? age % 3 == 0 : age % 5 == 0) {   // the glint at the blade everybody can see coming
                double yaw = Math.toRadians(p.getYRot()); double side = p.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT ? 1 : -1;
                p.level().sendParticles(age >= w.need ? ParticleTypes.CRIT : ParticleTypes.ENCHANTED_HIT, p.getX() - Math.cos(yaw) * .5 * side, p.getY(1.15), p.getZ() - Math.sin(yaw) * .5 * side, age >= w.need ? 4 : 1, .08, .12, .08, .05);
            }
        }
    }

    // ---- feel ------------------------------------------------------------------------------------------------------

    /** A short jolt of the camera, no flash. */
    static void shake(ServerPlayer p) { if (p.connection != null) PacketDistributor.sendToPlayer(p, new eternia.vfx.ImpactFrame(0, 0)); }

    /** Bits of the ground fly where the feet push off. */
    private static void dust(ServerPlayer p, int n) {
        BlockState under = p.level().getBlockState(p.getOnPos());
        if (!under.isAir()) ((ServerLevel) p.level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, under), p.getX(), p.getY() + .05, p.getZ(), n, .25, .02, .25, .08);
    }

    /** For tests. */
    static void forget(ServerPlayer p) { letGo(p, false); STEPS.remove(p); LATE.remove(p); }
}
