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
    private long strike;
    private int spark;
    private String hint;
    private record Hit(int x,int y,int w,int h,int key){
        boolean has(double a,double b){return a>=x&&b>=y&&a<x+w&&b<y+h;}
    }
    /** Smoke screenshots use an unpaid display-only fixture. No player inventory or journal edits. */
    public static void preview(boolean hammer){
        if(!eternia.dev.Smoke.ACTIVE)return;
        String design="0335542", code=hammer?design:"", log="";
        if(hammer){
            Work demo=new Work(Plan.parse(design),312,2);
            for(int i=0;i<32&&demo.slag>0;i++)demo.act(demo.hot()?2:demo.heat<demo.ideal?0:1);
            demo.act(3);
            for(int i=0;i<3;i++)while(demo.shape[i]>demo.target[i]&&demo.act(i)){}
            log=demo.log;
        }
        receive(new Smithy.View(0,312,2,code,log,design,"",false,new net.minecraft.nbt.CompoundTag()));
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
            label(g,"Heat "+work.heat+"  /  Work at "+lo+"–"+hi,11,35,work.hot()?TEAL:RED);
            rect(g,12,48,278,6,0xff513431);
            rect(g,12+lo*276/100,48,(hi-lo)*276/100,6,0xff388770);
            rect(g,12+work.heat*276/100,46,2,10,WHITE);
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
        String need=plan==null?"":missing(plan);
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
        rect(g,71,76,160,10,work.hot()?0xffffbb45:work.heat>work.ideal?0xfffff1c7:0xffbc5529);
        for(int i=0;i<work.slag;i++)rect(g,79+i*20,76+(int)(2*Math.sin(System.currentTimeMillis()/230.0+i)),10,6,INK);
        center(g,"Slag remaining  "+work.slag,134,GOLD);
        center(g,work.hot()?work.slag>0?"Good heat. Skim the slag.":"Good heat. Pour now!":work.heat<work.ideal?"Too cold. Press Heat.":"Too hot. Press Vent.",150,work.hot()?TEAL:RED);
        button(g,0,10,174,72,"Heat +10");button(g,1,86,174,65,"Vent -5");
        button(g,2,155,174,65,"Skim -5");if(work.slag==0)button(g,3,224,174,68,"Pour");
    }
    private void anvil(GuiGraphicsExtractor g){
        for(int i=0;i<7;i++){
            int a=18+38*i,t=work.target[i]*8,h=work.shape[i]*8;
            Hit box=new Hit(x+a,y+59,35,79,i);hits.add(box);
            rect(g,a,59,35,79,box.has(mx,my)?0xff413b32:0xff232932);
            rect(g,a+2,137-h,31,h,h==t?0xff57a899:h<t?0xffa54337:work.hot()?0xffef8736:0xff995533);
            rect(g,a+2,137-h,31,2,0xffffd58f);
            rect(g,a,137-t,35,2,WHITE);
            int diff=(h-t)/8;
            label(g,diff==0?"OK":diff>0?"+"+diff:"-1",a+11,141,diff==0?TEAL:GOLD);
        }
        long age=System.currentTimeMillis()-strike;
        if(age<210)for(int i=0;i<9;i++)rect(g,34+38*spark+(int)((i-4)*age/50),121-(int)(age*(i%3+1)/13),2,2,GOLD);
        center(g,work.shaped()?"Perfect shape. Quench it!":work.hot()?"Strike to white lines. Left 1 • Right 2":work.heat<work.ideal?"Too cold. Press Reheat first.":"Too hot. Striking now costs quality.",155,work.shaped()?TEAL:work.hot()?WHITE:RED);
        button(g,14,12,173,124,"Reheat +10");
        button(g,15,142,173,148,work.shaped()?"Quench":"Accept uneven edge");
    }
    private void finish(GuiGraphicsExtractor g){
        boolean bath=work.stage==2;
        int target=bath?work.quenchTarget():work.edgeTarget(),value=bath?work.depth:work.angle;
        center(g,(bath?"Immersion ":"Edge section ")+(work.steps+1)+" / "+(bath?3+work.plan.tier()/2:4),39,GOLD);
        if(bath){
            rect(g,56,80,190,68,0xff25465c);
            rect(g,56,80,190,2,0xff74daeb);
            int tip=80+value*8;
            rect(g,142,tip-44,18,44,0xffe49952);rect(g,145,tip-44,3,42,WHITE);
            for(int i=0;i<=8;i++)rect(g,63,80+i*8,13,1,MUTED);
            rect(g,59,80+target*8,184,2,TEAL);
        }else{
            for(int row=-38;row<=38;row++){
                int half=(int)Math.sqrt(38*38-row*row);
                rect(g,151-half,102+row,half*2+1,1,0xff606975);
            }
            rect(g,143,94,16,16,INK);
            for(int i=0;i<91;i++){
                rect(g,134+i,68+i*target/5,2,2,TEAL);
                rect(g,134+i,63+i*value/5,2,5,GOLD);
            }
        }
        center(g,(bath?"Depth ":"Bevel ")+value+"  /  Target "+target,154,value==target?TEAL:WHITE);
        button(g,1,9,174,85,bath?"Lift":"Shallower");
        button(g,0,98,174,84,bath?"Lower":"Steeper");
        button(g,2,186,174,107,bath?"Temper":"Grind");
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
                    ClientPacketDistributor.sendToServer(new Smithy.Input(view.ticket(),-1,0,new String(recipe)));
                }
            }else{
                int step=work.log.length(),previous=work.stage;
                if(work.stage==1&&k<7){strike=System.currentTimeMillis();spark=k;if(right)k+=7;}
                if(k==16||work.act(k)){
                    ClientPacketDistributor.sendToServer(new Smithy.Input(view.ticket(),step,k,""));
                    if(k==16||view.split()&&work.stage!=previous)onClose();
                }
            }
            hits.clear();return true;
        }
        return false;
    }
}
