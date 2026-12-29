package eternia.item;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Blocking for Eternia's shields. In 26.3 being a ShieldItem is not enough: an item only blocks (and only reacts to
 * right-click) if it carries the blocks_attacks component.
 */
public final class Shields {
    private Shields() {}

    /** Blocks like the ordinary shield: everything from the front except what the game says goes through shields. */
    public static Item.Properties ordinary(Item.Properties p) { return blocks(p, 0, 1, false); }

    /** Up at once, never knocked aside by an axe, and stops magic too. */
    public static Item.Properties divine(Item.Properties p) { return blocks(p, 0, 0, true); }

    private static Item.Properties blocks(Item.Properties p, float delay, float axe, boolean magic) {
        return p.delayedComponent(DataComponents.BLOCKS_ATTACKS, context -> new BlocksAttacks(delay, axe,
                List.of(new BlocksAttacks.DamageReduction(90, Optional.empty(), 0, 1)),
                new BlocksAttacks.ItemDamageFunction(3, 1, 1),
                Optional.of(context.getOrThrow(magic ? DamageTypeTags.BYPASSES_INVULNERABILITY : DamageTypeTags.BYPASSES_SHIELD)),
                Optional.of(SoundEvents.SHIELD_BLOCK), Optional.of(SoundEvents.SHIELD_BREAK)))
            .component(DataComponents.BREAK_SOUND, SoundEvents.SHIELD_BREAK);
    }

    /**
     * CI: raises each shield the way a right-click does, in either hand, and takes real hits. A blow and an arrow from the
     * front must do nothing, a blow from behind must hurt, and so must one with the shield lowered.
     */
    public static String test(ServerPlayer p, List<Item> shields) {
        var l = (ServerLevel) p.level();
        ItemStack main = p.getMainHandItem().copy(), off = p.getOffhandItem().copy();
        var mode = p.gameMode.getGameModeForPlayer();
        Vec3 home = p.position();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var bad = new ArrayList<String>();
        var foe = EntityTypes.HUSK.create(l, EntitySpawnReason.COMMAND);
        var arrow = EntityTypes.ARROW.create(l, EntitySpawnReason.COMMAND);
        if (foe == null || arrow == null) return "shields FAILED: no attacker";
        // Nobody can be hurt while making their character, changing dimension (the White Room), or before their client
        // reports in. Any of those would make every hit look blocked.
        p.hasChangedDimension();
        var journal = eternia.artisans.PlayerPoints.journal(p);
        boolean created = journal.getBooleanOr("created", false);
        journal.putBoolean("created", true);
        for (int i = 0; i < 200 && !p.connection.hasClientLoaded(); i++) p.connection.tickClientLoadTimeout();
        for (Item item : shields) for (var hand : InteractionHand.values()) {
            var stack = new ItemStack(item);
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            p.setItemInHand(hand, stack);
            p.teleportTo(home.x, 250, home.z); p.setShiftKeyDown(false); p.setYHeadRot(p.getYRot());
            Vec3 ahead = p.getLookAngle().multiply(1, 0, 1).normalize().scale(2);
            foe.setPos(p.position().add(ahead)); arrow.setPos(p.position().add(ahead));
            var blow = p.damageSources().mobAttack(foe);
            float lowered = hit(p, l, blow);
            p.getPersistentData().remove("DKShieldUntil");
            p.gameMode.useItem(p, l, p.getItemInHand(hand), hand);
            for (int i = 0; i < 7; i++) p.doTick();
            foe.setPos(p.position().add(ahead)); arrow.setPos(p.position().add(ahead));
            boolean up = p.isBlocking();
            float front = hit(p, l, blow), shot = hit(p, l, p.damageSources().arrow(arrow, foe));
            // Magic goes through every shield but the Aegis.
            float spell = hit(p, l, p.damageSources().indirectMagic(foe, foe));
            boolean magic = stack.typeHolder().is(k -> k.identifier().getPath().equals("aegis")) == (spell <= 0);
            int wear = p.getItemInHand(hand).getDamageValue();
            // Dragon shields answer a block with their element, which starts this recharge.
            boolean answered = !(stack.typeHolder().is(k -> k.identifier().getNamespace().equals("eternia_dragonkind"))) || p.getPersistentData().contains("DKShieldUntil");
            foe.setPos(p.position().subtract(ahead));
            float back = hit(p, l, blow);
            p.stopUsingItem();
            if (!up || !answered || !magic || front > 0 || shot > 0 || wear <= 0 || back <= 0 || lowered <= 0)
                bad.add(String.format(java.util.Locale.ROOT, "%s %s(up %b, answered %b, front %.1f, arrow %.1f, magic %.1f, wear %d, behind %.1f, lowered %.1f)", item, hand, up, answered, front, shot, spell, wear, back, lowered));
        }
        journal.putBoolean("created", created);
        p.setItemInHand(InteractionHand.MAIN_HAND, main); p.setItemInHand(InteractionHand.OFF_HAND, off);
        p.teleportTo(home.x, home.y, home.z); p.fallDistance = 0;
        p.setGameMode(mode); p.removeAllEffects(); p.setHealth(p.getMaxHealth());
        return "shields: " + (bad.isEmpty() ? "all " + shields.size() + " block in both hands, OK" : "FAILED " + bad);
    }

    private static float hit(ServerPlayer p, ServerLevel l, net.minecraft.world.damagesource.DamageSource src) {
        p.removeAllEffects(); p.setHealth(p.getMaxHealth());
        p.damageCooldownTime = 0; p.setInvulnerableTime(0);
        // A parry leaves the attacker reeling for a moment. This one is not in the world, so its time has to be moved on by hand.
        if (src.getEntity() != null) src.getEntity().tickCount += 200;
        p.hurtServer(l, src, 20);
        return p.getMaxHealth() - p.getHealth();
    }
}
