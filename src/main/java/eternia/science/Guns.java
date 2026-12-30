package eternia.science;

import eternia.artisans.Ambient;
import eternia.text.Emphasis;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** The Repeating Crossbow and the Rifle. What is loaded is one letter per shot in the item's own data: a arrow, i iron, c copper. */
final class Guns {
    private Guns() {}
    static String loaded(ItemStack s) { return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr("eterniaLoaded", ""); }
    static void load(ItemStack s, String shots) { CustomData.update(DataComponents.CUSTOM_DATA, s, t -> t.putString("eterniaLoaded", shots)); }
    /** Takes one of these from the player's bag. Creative players need only hold the weapon. */
    static boolean take(Player p, Item item) {
        if (p.isCreative()) return true;
        var bag = p.getInventory();
        for (int i = 0; i < bag.getContainerSize(); i++) if (bag.getItem(i).is(item)) { bag.getItem(i).shrink(1); bag.setChanged(); return true; }
        return false;
    }
    private static boolean has(Player p, Item item) { return p.isCreative() || p.getInventory().countItem(item) > 0; }
    private static void line(Consumer<Component> out, String text) { out.accept(Emphasis.CHAT.of(text)); }
    private static EquipmentSlot slot(LivingEntity e) { return e.getUsedItemHand() == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND; }

    /**
     * A hand crank gives about 100 watts, so 0.4 seconds of cranking put 40 joules into the spring, and a 30 gram bolt
     * leaves at the square root of 2 × 40 / 0.03: 51 metres a second, or 2.5 blocks a tick.
     */
    static final class Repeater extends Item {
        static final int MAGAZINE = 8, CRANK = 8, SHOT = 5;
        static final double WATTS = 100, BOLT = .03;
        static double speed() { return Math.sqrt(2 * WATTS * CRANK / 20 / BOLT) / 20; }
        Repeater(Properties p) { super(p); }
        @Override public InteractionResult use(Level l, Player p, InteractionHand hand) {
            var s = p.getItemInHand(hand);
            boolean none = !has(p, Items.ARROW) && !has(p, Science.BOLT.get());
            if (none && (loaded(s).isEmpty() || p.isShiftKeyDown())) return InteractionResult.FAIL;
            p.startUsingItem(hand);
            return InteractionResult.CONSUME;
        }
        @Override public int getUseDuration(ItemStack s, LivingEntity e) { return 72000; }
        @Override public ItemUseAnimation getUseAnimation(ItemStack s) { return loaded(s).isEmpty() ? ItemUseAnimation.CROSSBOW : ItemUseAnimation.BOW; }
        @Override public void onUseTick(Level level, LivingEntity e, ItemStack s, int left) {
            if (!(level instanceof ServerLevel l) || !(e instanceof Player p)) return;
            int t = getUseDuration(s, e) - left;
            String in = loaded(s);
            var tag = s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            boolean crank = t == 0 ? in.isEmpty() || p.isShiftKeyDown() : tag.getBooleanOr("eterniaCrank", false);
            if (t == 0) CustomData.update(DataComponents.CUSTOM_DATA, s, x -> x.putBoolean("eterniaCrank", crank));
            if (crank) {
                if (t % CRANK != CRANK - 1) return;
                boolean iron = has(p, Science.BOLT.get());
                if (in.length() >= MAGAZINE || !take(p, iron ? Science.BOLT.get() : Items.ARROW)) { p.stopUsingItem(); return; }
                load(s, in + (iron ? "i" : "a"));
                l.playSound(null, p.blockPosition(), SoundEvents.CROSSBOW_LOADING_MIDDLE.value(), SoundSource.PLAYERS, .6f, 1 + in.length() * .06f);
                if (in.length() + 1 == MAGAZINE) p.stopUsingItem();
            } else if (t % SHOT == 0) {
                if (in.isEmpty()) { p.stopUsingItem(); return; }
                load(s, in.substring(1));
                shoot(l, p, s, in.charAt(0) == 'i');
                s.hurtAndBreak(1, p, slot(p));
            }
        }
        static Arrow shoot(ServerLevel l, Player p, ItemStack weapon, boolean iron) {
            var a = new Arrow(l, p, new ItemStack(iron ? Science.BOLT.get() : Items.ARROW), null);
            a.shootFromRotation(p, p.getXRot(), p.getYRot(), 0, (float) speed(), 1);
            a.setBaseDamage(2);
            if (p.isCreative()) a.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
            a.getPersistentData().putBoolean("eterniaBolt", true);
            if (iron) a.getPersistentData().putInt("eterniaMana", Shots.soak(l, p.blockPosition(), 2));
            l.addFreshEntity(a);
            l.playSound(null, p.blockPosition(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, .8f, 1.3f);
            return a;
        }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) {
            line(out, "**" + loaded(s).length() + " of " + MAGAZINE + "** bolts loaded");
            line(out, "**Hold right-click** to crank bolts in, then **hold again** to shoot.");
            line(out, "**Sneak** and hold to top it up. Uses **Iron Bolts**, then arrows.");
        }
        @Override public boolean isBarVisible(ItemStack s) { return !loaded(s).isEmpty() || s.isDamaged(); }
        @Override public int getBarWidth(ItemStack s) { return loaded(s).isEmpty() ? super.getBarWidth(s) : Math.round(13f * loaded(s).length() / MAGAZINE); }
        @Override public int getBarColor(ItemStack s) { return loaded(s).isEmpty() ? super.getBarColor(s) : 0x7fd4ff; }
    }

