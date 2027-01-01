package eternia.combat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Moves every sword has (GOD, 25 Dec 2026): hold right-click to turn arrows aside, and hold the stab key to drive the
 * blade into the ground against knockback, or into a wall to slide down it. Rules: docs/COMBAT_MECHANICS.md.
 *
 * A player's own client moves the player, so the drag runs there; the server decides the pose everyone sees, the wear
 * on the blade and how much of a fall the wall has taken away. All numbers are provisional.
 */
public final class Swordplay {
    private Swordplay() {}

    /** Damage a raised sword turns aside. */
    public static final TagKey<DamageType> DEFLECTS = TagKey.create(Registries.DAMAGE_TYPE, id("sword_deflects"));
    /** Half-width of the guard in degrees; a shield covers 90. */
    static final float GUARD_ANGLE = 60;

    /** How far below the feet, and beyond the body, the blade still bites. */
    static final double GROUND_REACH = 1.3, WALL_REACH = .35;
    /** What is left of the speed each tick while the blade is in the ground, standing or thrown into the air. */
    static final double GROUND_DRAG = .55, THROWN_DRAG = .7, LIFT_DRAG = .6;
    /** What is left of the falling speed each tick against a wall: settles near 3.5 blocks a second. */
    static final double WALL_DRAG = .7;
    /** Moving with the blade planted costs one durability per this many ticks. */
    static final int WEAR_TICKS = 10;
    /** A plunge needs this much of a fall; each block of it, up to a limit, adds to the damage. */
    static final double PLUNGE_FALL = 3, PLUNGE_MOST = 12, PLUNGE_GAIN = .08;
    static final int PLUNGE_WAIT = 60;

    public enum Stance { NONE, GROUND, WALL, PLUNGE, REEL, WIND, DASH }

    private static Identifier id(String path) { return Identifier.fromNamespaceAndPath("eternia", path); }

    /** Client to server: the stab key went down or up. */
    public record Stab(boolean held) implements CustomPacketPayload {
        public static final Type<Stab> TYPE = new Type<>(id("sword_stab"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Stab> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Stab::held, Stab::new);
        @Override public Type<Stab> type() { return TYPE; }
    }

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, "eternia");
    /** Seen by everyone near the player, for the pose. Not saved. */
    private static final Supplier<AttachmentType<Stance>> STANCE = ATTACHMENTS.register("sword_stance",
        () -> AttachmentType.builder(() -> Stance.NONE).sync(ByteBufCodecs.idMapper(i -> Stance.values()[Math.floorMod(i, Stance.values().length)], Stance::ordinal)).build());

    /** Players holding the stab key, and how long the blade has been dragging. */
    private static final Map<ServerPlayer, Integer> HELD = new WeakHashMap<>();

