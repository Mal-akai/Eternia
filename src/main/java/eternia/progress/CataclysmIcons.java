package eternia.progress;

import eternia.port.PortGui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/** The six Transcendents that act on the world, and their skills (tools/generate_cataclysm_icons.py). */
final class CataclysmIcons {
    private CataclysmIcons() {}
    private static final Identifier ATLAS = Identifier.fromNamespaceAndPath("eternia", "textures/gui/cataclysm_atlas.png");
    private static final String[] ROWS = {"path_heat_transcendent", "path_split_transcendent", "path_cool_transcendent", "path_disperse_transcendent", "path_temper_transcendent", "path_nourish_transcendent"};
    static boolean draw(GuiGraphicsExtractor g, String id, int x, int y, int size) {
        for (int row = 0; row < ROWS.length; row++) {
            if (!id.startsWith(ROWS[row])) continue;
            int col = id.equals(ROWS[row]) ? 0 : id.length() == ROWS[row].length() + 2 ? id.charAt(id.length() - 1) - '0' : -1;
            if (col < 0 || col > 5) return false;
            PortGui.blit(g, ATLAS, x, y, size, size, col * 16, row * 16, 16, 16, 96, 96);
            return true;
        }
        return false;
    }
}
