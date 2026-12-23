package eternia.codex;

import eternia.world.WorldInfo;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The World page: the season, how the land feels where you stand, the climate event and the ground beneath you. */
final class WorldPanel extends Screen {
    WorldPanel() { super(Component.literal("World")); }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        int x = 12, y = 10, w = Math.min(320, width - 24);
        g.text(font, "The Living World", x, y, Codex.GOLD, true); y += 16;
        g.text(font, WorldInfo.season(), x, y, WorldInfo.seasonColor(), true);
        g.text(font, WorldInfo.day(), x + font.width(WorldInfo.season()) + 10, y, Codex.CREAM, false); y += 13;
        y = wrap(g, WorldInfo.here(), x, y, w, Codex.CREAM);
        String climate = WorldInfo.climate();
        if (!climate.isEmpty()) { y += 4; y = wrap(g, climate, x, y, w, 0xffe0a050); }
        String inf = WorldInfo.influence();
        if (!inf.isEmpty()) { y += 4; y = wrap(g, inf, x, y, w, 0xff9fd0ff); }
        String exp = WorldInfo.exposure();
        if (!exp.isEmpty()) { y += 4; y = wrap(g, exp, x, y, w, exp.contains("protected") ? 0xffc8c0a8 : 0xffffb070); }
        int ex = WorldInfo.exhaustion();
        if (ex > 0) { y += 4; y = wrap(g, "Exhaustion " + ex + " of 6: " + ex * 6 + "% slower and " + ex * 4 + "% weaker. A full night's sleep removes one level.", x, y, w, 0xffff9070); }
        String act = WorldInfo.activity();
        if (!act.isEmpty()) { y += 4; y = wrap(g, act, x, y, w, 0xffff7040); }
        y += 8;
        g.text(font, "Ahead", x, y, Codex.GOLD, true); y += 13;
        y = wrap(g, WorldInfo.next() + " " + WorldInfo.nextHint(), x, y, w, 0xffa39684);
        y += 8;
        g.text(font, "Ground", x, y, Codex.GOLD, true); y += 13;
        y = wrap(g, WorldInfo.ground(), x, y, w, 0xffa39684);
        y += 8;
        g.text(font, "Realms and dungeons", x, y, Codex.GOLD, true); y += 13;
        wrap(g, "Realms, dungeons and keys will appear here.", x, y, w, Codex.MUTED);
    }

    private int wrap(GuiGraphicsExtractor g, String s, int x, int y, int w, int color) {
        return g.textWithWordWrap(font, Component.literal(s), x, y, w, color, false) + 3;
    }
}