    public static void register(IEventBus bus) {
        Guard.register(ATTACHMENTS);
        Duel.register();
        Clash.register(ATTACHMENTS);
        Moves.register();
        Spar.register();
        ATTACHMENTS.register(bus);
        bus.addListener(Swordplay::components);
        bus.addListener(Guard::payloads);
        bus.addListener(Moves::payloads);
        bus.addListener(Clash::payloads);
        bus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").playToServer(Stab.TYPE, Stab.CODEC, (m, c) -> {
            if (c.player() instanceof ServerPlayer p) { if (m.held()) HELD.putIfAbsent(p, 0); else HELD.remove(p); }
        }));
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Swordplay::use);
        NeoForge.EVENT_BUS.addListener(Swordplay::tick);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (LivingIncomingDamageEvent e) -> {
            if (plunging > 0 && e.getSource().getDirectEntity() instanceof ServerPlayer) { e.setAmount(Math.max(e.getAmount(), plunging)); plunging = 0; }
        });
        if (net.neoforged.fml.loading.FMLEnvironment.getDist().isClient()) SwordplayClient.install(bus);
    }

    public static Stance stance(Player p) { return p.getExistingData(STANCE).orElse(Stance.NONE); }

    // ---- guard ---------------------------------------------------------------------------------------------------

    /**
     * Gives every sword the blocking component, other mods' swords included. Item tags are not loaded yet at this point, so
     * a sword is known by how it cuts cobwebs; {@link #use} then holds back the ones that are not in the swords tag.
     */
    private static void components(ModifyDefaultComponentsEvent e) {
        e.modifyMatching((item, had) -> had.has(DataComponents.WEAPON) && !had.has(DataComponents.BLOCKS_ATTACKS) && !had.has(DataComponents.KINETIC_WEAPON) && cutsLikeASword(had.get(DataComponents.TOOL)),
            (components, context, item) -> components.set(DataComponents.BLOCKS_ATTACKS, new BlocksAttacks(0, 0,
                List.of(new BlocksAttacks.DamageReduction(GUARD_ANGLE, Optional.of(context.getOrThrow(DEFLECTS)), 0, 1)),
                new BlocksAttacks.ItemDamageFunction(0, 1, 0), Optional.empty(),
                Optional.of(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.TRIDENT_HIT_GROUND)), Optional.empty())));
    }

    private static boolean cutsLikeASword(Tool tool) {
        return tool != null && tool.rules().stream().anyMatch(r -> r.blocks().size() == 1 && r.blocks().get(0).value() == Blocks.COBWEB);
    }

    /** Whether an item's class replaces the ordinary right-click, where the guard comes from. */
    private static final ClassValue<Boolean> OWN_USE = new ClassValue<>() {
        @Override protected Boolean computeValue(Class<?> c) {
            try { return c.getMethod("use", Level.class, Player.class, InteractionHand.class).getDeclaringClass() != Item.class; }
            catch (NoSuchMethodException e) { return true; }
        }
    };

    /** A usable item in the off hand (a shield, torches, food) keeps right-click, and only the main hand guards. */
    private static void use(PlayerInteractEvent.RightClickItem e) {
        var p = e.getEntity(); var stack = e.getItemStack();
        if (!stack.has(DataComponents.BLOCKS_ATTACKS) || !cutsLikeASword(stack.get(DataComponents.TOOL))) return;
        if (e.getHand() == InteractionHand.MAIN_HAND && Guard.broken(p)) { e.setCanceled(true); e.setCancellationResult(InteractionResult.FAIL); return; }
        if (stack.getItem() instanceof SwordPower s ? s.powerOnUse(p) : OWN_USE.get(stack.getItem().getClass())) return;
        var off = p.getOffhandItem();
        boolean idle = off.isEmpty() || off.is(ItemTags.SWORDS) || off.has(DataComponents.DEATH_PROTECTION);
        if (e.getHand() == InteractionHand.MAIN_HAND && idle && stack.is(ItemTags.SWORDS)) return;
        e.setCanceled(true); e.setCancellationResult(InteractionResult.PASS);
    }

    // ---- stab ----------------------------------------------------------------------------------------------------

    private static boolean able(Player p) {
        return p.isAlive() && !p.isSpectator() && !p.getAbilities().flying && !p.isFallFlying() && !p.isPassenger() && !p.isInWater() && !p.isInLava()
            && !p.onClimbable() && !p.isUsingItem() && p.getMainHandItem().is(ItemTags.SWORDS);
    }

    private static boolean solid(Player p, AABB box) {
        for (var shape : p.level().getBlockCollisions(p, box)) if (!shape.isEmpty()) return true;
        return false;
    }

    /** The side of the nearest wall the blade reaches, the one the player faces first, or null. */
    public static Direction wall(Player p) {
        var b = p.getBoundingBox();
        var body = new AABB(b.minX, b.minY + .5, b.minZ, b.maxX, b.maxY - .2, b.maxZ);
        var facing = p.getDirection();
        for (var d : new Direction[]{facing, facing.getClockWise(), facing.getCounterClockWise(), facing.getOpposite()})
            if (solid(p, body.expandTowards(d.getStepX() * WALL_REACH, 0, d.getStepZ() * WALL_REACH))) return d;
        return null;
    }

    /** Where the blade of a player holding the stab key goes, given their vertical speed. */
    static Stance find(Player p, double vy) {
        if (!able(p)) return Stance.NONE;
        if (p.onGround()) return Stance.GROUND;
        if (vy < 0 && wall(p) != null) return Stance.WALL;
        if (solid(p, p.getBoundingBox().expandTowards(0, -GROUND_REACH, 0))) return Stance.GROUND;
        return vy < 0 && p.fallDistance >= PLUNGE_FALL ? Stance.PLUNGE : Stance.NONE;
    }

    /** One tick of drag. */
    static Vec3 drag(Stance s, boolean onGround, Vec3 v) {
        return switch (s) {
            case NONE, PLUNGE, REEL, WIND, DASH -> v;
            case WALL -> new Vec3(v.x, v.y < 0 ? v.y * WALL_DRAG : v.y, v.z);
            case GROUND -> { double k = onGround ? GROUND_DRAG : THROWN_DRAG; yield new Vec3(v.x * k, v.y > 0 ? v.y * LIFT_DRAG : v.y, v.z * k); }
        };
    }

    /** The fall that would give this falling speed (blocks per tick), so a wall only forgives the speed it took away. */
    static double fallFor(double speed) { return speed * speed / .16; }

    private static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        Integer dragged = HELD.get(p);
        Vec3 v = p.getKnownMovement();
        Stance now = dragged == null ? Stance.NONE : find(p, v.y), before = stance(p);
        // A late movement packet reads as standing still in mid-air: keep hanging on the wall, and forgive nothing for it.
        if (before == Stance.WALL && dragged != null && v.y == 0 && find(p, -1) == Stance.WALL) return;
        if (dragged != null && p.fallDistance >= PLUNGE_FALL && v.y < 0 && now != Stance.WALL && able(p) && plunge(p, v.y)) return;
        if (Guard.reeling(p)) now = Stance.REEL;
        else if (Moves.stepping(p)) now = Stance.DASH;
        else if (now == Stance.NONE && Moves.winding(p)) now = Stance.WIND;
        if (now != before) {
            p.setData(STANCE, now);
            if (now == Stance.GROUND || now == Stance.WALL) Guard.did(p, now == Stance.WALL ? "wall" : "ground");
        }
        if (now != Stance.GROUND && now != Stance.WALL) return;
        double speed = now == Stance.WALL ? -v.y : v.horizontalDistance();
        if (now == Stance.WALL) p.fallDistance = Math.min(p.fallDistance, fallFor(speed));
        boolean entered = now != before, moving = speed > .06;
        if (!entered && !moving) return;
        HELD.put(p, ++dragged);
        if (entered || dragged % 2 == 0) sparks(p, now, entered);
        if (dragged % WEAR_TICKS == 0) p.getMainHandItem().hurtAndBreak(1, p, EquipmentSlot.MAINHAND);
    }

    private static final Map<ServerPlayer, Integer> PLUNGED = new WeakHashMap<>();
    /** The damage a plunge swells to, while its blow is being struck. */
    private static float plunging;
    static boolean plunging() { return plunging > 0; }

    /** Lands blade first on a foe below: a heavy blow that goes through a guard and takes half the fall with it. */
    static boolean plunge(ServerPlayer p, double vy) {
        if (PLUNGED.getOrDefault(p, 0) > p.tickCount) return false;
        LivingEntity foe = null;
        for (var x : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(.5, 0, .5).expandTowards(0, Math.min(vy, -.4) - .4, 0)))
            if (x != p && x.isAlive() && !x.isSpectator() && x.isAttackable() && !p.isAlliedTo(x) && !(x instanceof Player o && !p.canHarmPlayer(o))
                && !(x instanceof OwnableEntity pet && pet.getOwner() == p) && (foe == null || x.distanceToSqr(p) < foe.distanceToSqr(p))) foe = x;
        if (foe == null) return false;
        PLUNGED.put(p, p.tickCount + PLUNGE_WAIT);
        float k = (float) (1 + PLUNGE_GAIN * Math.min(p.fallDistance, PLUNGE_MOST));
        if (!Guard.smash(foe, p)) {
            plunging = (float) p.getAttributeValue(Attributes.ATTACK_DAMAGE) * k;
            try { p.attack(foe); } finally { plunging = 0; }
        }
        p.fallDistance *= .5;
        p.setDeltaMovement(p.getLookAngle().multiply(-.25, 0, -.25).add(0, .35, 0)); p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(p));
        Guard.sound(foe, SoundEvents.TRIDENT_HIT_GROUND, 1, .6f); Guard.sound(foe, SoundEvents.PLAYER_ATTACK_CRIT, 1, .6f);
        p.level().sendParticles(ParticleTypes.CRIT, foe.getX(), foe.getY(1), foe.getZ(), 24, .3, .2, .3, .3);
        Guard.did(p, "plunge");
        return true;
    }

    private static void sparks(ServerPlayer p, Stance s, boolean entered) {
        var l = p.level();
        Vec3 at; BlockPos pos;
        Direction d = s == Stance.WALL ? wall(p) : null;
        if (d != null) {
            at = p.position().add(d.getStepX() * .4, 1.3, d.getStepZ() * .4);
            pos = BlockPos.containing(at.add(d.getStepX() * .3, 0, d.getStepZ() * .3));
        } else {
            at = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(.5)).add(0, .05, 0);
            pos = BlockPos.containing(at.add(0, -.3, 0));
        }
        BlockState state = l.getBlockState(pos);
        if (!state.isAir()) l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), at.x, at.y, at.z, entered ? 12 : 4, .08, .08, .08, .05);
        if (entered) l.playSound(null, p.blockPosition(), SoundEvents.TRIDENT_HIT_GROUND, SoundSource.PLAYERS, .7f, .8f);
        else if (p.tickCount % 6 < 2) l.playSound(null, p.blockPosition(), SoundEvents.GRINDSTONE_USE, SoundSource.PLAYERS, .25f, 1.5f);
    }

    // ---- launch test ---------------------------------------------------------------------------------------------

    /** CI: real hits on a raised sword, right-click left to the off hand, and the stances beside real blocks. */
    public static String test(ServerPlayer p) {
        var l = (ServerLevel) p.level();
        ItemStack main = p.getMainHandItem().copy(), off = p.getOffhandItem().copy();
        var mode = p.gameMode.getGameModeForPlayer();
        Vec3 home = p.position();
        var foe = EntityTypes.HUSK.create(l, EntitySpawnReason.COMMAND);
        var arrow = EntityTypes.ARROW.create(l, EntitySpawnReason.COMMAND);
        var trident = EntityTypes.TRIDENT.create(l, EntitySpawnReason.COMMAND);
        if (foe == null || arrow == null || trident == null) return "swordplay FAILED: no attacker";
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.hasChangedDimension();
        var journal = eternia.artisans.PlayerPoints.journal(p);
        boolean created = journal.getBooleanOr("created", false);
        journal.putBoolean("created", true);
        for (int i = 0; i < 200 && !p.connection.hasClientLoaded(); i++) p.connection.tickClientLoadTimeout();
        var bad = new ArrayList<String>();
        p.teleportTo(home.x, 250, home.z); p.setShiftKeyDown(false); p.setYHeadRot(p.getYRot());
        Vec3 ahead = p.getLookAngle().multiply(1, 0, 1).normalize().scale(2);
        var swords = new ArrayList<Item>(List.of(Items.IRON_SWORD));
        for (String s : new String[]{"eternia_relics:kusanagi", "eternia:magisteel_sword"}) swords.add(BuiltInRegistries.ITEM.getValue(Identifier.parse(s)));
        for (Item item : swords) {
            var stack = new ItemStack(item);
            Guard.forget(p);
            p.setItemInHand(InteractionHand.MAIN_HAND, stack); p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            foe.setPos(p.position().add(ahead)); arrow.setPos(foe.position()); trident.setPos(foe.position());
            float lowered = hit(p, l, p.damageSources().arrow(arrow, foe));
            p.gameMode.useItem(p, l, stack, InteractionHand.MAIN_HAND);
            p.doTick();
            boolean up = p.isBlocking();
            float shot = hit(p, l, p.damageSources().arrow(arrow, foe)), thrown = hit(p, l, p.damageSources().trident(trident, foe)), blow = hit(p, l, p.damageSources().mobAttack(foe));
            int wear = stack.getDamageValue();
            arrow.setPos(p.position().subtract(ahead));
            float back = hit(p, l, p.damageSources().arrow(arrow, foe));
            p.stopUsingItem();
            if (!up || lowered <= 0 || shot > 0 || thrown > 0 || blow > 0 || back <= 0 || (stack.isDamageableItem() && wear < 2))
                bad.add(String.format(java.util.Locale.ROOT, "%s(up %b, lowered %.1f, arrow %.1f, trident %.1f, blow %.1f, behind %.1f, wear %d)", item, up, lowered, shot, thrown, blow, back, wear));
        }
        // Right-click stays with an off-hand item that has a use, and other weapons never guard.
        for (Item item : new Item[]{Items.SHIELD, Items.TORCH, Items.BREAD}) {
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD)); p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(item));
            p.gameMode.useItem(p, l, p.getMainHandItem(), InteractionHand.MAIN_HAND);
            if (p.isUsingItem()) bad.add("the sword took right-click from " + item);
            p.stopUsingItem();
        }
        // Mjolnir is made like a sword, but is not one.
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("eternia_relics:mjolnir")))); p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        p.gameMode.useItem(p, l, p.getMainHandItem(), InteractionHand.MAIN_HAND);
        if (p.isUsingItem()) bad.add("Mjolnir guards");
        p.stopUsingItem();
        if (new ItemStack(Items.IRON_AXE).has(DataComponents.BLOCKS_ATTACKS)) bad.add("an axe guards");
        // Stances: open air, a wall two blocks north, then a floor just below.
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD)); p.setOnGround(false);
        BlockPos feet = BlockPos.containing(p.getX(), 250, p.getZ());
        p.setPos(feet.getX() + .5, 250, feet.getZ() + .32);
        var stone = Blocks.STONE.defaultBlockState();
        var air = Blocks.AIR.defaultBlockState();
        Stance open = find(p, -1);
        l.setBlockAndUpdate(feet.north().above(), stone);
        Stance wall = find(p, -1), rising = find(p, 1);
        Direction side = wall(p);
        l.setBlockAndUpdate(feet.north().above(), air);
        l.setBlockAndUpdate(feet.below(2), stone);
        Stance ground = find(p, -1);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        Stance stick = find(p, -1);
        l.setBlockAndUpdate(feet.below(2), air);
        if (open != Stance.NONE || wall != Stance.WALL || side != Direction.NORTH || rising != Stance.NONE || ground != Stance.GROUND || stick != Stance.NONE)
            bad.add("stances: open " + open + ", wall " + wall + " " + side + ", rising " + rising + ", floor " + ground + ", stick " + stick);
        journal.putBoolean("created", created);
        Guard.forget(p);
        p.setItemInHand(InteractionHand.MAIN_HAND, main); p.setItemInHand(InteractionHand.OFF_HAND, off);
        p.teleportTo(home.x, home.y, home.z); p.fallDistance = 0;
        p.setGameMode(mode); p.removeAllEffects(); p.setHealth(p.getMaxHealth());
        return "swordplay: " + (bad.isEmpty() ? "arrows and frontal blows turned, stances right, OK" : "FAILED " + bad);
    }

    private static float hit(ServerPlayer p, ServerLevel l, DamageSource src) {
        p.removeAllEffects(); p.setHealth(p.getMaxHealth());
        p.damageCooldownTime = 0; p.setInvulnerableTime(0);
        p.hurtServer(l, src, 6);
        return p.getMaxHealth() - p.getHealth();
    }
}
