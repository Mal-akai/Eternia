package eternia.artisans;

import eternia.port.PortGui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/** Each sheet contains the portrait followed by six masks in Circuits.PARTS order. */
final class AnatomyArt {
    static final int X=23,Y=50,W=AnatomyMap.WIDTH,H=AnatomyMap.HEIGHT;
    private static final Identifier ATLAS=Identifier.fromNamespaceAndPath("eternia","textures/gui/anatomy_atlas.png");
    private static final Identifier VEINS=Identifier.fromNamespaceAndPath("eternia","textures/gui/anatomy_circuits.png");
    record Hit(int part,boolean circuit){}

    static Hit hit(double x,double y,boolean circuitView){
        int code=AnatomyMap.get((int)Math.floor(x-X),(int)Math.floor(y-Y));
        return code==0?null:new Hit((code&7)-1,circuitView&&(code&8)!=0);
    }

    private static void layer(GuiGraphicsExtractor g,Identifier sheet,int frame,int alpha){
        // Logical UV dimensions keep the 2x artwork at the same GUI scale as its click map.
        PortGui.blitTint(g,sheet,X,Y,frame*W,0f,W,H,W*7,H,(alpha<<24)|0xffffff);
    }

    static void draw(GuiGraphicsExtractor g,int part,boolean circuitView,int circuits,boolean monarch,int mx,int my){
        Hit hover=hit(mx,my,circuitView);
        Identifier sheet=circuitView?VEINS:ATLAS;
        layer(g,sheet,0,255);
        if(circuitView&&monarch){
            for(int i=0;i<6;i++){
                int rank=Circuits.rank(circuits,i);
                if(rank>0&&i!=part)layer(g,VEINS,1+i,40+110*rank/Circuits.cap(i));
            }
        }
        layer(g,sheet,part+1,255);
        if(hover!=null&&(hover.part()!=part||hover.circuit()!=circuitView)){
            layer(g,hover.circuit()?VEINS:ATLAS,hover.part()+1,hover.circuit()?196:144);
        }
    }
}
