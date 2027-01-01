import eternia.city.town.*; import java.util.*; import java.awt.image.*;
public class Spots { public static void main(String[] a) throws Exception {
 for (String n : new String[]{"ordel.Ordel","thessa.Thessa","keldran.Keldran","harth.Harth","serevan.Serevan"}) {
  Plan p=(Plan)Class.forName("eternia.city."+n+"Plan").getMethod("get").invoke(null); var c=p.c; int S=4;
  var img=new BufferedImage(224*S,224*S,1); var out=new ArrayList<int[]>();
  for(int x=-112;x<112;x++)for(int z=-112;z<112;z++){ int top=Canvas.HIGH; while(top>Canvas.LOW&&c.free(x,top,z))top--; String b=c.get(x,top,z); int g=c.ground(x,z);
   int col= c.street(x,z)?0xc8b890: p.room(x,z)!=null?0x904040 : p.wet(x,z)?0x4070b0 : top>g+1?0x506050 : 0x70a050; boolean sky=true; for(int h=g+1;h<=Canvas.HIGH;h++)if(!c.free(x,h,z)&&!(h==g+1&&small(c.get(x,h,z))))sky=false;
   if(!c.street(x,z)&&p.room(x,z)==null&&!p.wet(x,z)&&sky){ boolean ok=true; int st=0; for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++){ if(c.ground(x+i,z+j)!=g)ok=false; if(c.street(x+i,z+j))st++; for(int h=g+1;h<=g+6;h++)if(!c.free(x+i,h,z+j)&&!(h==g+1&&small(c.get(x+i,h,z+j))))ok=false;} int near=99; for(int d=1;d<=3;d++)for(int i=0;i<4;i++)if(c.street(x+Canvas.DX[i]*d,z+Canvas.DZ[i]*d))near=Math.min(near,d); if(ok&&near<=2){out.add(new int[]{x,z,near,g});col=0xffff00;}}
   for(int i=0;i<S;i++)for(int j=0;j<S;j++)img.setRGB((x+112)*S+i,(z+112)*S+j,(i==0&&x%16==0||j==0&&z%16==0)?0x202020:col);}
  int[] m=switch(n.split("\\.")[0]){case "ordel"->new int[]{-27,-17};case "thessa"->new int[]{0,-4};case "keldran"->new int[]{0,6};case "serevan"->new int[]{0,-14};default->new int[]{0,0};};
  out.removeIf(q->{int k=0;for(int i=0;i<4;i++){boolean all=true;for(int j=-1;j<=1;j++){int d=0;for(int e=1;e<=2;e++)if(c.street(q[0]+Canvas.DX[i]*e+(i%2==0?j:0),q[1]+Canvas.DZ[i]*e+(i%2==0?0:j)))d=1;if(d==0)all=false;}if(all)k=i+1;}q[2]=k-1;return k==0||p.places.values().stream().anyMatch(w->Math.hypot(w.door()[0]-q[0],w.door()[1]-q[1])<5);});
  out.sort(Comparator.comparingDouble(q->Math.hypot(q[0]-m[0],q[1]-m[1]))); var best=new ArrayList<int[]>(); for(var q:out)if(best.size()<6&&best.stream().allMatch(w->Math.hypot(w[0]-q[0],w[1]-q[1])>=13))best.add(q);
  for(var q:best){System.out.print("{"+q[0]+", "+q[1]+", "+q[2]+"} g"+q[3]+" ["+c.get(q[0],q[3],q[1])+"|"+c.get(q[0],q[3]+1,q[1])+"]  ");for(int i=0;i<12;i++)for(int j=0;j<12;j++)img.setRGB((q[0]+112)*S-4+i,(q[1]+112)*S-4+j,0xff00ff);}
  var gr=img.getGraphics(); gr.setColor(java.awt.Color.WHITE); for(var q:p.places.values()) if(!q.id().contains("home")) gr.drawString(q.id(),(q.door()[0]+112)*S,(q.door()[1]+112)*S);
  for(int k=-96;k<112;k+=16){gr.setColor(java.awt.Color.CYAN);gr.drawString(""+k,(k+112)*S,10);gr.drawString(""+k,0,(k+112)*S);}
  javax.imageio.ImageIO.write(img,"png",new java.io.File("/tmp/maps/"+n.split("\\.")[0]+".png")); System.out.println(n+" "+out.size());
 }}
 static boolean small(String b){return b.contains("grass")&&!b.contains("block")||b.contains("fern")||b.contains("daisy")||b.contains("flower")||b.contains("poppy")||b.contains("tulip")||b.contains("dandelion")||b.contains("petals")||b.contains("moss_carpet")||b.contains("snow[");}
}
