package eternia.artisans;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

final class CharacterScreen extends Screen {
    private static final net.minecraft.client.KeyMapping OPEN=new net.minecraft.client.KeyMapping("key.eternia.character",com.mojang.blaze3d.platform.InputConstants.KEY_J,eternia.codex.Keys.CATEGORY);
    static void install(net.neoforged.bus.api.IEventBus bus){
        bus.addListener((net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent e)->e.register(OPEN));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(CharacterScreen::keyTick);
    }
    static void keyTick(net.neoforged.neoforge.client.event.ClientTickEvent.Post e){
        var mc=Minecraft.getInstance();
        while(OPEN.consumeClick())if(mc.player!=null&&mc.gui.screen()==null)eternia.codex.Codex.open(eternia.codex.Codex.CHARACTER);
    }
    static final int W=358,H=230, CREAM=0xffeee6cd,GOLD=0xffeac27c,SKY=0xff77e1d4,MUTED=0xff9aaebc,EDGE=0xff365466,PANEL=0xff101f2c;
    static final String[] TABS={"Anatomy","Skill tree","Resistances","Stats"};
    /** Tabs shown (#45: the inner skill tree is retired; one perk tree, the Soul Tree, lives in the Codex). */
    static final int[] SHOWN={0,2,3};
    // Front view, so the character's right side appears on the viewer's left.
    static final int[][][] SHAPES={
        {{63,59},{71,54},{84,54},{92,60},{94,72},{89,82},{84,86},{71,86},{65,81},{61,72}},
        {{64,87},{72,86},{84,86},{93,87},{99,104},{94,132},{91,143},{65,143},{61,132},{56,104}},
        {{54,89},{64,90},{57,120},{50,146},{42,146},{40,140},{45,116},{46,103}},
        {{93,90},{103,89},{110,103},{111,116},{116,140},{114,146},{106,146},{99,120}},
        {{65,145},{77,145},{76,165},{70,192},{57,192},{58,184},{60,160}},
        {{79,145},{91,145},{96,160},{98,184},{99,192},{86,192},{80,165}}
    };
    int tab,part=0,body,skills,circuits,baseBody,baseSkills,baseCircuits,cap,word,initialTao,initialAmbient,age,resIndex=-1;
    final int[] xp=new int[Resistance.values().length];
    final boolean[] grants=new boolean[xp.length];
    static CharacterScreen last;
    /** Launch-test view: free ranks, the edited body ranks and the server's saved ranks. */
    static String testState(){var c=last;return c==null?"no character screen":"part="+c.part+" points="+c.points()+" body="+Integer.toHexString(c.body)+" saved="+Integer.toHexString(c.baseBody);}
    CharacterScreen(Signal s){
        super(Component.literal("Eternia • Character"));
        last=this;
        tab=Math.clamp(s.token(),0,3);if(tab==1)tab=0;baseBody=body=s.tier();cap=s.step();baseSkills=skills=s.misses();baseCircuits=circuits=s.score();word=s.x();initialTao=s.y();initialAmbient=s.details();
    }
    static void receive(Signal s){
        var mc=Minecraft.getInstance();
        // Inside the Eternia Codex the character view is a section, not its own screen.
        var host=mc.gui.screen() instanceof CharacterPanel.Host h?h:null;
        var current=host!=null?host.character():mc.gui.screen();
        if(s.mode()==38){
            var screen=new CharacterScreen(s);
            if(current instanceof CharacterScreen old){screen.part=old.part;screen.resIndex=old.resIndex;}
            if(host!=null)host.character(screen);else eternia.codex.Codex.open(eternia.codex.Codex.CHARACTER,screen);
        }else if(current instanceof CharacterScreen c&&s.token()>=0&&s.token()<c.xp.length){
            c.xp[s.token()]=s.tier();c.grants[s.token()]=s.step()!=0;
        }
    }
    @Override public boolean isPauseScreen(){return false;}
    int max(){return RuneScreen.max>0?RuneScreen.max:cap;}
    boolean monarch(){return (RuneScreen.flags&1)!=0;}
    int points(){return RuneScreen.freeRanks-(Body.used(body)-Body.used(baseBody))-(Soul.rank(skills,0)-Soul.rank(baseSkills,0))-(monarch()?0:Soul.rank(skills,1)-Soul.rank(baseSkills,1));}
    int workerBudget(){return RuneScreen.workers-Cultivation.CIRCUIT_COST*(Circuits.used(circuits)-Circuits.used(baseCircuits))-Cultivation.SKILL_COST*(Cultivation.magicalSkills(skills)-Cultivation.magicalSkills(baseSkills));}
    boolean dirty(){return body!=baseBody||skills!=baseSkills||circuits!=baseCircuits;}
    double scale(){return Math.min(1,Math.min((width-8.0)/W,(height-8.0)/H));}
    double ox(){return (width-W*scale())/2;}
    double oy(){return (height-H*scale())/2;}
    static boolean box(double x,double y,int a,int b,int w,int h){return x>=a&&y>=b&&x<a+w&&y<b+h;}
    static boolean inside(int[][] poly,double x,double y){
        boolean b=false;for(int i=0,j=poly.length-1;i<poly.length;j=i++){
            var a=poly[i];var c=poly[j];
            if((a[1]>y)!=(c[1]>y)&&x<(double)(c[0]-a[0])*(y-a[1])/(c[1]-a[1])+a[0])b=!b;
        }return b;
    }
    static void polygon(GuiGraphicsExtractor g,int[][] poly,int tint){
        for(int y=52;y<194;y++){int start=-1;for(int x=38;x<118;x++){
            boolean in=inside(poly,x+.5,y+.5);
            if(in&&start<0)start=x;
            if(!in&&start>=0){g.fill(start,y,x,y+1,tint);start=-1;}
        }if(start>=0)g.fill(start,y,118,y+1,tint);}
    }
    void label(GuiGraphicsExtractor g,String s,int x,int y,int c){g.text(font,s,x,y,c,false);}
    void center(GuiGraphicsExtractor g,String s,int x,int y,int c){g.centeredText(font,s,x,y,c);}
    void button(GuiGraphicsExtractor g,int x,int y,int w,int h,String s,boolean enabled,boolean selected,int mx,int my){
        boolean hover=enabled&&box(mx,my,x,y,w,h);
        g.fill(x,y,x+w,y+h,selected?GOLD:hover?SKY:EDGE);
        g.fill(x+1,y+1,x+w-1,y+h-1,selected?0xff394a47:hover?0xff233f4c:PANEL);
        center(g,s,x+w/2,y+(h-8)/2,enabled?(selected?GOLD:SKY):MUTED);
    }
    void bar(GuiGraphicsExtractor g,int x,int y,int w,int h,int n,int d,int color){
        g.fill(x,y,x+w,y+h,0xff263c4a);
        g.fill(x,y,x+(int)((long)w*Math.clamp(n,0,Math.max(1,d))/Math.max(1,d)),y+h,color);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mouseX,int mouseY,float dt){
        g.fill(0,0,width,height,0xb0060d14);
        var p=g.pose();p.pushMatrix();p.translate((float)(ox()),(float)(oy()));p.scale((float)((float)scale()),(float)((float)scale()));
        int mx=(int)((mouseX-ox())/scale()),my=(int)((mouseY-oy())/scale());
        g.fill(0,0,W,H,0xffbb986c);g.fill(1,1,W-1,H-1,0xff0b1722);
        label(g,"E T E R N I A",10,9,GOLD);
        label(g,"TAO "+(RuneScreen.max>0?RuneScreen.tao:initialTao)+"/"+max(),109,9,CREAM);
        String free=points()+" ranks "+(monarch()?" • "+workerBudget()+" W":" • Native");label(g,free,W-10-font.width(free),9,SKY);
        for(int j=0;j<SHOWN.length;j++)button(g,10+j*84,24,83,18,TABS[SHOWN[j]],true,tab==SHOWN[j],mx,my);
        if(tab==0)anatomy(g,mx,my);else if(tab==1)tree(g,mx,my);else if(tab==2)resist(g,mx,my);else stats(g);
        g.fill(10,204,348,205,EDGE);
        if(tab==2){
            label(g,"Learned resistance is capped at 50%.",10,212,MUTED);
            button(g,286,209,62,16,"Refresh",true,false,mx,my);
        } else{
            label(g,dirty()?"Permanent on Apply":"Committed ranks are permanent",10,212,dirty()?GOLD:MUTED);
            button(g,185,209,77,16,"Clear draft",dirty(),false,mx,my);
            button(g,267,209,81,16,"Apply",dirty(),false,mx,my);
        }
        if(monarch()&&tab==0&&box(mx,my,158,78,183,9))g.setTooltipForNextFrame(font,Component.literal("Mastery: "+Circuits.MASTERY[part]+" (planned)"),mx,my);
        p.popMatrix();
    }
    void anatomy(GuiGraphicsExtractor g,int mx,int my){
        g.fill(10,47,147,200,PANEL);g.fill(152,47,348,200,PANEL);
        for(int i=0;i<6;i++){
            int level=Circuits.rank(circuits,i);
            int tint=part==i?0xff456e69:inside(SHAPES[i],mx,my)?0xff426075:0xff263f50;
            polygon(g,SHAPES[i],tint);
            for(int k=0;k<SHAPES[i].length;k++){var a=SHAPES[i][k];var b=SHAPES[i][(k+1)%SHAPES[i].length];RuneScreen.line(g,a[0],a[1],b[0],b[1],.8f,part==i?GOLD:EDGE);}
            int[][] spots={{78,69},{78,106},{51,116},{105,116},{68,168},{88,168}};
            var z=spots[i];int n=level>0?SKY:0xff7492a2;
            g.fill(z[0]-2,z[1]-2,z[0]+2,z[1]+2,n);
        }
        String total=monarch()?(5*Circuits.used(circuits))+" / 200 circuits":"Native Tao";center(g,total,78,193,GOLD);
        label(g,Circuits.PARTS[part]+"  •  "+Circuits.NAMES[part],158,53,GOLD);
        label(g,monarch()?Circuits.DOMAIN[part]+" pathway":"Tao body tempering",158,66,MUTED);
        int cr=Circuits.rank(circuits,part);
        bar(g,158,80,183,5,cr,Circuits.cap(part),SKY);
        label(g,monarch()?cr*5+" / "+Circuits.cap(part)*5+" circuits":"No Magika circuits",158,90,CREAM);
        button(g,289,88,23,14,"−",monarch()&&cr>Circuits.rank(baseCircuits,part),false,mx,my);
        button(g,317,88,23,14,"+",monarch()&&cr<Circuits.cap(part)&&workerBudget()>=Cultivation.CIRCUIT_COST,false,mx,my);
        label(g,monarch()?Circuits.EFFECT[part]:"Natural affinity and Word only",158,106,MUTED);
        label(g,"Physical attributes",158,122,GOLD);
        if(points()<=0&&body==baseBody)label(g,"No Physical Points: sprint and train to earn them",158,193,0xffd4a05f);
        else if(dirty())label(g,"Press Save to keep your changes",158,193,0xffd4a05f);
        int[] attrs=Circuits.PHYSICAL[part];
        for(int k=0;k<attrs.length;k++){
            int a=attrs[k],y=136+21*k,r=Body.rank(body,a);
            label(g,Body.NAMES[a],158,y,CREAM);
            label(g,Body.STEPS[a]+" / rank",158,y+10,MUTED);
            button(g,283,y+1,17,15,"−",r>Body.rank(baseBody,a),false,mx,my);
            center(g,""+r,309,y+5,GOLD);
            button(g,322,y+1,17,15,"+",r<10&&points()>0,false,mx,my);
        }
        if(part==0){
            String soul=Soul.uiLabel(word);
            label(g,soul,158,166,SKY);
            label(g,"Word determines natural affinity.",158,180,MUTED);
        }else if(part==1){
            var player=Minecraft.getInstance().player;
            label(g,"Max health "+(player==null?"—":String.format(java.util.Locale.ROOT,"%.1f",player.getMaxHealth())),158,181,SKY);
        }
    }
    void tree(GuiGraphicsExtractor g,int mx,int my){
        String soul=Soul.uiLabel(word);
        center(g,soul,179,52,GOLD);
        for(int b=0;b<3;b++){
            int cx=64+115*b,r=Soul.rank(skills,b);
            RuneScreen.line(g,179,65,cx,85,1,EDGE);
            RuneScreen.line(g,cx,99,cx,151,1,r>1?SKY:EDGE);
            center(g,b==2&&!monarch()?"Locked":RuneScreen.branches[b],cx,79,GOLD);
            for(int k=0;k<2;k++)button(g,cx-48,96+30*k,96,22,RuneScreen.nodes[b][k],monarch()||b<2,r>k,mx,my);
        }
        center(g,"Committed ranks cannot be refunded.",179,158,MUTED);
        center(g,monarch()?"Circuit mastery":"Native expression",179,174,GOLD);
        int active=5*Circuits.used(circuits);
        bar(g,91,186,176,5,active,200,SKY);
        center(g,monarch()?active+"/200  •  Mana Zone (planned)":"Use /eternia express after awakening.",179,194,MUTED);
    }
    void stats(GuiGraphicsExtractor g){
        var player=Minecraft.getInstance().player;
        if(player==null)return;
        var a=net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED;
        var attrs=java.util.List.of(a,net.minecraft.world.entity.ai.attributes.Attributes.JUMP_STRENGTH,
            net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE,net.minecraft.world.entity.ai.attributes.Attributes.ARMOR,
            net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE,net.minecraft.world.entity.ai.attributes.Attributes.BLOCK_BREAK_SPEED,
            net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED);
        label(g,"Stamina "+RuneScreen.stamina+"/"+RuneScreen.staminaMax+"   •   Mana "+RuneScreen.mana+"/"+RuneScreen.manaMax,10,48,GOLD);
        for(int i=0;i<attrs.size();i++){
            int x=10+(i/4)*173,y=62+(i%4)*26;
            int ix=i==6?7:i;
            g.fill(x,y,x+166,y+23,PANEL);
            label(g,Body.NAMES[ix],x+5,y+3,CREAM);
            var inst=player.getAttribute(attrs.get(i));
            String number=inst==null?"—":String.format(java.util.Locale.ROOT,"%.2f",inst.getValue());
            label(g,number,x+161-font.width(number),y+13,SKY);
        }
        g.fill(183,140,349,163,PANEL);
        label(g,"Ambient intake / sec",188,143,CREAM);
        label(g,""+(3+Body.rank(baseBody,6)+Circuits.rank(baseCircuits,1)/2),335,153,SKY);
        label(g,"Health "+String.format(java.util.Locale.ROOT,"%.1f / %.1f",player.getHealth(),player.getMaxHealth()),10,172,GOLD);
        label(g,"Ambient Tao "+(RuneScreen.max>0?RuneScreen.ambient:initialAmbient)+"/"+Ambient.CAP,183,172,GOLD);
        label(g,"Ambient Magikas "+RuneScreen.fieldMagika+"  •  "+(monarch()?"Monarch attached":"Native Tao"),10,189,MUTED);
    }
    void resist(GuiGraphicsExtractor g,int mx,int my){
        for(int i=0;i<xp.length;i++){
            int x=10+(i/7)*173,y=48+(i%7)*21;
            var r=Resistance.values()[i];int tier=Resistance.tier(xp[i]);
            g.fill(x,y,x+166,y+19,resIndex==i?0xff314858:0xff142734);
            label(g,r.title,x+4,y+2,CREAM);
            String v=grants[i]?"NULL":(tier*10)+"%";
            label(g,v,x+161-font.width(v),y+2,grants[i]?GOLD:SKY);
            int previous=tier==0?0:Resistance.LEVELS[tier-1],next=Resistance.next(xp[i]);
            bar(g,x+4,y+13,158,3,xp[i]-previous,next-previous,grants[i]?GOLD:SKY);
            if(grants[i]||tier==5)bar(g,x+4,y+13,158,3,1,1,grants[i]?GOLD:SKY);
        }
        if(resIndex>=0){int n=xp[resIndex];String line=Resistance.values()[resIndex].title+"  "+n+" / "+Resistance.next(n)+" exposure"+(grants[resIndex]?"  •  granted":"");label(g,line,10,196,GOLD);}
        else label(g,"Select a resistance to inspect exposure.",10,196,MUTED);
    }
    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event,boolean doubleClick){double originalX=event.x(),originalY=event.y();int b=event.button();
        if(b!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT)return super.mouseClicked(event,doubleClick);
        double x=(originalX-ox())/scale(),y=(originalY-oy())/scale();
        for(int j=0;j<SHOWN.length;j++)if(box(x,y,10+j*84,24,83,18)){tab=SHOWN[j];return true;}
        if(tab!=2&&box(x,y,185,209,77,16)){body=baseBody;skills=baseSkills;circuits=baseCircuits;return true;}
        if(tab!=2&&box(x,y,267,209,81,16)){
            if(dirty())net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new Signal(39,tab,body,skills,circuits,0,0,0));return true;
        }
        if(tab==2){
            if(box(x,y,286,209,62,16)){net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new Signal(41,2,0,0,0,0,0,0));return true;}
            for(int i=0;i<xp.length;i++)if(box(x,y,10+(i/7)*173,48+(i%7)*21,166,19)){resIndex=i;return true;}
        }
        if(tab==0){
            for(int i=0;i<6;i++)if(inside(SHAPES[i],x,y)){part=i;return true;}
            int cr=Circuits.rank(circuits,part);
            if(box(x,y,289,88,23,14)&&monarch()&&cr>Circuits.rank(baseCircuits,part)){circuits=Circuits.replace(circuits,part,cr-1);return true;}
            if(box(x,y,317,88,23,14)&&monarch()&&cr<Circuits.cap(part)&&workerBudget()>=Cultivation.CIRCUIT_COST){circuits=Circuits.replace(circuits,part,cr+1);return true;}
            int[] a=Circuits.PHYSICAL[part];
            for(int k=0;k<a.length;k++){
                int n=a[k],r=Body.rank(body,n),cy=137+21*k;
                if(box(x,y,283,cy,17,15)&&r>Body.rank(baseBody,n)){body=Circuits.replace(body,n,r-1);return true;}
                if(box(x,y,322,cy,17,15)&&r<10&&points()>0){body=Circuits.replace(body,n,r+1);return true;}
            }
        }else if(tab==1){
            for(int i=0;i<3;i++)for(int k=0;k<2;k++)if(box(x,y,16+115*i,96+30*k,96,22)){
                int old=Soul.rank(skills,i),next=old==k+1?k:k+1,base=Soul.rank(baseSkills,i);
                if(next<base||(!monarch()&&i==2))return true;
                int budget=(monarch()&&i>0)?workerBudget()/Cultivation.SKILL_COST:points();
                if(next-old<=budget)skills=(skills&~(3<<(i*2)))|(next<<(i*2));
                return true;
            }
        }
        return true;
    }
}
