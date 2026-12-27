package eternia.codex;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** How Eternia works, in brief. Controls come from the player's actual key settings. */
final class GuidePanel extends Screen {
    /** Pixels scrolled down, and the most there is to scroll (known once the page is drawn). */
    private int scroll, most;

    GuidePanel() { super(Component.literal("Guide")); }

    private static String key(String id) {
        var k = net.minecraft.client.KeyMapping.get(id);
        return k == null ? "?" : k.getTranslatedKeyMessage().getString();
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        int x = 10, y = 6 - scroll, w = width - 20;
        String[][] parts = {
            {"Controls", "Codex: " + key("key.eternia.character") + "   ·   Soul tree: " + key("key.eternia.skill_tree")
                + "   ·   Skills: " + key("key.eternia.ability_1") + ", " + key("key.eternia.ability_2") + ", " + key("key.eternia.ability_3") + ", " + key("key.eternia.ability_4") + ", " + key("key.eternia.ability_5") + " (next loadout: " + key("key.eternia.loadout_next") + ")"
                + "   ·   Word: " + key("key.eternia.word") + " (switch: " + key("key.eternia.word_next") + ")"},
            {"Systemus", "Systemus seals your soul at **10 Tao**. Everything Systemus gives, it takes back when you ascend."},
            {"Getting stronger", "**Fight, mine and use Stamina skills** to earn **Physical Points**. **Cast Mana skills and spells** to earn **Magika Points**. Each trains once every 5 seconds. {+A foe with 50 hearts or more doubles both.} "
                + "**50 points = 1 rank.** Spend ranks in **Character**: Physical for the body, Circuits for magic. {-Ranks are permanent.} Points also raise your maximum Stamina and Mana, even after you spend them. "
                + "Your birth decides which comes faster. Sprinting only trains you once your Tao seal lifts. Soul Tree points are separate."},
            {"Soul tree", "Once the seal lifts, your Tao can grow. Every milestone of maximum Tao gives soul points for the soul tree: a stronger body, more Tao, Tao moves. At 100 Tao you gain Soul Sight."},
            {"Your Word", "Every soul carries one Word, a verb no one else in the world holds. You learn it when your soul reaches 100 Tao, but it only answers you once you finish the soul tree and open the Nth."},
            {"Universal Skills", "Skills anyone can learn, whatever their affinity, taught by sealed scrolls. Use one in hand, then assign the skill in Codex > Skills. A technique inherited from your body cannot be taught by a scroll."},
            {"Tao", "Every creature has a soul. Slaying one takes part of its Tao; the rest returns to Gaia's sun. Killing the same kind over and over yields less."},
            {"Abilities", "Abilities sit on your keys and show beside the hotbar. Techniques use Stamina, Magic Sense uses Mana, Tao moves use Tao. Every skill levels up with use, to 100. Levels 1, 10, 25, 50, 75 and 100 bring big buffs. Humans level skills twice as fast."},
            {"Swordplay", "Hold " + key("key.use") + " with a sword to turn arrows aside. Hold " + key("key.eternia.sword_stab") + " to stab it into the ground against knockback, or into a wall as you fall to slide down it."},
            {"Mythic abilities", "A Mythic ability runs on 4 charges and a strain meter instead of Mana or Tao. A night's sleep refills it; a minute of sitting still eases strain. The higher the strain, the likelier a malfunction. With no charges left it costs health and always malfunctions."},
            {"Dragons", "Dragons grow through five ages, claim territories and guard their eggs. Read the Bestiary before you hunt one."},
        };
        for (String[] p : parts) {
            g.text(font, p[0], x, y, Codex.GOLD, true);
            y += 12;
            y = g.textWithWordWrap(font, eternia.text.Emphasis.CHAT.of(p[1]), x, y, w, Codex.CREAM, false) + 8;
        }
        most = Math.max(0, y + scroll - height);
        scroll = Math.min(scroll, most);
        if (most > 0) {
            int bar = Math.max(12, height * height / (height + most)), top = (height - bar) * scroll / most;
            g.fill(width - 4, top, width - 2, top + bar, Codex.GOLD);
        }
    }

    @Override public boolean mouseScrolled(double x, double y, double sx, double sy) {
        scroll = Math.clamp(scroll - (int) Math.signum(sy) * 20, 0, most);
        return true;
    }
}
