package eternia.dragonkind;

import static eternia.dragonkind.Crest.*;
import eternia.dragonkind.WingRig.P;

/**
 * The auras of light and psychic wings and the marks they leave, in block units around the place they started.
 * Light: a golden wave, shafts of light around the wearer, and a halo sinking over everyone it heals.
 * Psychic: rippling rings of bent space, a dome with orbiting shards, and rings that clench around whatever it grips.
 */
final class AuraFX {
    static final int LIFE=26;
    private static final int GOLD=0xffd34f,PALE=0xfff6cf,PINK=0xff6fd0,VIOLET=0xa13aff,GLOW=0xffe2fa;

    /** near: whoever is looking stands inside the aura in first person, so nothing is drawn around their own head. */
    static void field(Signature kind,int reach,double t,boolean near,Sink s){
        if(t<0||t>=LIFE)return;
        double u=t/LIFE,fade=unit((1-u)*2.5);
        boolean light=kind==Signature.DAWN;
        int rings=light?2:4;
        for(int k=0;k<rings;k++){
            double v=unit(u*1.25-k*(light?.12:.09));
            if(v<=0||v>=1)continue;
            double r=reach*(1-Math.pow(1-v,2)),wide=.18+r*.018;
            int alpha=(int)(225*unit((1-v)*2)*(1-.18*k));
            ring(s,r,light?0:.45*Math.sin(t*.5+k),light?0:.5+.02*r,t,.12+.1*k,wide,k==0?(light?PALE:GLOW):light?GOLD:k%2==0?VIOLET:PINK,alpha);
        }
        if(near)return;
        if(light){
            for(int i=0;i<10;i++){
                double a=i*Math.PI/5+t*.035,k=seed(i),rise=unit(t/6-k*.5);
                P foot=radial(a).mul(1.7+k),side=radial(a+Math.PI/2).mul(.05+.06*k);
                P top=foot.add(UP.mul((2+2.2*k)*rise));
                s.quad(foot.sub(side),foot.add(side),top.add(side.mul(.3)),top.sub(side.mul(.3)),i%2==0?PALE:GOLD,(int)(105*fade));
            }
            for(int i=0;i<16;i++){
                P dir=radial(i*Math.PI/8+.2);
                line(s,dir.mul(.9).add(UP.mul(.08)),dir.mul(i%2==0?3.2:2.2).add(UP.mul(.08)),radial(i*Math.PI/8+.2+Math.PI/2).mul(.05),GOLD,(int)(150*fade));
            }
            return;
        }
        // A dome of bent space: tilted rings turning against each other.
        for(int k=0;k<3;k++){
            double tilt=k*Math.PI/3+.3,spin=t*(k%2==0?.09:-.07),r=2.1+.12*Math.sin(t*.6+k);
            P x=radial(spin+k),z=new P(-x.z()*Math.cos(tilt),Math.sin(tilt),x.x()*Math.cos(tilt));
            P last=null;
            for(int i=0;i<=28;i++){
                double a=i*Math.PI/14;
                P at=x.mul(Math.cos(a)*r).add(z.mul(Math.sin(a)*r)).add(UP.mul(1.2));
                if(last!=null)line(s,last,at,at.sub(UP.mul(1.2)).unit().mul(.022),k==1?VIOLET:PINK,(int)(150*fade));
                last=at;
            }
        }
        for(int i=0;i<6;i++){
            double a=i*Math.PI/3+t*.12;
            shard(s,radial(a).mul(2.3).add(UP.mul(1.2+.5*Math.sin(t*.25+i*2))),.09,.24,i%2==0?PINK:GLOW,(int)(170*fade));
        }
    }

    /** tall: the height of what was touched. */
    static void touch(Signature kind,int tall,double t,Sink s){
        if(t<0||t>=LIFE)return;
        double u=t/LIFE,fade=unit((1-u)*3),wide=.35+.3*tall;
        if(kind==Signature.DAWN){
            ring(s,wide,0,0,t,tall*(1.25-u*1.15),.07,PALE,(int)(230*fade));
            ring(s,wide*1.2,0,0,t,tall*(1.25-u*1.15)-.12,.05,GOLD,(int)(200*fade));
            for(int i=0;i<6;i++){
                double k=seed(i+3),v=unit(u*1.5-k*.4);
                if(v<=0||v>=1)continue;
                P at=radial(i*Math.PI/3+k).mul(wide*.9).add(UP.mul(tall*(.2+1.1*v))),side=radial(i*Math.PI/3+k+Math.PI/2);
                int alpha=(int)(230*Math.sin(Math.PI*v));
                line(s,at.sub(UP.mul(.17)),at.add(UP.mul(.17)),side.mul(.055),GOLD,alpha);
                line(s,at.sub(side.mul(.17)),at.add(side.mul(.17)),UP.mul(.055),GOLD,alpha);
            }
            return;
        }
        for(int k=0;k<3;k++){
            double grip=1+.9*Math.pow(1-unit(t/7-k*.2),2);
            ring(s,wide*grip,.12*Math.sin(t*.7+k),.12,t*1.4,tall*(.2+.33*k),.06,k==1?GLOW:PINK,(int)(230*fade));
        }
        for(int i=0;i<4;i++)shard(s,radial(i*Math.PI/2+t*.2).mul(wide*1.3).add(UP.mul(tall*.55)),.09,.24,VIOLET,(int)(220*fade));
    }

    /** A flat ring with a glowing edge; ripple bends it up and down in waves that travel around it. */
    private static void ring(Sink s,double r,double shift,double ripple,double t,double y,double wide,int color,int alpha){
        int n=r>6?72:24;
        P last=null;double lastA=0;
        for(int i=0;i<=n;i++){
            double a=i*2*Math.PI/n;
            P at=radial(a).mul(r+shift).add(UP.mul(y+ripple*(1+Math.sin(a*8+t*.55))*.5));
            if(last!=null){
                P in=radial(lastA).mul(-wide),out=radial(a).mul(-wide);
                s.quad(last,at,at.add(out),last.add(in),color,alpha);
                // A low curtain, so the wave also shows to someone standing on the ground.
                P h=UP.mul(Math.min(1.6,.1+wide*1.6));
                s.quad(last,at,at.add(h),last.add(h),color,alpha/3);
            }
            last=at;lastA=a;
        }
    }
    private static void shard(Sink s,P at,double wide,double tall,int color,int alpha){
        for(int i=0;i<2;i++){
            P x=radial(i*Math.PI/2).mul(wide),y=UP.mul(tall);
            s.quad(at.sub(y),at.add(x),at.add(y),at.sub(x),color,alpha);
        }
    }
}
