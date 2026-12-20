package eternia.progress;

import eternia.port.PortGui;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/** Original 16px pixel-art glyphs. Shared by the HUD and Arts tree; unknown future IDs keep their text fallback. */
final class AbilityIcons {
    private static final Identifier ATLAS = Identifier.fromNamespaceAndPath("eternia", "textures/gui/ability_atlas.png");
    private static final int COLS = 8, TILE = 16, WIDTH = 128, HEIGHT = 144;
    private static final Map<String, Integer> TILES = Map.ofEntries(
        Map.entry("dash", 0),
        Map.entry("ground_slam", 1),
        Map.entry("iron_skin", 2),
        Map.entry("ember_dart", 3),
        Map.entry("frost_guard", 4),
        Map.entry("tao_pulse", 5),
        Map.entry("second_wind", 6),
        Map.entry("technique_driving_blow", 7),
        Map.entry("technique_shoulder_drive", 8),
        Map.entry("technique_sweeping_step", 9),
        Map.entry("technique_falling_form", 10),
        Map.entry("technique_measured_feint", 11),
        Map.entry("spell_flowbind", 12),
        Map.entry("spell_shard_rise", 13),
        Map.entry("spell_wind_shear", 14),
        Map.entry("spell_rime_pin", 15),
        Map.entry("spell_arc_needle", 16),
        Map.entry("spell_bitter_dart", 17),
        Map.entry("spell_shadow_press", 18),
        Map.entry("spell_dawn_mend", 19),
        Map.entry("technique_backstep", 20),
        Map.entry("technique_edge_alignment", 21),
        Map.entry("technique_low_sweep", 22),
        Map.entry("spell_current_step", 23),
        Map.entry("spell_stone_brace", 24),
        Map.entry("spell_soft_landing", 25),
        Map.entry("spell_antidote_veil", 26),
        Map.entry("spell_quench", 27),
        Map.entry("spell_lumen_mark", 28),
        Map.entry("PUSH", 29),
        Map.entry("PULL", 30),
        Map.entry("LIFT", 31),
        Map.entry("SEVER", 32),
        Map.entry("HASTEN", 33),
        Map.entry("GATHER", 34),
        Map.entry("BIND", 35),
        Map.entry("GUARD", 36),
        Map.entry("GROW", 37),
        Map.entry("ENDURE", 38),
        Map.entry("MEND", 39),
        Map.entry("PURIFY", 40),
        Map.entry("KINDLE", 41),
        Map.entry("FREEZE", 42),
        Map.entry("SLOW", 43),
        Map.entry("REFLECT", 44),
        Map.entry("REVEAL", 45),
        Map.entry("HIDE", 46),
        Map.entry("RESONATE", 47),
        Map.entry("WEAKEN", 48),
        Map.entry("GUIDE", 49),
        Map.entry("RELEASE", 50),
        Map.entry("SEAL", 51),
        Map.entry("SENSE", 52),
        Map.entry("ECHO", 53),
        Map.entry("HEAT", 54),
        Map.entry("COOL", 55),
        Map.entry("SHAPE", 56),
        Map.entry("SHRINK", 57),
        Map.entry("ABSORB", 58),
        Map.entry("EMIT", 59),
        Map.entry("DISPERSE", 60),
        Map.entry("CORRODE", 61),
        Map.entry("SPLIT", 62),
        Map.entry("MARK", 63),
        Map.entry("DISRUPT", 64),
        Map.entry("SILENCE", 65),
        Map.entry("WARD", 66),
        Map.entry("TEMPER", 67),
        Map.entry("FORTIFY", 68),
        Map.entry("RESTORE", 69)
    );

    private AbilityIcons() {}

    static boolean draw(GuiGraphicsExtractor g, String id, int x, int y, int size) {
        Integer tile = TILES.get(id);
        if (tile == null) return false;
        PortGui.blit(g, ATLAS, x, y, size, size, (tile % COLS) * TILE, (tile / COLS) * TILE, TILE, TILE, WIDTH, HEIGHT);
        return true;
    }
}
