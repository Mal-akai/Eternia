package eternia.codex;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** How Eternia works, in brief. Controls come from the player's actual key settings. */
final class GuidePanel extends Screen {
    GuidePanel() { super(Component.literal("Guide")); }

    private static String key(String id) {
        var k = net.minecraft.client.KeyMapping.get(id);
        return k == null ? "?" : k.getTranslatedKeyMessage().getString();
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        int x = 10, y = 6, w = width - 20;
        String[][] parts = {
            {"Controls", "Codex: " + key("key.eternia.character") + "   ·   Arts: " + key("key.eternia.skill_tree")
                + "   ·   Abilities: " + key("key.eternia.ability_1") + ", " + key("key.eternia.ability_2") + ", " + key("key.eternia.ability_3")
                + "   ·   Word: " + key("key.eternia.word")},
            {"Your Word", "Every soul carries one Word, a verb no one else in the world holds. It stays hidden until your soul holds enough Tao, then awakens with real power over that verb, and grows stronger again when enlightened."},
            {"Growing stronger", "Sprint and exert yourself to earn training points. Spend them on your body in Character, or on techniques and arts in Arts."},
            {"Tao", "Every creature has a soul. Slaying one takes part of its Tao; the rest returns to Gaia's sun. Killing the same kind over and over yields less."},
            {"Abilities", "Learned abilities sit on your keys and show beside the hotbar. Force techniques use Stamina, Magika uses Mana, native expressions use Tao."},
            {"Dragons", "Dragons grow through five ages, claim territories and guard their eggs. Read the Bestiary before you hunt one."},
        };
        for (String[] p : parts) {
            g.text(font, p[0], x, y, Codex.GOLD, true);
            y += 12;
            y = g.textWithWordWrap(font, Component.literal(p[1]), x, y, w, Codex.CREAM, false) + 8;
        }
    }
}
