package eternia.boss;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Armour made from a boss: four pieces that guard better the higher the boss stands on the Ladder, and one trick for whoever wears all four.
 * Made through {@link BossSpec#armour}. The pieces are drawn by ArmourLayer, their files come from tools/boss_armour.py.
 */
public final class BossArmour {
    private BossArmour() {}
    static final ArmorType[] SLOTS = {ArmorType.HELMET, ArmorType.CHESTPLATE, ArmorType.LEGGINGS, ArmorType.BOOTS};

    /** What a full set does. Each method is a moment in which it may do something; a set uses one or two. */
    public static class Trick {
        final List<String> lines;
        public Trick(String... lines) { this.lines = List.of(lines); }
        /** Twice a second. */
        protected void worn(ServerPlayer p, ServerLevel w) { }
        /** Its wearer is about to be hurt: gives back how much still gets through. */
        protected float hurt(ServerPlayer p, ServerLevel w, DamageSource source, float amount) { return amount; }
        /** Its wearer hits somebody by hand: gives back how hard. {@code full} is false for a rushed swing. */
        protected float hit(ServerPlayer p, ServerLevel w, LivingEntity foe, float amount, boolean full) { return amount; }
        /** Nothing knocks its wearer back. */
        protected boolean steady() { return false; }
        /** The same, but only at some moments. */
        protected boolean steady(ServerPlayer p) { return steady(); }
        /** Its wearer is about to die: true if something else happens instead. It must give back some health. */
        protected boolean saves(ServerPlayer p, ServerLevel w) { return false; }
        /** Its wearer defeated somebody. */
        protected void beat(ServerPlayer p, ServerLevel w, LivingEntity foe) { }
        /** Its wearer finished a meal. */
        protected void ate(ServerPlayer p, ServerLevel w) { }
    }

    public static final class Piece extends Item {
        public final BossSpec boss; final String joke; final Trick trick;
        Piece(Properties p, BossSpec boss, String joke, Trick trick) { super(p); this.boss = boss; this.joke = joke; this.trick = trick; }
        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
            BossItem.tell(out, joke, List.of());
            out.accept(Component.literal("All four pieces:").withStyle(ChatFormatting.GOLD)); for (String l : trick.lines) out.accept(Component.literal(l).withStyle(ChatFormatting.BLUE));
        }
    }

    static void make(BossSpec boss, String joke, Trick trick) {
        if (!boss.placed()) throw new IllegalStateException(boss.id + " needs its level before its armour");
        int k = Ladder.plate(boss.level());
        var material = new ArmorMaterial(28 + 7 * k, new EnumMap<>(Map.of(ArmorType.BOOTS, 3 + k / 2, ArmorType.LEGGINGS, 6 + k / 2, ArmorType.CHESTPLATE, 7 + Math.min(k, 1), ArmorType.HELMET, 3 + k / 2, ArmorType.BODY, 9 + k)), 14, SoundEvents.ARMOR_EQUIP_LEATHER, 1.5f + k, k == 2 ? .1f : 0f, BossSpec.mends(boss.id),
            ResourceKey.create(EquipmentAssets.ROOT_ID, Identifier.fromNamespaceAndPath("eternia", "boss_" + boss.id)));
        for (ArmorType t : SLOTS) boss.item(boss.id + "_" + t.getName(), p -> new Piece(p, boss, joke, trick), () -> new Item.Properties().humanoidArmor(material, t).rarity(Rarity.RARE));
    }

    /** The trick of a full set on this player, or null. */
    public static Trick of(LivingEntity e) {
        Trick all = null;
        for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) { if (!(e.getItemBySlot(s).getItem() instanceof Piece p) || all != null && all != p.trick) return null; all = p.trick; }
        return all;
    }
    static void listen() {
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && of(p) instanceof Trick t && t.steady(p)) e.setCanceled(true); });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> { if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 10 == 0 && p.isAlive() && !p.isSpectator() && of(p) instanceof Trick t) t.worn(p, p.level()); });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, (LivingIncomingDamageEvent e) -> {
            if (!(e.getEntity().level() instanceof ServerLevel w) || e.isCanceled()) return;
            if (e.getSource().isDirect() && e.getSource().getEntity() instanceof ServerPlayer p && p != e.getEntity() && e.getSource().is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK) && of(p) instanceof Trick t) e.setAmount(t.hit(p, w, e.getEntity(), e.getAmount(), p.getAttackStrengthScale(.5f) > .8f));
            if (e.getEntity() instanceof ServerPlayer p && !e.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && of(p) instanceof Trick t) { float n = t.hurt(p, w, e.getSource(), e.getAmount()); if (n <= 0) e.setCanceled(true); else e.setAmount(n); }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (LivingDeathEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && !e.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && of(p) instanceof Trick t && t.saves(p, p.level())) e.setCanceled(true); });
        NeoForge.EVENT_BUS.addListener((LivingDeathEvent e) -> { if (e.getSource().getEntity() instanceof ServerPlayer p && p != e.getEntity() && of(p) instanceof Trick t) t.beat(p, p.level(), e.getEntity()); });
        NeoForge.EVENT_BUS.addListener((LivingEntityUseItemEvent.Finish e) -> { if (e.getEntity() instanceof ServerPlayer p && e.getItem().has(DataComponents.FOOD) && of(p) instanceof Trick t) t.ate(p, p.level()); });
    }
}
