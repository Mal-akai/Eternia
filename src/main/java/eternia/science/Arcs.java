package eternia.science;

import eternia.artisans.Ambient;
import eternia.text.Emphasis;
import eternia.vfx.SpellFx;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LightningRodBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import eternia.power.Vfx;

/** The Arc Gauntlet and what an arc does when it lands. */
final class Arcs {
    private Arcs() {}
    enum Tip {
        LIGHTNING("lightning", 0x9fd8ff), FIRE("fire", 0xff8a3c), ICE("ice", 0xc8f4ff);
        final String word; final int colour;
        Tip(String word, int colour) { this.word = word; this.colour = colour; }
    }
    private static final Map<String, Tip> TIPS = Map.of("minecraft:copper_ingot", Tip.LIGHTNING, "eternia:lightning_mote", Tip.LIGHTNING, "minecraft:blaze_powder", Tip.FIRE,
        "eternia:fire_mote", Tip.FIRE, "minecraft:packed_ice", Tip.ICE, "eternia:ice_mote", Tip.ICE);

    /** Water with salts in it conducts, so a wet body takes half as much again. */
    static final double WET = 1.5, FADE = .7, HOP = 4, WET_HOP = 6;

    /** Metal clothes lead a current round the body instead of through it. Linemen wear such suits. A tenth less for each piece. */
    static double caged(LivingEntity e) {
        int n = 0;
        for (var slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            String id = BuiltInRegistries.ITEM.getKey(e.getItemBySlot(slot).getItem()).getPath();
            if (id.startsWith("iron_") || id.startsWith("golden_") || id.startsWith("copper_") || id.startsWith("chainmail_") || id.startsWith("netherite_") || id.startsWith("forged_") || id.startsWith("exo_")) n++;
        }
        return 1 - .1 * n;
    }
    private static Vec3 middle(Entity e) { return e.position().add(0, e.getBbHeight() * .6, 0); }
    static void draw(ServerLevel l, Vec3 from, Vec3 to, int colour) {
        var way = to.subtract(from);
        SpellFx.spawn(l, from, SpellFx.ARC, colour, .5f, 7, way, (float) way.length(), Vfx.Theme.LIGHTNING);
        l.sendParticles(ParticleTypes.ELECTRIC_SPARK, to.x, to.y, to.z, 8, .2, .3, .2, .15);
    }
    private static boolean open(ServerLevel l, Vec3 a, Vec3 b, Entity by) {
        return l.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, by == null ? net.minecraft.world.phys.shapes.CollisionContext.empty() : net.minecraft.world.phys.shapes.CollisionContext.of(by))).getType() == HitResult.Type.MISS;
    }

    /** Lands on one body, then jumps to the nearest next one. Fire stays where it lands. Returns the damage dealt out, for the Mana bill. */
    static double strike(ServerLevel l, Vec3 from, LivingEntity first, double damage, Tip tip, DamageSource source, int most, java.util.function.Predicate<LivingEntity> next) {
        var hit = new ArrayList<LivingEntity>();
        double all = 0;
        for (var e = first; e != null && hit.size() < most; ) {
            draw(l, from, middle(e), tip.colour);
            boolean wet = e.isInWaterOrRain();
            double n = damage * (tip == Tip.LIGHTNING ? (wet ? WET : 1) * caged(e) : 1);
            hit.add(e);
            all += n;
            boolean hurt = e.hurtServer(l, source, (float) n);
            if (hurt && tip == Tip.FIRE && !wet) e.igniteForSeconds(5);
            if (hurt && tip == Tip.ICE) { e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, wet ? 100 : 60, 2)); e.setTicksFrozen(Math.max(e.getTicksFrozen(), 160)); }
            if (tip == Tip.FIRE) break;
            from = middle(e);
            damage *= FADE;
            var at = from;
            double hop = tip == Tip.LIGHTNING && wet ? WET_HOP : HOP;
            e = l.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(hop), x -> x.isAlive() && !x.isSpectator() && !hit.contains(x) && next.test(x) && middle(x).distanceTo(at) <= hop && open(l, at, middle(x), null))
                .stream().min(Comparator.comparingDouble(x -> middle(x).distanceToSqr(at))).orElse(null);
        }
        l.playSound(null, BlockPos.containing(from), tip == Tip.FIRE ? SoundEvents.FIRECHARGE_USE : tip == Tip.ICE ? SoundEvents.GLASS_BREAK : SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, .5f, 1.7f);
        return all;
    }

    /** An Arc Coil lets go. Whatever is nearest gets it; a lightning rod counts too, and takes it to the ground. */
    static boolean discharge(ServerLevel l, Vec3 tip, double far, float damage) {
        BlockPos rod = null;
        double near = far;
        int r = (int) Math.ceil(far);
        var at = BlockPos.containing(tip);
        for (var q : BlockPos.betweenClosed(at.offset(-r, -r, -r), at.offset(r, r, r)))
            if (l.getBlockState(q).getBlock() instanceof LightningRodBlock && Vec3.atCenterOf(q).distanceTo(tip) < near) { near = Vec3.atCenterOf(q).distanceTo(tip); rod = q.immutable(); }
        double close = near;
        var who = l.getEntitiesOfClass(LivingEntity.class, new AABB(tip, tip).inflate(far), e -> shocks(l, e) && middle(e).distanceTo(tip) < close && open(l, tip, middle(e), null))
            .stream().min(Comparator.comparingDouble(e -> middle(e).distanceToSqr(tip))).orElse(null);
        if (who != null) { strike(l, tip, who, damage, Tip.LIGHTNING, l.damageSources().lightningBolt(), 3, e -> shocks(l, e)); return true; }
        // It only sparks at a rod while there is something to scare off, so an idle coil keeps its charge.
        if (rod == null || l.getEntitiesOfClass(LivingEntity.class, new AABB(tip, tip).inflate(far), e -> shocks(l, e)).isEmpty()) return false;
        draw(l, tip, Vec3.atCenterOf(rod), Tip.LIGHTNING.colour);
        l.playSound(null, rod, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.BLOCKS, .5f, 1.7f);
        return true;
    }
    private static boolean shocks(ServerLevel l, LivingEntity e) {
        return e.isAlive() && !e.isSpectator() && !(e instanceof net.minecraft.world.entity.decoration.ArmorStand) && !(e instanceof Player p && (p.isCreative() || !l.isPvpAllowed()));
    }

    /**
     * Three blocks of iron in a coil hold its Mana, and it drinks more by itself where the land is rich. Every point of
     * damage costs 2 Mana, the same as for a spell, and that Mana goes back to the land where the arc ends.
     */
    static final class Gauntlet extends Item {
        static final double CORE = 27 * Metals.PER_INGOT, DAMAGE = 6, RANGE = 12;
        static final int WAIT = 24;
        Gauntlet(Properties p) { super(p); }
        static double mana(ItemStack s) { return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getDoubleOr("eterniaMana", 0); }
        static void mana(ItemStack s, double n) { CustomData.update(DataComponents.CUSTOM_DATA, s, t -> t.putDouble("eterniaMana", Math.clamp(n, 0, CORE))); }
        static Tip tip(ItemStack s) { return Tip.values()[Math.clamp(s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getIntOr("eterniaTip", 0), 0, 2)]; }
        static void tip(ItemStack s, Tip t) { CustomData.update(DataComponents.CUSTOM_DATA, s, x -> x.putInt("eterniaTip", t.ordinal())); }

        /** The body closest to where the player looks, inside a cone of about 12 degrees. */
        static LivingEntity aim(ServerLevel l, Player p) { return aim(l, p, RANGE); }
        static LivingEntity aim(ServerLevel l, Player p, double range) {
            var eye = p.getEyePosition();
            var look = p.getLookAngle();
            return l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(range), e -> e != p && e.isAlive() && !e.isSpectator() && e != p.getVehicle()
                    && !(e instanceof Player o && !p.canHarmPlayer(o)) && !(e instanceof net.minecraft.world.entity.TamableAnimal t && t.isOwnedBy(p)))
                .stream().filter(e -> { var to = middle(e).subtract(eye); double d = to.length(); return d <= range && (to.dot(look) / d > .978 || e.getBoundingBox().inflate(.2).clip(eye, eye.add(look.scale(range))).isPresent()) && open(l, eye, middle(e), p); })
                .min(Comparator.comparingDouble(e -> { var to = middle(e).subtract(eye); return -to.dot(look) / to.length() + to.length() / 100; })).orElse(null);
        }
        @Override public InteractionResult use(Level level, Player p, InteractionHand hand) {
            var s = p.getItemInHand(hand);
            var other = p.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
            var swap = TIPS.get(BuiltInRegistries.ITEM.getKey(other.getItem()).toString());
            if (!(level instanceof ServerLevel l)) return InteractionResult.CONSUME;
            if (p.isShiftKeyDown() && swap != null) {
                if (tip(s) == swap) { say(p, "It already has a tip for **" + swap.word + "**."); return InteractionResult.CONSUME; }
                other.consume(1, p);
                tip(s, swap);
                say(p, "{+New tip:} this shoots **" + swap.word + "** now.");
                l.playSound(null, p.blockPosition(), SoundEvents.COPPER_BULB_TURN_ON, SoundSource.PLAYERS, 1, 1.2f);
                return InteractionResult.CONSUME;
            }
            fire(l, p, s, aim(l, p));
            return InteractionResult.CONSUME;
        }
        /** Returns whether it went off. */
        static boolean fire(ServerLevel l, Player p, ItemStack s, LivingEntity at) {
            double have = p.isCreative() ? CORE : mana(s);
            if (have < DAMAGE * Wards.MANA) { say(p, "{-Not enough Mana.} **Use it on charged iron**, or hold it where the land is rich."); return false; }
            if (at == null) { say(p, "Nothing within **" + (int) RANGE + " blocks** to jump to."); return false; }
            var tip = tip(s);
            boolean duel = at instanceof Player;
            int most = have >= DAMAGE * Wards.MANA * 2.5 ? 3 : 1;
            double done = strike(l, p.getEyePosition().add(p.getLookAngle().scale(.6)).add(0, -.35, 0), at, DAMAGE, tip, l.damageSources().indirectMagic(p, p), most,
                e -> e != p && (e instanceof Enemy || duel && e instanceof Player o && p.canHarmPlayer(o)));
            double cost = Math.min(have, done * Wards.MANA);
            if (!p.isCreative()) mana(s, have - cost);
            Ambient.giveLand(l, at.blockPosition(), (int) cost);
            s.hurtAndBreak(1, p, p.getMainHandItem() == s ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
            p.getCooldowns().addCooldown(s, WAIT);
            return true;
        }
        /** Used on charged iron: its core fills from the block. */
        static String fill(ServerPlayer p, ItemStack s, BlockPos at) {
            double got = ManaField.of(p.level()).draw(at, CORE - mana(s));
            mana(s, mana(s) + got);
            return got < .5 ? mana(s) > CORE - 1 ? "Its core is **full**." : "{-No Mana in this.}" : "{+Took " + Math.round(got) + " Mana.} The gauntlet holds **" + Math.round(mana(s)) + " of " + (int) CORE + "**.";
        }
        /** In the hand, its coil pulls Mana out of rich land: 3 a second. */
        @Override public void inventoryTick(ItemStack s, ServerLevel l, Entity by, EquipmentSlot slot) {
            if (slot != EquipmentSlot.MAINHAND && slot != EquipmentSlot.OFFHAND || by.tickCount % 20 != 0 || !(by instanceof ServerPlayer) || mana(s) >= CORE - 1) return;
            int got = Shots.soak(l, by.blockPosition(), (int) Math.min(3, CORE - mana(s)));
            if (got > 0) mana(s, mana(s) + got);
        }
        @Override public boolean shouldCauseReequipAnimation(ItemStack a, ItemStack b, boolean moved) { return moved || !a.is(b.getItem()); }
        @Override public boolean isBarVisible(ItemStack s) { return true; }
        @Override public int getBarWidth(ItemStack s) { return (int) Math.round(13 * mana(s) / CORE); }
        @Override public int getBarColor(ItemStack s) { return tip(s).colour; }
        private static void say(Player p, String text) { p.sendOverlayMessage(Emphasis.CHAT.of(text)); }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) {
            var t = tip(s);
            for (String line : List.of("**" + Math.round(mana(s)) + " of " + (int) CORE + " Mana** • shoots **" + t.word + "**",
                switch (t) { case LIGHTNING -> "**Jumps** to 2 more enemies. **Half as much again on wet ones.** Metal armour weakens it."; case FIRE -> "**Sets one enemy on fire.**"; case ICE -> "**Slows** up to 3 enemies."; },
                "**Right-click** to fire. **Use on charged iron** to fill it.",
                "New tip: hold **copper**, **blaze powder** or **packed ice** in the other hand and **sneak + right-click**."))
                out.accept(Emphasis.CHAT.of(line));
        }
    }
}
