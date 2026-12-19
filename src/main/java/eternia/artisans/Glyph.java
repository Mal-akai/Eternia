package eternia.artisans;

import java.util.*;

// Single strokes on a 120 x 120 canvas. Points are relative to its centre.
// The wire format carries 24 evenly spaced positions in six integers.
final class Glyph {
    record P(double x,double y){
        double dist(P q){return Math.hypot(q.x-x,q.y-y);}
        P along(P q,double a){return new P(x+(q.x-x)*a,y+(q.y-y)*a);}
    }
    static final int N=24;
    static final int[][] lines={
        {-32,36,0,-48,32,36,0,12,-32,36}, // edge
        {-44,-14,0,-42,44,-14,0,-22,0,46}, // excavation
        {0,-46,42,-22,30,20,0,48,-30,20,-42,-22,0,-46,0,20},
        {-38,36,38,-36,36,16,38,-36,-14,-34}, // draw
        {-36,-32,36,-32,-36,32,36,32,-36,-32},
        {-42,0,0,-46,42,0,0,46,-42,0,12,0,0,-18},
        {0,48,-40,0,0,-46,40,0,0,28,0,-21},
        {-36,40,0,-14,38,-42,28,-2,-5,16,8,-6},
        {-10,44,-40,12,-26,-26,-14,-2,10,-48,36,12,10,42,0,14},
        {-42,-18,0,32,42,-18,0,-40,-42,-18,0,0,42,-18},
        {0,40,-40,12,0,-46,40,12,0,40,0,-10,18,12},
        {-46,-10,-24,12,0,-10,24,12,46,-10,0,42,-46,-10},
        {-42,30,0,-42,42,30,-42,30,0,0,42,30},
        {-44,22,16,22,40,0,16,-24,-18,-24,-28,0,8,0},
        {0,-48,14,-12,48,0,14,12,0,48,-14,12,-48,0,-14,-12,0,-48},
        {-36,-30,36,30,0,0,0,-48,0,48,0,0,-36,30,36,-30},
        {-42,0,-24,0,-12,-32,4,40,18,-18,28,0,46,0},
        {-40,-20,0,20,40,-20,0,-48,0,48,-18,26}
    };
    static List<P> guide(int id){
        int[] a=lines[id];var out=new ArrayList<P>();
        for(int i=0;i<a.length;i+=2)out.add(new P(a[i],a[i+1]));
        return out;
    }
    static double length(List<P> list){
        double len=0;
        for(int i=1;i<list.size();i++)len+=list.get(i-1).dist(list.get(i));
        return len;
    }
    static List<P> sample(List<P> list){
        double len=length(list);
        if(len<1)return List.of();
        var out=new ArrayList<P>();
        int j=1;double done=0;
        for(int i=0;i<N;i++){
            double pos=len*i/(N-1);
            while(j<list.size()-1&&done+list.get(j-1).dist(list.get(j))<pos){
                done+=list.get(j-1).dist(list.get(j));j++;
            }
            P a=list.get(j-1),b=list.get(j);
            out.add(a.along(b,Math.clamp((pos-done)/Math.max(.001,a.dist(b)),0,1)));
        }
        return out;
    }
    static int q(double v){return (int)Math.clamp(Math.round((v+60)/8),0,15);}
    static int[] pack(List<P> stroke){
        int[] words=new int[6];var pts=sample(stroke);
        for(int i=0;i<pts.size();i++){
            var p=pts.get(i);
            words[i/4]|=(q(p.x)|(q(p.y)<<4))<<(8*(i%4));
        }
        return words;
    }
    static boolean matches(int id,int[] words){
        if(id<0||id>=lines.length||words.length!=6)return false;
        var ideal=sample(guide(id));double sum=0;
        for(int i=0;i<N;i++){
            int v=words[i/4]>>>(8*(i%4));
            double delta=ideal.get(i).dist(new P(8*(v&15)-60,8*((v>>>4)&15)-60));
            if(delta>(i==0||i==N-1?14:22))return false;
            sum+=delta;
        }
        return sum/N<=10.5;
    }
}
