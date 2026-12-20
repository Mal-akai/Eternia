package eternia.artisans;

import eternia.port.PortGui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/** Front-facing anatomy atlas. The circuit traces, their hit regions and their rank markers use the same geometry. */
final class AnatomyArt {
    static final int X=23,Y=50,W=112,H=144;
    static final Identifier ATLAS=Identifier.fromNamespaceAndPath("eternia","textures/gui/anatomy_atlas.png");
    private static final int[][][] MUSCLES={{{44,4},{49,1},{63,1},{68,4},{72,12},{71,23},{66,29},{61,31},{61,36},{51,36},{51,31},{46,29},{41,23},{40,12}},{{51,31},{61,31},{68,34},{78,36},{79,46},{73,65},{72,74},{77,82},{70,88},{57,88},{42,88},{35,82},{40,74},{39,65},{33,46},{34,36},{44,34}},{{34,36},{27,38},{22,44},{22,54},{20,62},{17,74},{14,87},{15,96},{20,100},{26,96},{29,87},{32,76},{35,64},{39,52},{40,44}},{{78,36},{85,38},{90,44},{90,54},{92,62},{95,74},{98,87},{97,96},{92,100},{86,96},{83,87},{80,76},{77,64},{73,52},{72,44}},{{42,81},{56,86},{55,102},{51,115},{49,126},{48,135},{50,139},{48,142},{34,142},{31,139},{34,134},{35,120},{34,111},{33,97},{35,88}},{{70,81},{56,86},{57,102},{61,115},{63,126},{64,135},{62,139},{64,142},{78,142},{81,139},{78,134},{77,120},{78,111},{79,97},{77,88}}};
    private static final int[][][] PATHS={{{56,32},{56,27},{51,24},{48,19},{48,13},{51,8},{56,6},{61,8},{64,13},{64,19},{60,24},{56,26}},{{56,35},{56,44},{51,47},{49,54},{53,59},{56,65},{59,72},{56,80},{56,86}},{{45,40},{37,41},{31,46},{30,53},{27,61},{25,69},{24,77},{20,88},{20,95}},{{67,40},{75,41},{81,46},{82,53},{85,61},{87,69},{88,77},{92,88},{92,95}},{{53,85},{46,91},{45,99},{43,109},{41,119},{41,128},{40,137}},{{59,85},{66,91},{67,99},{69,109},{71,119},{71,128},{72,137}}};
    private static final int[][][][] BRANCHES={{{{48,13},{44,16},{46,22}},{{64,13},{68,16},{66,22}},{{56,6},{56,14},{60,18}}},{{{56,42},{65,45},{69,49}},{{49,54},{43,58},{42,63}},{{56,65},{65,64},{69,59}},{{56,80},{45,78},{42,74}}},{{{31,46},{26,48},{25,54}},{{27,61},{33,61},{31,68}},{{24,77},{20,79},{18,85}}},{{{81,46},{86,48},{87,54}},{{85,61},{79,61},{81,68}},{{88,77},{92,79},{94,85}}},{{{46,91},{39,94},{38,101}},{{43,109},{48,111},{47,117}},{{41,128},{37,131},{36,135}}},{{{66,91},{73,94},{74,101}},{{69,109},{64,111},{65,117}},{{71,128},{75,131},{76,135}}}};
    private static final int[][][] JUNCTIONS={{{56,32},{56,35}},{{56,39},{45,40}},{{56,39},{67,40}},{{56,80},{53,85}},{{56,80},{59,85}}};
    record Hit(int part,boolean circuit){}
    /** What is under the cursor. In the Physical view the veins are hidden, so only muscle can be picked (Noxys). */
    static Hit hit(double x,double y,boolean circuitView){
        x-=X;y-=Y;
        int best=-1;double distance=2.6*2.6;
        if(circuitView)for(int i=0;i<PATHS.length;i++){
            double d=pathDistance(PATHS[i],x,y);
            for(int[][] branch:BRANCHES[i])d=Math.min(d,pathDistance(branch,x,y));
            if(d<distance){best=i;distance=d;}
        }
        if(best>=0)return new Hit(best,true);
        // Anatomical right is the viewer's left; prioritize limbs where they meet the torso.
        for(int i:new int[]{0,2,3,4,5,1})if(inside(MUSCLES[i],x,y))return new Hit(i,false);
        return null;
    }
    private static boolean inside(int[][] poly,double x,double y){
        boolean in=false;
        for(int i=0,j=poly.length-1;i<poly.length;j=i++){
            int[] a=poly[i],b=poly[j];
            if((a[1]>y)!=(b[1]>y)&&x<(double)(b[0]-a[0])*(y-a[1])/(b[1]-a[1])+a[0])in=!in;
        }
        return in;
    }
    private static double pathDistance(int[][] path,double x,double y){
        double best=Double.POSITIVE_INFINITY;
        for(int i=1;i<path.length;i++){
            int[] a=path[i-1],b=path[i];
            double dx=b[0]-a[0],dy=b[1]-a[1],length=dx*dx+dy*dy;
            double t=length==0?0:Math.clamp(((x-a[0])*dx+(y-a[1])*dy)/length,0,1);
            double ex=x-a[0]-t*dx,ey=y-a[1]-t*dy;
            best=Math.min(best,ex*ex+ey*ey);
        }
        return best;
    }
    static void draw(GuiGraphicsExtractor g,int part,boolean circuitView,int circuits,boolean monarch,int mx,int my){
        Hit hover=hit(mx,my,circuitView);
        // Physical view: the body only, no veins. Circuit view: the body fades almost away behind the veins (Noxys).
        PortGui.blitTint(g,ATLAS,X,Y,0f,0f,W,H,W*7,H,circuitView?0xff262c32:0xffffffff);
        if(!circuitView){
            PortGui.blit(g,ATLAS,X,Y,(part+1)*W,0f,W,H,W*7,H);
            if(hover!=null&&hover.part()!=part)PortGui.blitTint(g,ATLAS,X,Y,(hover.part()+1)*W,0f,W,H,W*7,H,0x88ffffff);
            return;
        }
        for(int[][] path:JUNCTIONS)trace(g,path,1,0xff456c7a);
        for(int i=0;i<PATHS.length;i++){
            boolean selected=circuitView&&part==i, hovered=hover!=null&&hover.circuit()&&hover.part()==i;
            int rank=Circuits.rank(circuits,i);
            int color=selected||hovered?0xff9df9eb:!monarch?0xff536b77:circuitView?0xff488d9b:0xff4e93a2;
            trace(g,PATHS[i],3,0xff10202a);
            for(int[][] branch:BRANCHES[i])trace(g,branch,2,0xff10202a);
            trace(g,PATHS[i],selected||hovered?1.6f:1.1f,color);
            for(int[][] branch:BRANCHES[i])trace(g,branch,selected||hovered?1.2f:.7f,color);
            if(circuitView||hovered)markers(g,PATHS[i],Circuits.cap(i),rank,selected||hovered,monarch);
        }
    }
    private static void trace(GuiGraphicsExtractor g,int[][] path,float width,int color){
        for(int i=1;i<path.length;i++)
            RuneScreen.line(g,X+path[i-1][0],Y+path[i-1][1],X+path[i][0],Y+path[i][1],width,color);
    }
    private static void markers(GuiGraphicsExtractor g,int[][] path,int cap,int rank,boolean focus,boolean monarch){
        double total=0;
        for(int i=1;i<path.length;i++)total+=length(path[i-1],path[i]);
        for(int n=0;n<cap;n++){
            double remaining=total*(n+.5)/cap;
            for(int i=1;i<path.length;i++){
                int[] a=path[i-1],b=path[i]; double seg=length(a,b);
                if(remaining<=seg||i==path.length-1){
                    double t=seg==0?0:Math.clamp(remaining/seg,0,1);
                    int x=X+(int)Math.round(a[0]+(b[0]-a[0])*t),y=Y+(int)Math.round(a[1]+(b[1]-a[1])*t);
                    g.fill(x-2,y-2,x+2,y+2,0xff0f2029);
                    g.fill(x-1,y-1,x+1,y+1,monarch&&n<rank?0xfff4d58e:focus?0xff80e6dd:0xff456d7b);
                    break;
                }
                remaining-=seg;
            }
        }
    }
    private static double length(int[] a,int[] b){return Math.hypot(b[0]-a[0],b[1]-a[1]);}
}