    /** Whether it is being loaded, or was until just now. The crossbow's cranking counts, its shooting does not. */
    static boolean loads(ItemStack s) {
        return s.getItem() instanceof Rifle || s.getItem() instanceof Repeater && s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getBooleanOr("eterniaCrank", false);
    }
    /** Muzzle-loader: 400 metres a second, four seconds to load. */
    static final class Rifle extends Item {
        static final int LOAD = 80;
        static final double SPEED = 20, IRON = 20;
        Rifle(Properties p) { super(p); }
        @Override public InteractionResult use(Level level, Player p, InteractionHand hand) {
            var s = p.getItemInHand(hand);
            String in = loaded(s);
            if (in.isEmpty()) {
                if (!has(p, Items.GUNPOWDER) || !has(p, Science.IRON_SHOT.get()) && !has(p, Science.COPPER_SHOT.get())) {
                    if (level instanceof ServerLevel) p.sendOverlayMessage(Emphasis.CHAT.of("{-You need gunpowder} and **Iron Shot** or **Copper Shot**."));
                    return InteractionResult.FAIL;
                }
                p.startUsingItem(hand);
                return InteractionResult.CONSUME;
            }
            if (level instanceof ServerLevel l) {
                load(s, "");
                fire(l, p, in.equals("i"));
                s.hurtAndBreak(1, p, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
                p.getCooldowns().addCooldown(s, 10);
            }
            return InteractionResult.CONSUME;
        }
        static Shots.Shot fire(ServerLevel l, Player p, boolean iron) {
            var way = p.getLookAngle();
            // Copper is 14% denser than iron, so the air slows the same size of ball less.
            var shot = new Shots.Shot(p, p.getEyePosition(), way.scale(SPEED), IRON, iron ? .0035 : .0035 * 7.87 / 8.96, 0, iron ? Shots.soak(l, p.blockPosition(), 6) : 0);
            if (!p.isCreative()) shot.drop = iron ? Science.IRON_SHOT.get() : Science.COPPER_SHOT.get();
            Shots.fire(l, shot);
            var at = p.getEyePosition().add(way.scale(1.2)).add(0, -.15, 0);
            l.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 10, .08, .08, .08, .03);
            l.playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.2f, 1.8f);
            // The gun is pushed back as hard as the ball and its gas are pushed forward: about 9 kilogram metres a second on 80 kilograms, drawn five times as strong so it can be felt.
            p.push(way.x * -.03, 0, way.z * -.03);
            p.syncVelocity = true;
            Shots.bang(l, p.position(), p, 32);
            return shot;
        }
        @Override public int getUseDuration(ItemStack s, LivingEntity e) { return LOAD; }
        @Override public ItemUseAnimation getUseAnimation(ItemStack s) { return ItemUseAnimation.CROSSBOW; }
        @Override public ItemStack finishUsingItem(ItemStack s, Level level, LivingEntity e) {
            if (!(level instanceof ServerLevel l) || !(e instanceof Player p)) return s;
            boolean iron = has(p, Science.IRON_SHOT.get());
            if (!has(p, Items.GUNPOWDER) || !iron && !has(p, Science.COPPER_SHOT.get())) return s;
            take(p, Items.GUNPOWDER);
            take(p, iron ? Science.IRON_SHOT.get() : Science.COPPER_SHOT.get());
            load(s, iron ? "i" : "c");
            l.playSound(null, p.blockPosition(), SoundEvents.CROSSBOW_LOADING_END.value(), SoundSource.PLAYERS, 1, .8f);
            p.sendOverlayMessage(Emphasis.CHAT.of("{+Loaded.} Right-click to fire."));
            return s;
        }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) {
            line(out, loaded(s).isEmpty() ? "{-Not loaded.}" : "{+Loaded} with " + (loaded(s).equals("i") ? "Iron Shot" : "Copper Shot"));
            line(out, "**Hold right-click 4 seconds** to load: **1 gunpowder** and **1 shot**.");
            line(out, "Then **right-click** to fire. **Monsters hear it.**");
        }
    }

    /** Bolts come faster than a creature's half second of safety after a hit, so that is shorter for them. An iron bolt gives its Mana to what it hits. */
    static void hurt(LivingIncomingDamageEvent e) {
        if (!(e.getSource().getDirectEntity() instanceof AbstractArrow a) || !a.getPersistentData().getBooleanOr("eterniaBolt", false)) return;
        e.getContainer().setPostAttackInvulnerabilityTicks(Repeater.SHOT - 1);
        e.setAmount(e.getAmount() + (float) (a.getPersistentData().getIntOr("eterniaMana", 0) / Wards.MANA));
    }
    /** Wherever a bolt ends, its Mana goes back to the land there. */
    static void gone(EntityLeaveLevelEvent e) {
        if (!(e.getEntity() instanceof AbstractArrow a) || !(e.getLevel() instanceof ServerLevel l) || a.getRemovalReason() == null || !a.getRemovalReason().shouldDestroy()) return;
        int n = a.getPersistentData().getIntOr("eterniaMana", 0);
        if (n > 0) Ambient.giveLand(l, a.blockPosition(), n);
        a.getPersistentData().remove("eterniaMana");
    }
}
