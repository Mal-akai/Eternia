package eternia.dragonkind;

import static eternia.dragonkind.Crest.*;
import eternia.dragonkind.WingRig.P;

/** Cast in world space. The opening seal traces the real radius.
 * The second strike plays inside it and dissipates over 26 ticks. */
final class AscensionFX {
    static void draw(Ascension a,int phase,double t,boolean far,Sink sink){
        if(t<0||t>=26)return;
        double u=t/26,life=Math.sin(Math.PI*u),f=1-(1-u)*(1-u);
        int alpha=(int)(190*unit((1-u)*4)),n=far?32:64;
        boolean release=phase==2;
        for(int i=0;i<n;i++){
            double angle=i*Math.PI*2/n,step=Math.PI*2/n;
            double r=a.radius*(release?f:1);
            P x=radial(angle),y=radial(angle+step);
            P height=UP.mul(.23+(release?1.6*life:0));
            P start=x.mul(r).add(height),end=y.mul(r).add(height);
            line(sink,start,end,x.mul(.12+.25*life),a.color,alpha);
            if(!release){
                P inner=x.mul(5+life*2).add(UP.mul(.28));
                line(sink,inner,y.mul(5+life*2).add(UP.mul(.28)),x.mul(.11),a.color,alpha);
                if(i%(n/16)==0){
                    line(sink,inner,inner.add(x.mul(1.5)),radial(angle+1.57).mul(.16),0xfff6cf,alpha);
                    line(sink,start,start.add(UP.mul(2+3*life)),radial(angle+1.57).mul(.25),a.color,alpha);
                }
            }
        }
        if(!release)return;
        int count=far?6:12;
        for(int j=0;j<count;j++){
            double angle=j*2*Math.PI/count,h=seed(j+5);
            P dir=radial(angle),side=radial(angle+Math.PI/2);
            P base=dir.mul((.22+.6*h)*a.radius);
            switch(a){
                case SUN,BOLT,VENOM -> {
                    boolean arc=a==Ascension.BOLT;
                    P prev=base;
                    for(int k=1;k<=8;k++){
                        double v=k/8.;
                        double drift=arc?3*(seed(k+j*9+(int)(t/2))-.5):v*(a==Ascension.SUN?10:-4);
                        P next=base.add(side.mul(drift)).add(UP.mul(v*(18+18*h)));
                        P edge=dir.mul((arc?.26:a==Ascension.SUN?.91:.36)*life);
                        line(sink,prev,next,edge,a.color,alpha);
                        line(sink,prev,next,side.mul(.11*life),0xffffec,alpha);
                        prev=next;
                    }
                }
                case MOUNTAIN,WINTER,PLAGUE -> {
                    double r=a==Ascension.WINTER?1-f:f;
                    P foot=dir.mul(4+r*a.radius*.73);
                    P point=foot.add(UP.mul((4+12*h)*life)).add(dir.mul(a==Ascension.WINTER?-3:3));
                    for(int k=0;k<4;k++){
                        P x=radial(k*Math.PI/2).mul(1.4),y=radial((k+1)*Math.PI/2).mul(1.4);
                        sink.quad(foot.add(x),foot.add(y),point.add(y.mul(.04)),point.add(x.mul(.04)),a.color,alpha);
                    }
                    if(a==Ascension.PLAGUE)line(sink,point,point.add(side.mul(4*life)),UP.mul(.78),0xd5ff76,alpha);
                }
                case ROAR,GRACE,MIND -> {
                    P prev=null;
                    int steps=far?8:16;
                    for(int k=0;k<=steps;k++){
                        double v=Math.PI*k/steps;
                        double r=a==Ascension.ROAR?f*a.radius:a==Ascension.GRACE?9+life*6:22-15*f;
                        P next=dir.mul(Math.cos(v)*r).add(UP.mul(Math.sin(v)*r*(a==Ascension.GRACE?1.7:.65)));
                        if(prev!=null)line(sink,prev,next,side.mul(.22*life),a.color,alpha);
                        prev=next;
                    }
                }
                case SKY,TIDE,NIGHT -> {
                    P prev=null;
                    int steps=far?10:20;
                    for(int k=0;k<=steps;k++){
                        double v=(double)k/steps;
                        double r=switch(a){case SKY->4+15*v;case TIDE->4+24*f;default->3+22*(1-v)*(1-f);};
                        P next=radial(angle+v*3+t*.2).mul(r).add(UP.mul(v*(a==Ascension.SKY?23:a==Ascension.TIDE?6:12)*life));
                        if(prev!=null)line(sink,prev,next,UP.mul(.44),a.color,alpha);
                        prev=next;
                    }
                }
            }
        }
    }
}
