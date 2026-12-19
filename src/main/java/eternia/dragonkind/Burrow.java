package eternia.dragonkind;

/** Entry-relative coordinates. The ramp drops one block per two forward. */
final class Burrow {
 static final int RUN=40,DEPTH=18,HEIGHT=15,SLICE=17*HEIGHT,TUNNEL=RUN*SLICE;
 static final int TOTAL=TUNNEL+(HEIGHT+1)*DenPlan.LARGE;
 static int drop(int x){return Math.clamp(x/2,0,DEPTH);}
 static DenPlan.Cell at(int i){
  if(i<TUNNEL){
   int x=i/SLICE,z=i%17-8,y=HEIGHT-1-i%SLICE/17-drop(x);
   return new DenPlan.Cell(x,y,z,false);
  }
  int j=i-TUNNEL,x=j%33-16,z=j/33%33-16,y=HEIGHT-1-j/1089;
  int r=x*x+z*z;
  if(r>256)return null;
  boolean door=x<0&&Math.abs(z)<=8;
  boolean lining=y==-1||(!door&&r>225&&y<5&&(y==0||y==4||(x+z)%5==0));
  return new DenPlan.Cell(x+RUN,y-DEPTH,z,lining);
 }
}
