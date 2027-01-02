package eternia.race;

import eternia.text.Voice;
import eternia.artisans.PlayerPoints;
import eternia.power.Hit;
import eternia.progress.Mastery;
import eternia.text.Emphasis;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityAttachments;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Dragonification, the half-dragon's ultimate: for half a minute they are a real dragon of their own element, seen by
 * everyone. It comes last, after every flight upgrade and a good part of the training a body can take.
 *
 * <p>The build is only a look: it shows what the player trained most. In numbers all dragons are the same, planned
 * around fights between players: more health, armour and bite, but a body too big for doors and corridors, a long
 * recharge, and some seconds of weakness afterwards. PROVISIONAL BALANCE: every number.
 */
public final class DragonForm {
    private DragonForm() {}
    public static final String ID = "dragonification";
    /** Trained ranks it takes while Systemus seals the soul: a third of all there are. */
    static final int RANKS = 40;
    static final int TICKS = 600, MASTERED = 200, TIRED = 200;
    static final double HEALTH = .30, BITE = .20, PACE = .10, ARMOR = 4, OWN_ELEMENT = .5;
    static final double BREATH = 13, TAIL = 5;
    static final float BREATH_DAMAGE = 12;
    /** What a half-dragon's frame is scaled by; the form's own size is written for it. */
    private static final float FRAME = 1.12f;
    private static final EntityDimensions SIZE = EntityDimensions.scalable(2, 2.2f).withEyeHeight(1.95f)
        .withAttachments(EntityAttachments.builder().attach(EntityAttachment.NAME_TAG, 0, 3.25f, 0));   // the name above the raised head, not inside it
    private static final String SHIFT = "dragon_form", WINGS = "eternia_wings_before";
    private static final Identifier FANGS = Physiology.id("dragon_form_bite"), HASTE = Physiology.id("dragon_form_pace");

