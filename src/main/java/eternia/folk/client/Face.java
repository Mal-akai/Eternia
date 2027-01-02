package eternia.folk.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;

/** Somebody's face, flat, for a message from them. They needn't be near. */
public final class Face {
    private Face() {}
    public static void draw(GuiGraphicsExtractor g, long look, int x, int y, int size) {
        var skin = Wardrobe.skin(look);
        g.blit(RenderPipelines.GUI_TEXTURED, skin, x, y, 8, 8, size, size, 8, 8, 128, 64);
        g.blit(RenderPipelines.GUI_TEXTURED, skin, x, y, 40, 8, size, size, 8, 8, 128, 64);   // hair, hood or hat
    }
}
