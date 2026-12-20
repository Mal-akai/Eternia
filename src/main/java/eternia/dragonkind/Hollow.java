package eternia.dragonkind;

/** A rounded lip, pitched throat, vaulted chamber, then three bottom-up caches. */
final class Hollow {
 static final int SLICE=15*18,TUNNEL=46*SLICE,VAULT=TUNNEL+16*1089,TOTAL=VAULT+3*4*49;
 static int drop(int x){return Math.clamp(5+2*x/3,1,18);}
 static int noise(int seed,int x,int z){
  int h=seed^x*0x632be5ab^z*0x85157af5;
  h=(h^(h>>>16))*0x7feb352d;return (h^(h>>>15))&255;
 }
 static DenPlan.Cell at(int i,int seed){
  if(i<TUNNEL){
   int x=i/SLICE-6,z=i%15-7,h=17-i%SLICE/15;
   int side=Math.abs(z),j=noise(seed,x,z);
   if(x<0&&x*x+z*z>37+j%6)return null;
   if(side==7&&j<144)return null;
   int ceiling=side<=5?17:side==6?14-j%3:12-j%3;
   int base=side<=5?0:side==6?1+j%2:4;
   if(h<base||h>ceiling)return null;
   return new DenPlan.Cell(x,h-drop(x),z,false);
  }
  if(i<VAULT){
   int k=i-TUNNEL,x=k%33-16,z=k/33%33-16,y=14-k/1089;
   int r=x*x+z*z,n=noise(seed,x,z);
   boolean door=x<0&&Math.abs(z)<=6;
   if(r>256||!door&&r>225+n%32)return null;
   if(!door&&y>10&&r>222-(y-10)*23+n%24)return null;
   boolean edge=!door&&r>187+n%22;
   return new DenPlan.Cell(40+x,y-18,z,y==-1||edge&&(y==0||y==10||n%9<2&&y<=2+n%8));
  }
  int k=i-VAULT,p=k/196,h=k/49%4,x=k%7-3,z=k/7%7-3;
  int dx=p==2?10:noise(seed,p,4)%7-3,dz=p==2?noise(seed,p,7)%5-2:p==0?-10:10;
  int r=x*x+z*z,n=noise(seed+p,x,z);
  if(r>(3-h)*(3-h)+n%3||h==3&&r>0)return null;
  return new DenPlan.Cell(40+dx+x,h-18,dz+z,true);
 }
}
