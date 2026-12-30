package eternia.science;

import eternia.text.Emphasis;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;

/** The Exo-Suit: motors that do most of what muscles do, for as long as the batteries last. Without power it is dead weight. */
final class Suit {
    private Suit() {}
    static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    static final ArmorMaterial PLATE = new ArmorMaterial(30, Map.of(ArmorType.BOOTS, 2, ArmorType.LEGGINGS, 6, ArmorType.CHESTPLATE, 7, ArmorType.HELMET, 3, ArmorType.BODY, 7), 8,
        SoundEvents.ARMOR_EQUIP_IRON, 1, 0, TagKey.create(Registries.ITEM, id("repairs/exo")), ResourceKey.create(EquipmentAssets.ROOT_ID, id("exo")));
    /** Watts standing, walking and sprinting: the few hundred watts that real powered suits need. */
    static final double STAND = 30, WALK = 150, SPRINT = 400;
    /**
     * One burst of the jet: 80 kilograms of person and 40 of suit thrown to 10 metres a second is 6 kilojoules, and the jet
     * wastes four tenths of what it gets.
     */
    static final double JET = .5 * 120 * 10 * 10 / .6;
    static final int BETWEEN = 12;
    private static Identifier id(String s) { return Identifier.fromNamespaceAndPath("eternia", s); }

    private record Lift(Holder<Attribute> what, double by, Operation how) {}
    private static final List<Lift> ON = List.of(new Lift(Attributes.ATTACK_DAMAGE, .4, Operation.ADD_MULTIPLIED_BASE), new Lift(Attributes.MOVEMENT_SPEED, .3, Operation.ADD_MULTIPLIED_BASE),
        new Lift(Attributes.STEP_HEIGHT, .5, Operation.ADD_VALUE), new Lift(Attributes.JUMP_STRENGTH, .13, Operation.ADD_VALUE), new Lift(Attributes.SAFE_FALL_DISTANCE, 7, Operation.ADD_VALUE),
        new Lift(Attributes.BLOCK_BREAK_SPEED, .25, Operation.ADD_MULTIPLIED_BASE), new Lift(Attributes.KNOCKBACK_RESISTANCE, .3, Operation.ADD_VALUE));
    private static final List<Lift> OFF = List.of(new Lift(Attributes.MOVEMENT_SPEED, -.2, Operation.ADD_MULTIPLIED_BASE));
    private static final Identifier POWER = id("exo_power"), WEIGHT = id("exo_weight");

    private static final class State { boolean jump; int wait; Boolean on; }
    private static final Map<ServerPlayer, State> WORN = new WeakHashMap<>();

    static boolean full(Player p) { for (var s : SLOTS) if (!(p.getItemBySlot(s).getItem() instanceof Plate)) return false; return true; }
    static double watts(boolean moving, boolean sprint) { return sprint ? SPRINT : moving ? WALK : STAND; }
    private static void put(Player p, List<Lift> list, Identifier id, boolean on) {
        for (var x : list) {
            var a = p.getAttribute(x.what);
            if (a == null || a.hasModifier(id) == on) continue;
            if (on) a.addTransientModifier(new AttributeModifier(id, x.by, x.how)); else a.removeModifier(id);
        }
    }
    static boolean powered(Player p) { return p.getAttribute(Attributes.STEP_HEIGHT).hasModifier(POWER); }

    static void tick(ServerPlayer p) {
        boolean full = full(p);
        var state = WORN.get(p);
        if (!full) {
            if (state == null) return;
            put(p, ON, POWER, false); put(p, OFF, WEIGHT, false);
            WORN.remove(p);
            return;
        }
        if (state == null) WORN.put(p, state = new State());
        var l = (ServerLevel) p.level();
        var in = p.getLastClientInput();
        if (p.tickCount % 10 == 0 || state.on == null) {
            boolean moving = in.forward() || in.backward() || in.left() || in.right() || in.jump();
            boolean on = Packs.draw(l, p, watts(moving, p.isSprinting()) / 2);
            put(p, ON, POWER, on); put(p, OFF, WEIGHT, !on);
            if (state.on == null || state.on != on) {
                p.sendOverlayMessage(Emphasis.CHAT.of(on ? "{+Exo-Suit on.} **Jump again in the air** for the jet." : "{-The Exo-Suit has no power and is heavy.} Carry a charged **Mana Battery**."));
                l.playSound(null, p.blockPosition(), on ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, .5f, 1.6f);
            }
            state.on = on;
        }
        if (state.wait > 0) state.wait--;
        boolean press = in.jump() && !state.jump;
        state.jump = in.jump();
        if (press && !p.onGround() && state.wait == 0 && state.on && !p.getAbilities().flying && !p.isFallFlying() && !p.isPassenger() && !p.isInWater() && !p.onClimbable()) { if (jet(l, p)) state.wait = BETWEEN; }
    }
    static boolean jet(ServerLevel l, ServerPlayer p) {
        if (!Packs.draw(l, p, JET)) return false;
        var in = p.getLastClientInput();
        var way = net.minecraft.world.phys.Vec3.directionFromRotation(0, p.getYRot()).scale(in.forward() ? .45 : in.backward() ? -.3 : 0);
        var now = p.getKnownMovement();
        p.setDeltaMovement(now.x + way.x, .75, now.z + way.z);
        p.syncVelocity = true;
        p.resetFallDistance();
        p.connection.resetFlyingTicks();
        l.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + .1, p.getZ(), 14, .2, .05, .2, .06);
        l.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.getX(), p.getY() + .6, p.getZ(), 10, .15, .2, .15, .03);
        l.playSound(null, p.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, .8f, .7f);
        return true;
    }

    static final class Plate extends Item {
        Plate(Properties p) { super(p); }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) {
            for (String line : List.of("Wear **all 4 pieces** and carry a charged **Mana Battery**:", "{+40% stronger}, {+30% faster}, digs {+25% faster}, jumps **2 blocks**, falls **10** unhurt.",
                "**Jump again in the air** to fire the jet (10 kJ).", "One battery walks **18 minutes**. {-Without power it is heavy.}")) out.accept(Emphasis.CHAT.of(line));
        }
    }
}
