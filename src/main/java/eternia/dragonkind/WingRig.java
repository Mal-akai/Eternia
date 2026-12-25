package eternia.dragonkind;

/** Model coordinates in pixels. Positive Y runs down the player and Z runs aft.
 * The same rig drives the preview and the in-game layer. */
final class WingRig {
    record P(double x,double y,double z) {
        P add(P q){return new P(x+q.x,y+q.y,z+q.z);}
        P sub(P q){return new P(x-q.x,y-q.y,z-q.z);}
        P mul(double n){return new P(x*n,y*n,z*n);}
        P mix(P q,double n){return new P(x+(q.x-x)*n,y+(q.y-y)*n,z+(q.z-z)*n);}
        P cross(P q){return new P(y*q.z-z*q.y,z*q.x-x*q.z,x*q.y-y*q.x);}
        double len(){return Math.sqrt(x*x+y*y+z*z);}
        P unit(){return mul(1/Math.max(1.e-8,len()));}
    }
    interface Sink {default void tip(P end){} void quad(P a,P b,P c,P d,int u,int v,int width,int height);}
    // Slower precision flight; powered gliding is the travel mode.
    static final float BOOST=.032f;
    static boolean stopFlight(boolean wasUsingWings,boolean flying,boolean mayFly){
        return wasUsingWings&&flying&&!mayFly;
    }
    static boolean boost(boolean wearing,boolean spectator,boolean passenger,boolean mayFly,boolean flying,float speed){
        return wearing&&!spectator&&!passenger&&mayFly&&flying&&speed>BOOST&&speed<=.05f;
    }
    static double approach(double from,double to,double step){
        return from+Math.max(-step,Math.min(step,to-from));
    }
    static double ease(double x){return x*x*(3-2*x);}
    static final class Motion {
        double guard,oldGuard,brake,oldBrake,swim,oldSwim;
        double descent;
        int flare;
        void posture(boolean braced,boolean swimming,boolean grounded,double dy){
            oldGuard=guard;oldBrake=brake;oldSwim=swim;
            guard=approach(guard,braced?1:0,braced?(grounded?.12:.24):.22);
            swim=approach(swim,swimming?1:0,.13);
            boolean air=affinity.equals("tempest");
            if(!grounded&&!swimming)descent=Math.max(-dy,descent*.62);
            if(grounded&&descent>.55)flare=air?11:6;
            if(grounded||swimming)descent=0;
            brake=approach(brake,flare>0||air&&descent>.65?1:0,.25);
            if(flare>0)flare--;
        }
        String affinity="inferno";
        double open,drive,phase,oldOpen,oldDrive,oldPhase,sail,oldSail,row,oldRow;
        void tick(boolean flying,boolean glide,double speed){tick(flying,glide,speed,false);}
        void tick(boolean flying,boolean glide,double speed,boolean thrust){
            oldDive=dive;
            double steepness=Math.clamp((descent-.18)/Math.max(.4,speed*.66),0,1);
            dive=approach(dive,glide&&!thrust&&swim<.05?steepness:0,.20);
            oldRow=row;row=approach(row,glide?1:0,.18);oldSail=sail;sail=approach(sail,glide&&!thrust?1:0,.15);oldOpen=open;oldDrive=drive;oldPhase=phase;
            open=approach(open,flying||glide?1:0,flying||glide?.14:.095);
            drive=approach(drive,glide&&thrust?1:flying?Math.min(1,Math.max(0,(speed-.035)/.29)):0,.12);
            phase+=glide&&thrust?Math.PI*2/WingThrust.PERIOD:.18+.16*drive;
            if(phase>Math.PI*2){phase-=Math.PI*2;oldPhase-=Math.PI*2;}
        }
        double catchAir,oldCatch,dive,oldDive;
        void airBrake(boolean braking){
            oldCatch=catchAir;
            catchAir=approach(catchAir,braking?1:0,braking?.34:.15);
        }
        double catchAt(double t){return ease(oldCatch+(catchAir-oldCatch)*t);}
        int stroke;
        double load,oldLoad,kick,oldKick;
        void launch(boolean charging,boolean firing){
            oldLoad=load;oldKick=kick;
            load=approach(load,charging||firing?1:0,charging?.04:.17);
            stroke=firing?Math.min(9,stroke+1):0;
            kick=approach(kick,stroke>0&&stroke<=5?1:0,.23);
        }
        Frame frame(double partial,double time){
            double g=ease(oldGuard+(guard-oldGuard)*partial),b=ease(oldBrake+(brake-oldBrake)*partial);
            double wet=ease(oldSwim+(swim-oldSwim)*partial);
            double f=Math.max(ease(oldOpen+(open-oldOpen)*partial),b*.94);
            double power=ease(oldDrive+(drive-oldDrive)*partial);
            double ph=oldPhase+(phase-oldPhase)*partial;
            double wind=ease(oldLoad+(load-oldLoad)*partial);
            if(wind>0){
                double strike=ease(oldKick+(kick-oldKick)*partial);
                f=Math.max(f,wind);power=Math.max(power,wind);
                ph=-1.2+3.3*strike;
            }
            double glide=ease(oldSail+(sail-oldSail)*partial);
            return new Frame(Math.max(f,catchAt(partial)),power,ph,time,glide,ease(oldRow+(row-oldRow)*partial)*(1-glide),affinity,g,b,wet,catchAt(partial),ease(oldDive+(dive-oldDive)*partial));
        }
        P tip(double time){return frame(1,time).end();}
        static void spark(Sink sink,Frame sample){
            double time=sample.age();
            P[] bones={ROOT,sample.elbow(),sample.wrist(),sample.end()};
            double step=time*.18%3;
            int i=Math.clamp((int)step,0,2);
            P a=bones[i],b=bones[i+1];
            double radius=i==0?2.6:i==1?2.15:1.45;
            beam(sink,a.mix(b,Math.max(0,step-i-.17)),a.mix(b,Math.min(1,step-i+.1)),radius,radius,0,0,1,1);
        }
    }
    private static final P[] SHIELD={new P(.18,-6,-8),new P(.18,4,-9),new P(.21,14,-8),new P(6,19,-6),new P(9,16,3)};
    /** One moment of the wings, safe to keep until the renderer draws it. */
    record Frame(double f,double drive,double phase,double age,double glide,double row,String affinity,double guard,double brake,double wet,double flare,double dive){
        double breathe(){return .29*Math.sin(age*.092);}
        P point(P rest,P q,double delay,double effect,double aftWeight,P shell){
            // Stroke in player space. In a glide +Y points toward the feet and +Z faces skyward.
            double t=phase-delay;
            double amp=glide*.036+(1-glide)*(.61+.29*drive);
            double angle=(amp*Math.sin(t)-(delay>0?.075:.065))*(delay>0?effect:effect<.3?.68:1);
            double aft=(drive*4+7*glide)*aftWeight;
            P hover=sweep(q,angle,aft);
            double beat=t+.24*Math.sin(t);
            double pull=.5-.5*Math.cos(beat),recover=Math.pow(Math.max(0,-Math.sin(beat)),2);
            double flex=effect*effect;
            P stroke=new P(q.x()*(1-.34*flex*recover-.08*effect*pull),
                q.y()+effect*(1+16*pull+4*recover),
                q.z()+effect*(3+15.4*Math.cos(beat)-3.5*Math.sin(beat)));
            P fin=new P(q.x()*(.67+.14*Math.cos(t)),q.y()*.65+effect*(11-6*Math.cos(t)),
                q.z()*.72+effect*5*Math.sin(t));
            P spread=new P(q.x(),q.y()-effect*5,q.z()+effect*4);
            // Let the wrist lead the fingers while the membrane loads on recovery.
            double fold=delay>0?flex*recover:0;
            stroke=stroke.add(new P(-3*fold,2*fold,-3*fold));
            P active=hover.mix(stroke,row).mix(fin,wet).mix(spread,brake);
            if(dive>0){
                double sweep=effect*dive;
                active=new P(active.x()*(1-.23*sweep),active.y()+17*sweep,active.z()-8*sweep);
            }
            if(flare>0){
                // Chest supplies part of the pitch. Fan the fingers forward
                // and rotate their trailing edges down across the airflow.
                double dy=q.y()-ROOT.y(), dz=q.z()-ROOT.z();
                P sail=new P(ROOT.x()+(q.x()-ROOT.x())*1.12,
                    ROOT.y()+dy*.64+dz*.74-5*effect,
                    ROOT.z()-dy*.81+dz*.64+4*effect);
                active=active.mix(sail,flare);
            }
            return rest.mix(active,f).mix(shell,guard);
        }
        P elbow(){return point(new P(5.8,6.7,5.1),new P(10,2,5.1),0,.2,.17,new P(10,4,4));}
        P wrist(){return point(new P(7.5,-3.65+breathe(),5.6),new P(18,-10,7),0,.45,.36,new P(9,-5,-5));}
        P finger(int i){
            double weight=1-i*.212;
            return point(CLOSED[i].add(Y.mul(-breathe()*.7)),shaped(affinity,i),.78-i*.07,weight,weight,SHIELD[i]);
        }
        /** Tip of the leading claw, where trails start. */
        P end(){P a=finger(0);return a.add(a.sub(wrist()).unit().mul(2.1));}
    }
    private static final P ROOT=new P(2.35,3.25,2.5);
    private static final P Z=new P(0,0,1),Y=new P(0,1,0);
    private static final P[] TIPS={new P(38,-10,10),new P(32,2,14),new P(24,11,15),new P(14,13,12),new P(6,11,6)};
    private static final P[] CLOSED={new P(10.2,15.9,4),new P(8.7,18.6,5.2),new P(6.2,20.8,6.4),new P(3.8,18.2,6.7),new P(1.3,12.8,4)};
    private static P shaped(String affinity,int i){
        P p=TIPS[i];
        return switch(affinity){
            case "light" -> new P(p.x()*(i==0?1.13:1.03),p.y()+(i%2==0?-2:3),p.z()+i*.65);
            case "tempest" -> new P(p.x()*1.08,p.y()*.8,p.z()+2);
            case "earth" -> new P(p.x()*.87,p.y()*1.1,p.z()+2);
            case "glacial" -> new P(p.x()*.94,p.y()*.8,p.z()+i*.8);
            case "water" -> new P(p.x()*.95,p.y()*.65,p.z()+i*1.25);
            case "lightning" -> new P(p.x()*1.12,p.y()+(i%2==0?-1.5:2),p.z()+1);
            case "thunder" -> new P(p.x()*.97,p.y()*1.13,p.z()+2);
            case "acid" -> new P(p.x()*.93,p.y()*1.05,p.z()+i*.85);
            case "psychic" -> new P(p.x()*.98,p.y()*.85+(i%2==0?-1:2),p.z()+2);
            case "poison" -> new P(p.x()*(i%2==0?1:.86),p.y()+(i%2==0?3:-1),p.z()+1);
            case "withered" -> new P(p.x()*(i%2==0?1:.90),p.y()+(i%2==0?2:-2),p.z());
            default -> p;
        };
    }
    private static P sweep(P q,double turn,double aft){
        double x=q.x-ROOT.x,y=q.y-ROOT.y;
        return new P(ROOT.x+x*Math.cos(turn)-y*Math.sin(turn),ROOT.y+x*Math.sin(turn)+y*Math.cos(turn),q.z+aft);
    }
    static void build(Sink out,Frame frame){
        double phase=frame.phase(),f=frame.f();
        P elbow=frame.elbow(),wrist=frame.wrist();
        P prev=null;
        for(int i=0;i<5;i++){
            P tip=frame.finger(i);
            if(prev!=null){
                P edge=prev.mix(tip,.5).mix(wrist,(.035+(.115+.028*Math.sin(i*4))*f));
                P ridge=wrist.mix(edge,.55).add(Z.mul(f*(.16+.13*Math.cos(phase))));
                P left=wrist.mix(prev,.5),right=wrist.mix(tip,.5);
                int u=(i-1)*16;
                out.quad(wrist,left,ridge,right,u,0,16,10);
                out.quad(left,prev,edge,ridge,u,10,8,12);
                out.quad(ridge,edge,tip,right,u+8,10,8,12);
            }
            beam(out,wrist,tip,i==0?1.65:1.22,i==0?.71:.52,0,32,4,22);
            if(i<4){
                P end=tip.add(tip.sub(wrist).unit().mul(i==0?2.1:1.65));
                beam(out,tip,end,i==0?.78:.61,.13,28,32,3,5);
                if(i==0)out.tip(end);
            }
            prev=tip;
        }
        P flank=new P(1.9,10.7,2.6);
        out.quad(ROOT,elbow,prev,flank,0,22,12,9);
        out.quad(elbow,wrist,prev,prev.mix(elbow,.4),12,22,14,9);
        beam(out,ROOT,elbow,2.75,2.11,5,32,5,10);
        beam(out,elbow,wrist,2.24,1.61,11,32,4,17);
        P knuckle=wrist.add(new P(.56,-1.03,.12));
        beam(out,wrist.add(Y.mul(.85)),knuckle,1.98,1.49,16,32,4,4);
        beam(out,knuckle,knuckle.add(new P(.66,-1.52,-.36)),1.22,.34,28,32,3,5);
        P collar=new P(.55,1.05,2.93),base=new P(.53,10.8,2.85);
        beam(out,collar,base,1.6,1.05,11,32,4,17);
        beam(out,collar,ROOT,1.45,1.85,21,32,6,6);
        for(int i=0;i<3;i++)beam(out,collar.mix(base,.29+i*.24),new P(4.14,5+i*2.22,2.32),1.18,.55,5,32,5,10);
    }
    private static void beam(Sink s,P a,P b,double w,double h,int u,int v,int du,int dv){
        P along=b.sub(a).unit(),x=along.cross(Math.abs(along.z)>.94?Y:Z).unit().mul(.5),z=x.cross(along);
        P p=x.add(z),q=x.sub(z);
        P A=a.add(p.mul(w)),B=a.add(q.mul(w)),C=a.sub(p.mul(w)),D=a.sub(q.mul(w));
        P E=b.add(p.mul(h)),F=b.add(q.mul(h)),G=b.sub(p.mul(h)),H=b.sub(q.mul(h));
        s.quad(A,B,F,E,u,v,du,dv);s.quad(B,C,G,F,u,v,du,dv);
        s.quad(C,D,H,G,u,v,du,dv);s.quad(D,A,E,H,u,v,du,dv);
        s.quad(D,C,B,A,u,v,du,du);s.quad(E,F,G,H,u,v,du,du);
    }
}
