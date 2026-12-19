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
 public static void blitTint(GuiGraphicsExtractor g,Identifier tex,int x,int y,float u,float v,int w,int h,int tw,int th,int color) {
  g.blit(RenderPipelines.GUI_TEXTURED,tex,x,y,u,v,w,h,tw,th,color);
 }
}
