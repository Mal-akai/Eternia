package eternia.client;

import eternia.port.PortGui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/** Shared painted relief assets. Fixed corners preserve their pixel size on any GUI scale. */
public final class PaintedMenus {
    private PaintedMenus(){}
    private static Identifier art(String name){return Identifier.fromNamespaceAndPath("eternia","textures/gui/painted/"+name+".png");}
    private static final Identifier ENCHANTING=art("enchanting"),TRACE=art("trace"),CODEX=art("codex_frame"),SOCKET=art("socket"),TABS=art("codex_tabs");
    public static void enchanting(GuiGraphicsExtractor g,int x,int y){
        PortGui.blit(g,ENCHANTING,x,y,304,220,0,0,304,220,304,220);
    }
    public static void trace(GuiGraphicsExtractor g,int x,int y){
        PortGui.blit(g,TRACE,x,y,129,129,0,0,129,129,129,129);
    }
    public static void socket(GuiGraphicsExtractor g,int x,int y,int w,int h){nine(g,SOCKET,x,y,w,h,32,32,3);}
    public static void codex(GuiGraphicsExtractor g,int x,int y,int w,int h){nine(g,CODEX,x,y,w,h,96,96,20);}
    public static void tab(GuiGraphicsExtractor g,int x,int y,int w,int h,boolean active,boolean hover){
        if(w<=0||h<=0)return;
        PortGui.blit(g,TABS,x,y,w,h,0,active?52:hover?26:0,96,26,96,78);
    }
    private static void nine(GuiGraphicsExtractor g,Identifier texture,int x,int y,int w,int h,int sw,int sh,int edge){
        if(w<=0||h<=0)return;
        int bx=Math.min(edge,w/2),by=Math.min(edge,h/2);
        int[] sx={0,edge,sw-edge,sw},sy={0,edge,sh-edge,sh};
        int[] dx={x,x+bx,x+w-bx,x+w},dy={y,y+by,y+h-by,y+h};
        for(int j=0;j<3;j++)for(int i=0;i<3;i++){
            int dw=dx[i+1]-dx[i],dh=dy[j+1]-dy[j];
            if(dw>0&&dh>0)PortGui.blit(g,texture,dx[i],dy[j],dw,dh,sx[i],sy[j],sx[i+1]-sx[i],sy[j+1]-sy[j],sw,sh);
        }
    }
}
