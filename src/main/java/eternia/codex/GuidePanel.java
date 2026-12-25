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
            {"Controls", "Codex: " + key("key.eternia.character") + "   ·   Soul tree: " + key("key.eternia.skill_tree")
                + "   ·   Skills: " + key("key.eternia.ability_1") + ", " + key("key.eternia.ability_2") + ", " + key("key.eternia.ability_3") + ", " + key("key.eternia.ability_4") + ", " + key("key.eternia.ability_5") + " (next loadout: " + key("key.eternia.loadout_next") + ")"
                + "   ·   Word: " + key("key.eternia.word") + " (switch: " + key("key.eternia.word_next") + ")"},
            {"Systemus", "Systemus trains you: sprint and exert yourself to earn Physical and Magika points and spend them on your body in Character. It also seals your soul at 10 Tao. Everything Systemus gives, it takes back when you ascend."},
            {"Soul tree", "Once the seal lifts, your Tao can grow. Every milestone of maximum Tao gives soul points for the soul tree: a stronger body, more Tao, Tao moves. At 100 Tao you gain Soul Sight."},
            {"Your Word", "Every soul carries one Word, a verb no one else in the world holds. You learn it when your soul reaches 100 Tao, but it only answers you once you finish the soul tree and open the Nth."},
            {"Universal Skills", "Skills anyone can learn, whatever their affinity, taught by sealed scrolls. Use one in hand, then assign the skill in Codex > Skills. A technique inherited from your body cannot be taught by a scroll."},
            {"Tao", "Every creature has a soul. Slaying one takes part of its Tao; the rest returns to Gaia's sun. Killing the same kind over and over yields less."},
            {"Abilities", "Abilities sit on your keys and show beside the hotbar. Techniques use Stamina, Magic Sense uses Mana, Tao moves use Tao. Every skill levels up with use, to 100. Levels 1, 10, 25, 50, 75 and 100 bring big buffs. Humans level skills twice as fast."},
            {"Mythic abilities", "A Mythic ability runs on 4 charges and a strain meter instead of Mana or Tao. A night's sleep refills it; a minute of sitting still eases strain. The higher the strain, the likelier a malfunction. With no charges left it costs health and always malfunctions."},
            {"Dragons", "Dragons grow through five ages, claim territories and guard their eggs. Read the Bestiary before you hunt one."},
        };
        for (String[] p : parts) {
            g.text(font, p[0], x, y, Codex.GOLD, true);
            y += 12;
            y = g.textWithWordWrap(font, Component.literal(p[1]), x, y, w, Codex.CREAM, false) + 8;
        }
    }
}
