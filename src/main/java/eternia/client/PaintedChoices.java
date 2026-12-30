package eternia.client;

import eternia.port.PortGui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/** Nine-slice painted parchment, wood and metal, with matching gift and Glory cards.
 * Source corners stay crisp at every GUI scale; hit rectangles are unchanged. */
public final class PaintedChoices {
    private PaintedChoices() {}
    private static Identifier art(String name) { return Identifier.fromNamespaceAndPath("eternia","textures/gui/painted/"+name+".png"); }
    private static final Identifier GLORY=art("glory_frame"), GIFT=art("gift_frame"), RAIL=art("glory_rail"),
        GLORY_CARDS=art("glory_cards"), GIFT_CARDS=art("gift_cards");
    public static void frame(GuiGraphicsExtractor g,int x,int y,int w,int h,boolean gift) {
        slice(g,gift?GIFT:GLORY,x,y,w,h,96,96,0,96,96,20);
    }
    public static void rail(GuiGraphicsExtractor g,int x,int y,int w,int h) {
        slice(g,RAIL,x,y,w,h,64,64,0,64,64,4);
    }
    /** 0 normal, 1 hovered, 2 selected/enabled, 3 disabled. */
    public static void card(GuiGraphicsExtractor g,int x,int y,int w,int h,boolean gift,int state) {
        slice(g,gift?GIFT_CARDS:GLORY_CARDS,x,y,w,h,96,48,Math.clamp(state,0,3)*48,96,192,5);
    }
    private static void slice(GuiGraphicsExtractor g,Identifier tex,int x,int y,int w,int h,int sw,int sh,int sy,int tw,int th,int edge) {
        if(w<=0||h<=0)return;
        int bx=Math.min(edge,w/2),by=Math.min(edge,h/2);
        int[] a={0,edge,sw-edge,sw}, b={sy,sy+edge,sy+sh-edge,sy+sh};
        int[] dx={x,x+bx,x+w-bx,x+w},dy={y,y+by,y+h-by,y+h};
        for(int j=0;j<3;j++)for(int i=0;i<3;i++){
            int dw=dx[i+1]-dx[i],dh=dy[j+1]-dy[j];
            if(dw>0&&dh>0)PortGui.blit(g,tex,dx[i],dy[j],dw,dh,a[i],b[j],a[i+1]-a[i],b[j+1]-b[j],tw,th);
        }
    }
}
