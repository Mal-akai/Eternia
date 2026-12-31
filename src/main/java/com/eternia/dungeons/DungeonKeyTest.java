package com.eternia.dungeons;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** CI for the key overhaul: identifying, omens, chosen twists, reshaping, fragments and a vault's seal. */
public final class DungeonKeyTest {
    private DungeonKeyTest() {}

    /** Old default theme files get the new monsters, edited ones are left alone, and every monster is a real one that hits. */
    private static String themes(ServerLevel l) {
        try {
            var dir = java.nio.file.Files.createTempDirectory("eternia_themes");
            var old = dir.resolve("zombie_crypt.json"); var edited = dir.resolve("spider_nest.json");
            java.nio.file.Files.writeString(old, DungeonContent.defaultFile(0, "minecraft:zombie", "minecraft:husk", "Zombies • Husks"));
            java.nio.file.Files.writeString(edited, "{}");
            DungeonContent.seedDefaultExamples(dir);
            boolean ok = java.nio.file.Files.readString(old).equals(DungeonContent.defaultFile(0)) && java.nio.file.Files.readString(edited).equals("{}");
            // A world from before 30 Dec 2026 names monsters that are gone: its own files are updated, an edited one still opens.
            java.nio.file.Files.writeString(old, DungeonContent.defaultFile(0, "eternia:ghoul", "eternia:gelatinous_cube", "Ghouls • Gelatinous Cubes"));
            DungeonContent.seedDefaultExamples(dir);
            ok &= java.nio.file.Files.readString(old).equals(DungeonContent.defaultFile(0));
            java.nio.file.Files.writeString(edited, DungeonContent.defaultFile(2, "eternia:ettercap", "minecraft:spider", "Mine"));
            var theme = DungeonContent.parse(edited);
            ok &= theme.boss() == DungeonTheme.values()[2].boss() && theme.minion() == net.minecraft.world.entity.EntityTypes.SPIDER;
            for (var f : new java.nio.file.Path[]{old, edited, dir}) java.nio.file.Files.delete(f);
            for (var t : DungeonTheme.values()) for (var type : java.util.List.of(t.boss(), t.minion())) {
                var m = type.create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                ok &= m != null && m.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) != null;
            }
            return ok ? "themes updated and armed" : "themes FAILED";
        } catch (Exception e) { return "themes FAILED " + e; }
    }

    public static String test(ServerPlayer p, BlockPos vault) {
        ItemStack mainBefore = p.getMainHandItem().copy(), offBefore = p.getOffhandItem().copy();
        StringBuilder out = new StringBuilder("keys:");
        ItemStack key = new ItemStack(DungeonItems.RARE.get());
        DungeonKeyItem item = (DungeonKeyItem) key.getItem();
        p.setItemInHand(InteractionHand.MAIN_HAND, key);
        boolean blank = item.read(key) == null;
        int study = item.getUseDuration(key, p);
        item.finishUsingItem(key, p.level(), p);
        var data = item.read(key);
        out.append(" unidentified ").append(blank).append(" (study ").append(study).append(" ticks) -> identified ").append(data != null);
        if (data == null) return out.append(" FAILED").toString();
        long seed = data.getLongOr("seed", 0L);
        for (var reagent : new net.minecraft.world.item.Item[]{Items.SUGAR, Items.FERMENTED_SPIDER_EYE, Items.IRON_INGOT, Items.GUNPOWDER, Items.LAPIS_LAZULI}) {
            p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(reagent, 2));
            DungeonKeyShaping.shape(p, data, item, key);
        }
        item.write(key, data);
        var omens = DungeonKeyShaping.omens(item.read(key));
        DungeonKeyShaping.handOff(item.read(key), DungeonRarity.RARE.ordinal());
        out.append("; omens ").append(omens).append(" (a fourth refused ").append(omens.size() == 3).append(")")
            .append(", twist ").append(DungeonKeyShaping.modifier(seed, DungeonRarity.RARE.ordinal()).title)
            .append(", 8 chests become ").append(DungeonKeyShaping.chests(seed, 8))
            .append(", extra foes ").append(DungeonKeyShaping.extraFoes(seed));
        var uncut = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath("eternia_artisans", "uncut"));
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(uncut));
        DungeonKeyShaping.shape(p, item.read(key), item, key);
        var after = item.read(key);
        out.append("; reshaped to a new dungeon ").append(after != null && after.getLongOr("seed", 0L) != seed)
            .append(" with omens cleared ").append(after != null && DungeonKeyShaping.omens(after).isEmpty());
        int sealed = 0;
        for (int i = 0; i < 400; i++) {
            ItemStack k = new ItemStack(DungeonItems.UNCOMMON.get());
            ((DungeonKeyItem) k.getItem()).finishUsingItem(k, p.level(), p);
            if (((DungeonKeyItem) k.getItem()).isSealed(k)) sealed++;
        }
        out.append("; sealed vault keys ").append(sealed / 4).append("% of found uncommon keys");
        out.append("; fragments ").append(DungeonKeyFragmentItem.part(DungeonKeyFragmentItem.of(1))).append('/')
            .append(DungeonKeyFragmentItem.part(DungeonKeyFragmentItem.of(2))).append('/').append(DungeonKeyFragmentItem.part(DungeonKeyFragmentItem.of(3)));
        for (var style : com.eternia.dungeons.layout.StairPath.Style.values())
            out.append("; ").append(style).append(" stairs ").append(com.eternia.dungeons.layout.StairPath.walkable(com.eternia.dungeons.layout.StairPath.steps(style)) ? "walkable" : "blocked FAILED");
        out.append("; ").append(themes(p.level()));
        if (vault != null) {
            ServerLevel l = p.level().getServer().overworld();
            BlockPos lock = vault.offset(0, -10, 13);
            boolean isLock = l.getBlockState(lock).is(net.minecraft.world.level.block.Blocks.LODESTONE);
            int opened = DungeonVaults.openAt(l, lock);
            out.append("; vault lock found ").append(isLock).append(", seal blocks broken ").append(opened).append(", again ").append(DungeonVaults.openAt(l, lock));
        }
        p.setItemInHand(InteractionHand.MAIN_HAND, mainBefore);
        p.setItemInHand(InteractionHand.OFF_HAND, offBefore);
        return out.toString();
    }
}
