package eternia.dragonkind;

import java.util.UUID;
final class Life {
    static double vigor(int clutch,int meals){
        double birth=clutch==0?1:1.40-.10*(Math.clamp(clutch,1,6)-1);
        return birth*(1+.01*Math.clamp(meals,0,40));
    }
    static int calories(double health){return Math.clamp((int)(health/8),1,5);}
    static boolean related(UUID self, UUID mother, UUID father, UUID other, UUID mom, UUID dad){
        return self.equals(mom)||self.equals(dad)||other.equals(mother)||other.equals(father)
            ||mother!=null&&(mother.equals(mom)||mother.equals(dad))
            ||father!=null&&(father.equals(mom)||father.equals(dad));
    }
    static boolean overlap(int x,int z,int u,int v,int distance){
        double a=(double)x-u,b=(double)z-v;
        return a*a+b*b<(double)distance*distance;
    }
    static boolean room(int size,int loaded,int pending,int cap){
        return size>0&&size<=6&&loaded+pending+size<=cap;
    }
}