    /** What clients see: which build, and how often it has breathed. An empty build is nobody's. */
    public record Look(String build, int breaths) {
        public static final Look NONE = new Look("", 0);
        static final StreamCodec<RegistryFriendlyByteBuf, Look> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, Look::build, ByteBufCodecs.VAR_INT, Look::breaths, Look::new);
    }
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, "eternia");
    public static final Supplier<AttachmentType<Look>> TYPE = ATTACHMENTS.register("dragon_form",
        () -> AttachmentType.builder(() -> Look.NONE).sync(Look.CODEC).build());

    public static void register(IEventBus bus) { ATTACHMENTS.register(bus); }
    static void register() { NeoForge.EVENT_BUS.addListener(DragonForm::incoming); }

    /** Right for both sides. */
    public static boolean in(LivingEntity who) { return look(who) != null; }
    /** The dragon this body shows, or null. */
    public static Look look(LivingEntity who) {
        var look = who.getExistingDataOrNull(TYPE);
        return look == null || look.build.isEmpty() ? null : look;
    }
    /** The body everything collides with and aims at, in place of a standing, sneaking or swimming player's. */
    public static EntityDimensions size(LivingEntity who) { return SIZE.scale(who.getScale() / FRAME); }

    // ---- growing into it ---------------------------------------------------------------------------------------

    static boolean ranked(ServerPlayer p) { return !PlayerPoints.sealed(p) || PlayerPoints.trained(p) >= RANKS; }
    /** True Flight, for those who can learn it. */
    static boolean flies(ServerPlayer p) { return !DragonKind.of(p).flies || NaturalWings.has(p, NaturalWings.FLIGHT); }
    static int progress(ServerPlayer p) { return ranked(p) ? flies(p) ? 100 : 99 : Math.min(99, PlayerPoints.trained(p) * 100 / RANKS); }
    /** What is still missing, in words, or null. */
    static String missing(ServerPlayer p) {
        String need = (flies(p) ? "" : " True Flight.") + (ranked(p) ? "" : " " + RANKS + " trained ranks (you have " + PlayerPoints.trained(p) + ") or a free soul.");
        return need.isEmpty() ? null : "Requires" + need;
    }

    /** Only a look: what they trained most. A free soul is an alpha. */
    private static String build(ServerPlayer p) {
        if (!PlayerPoints.sealed(p)) return "powerhouse";
        int guard = PlayerPoints.bodyRank(p, 3) + PlayerPoints.bodyRank(p, 4), quick = PlayerPoints.bodyRank(p, 0) + PlayerPoints.bodyRank(p, 1), strong = PlayerPoints.bodyRank(p, 2) + PlayerPoints.bodyRank(p, 7);
        return guard > quick && guard > strong ? "tank" : quick > strong ? "blitzer" : "reaver";
    }

    // ---- the change --------------------------------------------------------------------------------------------

    /** How long it lasts: 30 seconds, 40 once mastered. */
    static int ticks(ServerPlayer p) { return TICKS + MASTERED * Mastery.level(p, ID) / 100; }

    static boolean cast(ServerPlayer p) {
        if (!Physiology.race(p).equals("dragon")) return Demon.refuse(p, "{-Only a half-dragon can do this.}");
        if (p.isPassenger()) return Demon.refuse(p, "{-Get off first.}");
        var spot = room(p);
        if (spot == null) return Demon.refuse(p, "{-No room.} A dragon needs **a space 3 blocks wide and high**.");
        var l = (ServerLevel) p.level();
        if (p.isSleeping()) p.stopSleeping();
        if (spot.distanceToSqr(p.position()) > 1e-6) p.teleportTo(spot.x, spot.y, spot.z);
        int ticks = ticks(p);
        Shifts.put(SHIFT, p, ticks, Map.of(Attributes.MAX_HEALTH, p.getMaxHealth() * HEALTH, Attributes.ARMOR, ARMOR, Attributes.KNOCKBACK_RESISTANCE, .4,
            Attributes.STEP_HEIGHT, .6, Attributes.SAFE_FALL_DISTANCE, 12.0, Attributes.ENTITY_INTERACTION_RANGE, 1.0, Attributes.CAMERA_DISTANCE, 3.0));
        numbers(p, true);
        Physiology.d(p).putBoolean(WINGS, Physiology.wings(p));
        Physiology.d(p).putBoolean("eternia_wings", true);
        p.setData(TYPE, new Look(build(p), 0));
        p.refreshDimensions();
        NaturalWings.update(p);
        show(p, 60);
        l.playSound(null, p.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.2f, .9f);
        Physiology.act(p, "presence");
        Voice.SOUL.say("YOU ARE A DRAGON", "**For " + ticks / 20 + " seconds.** {+Fly freely}, {++30% health}, {+stronger bite, breath and tail}. {-You do not fit through doors.} Cast again to change back.").to(p);
        return true;
    }

    /** Where the bigger body fits, no further than a step from here, or null. */
    private static Vec3 room(ServerPlayer p) {
        var size = size(p);
        double w = size.width() + .02, h = size.height();
        if (p.level().noCollision(p, size.makeBoundingBox(p.position()).deflate(1e-4))) return p.position();
        var middle = p.position().add(0, h / 2 + .6, 0);
        return p.level().findFreePosition(p, Shapes.create(AABB.ofSize(middle, 1.6, 1.25, 1.6)), middle, w, h, w).map(at -> at.add(0, -h / 2, 0)).orElse(null);
    }

    private static void numbers(ServerPlayer p, boolean on) {
        Physiology.mod(p, Attributes.ATTACK_DAMAGE, FANGS, on ? BITE : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        Physiology.mod(p, Attributes.MOVEMENT_SPEED, HASTE, on ? PACE : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }

    /** Back to their own body, worn out. Does nothing for anyone who is not a dragon now. */
    static void end(ServerPlayer p) {
        if (!in(p)) return;
        Shifts.end(SHIFT, p);
        numbers(p, false);
        p.setData(TYPE, Look.NONE);
        p.refreshDimensions();
        Physiology.d(p).putBoolean("eternia_wings", Physiology.d(p).getBooleanOr(WINGS, false));
        Physiology.d(p).remove(WINGS);
        NaturalWings.update(p);
        DragonLook.update(p, Physiology.race(p));
        if (!p.isAlive()) return;
        for (var tired : java.util.List.of(MobEffects.WEAKNESS, MobEffects.SLOWNESS)) p.addEffect(new MobEffectInstance(tired, TIRED, 0));
        if (!p.onGround()) p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, TIRED, 0));
        show(p, 30);
        p.level().playSound(null, p.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 1f, .7f);
        p.sendSystemMessage(Emphasis.CHAT.of("You are yourself again, and {-worn out for 10 seconds}."), true);
    }

    static void tick(ServerPlayer p, String race) {
        if (!in(p)) {
            // Left the game as a dragon: the wings go back to how they were.
            var d = Physiology.d(p);
            if (d.contains(WINGS)) { d.putBoolean("eternia_wings", d.getBooleanOr(WINGS, false)); d.remove(WINGS); }
            return;
        }
        long left = Shifts.left(SHIFT, p);
        if (left <= 0 || !p.isAlive() || p.isSpectator() || p.isPassenger() || !race.equals("dragon")) { end(p); return; }
        if (left <= 100 && left % 20 == 0) p.sendSystemMessage(Emphasis.CHAT.of("{-Dragon form ends in " + left / 20 + "}"), true);
    }

    private static void show(ServerPlayer p, int n) {
        var l = (ServerLevel) p.level();
        l.sendParticles(ParticleTypes.POOF, p.getX(), p.getY() + 1.2, p.getZ(), n, 1.4, .9, 1.4, .05);
        l.sendParticles(ParticleTypes.ENCHANT, p.getX(), p.getY() + 1.5, p.getZ(), n, 1.2, 1, 1.2, .8);
    }

    // ---- fighting as one ---------------------------------------------------------------------------------------

    /** Tells every client to open the jaws. */
    static void breathed(ServerPlayer p) {
        var look = look(p);
        if (look != null) p.setData(TYPE, new Look(look.build, look.breaths + 1));
    }
    /** Where the jaws are: in front of the body, whatever the head looks at. */
    static Vec3 mouth(ServerPlayer p) {
        double s = p.getScale() / FRAME;
        return p.position().add(Vec3.directionFromRotation(p.getXRot() * .5f, p.getYRot()).scale(2 * s)).add(0, 1.7 * s, 0);
    }

    /** A dragon shrugs off half of its own element. */
    private static void incoming(LivingIncomingDamageEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !in(p)) return;
        var mine = Physiology.element(p);
        if (Hit.read(e.getSource()).element() == mine || mine == eternia.power.Element.FIRE && e.getSource().is(DamageTypeTags.IS_FIRE))
            e.setAmount((float) (e.getAmount() * (1 - OWN_ELEMENT)));
    }
}
