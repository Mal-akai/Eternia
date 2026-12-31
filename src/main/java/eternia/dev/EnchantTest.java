package eternia.dev;

import eternia.vfx.EnchantVisuals;
import eternia.vfx.SpellFx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Launch test: every vanilla enchantment has a look, and real blows play the right effect and only the right one. */
final class EnchantTest {
    private EnchantTest() {}

    private static ItemStack with(ServerLevel level, Item item, String... names) {
        var stack = new ItemStack(item);
        for (var n : names) stack.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, Identifier.withDefaultNamespace(n))), 2);
        return stack;
    }

    /** The effects one blow leaves around a fresh creature. */
    private static List<Integer> blow(ServerLevel level, ServerPlayer p, EntityType<? extends Mob> type, ItemStack weapon, ItemStack armour, DamageSource source) {
        LivingEntity foe = type.create(level, EntitySpawnReason.COMMAND);
        foe.setPos(p.getX() + 2, p.getY() + 30, p.getZ());
        ((Mob) foe).setNoAi(true);
        foe.getPersistentData().putInt("eternia_awakened", -1);   // one in a while would join as an elite, whose element can shrug off fire
        level.addFreshEntity(foe);
        // Thousands of casts were played this same tick, and some of them move the player: what they left here is not from this blow.
        level.getEntitiesOfClass(SpellFx.class, foe.getBoundingBox().inflate(3)).forEach(SpellFx::discard);
        ItemStack held = p.getMainHandItem();
        p.setItemSlot(EquipmentSlot.MAINHAND, weapon);
        foe.setItemSlot(EquipmentSlot.CHEST, armour);
        foe.hurtServer(level, source, 2);
        p.setItemSlot(EquipmentSlot.MAINHAND, held);
        var found = level.getEntitiesOfClass(SpellFx.class, foe.getBoundingBox().inflate(3));
        var kinds = found.stream().map(SpellFx::kind).sorted().toList();
        found.forEach(SpellFx::discard);
        foe.discard();
        return kinds;
    }

    static String test(ServerLevel level, ServerPlayer p) {
        var bad = new ArrayList<String>();
        try {
            for (var key : level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElementIds().toList())
                if (key.identifier().getNamespace().equals("minecraft") && !EnchantVisuals.listed(key.identifier().toString())) bad.add("no look for " + key.identifier());
            // The art on a sealed blade must not authorize damage or a vanilla enchant proc.
            var blade = new ItemStack(Items.IRON_SWORD);
            var data = new net.minecraft.nbt.CompoundTag();
            data.store("bladeSeal", net.minecraft.core.UUIDUtil.CODEC, java.util.UUID.randomUUID());
            var custom = net.minecraft.core.component.DataComponents.CUSTOM_DATA;
            for (String formula : List.of("EMBER", "FROST")) {
                data.putString("eterniaBladeArt", formula);
                blade.set(custom, net.minecraft.world.item.component.CustomData.of(data));
                var art = EnchantVisuals.held(blade);
                var motion = formula.equals("EMBER") ? EnchantVisuals.Held.FLAMES : EnchantVisuals.Held.RIME;
                if (art.size() != 1 || art.getFirst().look().held() != motion || !EnchantVisuals.of(blade).isEmpty())
                    bad.add("blade preview " + formula);
            }
            var mixed = with(level, Items.IRON_SWORD, "sharpness", "looting");
            mixed.set(custom, net.minecraft.world.item.component.CustomData.of(data));
            var layers = EnchantVisuals.held(mixed);
            if (layers.size() != 2 || layers.getFirst().look().held() != EnchantVisuals.Held.RIME
                    || !layers.get(1).id().equals("minecraft:sharpness")) bad.add("mixed blade priority");
            data.remove("bladeSeal");
            blade.set(custom, net.minecraft.world.item.component.CustomData.of(data));
            if (!EnchantVisuals.held(blade).isEmpty()) bad.add("ghost seal");
            var none = ItemStack.EMPTY;
            var hit = level.damageSources().playerAttack(p);
            var fire = level.damageSources().inFire();
            expect(bad, "plain sword", blow(level, p, EntityTypes.PIG, new ItemStack(Items.IRON_SWORD), none, hit), List.of());
            expect(bad, "Fire Aspect", blow(level, p, EntityTypes.PIG, with(level, Items.IRON_SWORD, "fire_aspect"), none, hit), List.of(SpellFx.FLAME));
            expect(bad, "Smite on undead", blow(level, p, EntityTypes.HUSK, with(level, Items.IRON_SWORD, "smite"), none, hit), List.of(SpellFx.PILLAR));
            expect(bad, "Smite on a pig", blow(level, p, EntityTypes.PIG, with(level, Items.IRON_SWORD, "smite"), none, hit), List.of());
            expect(bad, "three enchantments show two", blow(level, p, EntityTypes.PIG, with(level, Items.IRON_SWORD, "sharpness", "fire_aspect", "knockback"), none, hit),
                List.of(SpellFx.FLAME, SpellFx.RESONATE));
            expect(bad, "burning while holding Fire Aspect", blow(level, p, EntityTypes.PIG, with(level, Items.IRON_SWORD, "fire_aspect"), none, fire), List.of());
            expect(bad, "Fire Protection in fire", blow(level, p, EntityTypes.ZOMBIE, none, with(level, Items.IRON_CHESTPLATE, "fire_protection"), fire), List.of(SpellFx.WARD));
            expect(bad, "Fire Protection against a fist", blow(level, p, EntityTypes.ZOMBIE, none, with(level, Items.IRON_CHESTPLATE, "fire_protection"), hit), List.of());
        } catch (Exception e) { Smoke.LOG.error("Eternia smoke: enchantment visuals", e); bad.add(e.toString()); }
        return bad.isEmpty() ? "enchantment visuals OK" : "enchantment visuals FAILED " + bad;
    }

    private static void expect(List<String> bad, String what, List<Integer> got, List<Integer> want) {
        if (!got.equals(want.stream().sorted().toList())) bad.add(what + " played " + got + ", wanted " + want);
    }
}
