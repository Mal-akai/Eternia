package eternia.forging;

import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import static eternia.forging.Smithing.*;

/** Local prediction is visual only. Each click has a sequence number in the server's saved workpiece. */
public final class SmithScreen extends Screen {
    private static final int W=302,H=216,INK=0xff15191f,GOLD=0xffedbe7d,WHITE=0xfffff1d6,
        TEAL=0xff84e7d2,MUTED=0xffbcb4a3,RED=0xffff9978;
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
        if(stage>0){
            Work demo=new Work(Plan.parse(design),312,2);
            for(int i=0,struck=0;i<150&&demo.stage<=stage&&(demo.stage<stage||stage==1&&struck<5||stage>1&&demo.steps<1);i++){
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
    static void receive(Smithy.View view){Minecraft.getInstance().gui.setScreen(new SmithScreen(view));}
    private SmithScreen(Smithy.View v){
        super(Component.literal("Smithing"));
        view=v;recipe=v.last().toCharArray();hint=v.notice();
        work=v.plan().isEmpty()?null:Work.replay(Plan.parse(v.plan()),v.seed(),v.level(),v.history());
    }
    @Override public boolean isPauseScreen(){return false;}
    private void rect(GuiGraphicsExtractor g,int a,int b,int w,int h,int c){g.fill(x+a,y+b,x+a+w,y+b+h,c);}
    private void label(GuiGraphicsExtractor g,String s,int a,int b,int color){
        g.text(font,font.plainSubstrByWidth(s,W-a-7),x+a,y+b,color,false);
    }
    private void center(GuiGraphicsExtractor g,String s,int y,int color){label(g,s,Math.max(6,(W-font.width(s))/2),y,color);}
    private void button(GuiGraphicsExtractor g,int key,int a,int b,int w,String s){
        Hit r=new Hit(x+a,y+b,w,18,key);hits.add(r);
        boolean over=r.has(mx,my);
        rect(g,a,b,w,18,over?GOLD:0xff73624d);
        rect(g,a+1,b+1,w-2,16,over?0xff55422c:0xff2e343b);
        String name=font.plainSubstrByWidth(s,w-6);
        label(g,name,a+(w-font.width(name))/2,b+5,over?WHITE:GOLD);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mouseX,int mouseY,float delta){
        wait=waited();
        x=(width-W)/2;y=(height-H)/2;mx=mouseX;my=mouseY;hits.clear();
        g.fill(0,0,width,height,0xa3090b10);
        rect(g,-2,-2,W+4,H+4,0xff896b46);rect(g,0,0,W,H,INK);
        rect(g,0,0,W,23,0xff30291f);
        label(g,work==null?"Smithing  /  Design":STAGES[work.stage]+"  /  "+TOOLS[work.plan.tool()],9,8,GOLD);
        String right=work==null?"Smith rank "+(view.level()+1):"Quality "+work.quality()+"%";
        label(g,right,W-10-font.width(right),8,TEAL);
        if(work==null){design(g);return;}
        if(work.stage==4){result(g);return;}
        for(int i=0;i<4;i++)rect(g,9+i*72,26,69,2,i<work.stage?TEAL:i==work.stage?GOLD:0xff3c4148);
        if(work.stage<2){
            int lo=work.ideal-work.band,hi=work.ideal+work.band;
            label(g,"Heat "+work.heat(wait)+"  /  Work at "+lo+"–"+hi,11,35,work.hot(wait)?TEAL:RED);
            rect(g,12,48,278,6,0xff513431);
            rect(g,12+lo*276/100,48,(hi-lo)*276/100,6,0xff388770);
            rect(g,12+work.heat(wait)*276/100,46,2,10,WHITE);
        }
        switch(work.stage){
            case 0->crucible(g);
            case 1->anvil(g);
            case 2,3->finish(g);
        }
        center(g,view.split()?"Next station  •  "+Stations.next(work.stage+1):"Esc saves your work  •  "+RARITY[work.plan.tier()],201,MUTED);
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
    private void design(GuiGraphicsExtractor g){
        int tool=recipe[0]-48;
        button(g,0,9,30,106,TOOLS[tool]+"  >");
        label(g,"Left: next  •  Right: back",125,35,MUTED);
        label(g,(tool>=3?"Plate":tool==0?"Blade":"Head")+"  /  four equal ingot portions",10,56,WHITE);
        for(int i=0;i<4;i++){
            Metal m=METALS[recipe[i+1]-48];
            button(g,i+1,9+72*i,69,69,m.label);
            rect(g,9+72*i,87,69,3,0xff000000|m.color);
        }
        label(g,tool>=3?"Reinforcement (1)":tool==0?"Guard (1 ingot)":"Binding (1 ingot)",10,98,MUTED);
        label(g,tool>=3?"Lining (1 piece)":"Grip (1 piece)",155,98,MUTED);
        button(g,5,9,111,139,METALS[recipe[5]-48].label);
        button(g,6,154,111,139,GRIPS[recipe[6]-48]+(recipe[6]=='0'?" planks":""));
        Plan plan=Plan.parse(new String(recipe));
        if(plan==null)center(g,"Use at most three metals in the mix.",139,RED);
        else{
            center(g,name(plan)+"  •  "+RARITY[plan.tier()]+"  •  Runic +"+plan.rune(),138,TEAL);
            center(g,(plan.armour()?"Armour "+plan.protection(60):String.format(java.util.Locale.ROOT,"Damage %.1f  •  Speed %.1f",plan.hit(60),plan.swing()))
                +"  •  Durability "+plan.life(60),152,WHITE);
            button(g,7,50,175,202,waiting?"Heating…":"Spend materials & begin");
        }
        String need=plan==null?"":plan.needsEnchantedForge()&&!view.enchanted()?"Needs an Engraving Table within 5 blocks":missing(plan);
        if(need.isEmpty()){
            if(plan!=null)center(g,hint.isEmpty()?"You have everything  •  uses 1 coal":hint,201,hint.isEmpty()?TEAL:RED);
        }else{
            var lines=font.split(Component.literal(need),W-16);
            for(int i=0;i<Math.min(2,lines.size());i++)
                g.text(font,lines.get(i),x+(W-font.width(lines.get(i)))/2,y+(lines.size()==1?201:196+i*10),RED,false);
        }
    }
    private void crucible(GuiGraphicsExtractor g){
        for(int row=0;row<6;row++)rect(g,70+row*6,85+row*8,162-row*12,8,0xff373f49+row*0x030302);
        rect(g,65,80,172,10,0xff87929a);
        rect(g,71,76,160,10,work.hot(wait)?0xffffbb45:work.heat(wait)>work.ideal?0xfffff1c7:0xffbc5529);
        for(int i=0;i<work.slag;i++)rect(g,79+i*20,76+(int)(2*Math.sin(System.currentTimeMillis()/230.0+i)),10,6,INK);
        center(g,"Slag remaining  "+work.slag,134,GOLD);
        center(g,work.hot(wait)?work.slag>0?"Good heat. Skim the slag.":"Good heat. Pour now!":work.heat(wait)<work.ideal?"Too cold. Press Heat.":"Too hot. Press Vent.",150,work.hot(wait)?TEAL:RED);
        button(g,0,10,174,72,"Heat +10");button(g,1,86,174,65,"Vent -5");
        button(g,2,155,174,65,"Skim -5");if(work.slag==0)button(g,3,224,174,68,"Pour");
    }
    private void anvil(GuiGraphicsExtractor g){
        for(int i=0;i<7;i++){
            int a=18+38*i,t=work.target[i]*8,h=work.shape[i]*8;
            Hit box=new Hit(x+a,y+59,35,79,i);hits.add(box);
            rect(g,a,59,35,79,box.has(mx,my)?0xff413b32:0xff232932);
            rect(g,a+2,137-h,31,h,h==t?0xff57a899:h<t?0xffa54337:work.hot(wait)?0xffef8736:0xff995533);
            rect(g,a+2,137-h,31,2,0xffffd58f);
            rect(g,a,137-t,35,2,WHITE);
            int diff=(h-t)/8;
            label(g,diff==0?"OK":diff>0?"+"+diff:"-1",a+11,141,diff==0?TEAL:GOLD);
        }
        long age=System.currentTimeMillis()-strike;
        if(age<210)for(int i=0;i<9;i++)rect(g,34+38*spark+(int)((i-4)*age/50),121-(int)(age*(i%3+1)/13),2,2,GOLD);
        gauge(g,151,0xffb98a4e);
        center(g,work.shaped()?"Perfect shape. Quench it!":!work.hot(wait)?work.heat(wait)<work.ideal?"Too cold. Press Reheat first.":"Too hot. Striking now costs quality."
            :verdict("Click a bar when the hammer is in the green"),162,work.shaped()?TEAL:work.hot(wait)?tone():RED);
        button(g,14,12,176,124,"Reheat +10");
        button(g,15,142,176,148,work.shaped()?"Quench":"Accept uneven edge");
    }
    /** The moving mark and the green zone it has to be in when the smith presses. */
    private void gauge(GuiGraphicsExtractor g,int y,int back){
        int goal=work.goal();double zone=work.zone(false);
        rect(g,18,y,263,8,0xff232932);rect(g,18,y+3,263,2,back);
        int from=(int)(263*Math.max(0,goal-zone)/100),to=(int)(263*Math.min(100,goal+zone)/100);
        rect(g,18+from,y,to-from,8,0xff388770);
        if(work.stage==1){   // a heavy blow needs the middle of the zone
            double heavy=work.zone(true);
            from=(int)(263*(goal-heavy)/100);to=(int)(263*(goal+heavy)/100);
            rect(g,18+from,y+1,to-from,6,0xff57c39d);
        }
        rect(g,17+(int)(263*work.mark(wait)/100),y-2,3,12,WHITE);
    }
    private boolean fresh(){return work.lost>=0&&System.currentTimeMillis()-strike<700;}
    private int tone(){return !fresh()?WHITE:work.lost==0?TEAL:RED;}
    private String verdict(String otherwise){return !fresh()?otherwise:work.lost==0?"Clean!":"Mistimed  -"+work.lost;}
    private void finish(GuiGraphicsExtractor g){
        boolean bath=work.stage==2;
        center(g,(bath?"Dip ":"Edge ")+(work.steps+1)+" / "+(bath?work.dipCount():4),39,GOLD);
        double mark=work.mark(wait);
        if(bath){
            // From white-hot through straw and purple to blue, as real steel does.
            int[] colours={0xfffff0c0,0xffffc05a,0xffe8743a,0xffb8443c,0xff8a4a80,0xff4a5aa8,0xff2f4a6a};
            rect(g,56,62,190,60,0xff25465c);rect(g,56,62,190,2,0xff74daeb);
            int c=colours[Math.min(6,(int)(mark*7/100))];
            rect(g,60,84,150,12,c);
            for(int i=0;i<12;i++)rect(g,210+i,84+i/2,1,12-i,c);
            for(int i=0;i<7;i++)rect(g,18+i*263/7,128,263/7+1,5,colours[i]);
        }else{
            for(int row=-30;row<=30;row++){
                int half=(int)Math.sqrt(30*30-row*row);
                rect(g,151-half,102+row,half*2+1,1,0xff606975);
            }
            rect(g,144,95,15,15,INK);
            int lift=(int)((mark-work.goal())/11);
            for(int i=0;i<120;i++){
                rect(g,91+i,69,1,1,TEAL);
                rect(g,91+i,68-lift+(i-60)*lift/60,1,3,Math.abs(mark-work.goal())<=work.zone(false)?0xfffff0c0:GOLD);
            }
        }
        gauge(g,136,bath?0xff3c4148:0xff606975);
        center(g,verdict(bath?"Temper when the colour is in the green":"Grind when the edge is in the green"),154,tone());
        button(g,2,75,176,152,bath?"Temper":"Grind");
    }
    private void result(GuiGraphicsExtractor g){
        int q=work.quality();
        center(g,grade(q)+" "+name(work.plan)+" "+TOOLS[work.plan.tool()],34,TEAL);
        for(int i=0;i<4;i++){
            label(g,STAGES[i],16,57+i*20,WHITE);
            rect(g,92,58+i*20,150,6,0xff333a42);
            rect(g,92,58+i*20,work.scores[i]*3/2,6,GOLD);
            label(g,work.scores[i]+"%",255,57+i*20,GOLD);
        }
        center(g,"Durability "+work.plan.life(q)+"  •  Runic +"+work.plan.rune(),143,WHITE);
        if(!hint.isEmpty())center(g,hint,159,RED);
        button(g,16,55,183,192,"Collect equipment");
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
