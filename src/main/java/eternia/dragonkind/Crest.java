package eternia.dragonkind;

import eternia.dragonkind.WingRig.P;

/** Camera-independent shapes in block units. Time is interpolated game ticks. */
final class Crest {
    interface Sink {void quad(P a,P b,P c,P d,int color,int alpha);}
    static final P UP=new P(0,1,0),ZERO=new P(0,0,0);
    static P radial(double a){return new P(Math.cos(a),0,Math.sin(a));}
    static double unit(double x){return Math.clamp(x,0,1);}
    static double seed(int i){return .5+.5*Math.sin(83.31*i+1.72);}
    static void line(Sink s,P a,P b,P side,int tint,int alpha){
        s.quad(a.sub(side),a.add(side),b.add(side.mul(.65)),b.sub(side.mul(.65)),tint,alpha);
    }
    static void draw(Signature kind,int radius,double t,boolean far,Sink s){
        if(t<0||t>=26)return;
        double u=t/26,fade=unit((1-u)*4),extent=Math.min(14,radius);
        int n=far?8:16,alpha=(int)(fade*205);
        if(kind==Signature.FAULT||kind==Signature.WHITEOUT){
            // Ruin's travelling fracture front and Cryo's staggered radial shard burst.
            boolean ice=kind==Signature.WHITEOUT;
            int rings=radius==1||far?1:2;
            for(int ring=0;ring<rings;ring++)for(int i=0;i<n;i++){
                double f=seed(i+21*ring),v=unit((t-5*ring-2*f)/(ice?7:6));
                if(v==0)continue;
                double a=2*Math.PI*(i+.45*ring+.19*f)/n;
                P dir=radial(a),side=radial(a+Math.PI/2);
                double length=extent*(rings==1?.68:.25+.46*ring)*(.86+.23*f);
                double rise=1-Math.pow(1-v,3);
                P foot=dir.mul(length).add(UP.mul(-.18));
                if(ice){
                    if(t>16&&radius>1){
                        double fly=(t-16)/10;
                        for(int j=0;j<3;j++){
                            P bit=foot.add(dir.mul(fly*(1+j))).add(side.mul((j-1)*fly)).add(UP.mul((1+3*f)*fade+Math.sin(fly*Math.PI)*(1+j)));
                            P w=side.mul(.16*fade),y=UP.mul(.32*fade);
                            s.quad(bit.add(w),bit.add(y),bit.sub(w),bit.sub(y),0xc5ffff,alpha);
                        }
                    }
                    double tilt=Math.toRadians(25+45*f);
                    double size=(radius==1?2.35:Math.min(6,extent*.75))*(.7+.6*seed(i+3))*rise*fade;
                    P tip=foot.add(dir.mul(Math.sin(tilt)*size*.56)).add(UP.mul(Math.cos(tilt)*size+.45*size));
                    P wide=side.mul(size*.15),front=dir.mul(size*.11);
                    P crown=tip.mix(foot,.18);
                    for(int sign:new int[]{-1,1}){
                        P edge=foot.add(wide.mul(sign)),lip=crown.add(wide.mul(.39*sign));
                        s.quad(edge,foot.add(front),tip,lip,sign>0?0x2565df:0x54caff,alpha);
                        s.quad(edge,lip,tip,foot.sub(front),0x88ecff,alpha/2);
                        line(s,edge,lip,front.mul(.07),0xe3ffff,alpha);
                    }
                    line(s,foot.add(front),tip,wide.mul(.06),0xebffff,alpha);
                }else{
                    P at=dir.mul(.55);
                    for(int j=1;j<=6;j++){
                        P end=dir.mul(.55+length*rise*j/6).add(side.mul(.68*(seed(i*6+j)-.5)));
                        line(s,at,end,side.mul(.12),0xb4380a,alpha/2);
                        line(s,at,end,side.mul(.038),0xffbd47,alpha);
                        at=end;
                    }
                    double lift=Math.sin(Math.PI*unit((t-5*ring-2*f)/19));
                    P base=at.add(UP.mul(lift*(1+2*f))).add(dir.mul(1.8*v));
                    P w=side.mul(.24+.32*f),q=dir.mul(.31).add(UP.mul(.19));
                    P down=UP.mul(-.64*lift);
                    s.quad(base.sub(w),base.add(q),base.add(w),base.sub(q),0xe08b45,alpha);
                    s.quad(base.sub(w),base.sub(q),base.sub(q).add(down),base.sub(w).add(down),0x884325,alpha);
                }
            }
            return;
        }
        int color=switch(kind){
            case PYRE->0xff610b;case ARC->0xb3deff;case CYCLONE->0xcafffb;case UNDERTOW->0x27c5ff;
            case ECLIPSE->0x8434cd;case ETCH->0xb7ff33;case BLOOM->0x5ad949;case DAWN->0xffea8d;
            case CLAP->0x93a2ff;case MIRAGE->0xf894ff;default->0xffffff;
        };
        for(int i=0;i<n;i++){
            double a=i*2*Math.PI/n,k=seed(i),v=unit((t-4*k)/21);
            P dir=radial(a),side=radial(a+Math.PI/2);
            switch(kind){
                case ARC -> {
                    if(i%3!=0||v>.72)continue;
                    P last=UP.mul(.7);
                    for(int j=1;j<=8;j++){
                        P next=dir.mul(j*extent*.12).add(side.mul(seed(i*8+j+(int)t/3)-.5))
                            .add(UP.mul(.4+seed(j+i)*1.32+(i==0?j*.76:0)));
                        line(s,last,next,side.mul(.09),0x2b72ff,alpha/2);
                        line(s,last,next,UP.add(side).mul(.036),0xfcffff,alpha);last=next;
                    }
                }
                case CYCLONE,UNDERTOW,ECLIPSE -> {
                    if(i%4!=0)continue;
                    boolean wind=kind==Signature.CYCLONE,voided=kind==Signature.ECLIPSE;
                    for(int j=0;j<18;j++){
                        double h=j/18.,r=extent*(voided?1-v:wind?.21+h*.64:.18+v*.8);
                        double turn=a+h*(wind?5:2)+v*(voided?-5:5);
                        P start=radial(turn).mul(r).add(UP.mul((wind?4*h:1.7*Math.sin(h*3))*fade));
                        P end=radial(turn+(wind?5:2)/18.).mul(r).add(UP.mul((wind?4*(h+1./18):1.7*Math.sin((h+1./18)*3))*fade));
                        line(s,start,end,UP.mul(.13*(1-h)),color,(int)(alpha*(1-h)));
                    }
                }
                case ETCH,BLOOM,PYRE -> {
                    boolean acid=kind==Signature.ETCH,fire=kind==Signature.PYRE;
                    double h=acid?Math.sin(v*Math.PI)*2:fire?Math.sin(v*Math.PI)*6:v*2.2;
                    P tip=radial(a+(acid?0:v*2)).mul(.3+v*extent*(.25+.63*k)).add(UP.mul(h*(.5+k)));
                    P w=side.mul(fire?.22:.11),y=UP.mul(fire?.75:.14);
                    s.quad(tip.add(w),tip.add(y),tip.sub(w),tip.sub(y),color,alpha);
                    if(acid||fire)line(s,tip,tip.sub(dir.mul(.56)).sub(y),w.mul(.36),color,alpha/2);
                }
                case DAWN,MIRAGE,CLAP -> {
                    double r=kind==Signature.CLAP?extent*v:kind==Signature.DAWN?2+3*k:2.4+Math.cos(t*.3);
                    P p=radial(a+t*.05).mul(r).add(UP.mul(kind==Signature.DAWN?v*(3+k*3):1+Math.sin(a*3+t*.32)));
                    line(s,p.sub(UP.mul(.35)),p.add(UP.mul(.35)),side.mul(.035),color,alpha);
                    line(s,p.sub(side.mul(.24)),p.add(side.mul(.24)),UP.mul(.036),color,alpha);
                }
                default -> {}
            }
        }
    }
}
