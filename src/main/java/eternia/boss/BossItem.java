package eternia.boss;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** What bosses leave behind: a joke on the first line, plain instructions below, and maybe a right click. Made through {@link BossSpec}. */
public class BossItem extends Item {
    /** What a right click does. False when it could not be done: then it costs nothing. */
    @FunctionalInterface public interface Use { boolean with(ServerPlayer p, ServerLevel w, ItemStack stack); }
    /** What happens to somebody struck with it. {@code full} is false for a rushed swing. */
    @FunctionalInterface public interface Struck { void on(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full); }

    private final BossSpec from; private final String joke; private final List<String> lines; private final int wait; private final boolean spent; private final Use use;
    BossItem(Properties p, BossSpec from, String joke, List<String> lines, int wait, boolean spent, Use use) { super(p); this.from = from; this.joke = joke; this.lines = lines; this.wait = wait; this.spent = spent; this.use = use; }

    BossSpec from() { return from; }
    boolean useful() { return use != null; }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (use == null) return super.use(level, player, hand);
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
        if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        if (!use.with(p, p.level(), stack)) return InteractionResult.FAIL;
        if (wait > 0) p.getCooldowns().addCooldown(stack, wait);
        if (spent) stack.consume(1, p);
        return InteractionResult.SUCCESS;
    }
    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
        tell(out, joke, lines);
        if (from != null) out.accept(Component.literal("From: ").append(Component.translatable("entity.eternia." + from.id)).withStyle(ChatFormatting.DARK_AQUA).append(Component.literal(", level " + from.level())));
        if (from != null && use == null) for (String l : Spoils.uses(from, Spoils.trophy(stack))) out.accept(Component.literal(l).withStyle(ChatFormatting.BLUE));
    }
    static void tell(Consumer<Component> out, String joke, List<String> lines) {
        if (!joke.isEmpty()) out.accept(Component.literal(joke).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        for (String l : lines) out.accept(Component.literal(l).withStyle(ChatFormatting.BLUE));
    }

    // ---- for right clicks and blows -----------------------------------------------------------------------------
    /** Everyone near this player whom they may hurt: no friends, no pets, nobody a safe zone protects. */
    public static List<LivingEntity> foes(ServerPlayer p, double range) { return p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(range), e -> foe(p, e) && e.distanceTo(p) <= range + e.getBbWidth()); }
    public static boolean foe(ServerPlayer p, LivingEntity e) {
        return e != p && e.isAlive() && Home.fair(e) && !e.isAlliedTo(p) && !(e instanceof net.minecraft.world.entity.decoration.ArmorStand) && !(e instanceof net.minecraft.world.entity.npc.villager.AbstractVillager) && !(e instanceof eternia.folk.Citizen)
            && !(e instanceof net.minecraft.world.entity.OwnableEntity pet && pet.getOwner() == p) && !(e instanceof ServerPlayer o && (!p.canHarmPlayer(o) || !eternia.death.Zones.fair(p, o)));
    }
    /** Harm from an item, which grows with the player's soul like any skill. */
    public static boolean harm(ServerPlayer p, LivingEntity e, float amount, eternia.power.Element element) {
        var s = p.damageSources().indirectMagic(p, p); eternia.power.Hit.of(s).element(element); return e.hurtServer(p.level(), s, eternia.progress.Might.later(p, e, amount));
    }
    /** Whoever the player looks at within so many blocks, not through walls; null for nobody. */
    public static LivingEntity aim(ServerPlayer p, double range) {
        var eye = p.getEyePosition(); var look = p.getLookAngle();
        var wall = p.level().clip(new net.minecraft.world.level.ClipContext(eye, eye.add(look.scale(range)), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p)).getLocation();
        LivingEntity best = null; double near = wall.distanceTo(eye) + .5;
        for (LivingEntity e : foes(p, range)) { var at = e.getBoundingBox().inflate(.35).clip(eye, eye.add(look.scale(range))); if (at.isPresent() && at.get().distanceTo(eye) < near) { near = at.get().distanceTo(eye); best = e; } }
        return best;
    }

    /** A weapon made from a boss, which may do something more when it strikes. */
    public static final class Weapon extends Item {
        private final String joke; private final List<String> lines; private final Struck struck;
        List<String> lines() { return lines; }
        Weapon(Properties p, String joke, List<String> lines, Struck struck) { super(p); this.joke = joke; this.lines = lines; this.struck = struck; }
        @Override public void hurtEnemy(ItemStack stack, LivingEntity foe, LivingEntity by) {
            super.hurtEnemy(stack, foe, by);
            if (by instanceof ServerPlayer p && foe != p) strike(p, foe, p.getAttackStrengthScale(.5f) > .8f);
        }
        void strike(ServerPlayer p, LivingEntity foe, boolean full) { if (struck != null) struck.on(p, p.level(), foe, full); }
        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) { tell(out, joke, lines); }
    }
}
