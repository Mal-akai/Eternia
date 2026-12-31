package eternia.forging;

import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import static eternia.forging.Smithing.*;

/** Local prediction is visual only. Each click has a sequence number in the server's saved workpiece. */
public final class SmithScreen extends Screen {
    private static final int W=302,H=216,GOLD=0xffedbe7d,WHITE=0xfffff1d6,
        TEAL=0xff84e7d2,MUTED=0xffd9cba8,RED=0xffff9978;
    private static final int FIRE=0xff8a2c;
    private final Smithy.View view;
    private final Work work;
    private final char[] recipe;
    private final ArrayList<Hit> hits=new ArrayList<>();
    private int x,y,mx,my;
    private boolean waiting;
    private long strike,since=System.nanoTime();
    /** Steps of waiting since the last press, the same count the server checks. */
    private int waited(){return (int)Math.clamp((System.nanoTime()-since)/(UNIT*1000000L),0,LONGEST);}
    private int wait;
    private int spark;
    private String hint;
    private record Hit(int x,int y,int w,int h,int key){
        boolean has(double a,double b){return a>=x&&b>=y&&a<x+w&&b<y+h;}
    }
    /** Smoke screenshots use an unpaid display-only fixture. No player inventory or journal edits. */
    public static void preview(int stage){
        if(!eternia.dev.Smoke.ACTIVE)return;
        String design="0335542",log="";
        if(stage==5)log=stage5(design);   // the crucible, half way
        else if(stage>0){
            Work demo=new Work(Plan.parse(design),312,2);
            for(int i=0,struck=0;i<150&&demo.stage<4&&demo.stage<=stage&&(demo.stage<stage||stage==1&&struck<5||stage>1&&demo.steps<1);i++){
                if(demo.stage==0){demo.act(4,demo.hot(4)?demo.slag>0?2:3:demo.heat(4)<demo.ideal?0:1);continue;}
                if(demo.stage==1&&demo.shaped()){demo.act(1,15);continue;}
                int k=2,wait=0;
                if(demo.stage==1){
                    k=0;while(demo.shape[k]<=demo.target[k])k++;
                    if(demo.heat(30)<demo.ideal-demo.band){demo.act(4,14);continue;}
                    struck++;
                }
                while(wait<400&&!demo.clean(wait,false))wait++;
                demo.act(wait,k);
            }
            log=demo.log.toString();
        }
        receive(new Smithy.View(0,312,2,stage>0?design:"",log,design,"",false,true,new net.minecraft.nbt.CompoundTag()));
    }
    private static String stage5(String design){
        Work demo=new Work(Plan.parse(design),312,2);
        while(demo.heat(4)<demo.ideal-4)demo.act(4,0);
        return demo.log.toString();
    }
    static void receive(Smithy.View view){Minecraft.getInstance().gui.setScreen(new SmithScreen(view));}
    private SmithScreen(Smithy.View v){
        super(Component.literal("Smithing"));
        view=v;recipe=v.last().toCharArray();hint=v.notice();
        work=v.plan().isEmpty()?null:Work.replay(Plan.parse(v.plan()),v.seed(),v.level(),v.history());
    }
    @Override public boolean isPauseScreen(){return false;}
    private void rect(GuiGraphicsExtractor g,int a,int b,int w,int h,int c){g.fill(x+a,y+b,x+a+w,y+b+h,c);}
    private void label(GuiGraphicsExtractor g,String s,int a,int b,int color){
        g.text(font,font.plainSubstrByWidth(s,W-a-7),x+a,y+b,color,true);
    }
    private void center(GuiGraphicsExtractor g,String s,int y,int color){label(g,s,Math.max(6,(W-font.width(s))/2),y,color);}
    private void button(GuiGraphicsExtractor g,int key,int a,int b,int w,String s){
        Hit r=new Hit(x+a,y+b,w,18,key);hits.add(r);
        boolean over=r.has(mx,my);
        art(g,"button",a,b,0,over?18:0,w-10,18,210,36);
        art(g,"button",a+w-10,b,200,over?18:0,10,18,210,36);
        String name=font.plainSubstrByWidth(s,w-14);
        label(g,name,a+(w-font.width(name))/2,b+5,over?0xffffffff:WHITE);
    }
    // The pictures come from tools/forge_screens.py.
    private void art(GuiGraphicsExtractor g,String name,int a,int b,int u,int v,int w,int h,int tw,int th){tint(g,name,a,b,u,v,w,h,tw,th,-1);}
    private void tint(GuiGraphicsExtractor g,String name,int a,int b,int u,int v,int w,int h,int tw,int th,int color){
        eternia.port.PortGui.blitTint(g,Identifier.fromNamespaceAndPath("eternia","textures/gui/forge/"+name+".png"),x+a,y+b,u,v,w,h,tw,th,color);
    }
    /** Soft light around a point. */
    private void glow(GuiGraphicsExtractor g,int a,int b,int r,int color,double strength){
        int alpha=(int)Math.clamp(strength*255,0,255);
        if(alpha<4)return;
        var pose=g.pose();pose.pushMatrix();pose.translate(x+a-r,y+b-r);pose.scale(r/64f,r/64f);
        eternia.port.PortGui.blitTint(g,Identifier.fromNamespaceAndPath("eternia","textures/gui/forge/glow.png"),0,0,0,0,128,128,128,128,alpha<<24|color&0xffffff);
        pose.popMatrix();
    }
    /** A dark iron plate of any size up to 290 by 34, so words stay easy to read. */
    private void plate(GuiGraphicsExtractor g,int a,int b,int w,int h){
        int l=w/2,t=h/2;
        art(g,"plate",a,b,0,0,l,t,290,34);art(g,"plate",a+l,b,290-(w-l),0,w-l,t,290,34);
        art(g,"plate",a,b+t,0,34-(h-t),l,h-t,290,34);art(g,"plate",a+l,b+t,290-(w-l),34-(h-t),w-l,h-t,290,34);
    }
    private void said(GuiGraphicsExtractor g,String s,int b,int color){
        int w=Math.min(290,Math.max(120,font.width(s)+22));
        plate(g,(W-w)/2,b-4,w,16);center(g,s,b,color);
    }
    private static int mix(int a,int b,double t){
        int out=0xff000000;
        for(int s=0;s<24;s+=8)out|=(int)((a>>s&255)+((b>>s&255)-(a>>s&255))*Math.clamp(t,0,1))<<s;
        return out;
    }
    /** The colour of glowing metal, 0 cold to 1 white-hot. */
    private static int glowing(double t){
        int[] c={0x4a3a3c,0x7a2a1e,0xc2401a,0xff7a26,0xffb347,0xffe58c,0xfffbe0};
        double at=Math.clamp(t,0,1)*(c.length-1);int i=Math.min(c.length-2,(int)at);
        return mix(c[i],c[i+1],at-i);
    }
    private static int tone(Plan plan){
        int r=0,gr=0,b=0;
        for(Metal m:METALS){int n=plan.count(m);r+=n*(m.color>>16&255);gr+=n*(m.color>>8&255);b+=n*(m.color&255);}
        return 0xff000000|r/4<<16|gr/4<<8|b/4;
    }
    /** Sparks or embers: n points that fly from one spot and fall, age in milliseconds. */
    private void sparks(GuiGraphicsExtractor g,int a,int b,long age,int n,int seed,double push,boolean oneWay){
        var random=new java.util.Random(seed);
        for(int i=0;i<n;i++){
            double life=260+random.nextInt(420),t=age/1000.0,vx=(oneWay?.35+random.nextDouble():random.nextDouble()*2-1)*push,vy=-(.25+random.nextDouble())*push*(oneWay?.35:.9);
            if(age>life)continue;
            int c=age<life*.35?0xfffff3c0:age<life*.7?0xffffb347:0xffd9541e,size=i%4==0&&age<life*.5?2:1;
            rect(g,(int)(a+vx*t),(int)(b+vy*t+190*t*t),size,size,c);
        }
    }
    /** Embers that drift up from a fire, for as long as the screen is open. */
    private void embers(GuiGraphicsExtractor g,int a,int b,int w,int rise,int n){
        long now=System.currentTimeMillis();
        for(int i=0;i<n;i++){
            int span=1700+i*397%1300;double t=(now+i*811L)%span/(double)span;
            int seed=(int)((now+i*811L)/span)*31+i*17;
            rect(g,a+Math.floorMod(seed*53,w)+(int)(4*Math.sin(t*7+i)),b-(int)(t*rise),1,1,t<.4?0xffffc860:t<.75?0xe0f07a26:0x90a83a18);
        }
    }
    private void steam(GuiGraphicsExtractor g,int a,int b,int w,int n,double strength){
        long now=System.currentTimeMillis();
        for(int i=0;i<n;i++){
            int span=1500+i*283%900;double t=(now+i*613L)%span/(double)span;
            int alpha=(int)(210*strength*Math.sin(Math.PI*Math.min(1,t+.12)));
            if(alpha>5)tint(g,"steam",a+(i*71%w)+(int)(5*Math.sin(t*4+i)),b-(int)(t*44),i%4*24,0,24,24,96,24,alpha<<24|0xffffff);
        }
    }
    /** Fire never holds still: 0.8 to 1. */
    private static double flicker(){double t=System.currentTimeMillis()/1000.0;return .9+.05*Math.sin(t*9.1)+.05*Math.sin(t*14.7+1);}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mouseX,int mouseY,float delta){
        wait=waited();
        x=(width-W)/2;y=(height-H)/2;mx=mouseX;my=mouseY;hits.clear();
        g.fill(0,0,width,height,0xb0090706);
        glow(g,W/2,H/2,260,FIRE,.16*flicker());
        art(g,work==null||work.stage==4?"bench":work.stage==0?"hearth":work.stage==1?"smithy":work.stage==2?"bath":"stand",0,0,0,0,W,H,W,H);
        if(work==null)design(g);else if(work.stage==4)result(g);
        art(g,"frame",-8,-8,0,0,W+16,H+16,W+16,H+16);
        label(g,work==null?"Smithing  /  Design":STAGES[work.stage]+"  /  "+TOOLS[work.plan.tool()],12,7,GOLD);
        boolean picking=work==null&&hits.stream().anyMatch(h->h.key<7&&h.has(mx,my));
        String right=picking?"Left: next  •  Right: back":work==null?"Smith rank "+(view.level()+1):"Quality "+work.quality()+"%";
        label(g,right,W-12-font.width(right),7,TEAL);
        if(work==null||work.stage==4)return;
        for(int i=0;i<4;i++){
            int c=i<work.stage?TEAL:i==work.stage?GOLD:0xff4a4440;
            rect(g,8+i*72,24,70,4,0xff0d0b0d);rect(g,9+i*72,25,68,2,c);rect(g,9+i*72,25,68,1,mix(c,0xffffff,.35));
        }
        if(work.stage<2){
            int lo=work.ideal-work.band,hi=work.ideal+work.band;double heat=work.heat(wait);
            plate(g,6,29,290,30);
            label(g,"Heat "+work.heat(wait)+"  /  Work at "+lo+"–"+hi,18,33,work.hot(wait)?TEAL:RED);
            art(g,"channel",9,43,0,0,282,14,282,14);
            for(int i=0;i<66;i++)if(i*100/66.0<heat)g.fillGradient(x+18+i*4,y+46,x+22+i*4,y+54,mix(glowing(.15+i/75.0),0xffffff,.25),glowing(.1+i/80.0));
            zone(g,43,lo,hi,0x4057c39d);
            pointer(g,43,heat);
        }
        switch(work.stage){
            case 0->crucible(g);
            case 1->anvil(g);
            case 2,3->finish(g);
        }
        center(g,view.split()?"Next station  •  "+Stations.next(work.stage+1):"Esc saves your work  •  "+RARITY[work.plan.tier()],202,MUTED);
    }
    private String name(Plan plan){return view.names().getStringOr(plan.alloyKey(),plan.alloy());}
    /** What the smith still lacks for this design, so nobody has to press the button to find out. */
    private String missing(Plan plan){
        var me=minecraft.player;
        if(me==null||me.isCreative())return "";
        var need=Smithy.bill(plan);
        for(int i=0;i<36;i++){
            var stack=me.getInventory().getItem(i);
            if(!stack.isEmpty())need.computeIfPresent(stack.getItem(),(item,n)->n-stack.getCount());
        }
        return Smithy.lacking(need);
    }
    private String shownFor="";
    private ItemStack shown=ItemStack.EMPTY;
    /** The finished piece itself, four times its usual size, on the drawing. */
    private void piece(GuiGraphicsExtractor g,Plan plan,int q){
        art(g,"parchment",8,28,0,0,100,108,100,108);
        if(plan==null)return;
        if(!shownFor.equals(plan.code()+q)){shownFor=plan.code()+q;shown=Smithy.product(plan,q,"","");}
        int bob=(int)Math.round(1.5*Math.sin(System.currentTimeMillis()/700.0));
        glow(g,58,74,40,tone(plan),.45);
        var pose=g.pose();pose.pushMatrix();pose.translate(x+26,y+42+bob);pose.scale(4,4);
        g.fakeItem(shown,0,0);
        pose.popMatrix();
    }
    private void socket(GuiGraphicsExtractor g,int key,int a,int b,ItemStack stack,String name,int color){
        Hit r=new Hit(x+a,y+b,90,26,key);hits.add(r);
        boolean over=r.has(mx,my);
        art(g,"socket",a,b,0,over?26:0,90,26,90,52);
        glow(g,a+14,b+13,16,color,over?.8:.45);
        g.fakeItem(stack,x+a+6,y+b+5);
        label(g,font.plainSubstrByWidth(name,62),a+26,b+9,over?WHITE:0xff000000|mix(color,0xffffff,.45));
    }
    private void design(GuiGraphicsExtractor g){
        int tool=recipe[0]-48;
        Plan plan=Plan.parse(new String(recipe));
        piece(g,plan,60);
        button(g,0,13,117,90,TOOLS[tool]+"  >");
        label(g,(tool>=3&&tool<=6?"Plate":(tool==0||tool==7)?"Blade":"Head")+": four ingots",114,28,WHITE);
        for(int i=0;i<4;i++){
            Metal m=METALS[recipe[i+1]-48];
            socket(g,i+1,112+i%2*92,38+i/2*27,new ItemStack(Smithy.metal(m)),m.label,m.color);
        }
        label(g,tool>=3&&tool<=6?"Reinforcement":(tool==0||tool==7)?"Guard":"Binding",114,94,WHITE);
        label(g,tool>=3&&tool<=6?"Lining":"Grip",206,94,WHITE);
        Metal support=METALS[recipe[5]-48];
        socket(g,5,112,104,new ItemStack(Smithy.metal(support)),support.label,support.color);
        socket(g,6,204,104,new ItemStack(Smithy.grip(recipe[6]-48)),recipe[6]=='0'?"Oak plank":GRIPS[recipe[6]-48],0xb98654);
        plate(g,6,139,290,32);
        if(plan==null)center(g,"Use at most three metals in the mix.",151,RED);
        else{
            center(g,name(plan)+"  •  "+RARITY[plan.tier()]+"  •  Runic +"+plan.rune(),144,TEAL);
            center(g,(plan.armour()?"Armour "+plan.protection(60):String.format(java.util.Locale.ROOT,"Damage %.1f  •  Speed %.1f",plan.hit(60),plan.swing()))
                +"  •  Durability "+plan.life(60),157,WHITE);
            button(g,7,50,174,202,waiting?"Heating…":"Spend materials & begin");
        }
        String need=plan==null?"":plan.needsEnchantedForge()&&!view.enchanted()?"Needs an Engraving Table within 5 blocks":missing(plan);
        if(need.isEmpty())need=hint;
        boolean ready=need.isEmpty();
        if(ready)need=plan==null?"":"You have everything  •  uses 1 coal";
        var lines=font.split(Component.literal(need),W-16);
        int rows=Math.min(2,lines.size());
        for(int i=0;i<rows;i++)
            g.text(font,lines.get(i),x+(W-font.width(lines.get(i)))/2,y+(rows==1?199:195+i*10),ready?TEAL:RED,true);
    }
    private void crucible(GuiGraphicsExtractor g){
        double heat=work.heat(wait)/100.0;long now=System.currentTimeMillis();
        tint(g,"flames",45,70,0,(int)(now/85%8)*64,212,64,212,512,(int)(120+130*heat)<<24|0xffffff);
        glow(g,151,104,120,FIRE,(.18+.4*heat)*flicker());
        art(g,"pot",59,72,0,0,184,66,184,66);
        int melt=mix(mix(tone(work.plan),glowing(.2+heat*.72),.88),0xffffff,work.hot(wait)?.12*flicker():0);
        tint(g,"melt",71,75,0,0,160,15,160,15,melt);
        for(int i=0;i<5;i++){   // slow bubbles
            double t=(now+i*700)%2300/2300.0;int r=(int)(1+t*3);
            if(heat>.3&&t<.8)rect(g,88+i*31-r,82+i%3*2,r*2,1,mix(melt,0xffffff,.6));
        }
        for(int i=0;i<work.slag;i++){
            int a=84+i*21,b=79+i*5%7+(int)Math.round(Math.sin(now/430.0+i*2));
            rect(g,a+1,b,11,1,0xff6a5a52);rect(g,a,b+1,14,3,0xff2a2324);rect(g,a+2,b+4,10,1,0xff140f12);rect(g,a+4,b+2,3,1,0xffb0481c);
        }
        glow(g,151,82,84,melt,(.10+.42*heat)*flicker());
        embers(g,70,100,160,74,16);
        plate(g,38,141,226,30);
        center(g,"Slag remaining  "+work.slag,145,GOLD);
        center(g,work.hot(wait)?work.slag>0?"Good heat. Skim the slag.":"Good heat. Pour now!":work.heat(wait)<work.ideal?"Too cold. Press Heat.":"Too hot. Press Vent.",158,work.hot(wait)?TEAL:RED);
        button(g,0,10,177,72,"Heat +10");button(g,1,86,177,65,"Vent -5");
        button(g,2,155,177,65,"Skim -5");if(work.slag==0)button(g,3,224,177,68,"Pour");
    }
    private void anvil(GuiGraphicsExtractor g){
        long age=System.currentTimeMillis()-strike;
        double heat=work.heat(wait)/100.0;int hot=glowing(.12+heat*.8);
        embers(g,2,130,40,86,8);
        glow(g,0,100,90,FIRE,.35*flicker());glow(g,151,112,150,hot,.42*heat*flicker());
        int jolt=age<70?1:0;
        for(int i=0;i<7;i++){
            int a=18+38*i,t=work.target[i]*8,h=work.shape[i]*8;
            Hit box=new Hit(x+a,y+60,38,79,i);hits.add(box);
            boolean over=box.has(mx,my);
            if(over)g.fillGradient(x+a,y+60,x+a+38,y+139,0x08ffd58f,0x38ffd58f);
            tint(g,"billet",a,139-h+jolt,38*i,0,38,h-jolt,266,80,over?mix(hot,0xffffff,.18):hot);
            rect(g,a,139-h+jolt,38,1,mix(hot,0xffffff,.65));
            if(i==0||work.shape[i-1]<work.shape[i])rect(g,a,140-h,1,h-1-(i==0?0:work.shape[i-1]*8),mix(hot,0xffffff,.35));
            if(i==6||work.shape[i+1]<work.shape[i])rect(g,a+37,140-h,1,h-1-(i==6?0:work.shape[i+1]*8),mix(hot,0,.55));
            int line=h==t?TEAL:h<t?0xffff5a48:WHITE;
            rect(g,a+1,139-t-1,36,3,0x90100c0e);
            for(int q=0;q<36;q+=6)rect(g,a+1+q,139-t,4,1,line);
            int diff=(h-t)/8;String s=diff==0?"OK":diff>0?"+"+diff:"-1";
            label(g,s,a+(38-font.width(s))/2,142,diff==0?TEAL:diff<0?RED:GOLD);
        }
        if(age<1000){
            int a=37+38*spark,b=139-work.shape[spark]*8;
            if(age<160)glow(g,a,b,46,0xffd070,(work.lost==0?1:.5)*(1-age/160.0));
            sparks(g,a,b,age,work.lost==0?34:12,(int)strike,work.lost==0?150:90,false);
            if(age<330){   // the hammer lands and is lifted away
                double up=Math.max(0,age-60)/270.0;
                var pose=g.pose();pose.pushMatrix();pose.translate(x+a+(float)(up*16),y+b-(float)(up*34));pose.rotate((float)(up*.6));
                eternia.port.PortGui.blitTint(g,Identifier.fromNamespaceAndPath("eternia","textures/gui/forge/hammer.png"),-15,-32,0,0,60,40,60,40,(int)(255*(1-up*up))<<24|0xffffff);
                pose.popMatrix();
            }
        }
        gauge(g,152);
        said(g,work.shaped()?"Perfect shape. Quench it!":!work.hot(wait)?work.heat(wait)<work.ideal?"Too cold. Press Reheat first.":"Too hot. Striking now costs quality."
            :verdict("Click a bar when the hammer is in the green"),170,work.shaped()?TEAL:work.hot(wait)?tone():RED);
        button(g,14,12,182,124,"Reheat +10");
        button(g,15,142,182,148,work.shaped()?"Quench":"Accept uneven edge");
    }
    private void zone(GuiGraphicsExtractor g,int y,double lo,double hi,int fill){
        int from=18+(int)(263*Math.max(0,lo)/100),to=18+(int)(263*Math.min(100,hi)/100);
        rect(g,from,y+3,to-from,8,fill);
        rect(g,from,y+2,to-from,1,TEAL);rect(g,from,y+11,to-from,1,TEAL);
        rect(g,from,y+2,1,10,TEAL);rect(g,to-1,y+2,1,10,TEAL);
    }
    private void pointer(GuiGraphicsExtractor g,int y,double at){art(g,"pointer",14+(int)(263*at/100),y-4,0,0,9,18,9,18);}
    /** The moving mark and the green zone it has to be in when the smith presses. */
    private void gauge(GuiGraphicsExtractor g,int y){
        int goal=work.goal();double zone=work.zone(false),mark=work.mark(wait);
        art(g,"channel",9,y,0,0,282,14,282,14);
        if(work.stage==2)for(int i=0;i<264;i+=4){   // the temper colours themselves
            int c=temper(i/2.64);
            g.fillGradient(x+18+i,this.y+y+3,x+22+i,this.y+y+11,c,mix(c,0,.45));
        }
        zone(g,y,goal-zone,goal+zone,work.stage==2?0x3084e7d2:0xff2f7a62);
        if(work.stage==1){   // a heavy blow needs the middle of the zone
            double heavy=work.zone(true);
            int from=(int)(263*(goal-heavy)/100),to=(int)(263*(goal+heavy)/100);
            rect(g,18+from,y+4,to-from,6,0xff62d9ae);
        }
        if(Math.abs(mark-goal)<=zone)glow(g,18+(int)(263*mark/100),y+7,22,0x84e7d2,.8);
        pointer(g,y,mark);
    }
    /** From white-hot through straw and purple to blue, as real steel does. */
    private static int temper(double at){
        int[] c={0xfff0c0,0xffc05a,0xe8743a,0xb8443c,0x8a4a80,0x4a5aa8,0x2f4a6a};
        double t=Math.clamp(at/100,0,1)*(c.length-1);int i=Math.min(c.length-2,(int)t);
        return mix(c[i],c[i+1],t-i);
    }
    private boolean fresh(){return work.lost>=0&&System.currentTimeMillis()-strike<700;}
    private int tone(){return !fresh()?WHITE:work.lost==0?TEAL:RED;}
    private String verdict(String otherwise){return !fresh()?otherwise:work.lost==0?"Clean!":"Mistimed  -"+work.lost;}
    private void finish(GuiGraphicsExtractor g){
        boolean bath=work.stage==2;int tool=work.plan.tool();
        long now=System.currentTimeMillis(),age=now-strike;
        double mark=work.mark(wait),off=mark-work.goal();boolean good=Math.abs(off)<=work.zone(false);
        if(bath){
            int c=temper(mark);double hot=1-mark/100;
            g.fillGradient(x+56,y+66,x+246,y+118,0xff2f6a86,0xff0f2438);
            for(int i=0;i<9;i++)rect(g,56+Math.floorMod(i*47+(int)(now/60),182),78+i*4,8+i%3*5,1,0x407fc4dc);
            glow(g,151,92,86,c,.25+.6*hot);
            tint(g,"pieces",76,71,0,tool*44,150,44,150,396,c);
            for(int i=0;i<26;i++){   // bubbles come off the hot metal
                int span=600+i*131%700;double t=(now+i*397L)%span/(double)span;
                if(i<6+20*hot)rect(g,82+i*53%138,104-(int)(t*36),1+i%2,1+i%2,0xc0d8f4ff);
            }
            g.fillGradient(x+56,y+66,x+246,y+118,0x20457f9c,0x700c2136);
            for(int i=0;i<95;i++)rect(g,56+i*2,66+(int)Math.round(1+Math.sin(i*.35+now/260.0)),2,1,0xffa8e6f2);
            steam(g,60,54,160,age<900?12:7,age<900?1:.35+.5*hot);
        }else{
            glow(g,151,66,60,good?0xffc860:FIRE,good?.6:.2);
            art(g,"wheel",115,64,(int)(now/40%8)*73,0,73,73,584,73);
            var pose=g.pose();pose.pushMatrix();pose.translate(x+151,y+57);pose.rotate((float)(off*.006));
            eternia.port.PortGui.blitTint(g,Identifier.fromNamespaceAndPath("eternia","textures/gui/forge/pieces.png"),-75,-22,0,tool*44,150,44,150,396,mix(tone(work.plan),0xe8e4dc,.4));
            pose.popMatrix();
            for(int i=0;i<(good?7:2);i++)sparks(g,155,66,(now+i*90)%630,good?7:3,(int)((now+i*90)/630)*7+i,good?170:90,true);
        }
        if(age<900&&work.lost==0)sparks(g,151,bath?66:64,age,30,(int)strike,140,false);
        String count=(bath?"Dip ":"Edge ")+(work.steps+1)+" / "+(bath?work.dipCount():4);
        if(bath)said(g,count,34,GOLD);else{plate(g,10,34,72,16);label(g,count,10+(72-font.width(count))/2,38,GOLD);}
        gauge(g,138);
        said(g,verdict(bath?"Temper when the colour is in the green":"Grind when the edge is in the green"),160,tone());
        button(g,2,75,177,152,bath?"Temper":"Grind");
    }
    private void result(GuiGraphicsExtractor g){
        int q=work.quality();
        piece(g,work.plan,q);
        plate(g,112,28,184,34);
        String title=name(work.plan)+" "+TOOLS[work.plan.tool()];
        label(g,grade(q),120,33,q>=85?TEAL:GOLD);label(g,title,120,46,WHITE);
        for(int i=0;i<4;i++){
            int b=66+i*18;
            plate(g,112,b,184,16);label(g,STAGES[i],118,b+4,WHITE);
            rect(g,181,b+4,82,8,0xff0d0b0d);
            int w=work.scores[i]*80/100;
            if(w>0)g.fillGradient(x+182,y+b+5,x+182+w,y+b+11,mix(work.scores[i]>=85?TEAL:GOLD,0xffffff,.3),mix(work.scores[i]>=85?TEAL:GOLD,0,.35));
            label(g,work.scores[i]+"%",268,b+4,GOLD);
        }
        plate(g,6,140,290,32);
        center(g,(work.plan.armour()?"Armour "+work.plan.protection(q):String.format(java.util.Locale.ROOT,"Damage %.1f  •  Speed %.1f",work.plan.hit(q),work.plan.swing())),145,TEAL);
        center(g,"Durability "+work.plan.life(q)+"  •  Runic +"+work.plan.rune(),158,WHITE);
        button(g,16,55,176,192,"Collect equipment");
        if(!hint.isEmpty())center(g,hint,199,RED);
    }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){
        boolean right=e.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT;
        if(waiting||(!right&&e.button()!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT))return false;
        for(Hit hit:hits)if(hit.has(e.x(),e.y())){
            int k=hit.key;
            if(work==null){
                if(k<7){
                    int n=k==0?TOOLS.length:k==6?GRIPS.length:METALS.length;
                    recipe[k]=(char)(48+Math.floorMod(recipe[k]-48+(right?-1:1),n));hint="";
                }else if(Plan.parse(new String(recipe))!=null){
                    waiting=true;
                    ClientPacketDistributor.sendToServer(new Smithy.Input(view.ticket(),-1,0,0,new String(recipe)));
                }
            }else{
                int step=work.actions,previous=work.stage,pause=waited();
                if(work.stage==1&&k<7){spark=k;if(right)k+=7;}
                if(k==16||work.act(pause,k)){
                    since+=pause*(UNIT*1000000L);
                    if(work.lost>=0)strike=System.currentTimeMillis();
                    ClientPacketDistributor.sendToServer(new Smithy.Input(view.ticket(),step,pause,k,""));
                    if(k==16||view.split()&&work.stage!=previous)onClose();
                }
            }
            hits.clear();return true;
        }
        return false;
    }
}
