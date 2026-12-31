package eternia.progress;

import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/** The last Mythic and Transcendent abilities and their skills (tools/generate_last_law_icons.py): one row each. */
final class LastLawIcons {
    private LastLawIcons() {}
    private static final Identifier ATLAS = Identifier.fromNamespaceAndPath("eternia", "textures/gui/last_law_atlas.png");
    private static final List<String> ROWS = List.of("shrink_transcendent", "absorb_transcendent", "emit_mythic", "emit_transcendent", "corrode_mythic", "corrode_transcendent", "split_mythic",
        "mark_mythic", "mark_transcendent", "propel_mythic", "propel_transcendent", "temper_mythic",
        "disrupt_mythic", "disrupt_transcendent", "silence_mythic", "silence_transcendent", "uncover_mythic", "uncover_transcendent", "balance_mythic", "balance_transcendent",
        "focus_mythic", "focus_transcendent", "still_mythic", "disperse_mythic",
        "ward_mythic", "ward_transcendent", "fortify_mythic", "fortify_transcendent", "shelter_mythic", "shelter_transcendent", "cushion_mythic", "cushion_transcendent", "restore_mythic",
        "restore_transcendent", "breathe_mythic", "nourish_mythic");
    static boolean draw(GuiGraphicsExtractor g, String id, int x, int y, int size) {
        if (!id.startsWith("path_")) return false;
        boolean skill = id.length() > 2 && id.charAt(id.length() - 2) == '_';
        int col = skill ? id.charAt(id.length() - 1) - '0' : 0, row = ROWS.indexOf(id.substring(5, id.length() - (skill ? 2 : 0)));
        if (row < 0 || col < 0 || col > 5) return false;
        AbilityIcons.plate(g, ATLAS, x, y, size, col, row, 6, ROWS.size());
        return true;
    }
}
