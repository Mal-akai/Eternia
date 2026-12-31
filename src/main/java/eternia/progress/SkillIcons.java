package eternia.progress;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/** The skills drawn by tools/generate_skill_icons.py. Their order in the atlas is the order of registry/skill_icons.txt, written by the same script. */
final class SkillIcons {
    private SkillIcons() {}
    private static final Identifier ATLAS = Identifier.fromNamespaceAndPath("eternia", "textures/gui/skill_atlas.png");
    private static final int COLS = 20;
    private static final Map<String, Integer> TILES = new HashMap<>();
    static {
        try (var in = new BufferedReader(new InputStreamReader(SkillIcons.class.getResourceAsStream("/eternia/registry/skill_icons.txt"), StandardCharsets.UTF_8))) {
            for (String id : in.lines().filter(l -> !l.isBlank()).toList()) TILES.put(id, TILES.size());
        } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
    }

    /** A Word without a picture of its own shows the first skill it gives. */
    static boolean draw(GuiGraphicsExtractor g, String id, int x, int y, int size) {
        Integer tile = TILES.get(id);
        if (tile == null) tile = TILES.get("gift_" + id.toLowerCase(java.util.Locale.ROOT) + "_0");
        if (tile == null) return false;
        AbilityIcons.plate(g, ATLAS, x, y, size, tile % COLS, tile / COLS, COLS, (TILES.size() + COLS - 1) / COLS);
        return true;
    }

    static String test() {
        for (String id : TILES.keySet()) if (!id.endsWith(":") && !Abilities.ALL.containsKey(id)) throw new IllegalStateException("An icon for a skill that does not exist: " + id);
        if (Minecraft.getInstance().getResourceManager().getResource(ATLAS).isEmpty()) throw new IllegalStateException("Missing skill atlas");
        return TILES.size() + " more skill icons";
    }
}
