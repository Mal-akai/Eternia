package eternia.port;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.RenderPipelines;
public final class PortGui {
 public static void blit(GuiGraphicsExtractor g,Identifier tex,int x,int y,float u,float v,int w,int h,int tw,int th) {
  g.blit(RenderPipelines.GUI_TEXTURED,tex,x,y,u,v,w,h,tw,th);
 }
 public static void blit(GuiGraphicsExtractor g,Identifier tex,int x,int y,int w,int h,float u,float v,int rw,int rh,int tw,int th) {
  g.blit(RenderPipelines.GUI_TEXTURED,tex,x,y,u,v,w,h,rw,rh,tw,th);
 }
 /**
  * 26.3 numbers mouse buttons the SDL way (left 1, middle 2, right 3). Older Eternia screens and their server data
  * use the classic numbering (left 0, right 1, middle 2): translate here so that logic stays unchanged.
  */
 public static int legacyButton(int button) {
  if (button == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) return 0;
  if (button == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT) return 1;
  if (button == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_MIDDLE) return 2;
  return button;
 }
 public static void blitTint(GuiGraphicsExtractor g,Identifier tex,int x,int y,float u,float v,int w,int h,int tw,int th,int color) {
  g.blit(RenderPipelines.GUI_TEXTURED,tex,x,y,u,v,w,h,tw,th,color);
 }
}
