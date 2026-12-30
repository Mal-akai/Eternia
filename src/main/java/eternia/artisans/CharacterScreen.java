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
    static final int W=358,H=230, CREAM=0xffeee6cd,GOLD=0xffeac27c,SKY=0xff77e1d4,MUTED=0xff9aaebc,EDGE=0xff365466,PANEL=0xff251e17;
    static final String[] TABS={"Anatomy","Skill tree","Resistances","Stats"};
    /** Tabs shown (#45: the inner skill tree is retired; one perk tree, the Soul Tree, lives in the Codex). */
    static final int[] SHOWN={0,2,3};
    int tab,part=0,body,skills,circuits,baseBody,baseSkills,baseCircuits,cap,word,initialTao,initialAmbient,age,resIndex=-1;
    boolean circuitView;
    final int[] xp=new int[Resistance.values().length];
    final boolean[] grants=new boolean[xp.length];
    static CharacterScreen last;
    /** Launch-test view: free ranks, the edited body ranks and the server's saved ranks. */
    static String testState(){var c=last;return c==null?"no character screen":"part="+c.part+" points="+c.points()+" body="+Integer.toHexString(c.body)+" saved="+Integer.toHexString(c.baseBody)+" layer="+(c.circuitView?"circuits":"physical");}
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
            if(current instanceof CharacterScreen old){screen.part=old.part;screen.resIndex=old.resIndex;screen.circuitView=old.circuitView;}
            if(host!=null)host.character(screen);else eternia.codex.Codex.open(eternia.codex.Codex.CHARACTER,screen);
        }else if(current instanceof CharacterScreen c&&s.token()>=0&&s.token()<c.xp.length){
            c.xp[s.token()]=s.tier();c.grants[s.token()]=s.step()!=0;
        }
    }
    @Override public boolean isPauseScreen(){return false;}
    int max(){return RuneScreen.max>0?RuneScreen.max:cap;}
    boolean monarch(){return (RuneScreen.flags&1)!=0;}
    /** A free soul has no points: the page shows what its Tao gives in place of ranks. */
    boolean free(){return CharacterPanel.ascended();}
    private static String ranks(double r){return String.format(java.util.Locale.ROOT,"%.1f",r);}
    private double carried(int most){return most*eternia.power.Scaling.share(max());}
    int points(){return RuneScreen.freeRanks-(Body.used(body)-Body.used(baseBody))-(Soul.rank(skills,0)-Soul.rank(baseSkills,0))-(monarch()?0:Soul.rank(skills,1)-Soul.rank(baseSkills,1));}
    int workerBudget(){return RuneScreen.workers-Cultivation.CIRCUIT_COST*(Circuits.used(circuits)-Circuits.used(baseCircuits))-Cultivation.SKILL_COST*(Cultivation.magicalSkills(skills)-Cultivation.magicalSkills(baseSkills));}
    boolean dirty(){return body!=baseBody||skills!=baseSkills||circuits!=baseCircuits;}
    double scale(){return Math.min(1,Math.min((width-8.0)/W,(height-8.0)/H));}
    double ox(){return (width-W*scale())/2;}
    double oy(){return (height-H*scale())/2;}
    static boolean box(double x,double y,int a,int b,int w,int h){return x>=a&&y>=b&&x<a+w&&y<b+h;}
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
        g.fill(0,0,width,height,0xb0100d0a);
        var p=g.pose();p.pushMatrix();p.translate((float)(ox()),(float)(oy()));p.scale((float)((float)scale()),(float)((float)scale()));
        int mx=(int)((mouseX-ox())/scale()),my=(int)((mouseY-oy())/scale());
        g.fill(0,0,W,H,0xffbb986c);g.fill(1,1,W-1,H-1,0xff1c1611);
        label(g,"E T E R N I A",10,9,GOLD);
        label(g,"TAO "+(RuneScreen.max>0?RuneScreen.tao:initialTao)+"/"+max(),109,9,CREAM);
        String free=free()?"Ascended":"Ranks: "+points()+" body"+(monarch()?", "+workerBudget()/Cultivation.CIRCUIT_COST+" magika":" • Native");label(g,free,W-10-font.width(free),9,SKY);
        for(int j=0;j<SHOWN.length;j++)button(g,10+j*84,24,83,18,TABS[SHOWN[j]],true,tab==SHOWN[j],mx,my);
        if(tab==0)anatomy(g,mx,my);else if(tab==1)tree(g,mx,my);else if(tab==2)resist(g,mx,my);else stats(g);
        g.fill(10,204,348,205,EDGE);
        if(tab==2){
            label(g,"Learned resistance is capped at 50%.",10,212,MUTED);
            button(g,286,209,62,16,"Refresh",true,false,mx,my);
        } else{
            String tip=free()?"No more points. Your Tao is your strength.":dirty()?"Permanent on Apply":(circuitView?workerBudget()<Cultivation.CIRCUIT_COST:points()<=0)?circuitView?monarch()?"Cast to earn circuit ranks":"Native souls build no circuits":"Fight and mine to earn ranks":"Select a body part or skill.";
            label(g,tip,10,212,dirty()?GOLD:MUTED);
            if(!free()){
                button(g,185,209,77,16,"Clear draft",dirty(),false,mx,my);
                button(g,267,209,81,16,"Apply",dirty(),false,mx,my);
            }
        }
        p.popMatrix();
    }
    void anatomy(GuiGraphicsExtractor g,int mx,int my){
        g.fill(10,47,147,202,PANEL);g.fill(152,47,348,202,PANEL);
        AnatomyArt.draw(g,part,circuitView,circuits,monarch(),mx,my);
        String total=free()?"Carried by your soul":circuitView?(monarch()?5*Circuits.used(circuits)+" / 200 circuits":"No Monarch"):"Select a body part";
        center(g,total,78,193,circuitView?SKY:GOLD);
        button(g,158,53,89,17,"Physical",true,!circuitView,mx,my);
        button(g,251,53,89,17,"Circuits",true,circuitView,mx,my);
        g.fill(158,73,340,74,EDGE);
        if(circuitView){
            label(g,Circuits.PARTS[part]+" • "+Circuits.NAMES[part],158,78,SKY);
            label(g,Circuits.DOMAIN[part]+" pathway",158,90,MUTED);
            if(free()){
                double has=part==1?0:carried(6);
                bar(g,158,104,182,5,(int)(has*100),600,SKY);
                label(g,part==1?"Your Mana grows with your Tao":"Like "+ranks(has)+" of 6 ranks",158,118,CREAM);
                label(g,part==1?RuneScreen.manaMax+" maximum Mana":Circuits.EFFECT[part],158,138,MUTED);
                grow(g,160);
                return;
            }
            int cr=Circuits.rank(circuits,part),max=Circuits.cap(part);
            bar(g,158,104,182,5,cr,max,SKY);
            for(int j=1;j<max;j++){
                int notch=158+182*j/max;
                g.fill(notch,104,notch+1,109,0xff211c16);
            }
            label(g,monarch()?cr*5+" / "+max*5+" circuits":"No Magika circuits",158,118,CREAM);
            button(g,289,114,23,14,"−",monarch()&&cr>Circuits.rank(baseCircuits,part),false,mx,my);
            button(g,317,114,23,14,"+",monarch()&&cr<max&&workerBudget()>=Cultivation.CIRCUIT_COST,false,mx,my);
            label(g,monarch()?Circuits.EFFECT[part]:"Monarch required to build circuits",158,138,MUTED);
            if(monarch()){
                progress(g,151,workerBudget()/Cultivation.CIRCUIT_COST,workerBudget()%Cultivation.CIRCUIT_COST,Cultivation.CIRCUIT_COST,SKY);
                earn(g,"Cast Mana skills",RuneScreen.magikaGain,175);
                label(g,"Planned: "+Circuits.MASTERY[part],158,188,MUTED);
            }
        }else{
            label(g,Circuits.PARTS[part],158,78,GOLD);
            String sturdy=free()?"Soul: +"+Math.round(eternia.power.Scaling.health(max())*100)+"% health":"Each rank: +2.5% health";
            label(g,sturdy,340-font.width(sturdy),78,0xff9fe3a8);
            if(free())grow(g,96);
            else{
            progress(g,92,points(),RuneScreen.bodyPoints%Cultivation.RANK_COST,Cultivation.RANK_COST,GOLD);
            earn(g,"Fight and mine",RuneScreen.bodyGain,117);
            }
            int[] attrs=Circuits.PHYSICAL[part];
            for(int k=0;k<attrs.length;k++){
                int a=attrs[k],y=136+30*k,r=Body.rank(body,a);
                label(g,Body.NAMES[a],158,y,CREAM);
                label(g,physicalStep(a),158,y+17,MUTED);
                if(free()){String has=ranks(carried(10))+" / 10";label(g,has,340-font.width(has),y,GOLD);continue;}
                button(g,283,y+1,17,15,"−",r>Body.rank(baseBody,a),false,mx,my);
                center(g,""+r,309,y+5,GOLD);
                button(g,322,y+1,17,15,"+",r<10&&points()>0,false,mx,my);
            }
        }
    }
    /** How a free soul gets stronger. */
    void grow(GuiGraphicsExtractor g,int y){
        g.text(font,bold("It all grows with your Tao"),158,y,GOLD,false);
        bar(g,158,y+12,182,5,max(),eternia.power.Scaling.FULL,SKY);
        label(g,"Slay, fight, mine and cast",158,y+20,MUTED);
    }
    /** Ranks ready to spend, and how far the next one is. */
    void progress(GuiGraphicsExtractor g,int y,int ready,int have,int cost,int color){
        g.text(font,bold(ready+(ready==1?" rank":" ranks")+" to spend"),158,y,ready>0?color:MUTED,false);
        String next=have+" / "+cost;label(g,next,340-font.width(next),y,CREAM);
        bar(g,158,y+12,182,5,have,cost,color);
    }
    /** What to do for more points, and what it gives. */
    void earn(GuiGraphicsExtractor g,String how,int gain,int y){
        g.text(font,bold(how),158,y,CREAM,false);
        String rate="+"+gain+" / 5s";label(g,rate,340-font.width(rate),y,SKY);
    }
    private static Component bold(String s){return Component.literal(s).withStyle(net.minecraft.ChatFormatting.BOLD);}
    private static String physicalStep(int a){
        return switch(a){
            case 0 -> "+5% speed, +0.5 dodge";
            case 1 -> "+0.04 jump, +0.5 fall";
            case 2 -> "+5% strikes and Stamina skills";
            case 3 -> "+1 armor, +0.4 toughness";
            case 6 -> "+1 aim, +1% crit, +2% crit damage";
            case 7 -> "+0.08 attack speed";
            default -> Body.STEPS[a]+" / rank";
        };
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
        label(g,""+(3+(int)eternia.progress.TreeData.perk(eternia.progress.ProgressClient.ownedForTest(),"tao_absorb")),335,153,SKY);
        label(g,"Health "+String.format(java.util.Locale.ROOT,"%.1f / %.1f",player.getHealth(),player.getMaxHealth()),10,172,GOLD);
        label(g,"Ambient Tao "+(RuneScreen.max>0?RuneScreen.ambient:initialAmbient)+"/"+Ambient.CAP,183,172,GOLD);
        label(g,"Ambient Magikas "+RuneScreen.fieldMagika+"  •  "+(monarch()?"Monarch attached":"Native Tao"),10,189,MUTED);
    }
    void resist(GuiGraphicsExtractor g,int mx,int my){
        for(int i=0;i<xp.length;i++){
            int x=10+(i/7)*173,y=48+(i%7)*21;
            var r=Resistance.values()[i];int tier=Resistance.tier(xp[i]);
            g.fill(x,y,x+166,y+19,resIndex==i?0xff314858:0xff2e251c);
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
            if(free()&&x>=280&&y>=110)return true;   // no ranks to buy
            if(box(x,y,158,53,89,17)){circuitView=false;return true;}
            if(box(x,y,251,53,89,17)){circuitView=true;return true;}
            AnatomyArt.Hit hit=AnatomyArt.hit(x,y,circuitView);
            if(hit!=null){part=hit.part();circuitView=hit.circuit();return true;}
            if(circuitView){
                int cr=Circuits.rank(circuits,part);
                if(box(x,y,289,114,23,14)&&monarch()&&cr>Circuits.rank(baseCircuits,part)){circuits=Circuits.replace(circuits,part,cr-1);return true;}
                if(box(x,y,317,114,23,14)&&monarch()&&cr<Circuits.cap(part)&&workerBudget()>=Cultivation.CIRCUIT_COST){circuits=Circuits.replace(circuits,part,cr+1);return true;}
            }else{
                int[] a=Circuits.PHYSICAL[part];
                for(int k=0;k<a.length;k++){
                    int n=a[k],r=Body.rank(body,n),cy=137+30*k;
                    if(box(x,y,283,cy,17,15)&&r>Body.rank(baseBody,n)){body=Circuits.replace(body,n,r-1);return true;}
                    if(box(x,y,322,cy,17,15)&&r<10&&points()>0){body=Circuits.replace(body,n,r+1);return true;}
                }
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
