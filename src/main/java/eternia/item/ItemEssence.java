package eternia.item;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.commands.Commands;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** Read-only, data-pack extensible item classification for Systemus. Not a Tao valuation or sacrifice engine. */
public final class ItemEssence {
    private ItemEssence() {}

    public enum Tier { COMMON, UNCOMMON, RARE, EPIC, LEGENDARY, MYTHIC, TRANSCENDENT }
    private static final List<String> AFFINITIES = List.of("fire", "darkness", "ice", "air", "light", "earth", "water", "lightning", "thunder", "acid", "psychic", "poison", "sound", "space", "neutral");
    private static final List<String> KINDS = List.of("equipment", "weapon", "armor", "tool", "accessory", "material", "dragon_part", "crystal", "relic", "knowledge", "consumable", "storage", "spawn_egg", "admin_spawn", "artifact", "key");
    public record Profile(Identifier item, int count, List<String> affinities, List<String> kinds,
                          Tier rarity, String raritySource, boolean needsReview) {}

    private static TagKey<Item> tag(String path) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("eternia", "essence/" + path));
    }

    /** Classifies the current stack, not only its registry item. Call on authoritative server state. */
    public static Profile read(ItemStack stack) {
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        List<String> affinity = new ArrayList<>(), kind = new ArrayList<>();
        for (String a : AFFINITIES) if (stack.is(tag("affinity/" + a))) affinity.add(a);
        for (String k : KINDS) if (stack.is(tag("kind/" + k))) kind.add(k);

        boolean conflict = affinity.size() > 1 && affinity.contains("neutral");
        if (affinity.size() > 1) affinity.remove("neutral");
        Tier tier = null;
        int rarityTags = 0;
        for (Tier t : Tier.values()) {
            if (stack.is(tag("rarity/" + t.name().toLowerCase(Locale.ROOT)))) {
                tier = t;
                rarityTags++;
            }
        }
        String source = "authored item tag";
        boolean unresolvedCrystal = false;
        // Artisan crystals share a single registry ID for every tier. Only these two registered item
        // types may interpret the artisan instance format. Never value a custom-data number directly.
        boolean crystalId = "eternia_artisans".equals(id.getNamespace()) &&
            ("uncut".equals(id.getPath()) || "gem".equals(id.getPath()));
        if (crystalId && stack.is(tag("instance/crystal_tier"))) {
            var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            int actualTier = data.getIntOr("tier", -1);
            if (actualTier >= 0 && actualTier < Tier.values().length) {
                tier = Tier.values()[actualTier];
                source = "artisan crystal instance";
            } else unresolvedCrystal = true;
        }
        if (tier == null) {
            Rarity vanilla = stack.getOrDefault(DataComponents.RARITY, Rarity.COMMON);
            tier = switch (vanilla) {
                case COMMON -> Tier.COMMON;
                case UNCOMMON -> Tier.UNCOMMON;
                case RARE -> Tier.RARE;
                case EPIC -> Tier.EPIC;
            };
            source = "Minecraft rarity fallback";
        }
        // Missing tags are an explicit authoring gap, not evidence of no energy. Admin spawning items
        // require review separately: a legal living egg and a freely created spawn tool aren't equivalent.
        boolean review = stack.isEmpty() || affinity.isEmpty() || kind.isEmpty() || conflict ||
            rarityTags > 1 || unresolvedCrystal || kind.contains("admin_spawn");
        return new Profile(id, stack.getCount(), List.copyOf(affinity), List.copyOf(kind), tier, source, review);
    }

    /** Any player can inspect their own held stack; no inventory mutation or ascension initiation. */
    public static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("eterniaessence").executes(ctx -> {
            var source = ctx.getSource();
            var player = source.getPlayerOrException();
            var stack = player.getMainHandItem();
            if (stack.isEmpty()) {
                source.sendFailure(Component.literal("Hold an item to inspect its Systemus classification."));
                return 0;
            }
            var info = read(stack);
            source.sendSuccess(() -> Component.literal("Systemus item analysis: " + info.item() + " ×" + info.count()), false);
            source.sendSuccess(() -> Component.literal("Affinity: " +
                (info.affinities().isEmpty() ? "unclassified" : String.join(", ", info.affinities())) +
                " | Rarity: " + info.rarity().name().toLowerCase(Locale.ROOT) + " (" + info.raritySource() + ")"), false);
            source.sendSuccess(() -> Component.literal("Categories: " +
                (info.kinds().isEmpty() ? "unclassified" : String.join(", ", info.kinds()))), false);
            if (info.needsReview()) source.sendSuccess(() -> Component.literal("Metadata needs review; no synthesis value assigned."), false);
            return 1;
        }));
    }
}
