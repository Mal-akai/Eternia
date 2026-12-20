package eternia.dragonkind;

/** Coordinates relative to the centre of the chamber's first air layer. */
final class DenPlan {
    static final int FLOOR=-32, RADIUS=16, HEIGHT=18, SHAFT=8;
    static final int SMALL=17*17,LARGE=33*33;
    static int top(int mouthY){return mouthY+4-FLOOR;}
    static int tunnel(int mouthY){return (top(mouthY)-HEIGHT+1)*SMALL;}
    static int total(int mouthY){return tunnel(mouthY)+(HEIGHT+1)*LARGE;}
    record Cell(int x,int y,int z,boolean lining){}
    static Cell at(int mouthY,int index){
        int offset=index-tunnel(mouthY);
        boolean shaft=offset<0;
        int radius=shaft?SHAFT:RADIUS,side=2*radius+1;
        int i=shaft?index:offset,x=i%side-radius,z=i/side%side-radius;
        int y=shaft?top(mouthY)-index/SMALL:HEIGHT-1-offset/LARGE;
        int r2=x*x+z*z;
        if(r2>radius*radius)return null;
        boolean lining=y==-1||(!shaft&&r2>225&&y<5&&(y==0||y==4||(x+z)%5==0));
        return new Cell(x,y,z,lining);
    }
    static int metal(int x,int z,int y){
        int ring=(int)Math.sqrt(x*x+z*z);
        if(ring<=3||ring==9||ring>=15||x==0||z==0)return 0;
        return (ring/3+(x<0?1:0)+(z<0?1:0))%2+1;
    }
}
