package eternia.codex;

import com.eternia.dungeons.DungeonRarity;
import eternia.text.Emphasis;
import eternia.world.WorldInfo;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * The World page. Today: the season, how the land feels where you stand, climate events and the ground beneath you.
 * The other tabs are short cards on the realms, the places to explore, dungeon keys and surviving disasters, read from
 * world_notes.txt ("tab|realm it describes|title|text").
 */
final class WorldPanel extends Screen {
    private record Card(String tab, String realm, String title, String text) {}
    private static final String[] TABS = {"Today", "Realms", "Places", "Dungeons", "Disasters"};
    private static final List<Card> CARDS = load();
    private static final int TOP = 26, GREEN = 0xff93dbb6;
    private int tab, scroll, max;
    /** From where to where the card about Veyr stands. */
    private final int[] city = new int[2];

    WorldPanel() { super(Component.literal("World")); }

    private static List<Card> load() {
        var out = new ArrayList<Card>();
        Bestiary.pages("/world_notes.txt", (tab, rest) -> {
            String[] p = rest.split("\\|", 3);
            out.add(new Card(tab, p[0], p[1], p[2]));
        });
        // The five kinds of key, from the dungeons' own numbers.
        var strength = new StringBuilder();
        for (var r : DungeonRarity.values())
            strength.append(strength.isEmpty() ? "" : "\n").append("**").append(r.displayName).append(":** guardian with ").append(Bestiary.number(r.bossHealth))
                .append(" health, ").append(r.floors()).append(" floors, ").append(r.runSeconds / 60).append(" minutes");
        out.add(new Card("Dungeons", "", "How strong is each key?", strength.toString()));
        return List.copyOf(out);
    }

    private int tabX(int i) { return 4 + i * (width - 8) / TABS.length; }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        for (int i = 0; i < TABS.length; i++) {
            int x = tabX(i), right = tabX(i + 1) - 2;
            boolean on = i == tab, hover = Codex.inside(mx, my, x, 4, right - x, 17);
            g.fill(x, 4, right, 21, on ? 0xff3b3020 : hover ? 0xff2b2119 : Codex.PANEL);
            if (on) g.fill(x, 20, right, 21, Codex.GOLD);
            g.text(font, TABS[i], x + (right - x - font.width(TABS[i])) / 2, 9, on ? Codex.GOLD : Codex.CREAM, false);
        }
        g.enableScissor(0, TOP - 2, width, height);
        int y = TOP - scroll;
        if (tab == 0) y = today(g, y);
        else {
            var level = Minecraft.getInstance().level;
            String here = level == null ? "" : level.dimension().identifier().toString();
            for (var c : CARDS) if (c.tab().equals(TABS[tab])) y = card(g, c.title(), c.text(), c.realm().equals(here), Codex.GOLD, y);
        }
        g.disableScissor();
        max = Math.max(0, y + scroll - height);
        scroll = Math.min(scroll, max);
        if (max > 0) {
            int h = height - TOP, bar = Math.max(10, h * h / (h + max)), top = TOP + (h - bar) * scroll / max;
            g.fill(width - 4, top, width - 2, top + bar, Codex.GOLD);
        }
    }

    private int today(GuiGraphicsExtractor g, int y) {
        // What can hurt you now comes first.
        String danger = WorldInfo.activity();
        if (!danger.isEmpty()) y = card(g, "Danger", "{-" + danger + "}", false, 0xffff7a6b, y);
        String exposure = WorldInfo.exposure();
        if (!exposure.isEmpty()) y = card(g, "Extreme weather", exposure, false, exposure.contains("protected for now") ? GREEN : 0xffff7a6b, y);
        int tired = WorldInfo.exhaustion();
        if (tired > 0) y = card(g, "Exhaustion " + tired + " of 5", "{-" + eternia.world.Exposure.slower(tired) + "% slower and " + eternia.world.Exposure.weaker(tired) + "% weaker.} {+Shelter eases it, and a full night's sleep removes two levels.}", false, 0xffff7a6b, y);
        String[] veyr = eternia.folk.client.HouseScreen.summary();
        if (veyr != null) { city[0] = y; y = card(g, "Veyr: " + veyr[0], veyr[1] + "\n**Click here** for the Great Houses.", false, Codex.GOLD, y); city[1] = y - 6; }
        String climate = WorldInfo.climate();
        if (!climate.isEmpty()) y = card(g, "Climate", climate, false, 0xffe0a050, y);
        y = card(g, WorldInfo.season(), "**" + WorldInfo.day() + "**\n" + WorldInfo.next() + " " + WorldInfo.nextHint(), false, WorldInfo.seasonColor(), y);
        String influence = WorldInfo.influence();
        y = card(g, "Where you stand", WorldInfo.here() + (WorldInfo.soil().isEmpty() ? "" : "\n" + WorldInfo.soil()) + (influence.isEmpty() ? "" : "\n" + influence), false, Codex.GOLD, y);
        return card(g, "The ground", WorldInfo.ground(), false, Codex.GOLD, y);
    }

    /** One card. Returns where the next one starts. */
    private int card(GuiGraphicsExtractor g, String title, String text, boolean here, int accent, int y) {
        int w = width - 26, bottom = y + 18;
        var parts = new ArrayList<Component>();
        for (String part : text.split("\n")) {
            var line = Emphasis.CHAT.of(part);
            parts.add(line);
            bottom += font.wordWrapHeight(line, w) + 2;
        }
        g.fill(5, y, width - 8, bottom + 2, Codex.PANEL);
        g.fill(5, y, 7, bottom + 2, here ? GREEN : accent);
        g.text(font, title, 12, y + 5, accent, true);
        if (here) g.text(font, "You are here", width - 14 - font.width("You are here"), y + 5, GREEN, false);
        int at = y + 18;
        for (var line : parts) at = g.textWithWordWrap(font, line, 12, at, w, Codex.CREAM, false) + 2;
        return bottom + 6;
    }

    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent e, boolean twice) {
        for (int i = 0; i < TABS.length; i++)
            if (Codex.inside(e.x(), e.y(), tabX(i), 4, tabX(i + 1) - tabX(i) - 2, 17)) { tab = i; scroll = 0; return true; }
        if (tab == 0 && e.y() >= TOP && e.y() >= city[0] && e.y() < city[1]) { eternia.folk.client.HouseScreen.ask(""); return true; }
        return false;
    }

    @Override public boolean mouseScrolled(double x, double y, double sx, double sy) {
        scroll = Math.clamp(scroll - (int) Math.signum(sy) * 24, 0, max);
        return true;
    }

    /** For the launch test. */
    @Override public String toString() { return TABS[tab]; }
}
