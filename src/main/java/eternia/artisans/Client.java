package eternia.artisans;

import net.minecraft.client.Minecraft;

import net.minecraft.resources.Identifier;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.network.PacketDistributor;
import static eternia.artisans.Rules.*;
import static eternia.artisans.Focus.*;

final class Client extends Screen {
    Signal state;
    boolean waiting;
    long start,closeAt;
    int page,frame=-1;
    record Tap(int step,int x,int y){}
    private final java.util.ArrayDeque<Tap> pending=new java.util.ArrayDeque<>();
    private int visibleStep;
    private boolean pendingMiss;
    private void sendTap(Tap tap){
        waiting=true;
        net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new Signal(4,state.token(),0,0,0,0,tap.x(),tap.y()));
    }
    long down=-1,previewAt,previewEnd,replayAt;
    boolean showing(){return System.nanoTime()<previewEnd;}
    void preview(Signal s){
        previewAt=System.nanoTime()+300000000L;
        previewEnd=previewAt+(long)Technique.flashes(s.tier(),s.step(),s.y())*flash(s.tier())*1000000L;
        replayAt=Long.MAX_VALUE;
        if((s.details()&8)!=0){
            replayAt=previewEnd+550000000L;
            previewEnd=replayAt+(previewEnd-previewAt);
        }
    }
    static final int INK=0xff55281e, RUST=0xff9b4c33, PAPER=0xffffefcf, GOLD=0xffffc458;
    Client(Signal s){super(Component.literal("Eternia Guidebook"));update(s);}
    static void receive(Signal s){
        Minecraft mc=Minecraft.getInstance();
        // The command opens the step-by-step guide in the Codex; the book opens itself.
        if(s.mode()==3&&s.token()==1)eternia.codex.Codex.open(eternia.codex.Codex.GUIDE);
        else if(s.mode()==0){
            if(mc.gui.screen() instanceof Client c)c.closeAt=System.nanoTime()+60000000;
        }else if(mc.gui.screen() instanceof Client c)c.update(s);
        else mc.gui.setScreen(new Client(s));
    }
    private int[][] points;
    private final int[] owner=new int[240];
    private int effectX,effectY;
    private boolean struck,missed,precise;
    private String result="";
    private long strikeAt,lootAt;
    private int lootX,lootY;
    private Pockets.Find find=Pockets.EMPTY;
    private boolean cursorHidden;
    private void cursor(boolean hide){
        if (hide == cursorHidden) return;
        if (hide) cursorHidden = org.lwjgl.sdl.SDLMouse.SDL_HideCursor();
        else { org.lwjgl.sdl.SDLMouse.SDL_ShowCursor(); cursorHidden=false; }
    }
    @Override public void removed(){cursor(false);super.removed();}
    private void pick(GuiGraphicsExtractor g,int mx,int my){
        double phase=Math.min(1,(System.nanoTime()-strikeAt)/190000000.0);
        
        int aimed=showing()||visibleStep>=end(state.tier(),state.step())?-1:pickIndex(cursorUnit(mx,width/2),cursorUnit(my,height/2),points,state.tier(),visibleStep,state.y());
        g.pose().pushMatrix();g.pose().translate((float)(mx+.5f),(float)(my+.5f));
        g.pose().rotate((float)Math.toRadians((float)(32*Math.sin(phase*Math.PI))));
        
        g.pose().translate((float)(-.5f),(float)(-.5f));
        eternia.port.PortGui.blit(g,texture("gui/pick_cursor"),0,-12,0f,0f,24,24,24,24);
        
        g.pose().popMatrix();
        g.pose().pushMatrix();g.pose().translate((float)(mx),(float)(my));
        g.fill(-1,-1,2,2,0xff20121a);
        g.fill(0,0,1,1,aimed>=0?0xff89ffea:0xffffefd5);
        if(aimed>=0){
            g.fill(-3,0,-1,1,0xff89ffea);g.fill(0,2,1,4,0xff89ffea);
        }
        g.pose().popMatrix();
    }
    static int cursorUnit(double coordinate,int middle){
        return (int)((Math.floor(coordinate)-middle)*UNIT+UNIT/2);
    }
    void update(Signal s){
        down=-1;frame=-1;
        if(s.mode()==1&&s.misses()<FAILS&&(state==null||state.mode()!=1||s.step()%group(s.tier())==0||s.misses()>state.misses()))preview(s);
        if(s.mode()!=1||s.misses()>=FAILS)previewEnd=0;
        struck=false;missed=false;precise=false;result="";
        if(s.mode()==1&&state!=null&&(s.details()&7)>(state.details()&7))result="Bonus crystal shattered";
        if(s.mode()==2&&state!=null&&state.mode()==2){
            int gain=s.score()-state.score();
            result=s.misses()>state.misses()?"-20%":gain==10000?"Perfect":"-"+(10000-gain)/100+"%";
        }
        if(s.mode()==1||s.mode()==5){
            if(points==null||state==null||state.x()!=s.x()||state.tier()!=s.tier()){
                points=field(s.x());
                for(int k=0;k<240;k++){
                    int px=k%20*12-114,py=k/20*12-66;
                    double best=Double.MAX_VALUE;
                    for(int i=0;i<NODES[s.tier()];i++){
                        double distance=Math.hypot(px-points[i][0],py-points[i][1]);
                        if(distance<best){owner[k]=i;best=distance;}
                    }
                }
            }else if(state.mode()==1){
                struck=s.step()>state.step();
                missed=s.misses()>state.misses();precise=s.score()>state.score();
                effectX=points[state.step()][0];effectY=points[state.step()][1];
            }
        }
        if((s.mode()==1||s.mode()==5)&&(s.details()>>>4)>0){
            find=Pockets.Find.decode(s.details()>>>4);
            lootAt=System.nanoTime();lootX=effectX;lootY=effectY;
            if(s.mode()==1&&showing()){
                previewAt+=350000000L;previewEnd+=350000000L;if(replayAt!=Long.MAX_VALUE)replayAt+=350000000L;
            }
        }
        boolean sameBatch=s.mode()==1&&state!=null&&state.mode()==1&&s.x()==state.x()&&s.y()==state.y()
            &&s.tier()==state.tier()&&s.misses()==state.misses()&&s.step()<end(state.tier(),state.step())
            &&s.step()==Technique.next(state.tier(),state.step(),state.y());
        if(!sameBatch||pending.isEmpty()||pending.peekFirst().step()!=s.step()){
            pending.clear();visibleStep=s.step();pendingMiss=false;
        }
        state=s;start=System.nanoTime();waiting=s.mode()==5;
        closeAt=waiting?start+1550000000L:0;
        if(!pending.isEmpty())sendTap(pending.removeFirst());
    }
    public boolean isPauseScreen(){return false;}
    public void tick(){if(closeAt>0&&System.nanoTime()>closeAt)onClose();}
    public void onClose(){
        if(state.mode()!=3&&state.mode()!=12&&!waiting)net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new Signal(-1,state.token(),0,0,0,0,0,0));
        super.onClose();
    }
    long elapsed(){return (System.nanoTime()-start)/1000000;}
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event,boolean doubleClick){double x=event.x(),y=event.y();int button=eternia.port.PortGui.legacyButton(event.button());
        if((waiting&&state.mode()!=1)||button!=(state.mode()==11?state.details():0))return false;
        if(state.mode()==1){
            int tier=state.tier(),adv=state.y();
            if(showing()||pendingMiss||visibleStep>=end(tier,state.step()))return true;
            int px=cursorUnit(x,width/2),py=cursorUnit(y,height/2);
            int pick=pickIndex(px,py,points,tier,visibleStep,adv);
            if((Math.abs(px)>120*UNIT||Math.abs(py)>72*UNIT)&&pick<0)return true;
            strikeAt=System.nanoTime();
            Tap tap=new Tap(visibleStep,px,py);
            if(pick==visibleStep)visibleStep=Technique.next(tier,visibleStep,adv);
            else pendingMiss=true;
            if(waiting)pending.addLast(tap);else sendTap(tap);
            return true;
        }
        if(state.mode()==12){onClose();return true;}
        if(state.mode()==10){
            int dx=(int)x-width/2,dy=(int)y-height/2;
            if(Math.abs(dx)<=54&&dy>=22&&dy<=61&&state.x()>0){
                waiting=true;send(10,1);
            }
            return true;
        }
        if(state.mode()==11){
            if(down<0){frame=0;down=System.nanoTime();send(13,button);}
            return true;
        }
        if(state.mode()==3){page=Math.clamp(page+(x>width/2?1:-1),0,15);return true;}
        if(state.mode()==2){
            if(frame<0)return true;
            int value=Technique.strike(state.tier(),state.y(),frame,(state.details()&1)!=0,(state.details()&2)!=0);
            result=value==10000?"Perfect":"-"+(10000-value)/100+"%";
        }
        waiting=true;
        net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new Signal(4,state.token(),0,0,0,0,frame,0));
        return true;
    }
    void send(int mode,int value){
        net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new Signal(mode,state.token(),0,0,0,0,value,0));
    }
    @Override public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event){double x=event.x(),y=event.y();int button=eternia.port.PortGui.legacyButton(event.button());
        if(state.mode()==11&&button==state.details()&&down>=0&&!waiting){
            waiting=true;send(14,frame);return true;
        }
        return super.mouseReleased(event);
    }
    void text(GuiGraphicsExtractor g,int x,int y,String s,int c){
        g.text(font,s,x-font.width(s)/2,y,c,state.mode()>=10);
    }
    void icon(GuiGraphicsExtractor g,Item item,int x,int y,float size){
        g.pose().pushMatrix();g.pose().translate((float)(x-size*8),(float)(y-size*8));g.pose().scale((float)(size),(float)(size));
        g.item(new ItemStack(item),0,0);g.pose().popMatrix();
    }
    void dot(GuiGraphicsExtractor g,int x,int y,int r,int color){
        for(int i=-r;i<=r;i++){
            int w=(int)Math.sqrt(r*r-i*i);
            g.fill(x-w,y+i,x+w+1,y+i+1,color);
        }
    }
    static void rotate(GuiGraphicsExtractor g,Identifier image,int r,double degrees){
        g.pose().pushMatrix();
        g.pose().rotate((float)Math.toRadians((float)degrees));
        eternia.port.PortGui.blit(g,image,-r,-r,r*2,r*2,0f,0f,512,512,512,512);
        g.pose().popMatrix();
    }
    void ring(GuiGraphicsExtractor g,int x,int y,int r,int tier,int seed,long time){
        
        
        g.pose().pushMatrix();g.pose().translate((float)(x),(float)(y));
        rotate(g,texture((state.mode()==2&&(state.details()&2)!=0?"gui/lens_":"gui/dial_")+tier),r,target(seed));
        rotate(g,texture("gui/needle"),r,angle(tier,seed,time));
        g.pose().popMatrix();
        
    }
    void paper(GuiGraphicsExtractor g,int x,int y){
        g.fill(x-75,y-93,x+75,y+93,0xff73351f);
        g.fill(x-72,y-90,x+72,y+90,PAPER);
        g.outline(x-68,y-86,136,172,0xffcb9d76);
        for(int dx:new int[]{-64,64})for(int dy:new int[]{-82,82})dot(g,x+dx,y+dy,2,RUST);
    }
    void recipe(GuiGraphicsExtractor g,int x,int y,String pattern,int tier){
        for(int i=0;i<9;i++){
            int cx=x+16*(i%3-1),cy=y+16*(i/3-1);
            g.fill(cx-7,cy-7,cx+8,cy+8,0xffe7cfa9);
            char c=pattern.charAt(i);
            if(c=='*'){sprite(g,"gem",tier*9+9,cx,cy,15);continue;}
            Item item=switch(c){
                case 'D'->Workshop.DUST.get(); case 'W'->Items.GRINDSTONE;
                case 'B'->Items.POLISHED_BLACKSTONE;case 'O'->Items.OBSIDIAN;
                case 'C'->Items.COPPER_INGOT;case 'I'->Items.IRON_INGOT;
                case 'G'->Items.GOLD_INGOT;default->null;};
            if(item!=null)icon(g,item,cx,cy,.85f);
        }
    }
    /** The first ten pages, in few and easy words. The whole walkthrough is in the Codex (eternia.guide.Quest). */
    static final String[] START_HEADINGS={
        "Start here","Your skills","Your 3 bars","Get stronger",
        "Satchels","Magic on gear","Dungeons","Quests","Make your own gear","Dap your friends"
    };
    static final String[][] START_LINES={
        {"\u00a7lThe big guide is in","\u00a7lyour Codex.","","Press J, click","\u00a7lLibrary\u00a7r and \u00a7lGuide\u00a7r.","","It tells you what to do","step by step, for the","whole game."},
        {"Look at the boxes near","your items. Each box","shows a \u00a7lkey\u00a7r and a skill.","","Your power is on \u00a7lR\u00a7r.","","Move skills in","\u00a7lCodex > Skills\u00a7r."},
        {"\u00a7lOrange: Stamina\u00a7r","Run and fight.","","\u00a7lPurple: Mana\u00a7r","Use magic.","","\u00a7lTeal: Tao\u00a7r","Your soul's energy.","Eat to fill it."},
        {"\u00a7lFight and mine\u00a7r for","body points.","\u00a7lUse magic\u00a7r for","magic points.","","50 points = 1 rank.","Spend ranks in","\u00a7lCodex > Character\u00a7r.","You can't undo it."},
        {"A bag full of loot!","Hold it, right-click.","","Get them from","\u00a7lmonsters\u00a7r, from \u00a7lquests\u00a7r","and","\u00a7l1 free every day\u00a7r."},
        {"Put your item and ink","in an enchanting table.","Pick a line, then","trace the pattern.","","\u00a7lBetter ink writes","\u00a7lstronger enchants.","Ink sac + glass bottle,","then crystal dust."},
        {"\u00a7lHold right-click\u00a7r with","a dungeon key to","see what is inside.","","\u00a7lRight-click again\u00a7r to","open the portal.","","Beat the guardian,","then \u00a7lget out fast\u00a7r!","Dead? Press \u00a7lO\u00a7r."},
        {"Make a \u00a7lBounty Board\u00a7r:","5 planks, 1 paper,","2 sticks.","","\u00a7lAccept\u00a7r a quest, do it,","press \u00a7lClaim\u00a7r.","","Your first one earns you","a \u00a7lraven\u00a7r. It brings quests","and rewards to you!"},
        {"\u00a7lEmpty hand, sneak,","\u00a7lright-click\u00a7r a","smithing table.","","You need 5 ingots,","1 oak plank or leather,","and 1 coal.","","Esc saves your work."},
        {"\u00a7lSneak + right-click\u00a7r a","player with an empty","hand. They do it back.","Or type /dap <player>.","","A good dap fills","your \u00a7lstamina\u00a7r."}
    };
    void manual(GuiGraphicsExtractor g,int x,int y){
        float scale=(float)Math.min(1,Math.min((width-8.0)/298,(height-8.0)/186));
        var pose=g.pose();pose.pushMatrix();pose.translate(x,y);pose.scale(scale,scale);
        if(page<5)starterPages(g);else artisanPages(g,0,0);
        pose.popMatrix();
    }
    void starterPages(GuiGraphicsExtractor g){
        for(int side=0;side<2;side++){
            int cx=side==0?-74:74,i=page*2+side;
            paper(g,cx,0);
            text(g,cx,-80,"ETERNIA  /  "+(i+1),RUST);
            text(g,cx,-64,START_HEADINGS[i],INK);
            g.fill(cx-51,-52,cx+51,-51,0xffc19974);
            for(int j=0;j<START_LINES[i].length;j++)
                text(g,cx,-42+j*12,START_LINES[i][j],INK);
            text(g,cx,74,side==0?(page==0?"Guidebook":"<  Back"):"Next  >",RUST);
        }
    }
    void artisanPages(GuiGraphicsExtractor g,int x,int y){
        String[] headings={"Prospecting","Cutting","Rarity","Craftsmanship","Absorption","Field notes","Promotion","Trade","Meditation","Drain limit","Crystal pockets","Mineral finds","Diamond dust","Obsidian wheel","Yield loss","Master lapidary","Recutting","Crystal dust","Miner's helmet","Lapidary glasses","Pickaxe tiers","Deep strikes"};
        String[][] lines={
            {"Use a pickaxe on","a glowing deposit.","Watch the cracks.","Repeat the flashes","in order. Five misses","shatter all gems."},
            {"Use an uncut gem","on a grindstone.","Click as the needle","crosses the target.","Gold is perfect.","Five misses shatter it."},
            {"Common       100–1k","Uncommon     1–5k","Rare             5–10k","Epic            10–50k","Legendary  50–250k","Mythic      250k–1M","Transcendent 1–10M"},
            {"Each cut counts.","SSS keeps 100%.","Two red strikes","leave at most 60%.","At zero yield the","crystal shatters."},
            {"Hold a finished gem.","Right-click in air.","Choose permanent","Tao growth.","Only the displayed","draw is at risk."},
            {"Pick up where you","left off after closing.","Mistakes persist.","Mine dormant rock","to remove it or let","it regrow in 4–12 h."},
            {"No misses and 80%","centres promote","Common to Legendary","veins by one tier.","Mythic needs only","a miss-free run."},
            {"Sell uncut gems","or risk a cut.","Each miss reduces","the final yield.","Check for cracks","before buying."},
            {"Hold left to inhale.","Hold right to exhale.","Release each when","the ripples meet.","Six paired breaths","shape the draw."},
            {"Share 25% of base","Tao as a draw limit","every 30 minutes.","Poor timing wastes","energy. The gem","keeps the rest."},
            {"A vein holds 2 to 4","uncut crystals.","Only the main gem","can be promoted.","Other rarities roll","independently."},
            {"Each sequence can","uncover minerals.","Keep any you find.","Miss 3 breaks one","extra gem. Miss 5","breaks all gems."},
            {"Combine a diamond","with flint to make","two diamond dust.","Perfect cuts also","earn dust once","per rarity."},
            {"Use 3 dust, a normal","grindstone, obsidian","and polished","blackstone. Mine","with diamond.","15% slower needle."},
            {"Gold is flawless.","Green costs 2%.","Yellow costs 5%.","Orange costs 10%.","Red costs 20%.","Losses add up."},
            {"Cut every rarity","at 100% to earn","a Nether Star.","Each tier counts","once. Either wheel","can do it."},
            {"Place two unused","cuts of one rarity","in separate slots.","The new rough holds","their average","original potential."},
            {"Every grind leaves","dust of its rarity.","Perfect cuts give 1.","Poor cuts give more.","A shatter gives 10.","Use it for gear."},
            {"Hold in your","off hand.","The helmet replays","each sequence","once. Watch both,","then strike."},
            {"Hold in off hand.","The needle turns","25% slower. All","target bands grow","40% wider. Works","on either wheel."},
            {"Common: any pick","Uncommon: stone","Rare: iron","Epic: diamond","Legendary: diamond","Mythic: netherite"},
            {"Better picks clear","more rock per hit.","Watch the shorter","sequence. Each","stage still has a","mineral roll."}
        };
        for(int side=0;side<2;side++){
            int cx=x+(side==0?-74:74),i=(page-5)*2+side;
            paper(g,cx,y);
            text(g,cx,y-80,"ETERNIA  /  "+(i+11),RUST);
            text(g,cx,y-64,headings[i],INK);
            g.fill(cx-51,y-52,cx+51,y-51,0xffc19974);
            int cy=y-24;
            switch(i){
                case 0,5 -> {
                    icon(g,Artisans.BLOCK.get(),cx,cy,3);
                    if(i==0){for(int j=0;j<3;j++)crack(g,cx-28+j*28,cy,6,j,elapsed()/600%3==j);}
                }
                case 1 -> {ring(g,cx,cy,24,0,11,elapsed());sprite(g,"uncut",1,cx,cy,16);}
                case 2 -> {for(int k=0;k<3;k++)sprite(g,"uncut",3+2*k,cx-38+38*k,cy,36);}
                case 3 -> {for(int k=0;k<3;k++)sprite(g,"gem",46+4*k,cx-38+38*k,cy,36);}
                case 10 -> {for(int u=0;u<3;u++)sprite(g,"uncut",1+2*u,cx+36*u-36,cy,36);}
                case 11 -> {icon(g,Items.LAPIS_LAZULI,cx-37,cy,1.9f);icon(g,Items.DIAMOND,cx,cy,2);icon(g,Items.QUARTZ,cx+37,cy,1.9f);}
                case 12 -> icon(g,Workshop.DUST.get(),cx,cy,2);
                case 13 -> recipe(g,cx,cy," D DWDOBO",0);
                case 14 -> ring(g,cx,cy,24,2,11,elapsed());
                case 15 -> icon(g,Items.NETHER_STAR,cx,cy,2);
                case 16 -> {sprite(g,"gem",19,cx-32,cy,30);sprite(g,"gem",22,cx,cy,30);sprite(g,"uncut",3,cx+32,cy,30);}
                case 17 -> {for(int j=0;j<3;j++)icon(g,Lapidary.POWDER.get(j*2+1).get(),cx+(j-1)*34,cy,2);}
                case 18 -> icon(g,Lapidary.HELM.get(),cx,cy,2);
                case 19 -> icon(g,Lapidary.LENS.get(),cx,cy,2);
                case 20 -> icon(g,Items.DIAMOND_PICKAXE,cx,cy,2);
                case 21 -> icon(g,Items.NETHERITE_PICKAXE,cx,cy,2);
                default -> sprite(g,"gem",45,cx,cy,40);
            }
            for(int k=0;k<lines[i].length;k++)text(g,cx,y+3+k*10,lines[i][k],INK);
            text(g,cx,y+74,side==0?"<  Back":(page==15?"End":"Next  >"),RUST);
        }
    }
    public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float partial){
        int x=width/2,y=height/2;
        g.fill(0,0,width,height,0x99090915);
        cursor((state.mode()==1||state.mode()==11)&&minecraft.isWindowActive());
        if(state.mode()>=10){meditate(g,x,y,mx,my);return;}
        if(state.mode()==3){manual(g,x,y);return;}
        int t=state.tier();
        if(state.mode()==1||state.mode()==5){excavation(g,x,y);if(cursorHidden)pick(g,mx,my);return;}
        boolean fine=(state.details()&1)!=0,lens=(state.details()&2)!=0;
        int seed=state.y();
        if(!waiting)frame=(int)Math.min(300001,elapsed());
        long time=Pockets.cutTime(frame,fine,lens);
        g.fill(0,0,width,height,0x590c0917);
        text(g,x,y-112,(lens?"Lens  /  ":"")+(fine?"Obsidian  /  ":"")+NAME[t]+"   •   Facet "+(state.step()+1)+" / "+CUTS[t],COLOR[t]|0xff000000);
        ring(g,x,y-12,83,t,seed,time);
        sprite(g,"uncut",t+1,x,y-10,57);
        if((waiting||time<520)&&!result.isEmpty())text(g,x,y+17,result,result.equals("-20%")?0xffff7863:GOLD);
        for(int n=0;n<FAILS;n++){
            int px=x+(n-2)*13;
            dot(g,px,y+89,4,0xff281828);
            dot(g,px,y+89,3,n<state.misses()?0xfffd524d:0xffecc884);
            if(n<state.misses())g.fill(px-1,y+86,px+1,y+92,0xff542336);
        }
        int remaining=cutYield(state.step(),state.misses(),state.score());
        text(g,x,y+100,"Yield "+remaining/100.0+"%    •    "+state.misses()+"/5 cracks",remaining<=2000?0xffff9075:PAPER);
        text(g,x,y+72,"Gold 0   Green -2   Yellow -5   Orange -10   Red -20",0xffffe2b5);
    }
    static Identifier texture(String name){
        return Identifier.fromNamespaceAndPath(Artisans.ID,"textures/"+name+".png");
    }
    static final Identifier BED=texture("gui/bed"),CRUST=texture("gui/crust");
    static void sprite(GuiGraphicsExtractor g,String kind,int id,int x,int y,int size){
        
        
        eternia.port.PortGui.blit(g,texture("item/cuts/"+kind+"_"+id),x-size/2,y-size/2,size,size,0f,0f,32,32,32,32);
        
    }
    void crack(GuiGraphicsExtractor g,int x,int y,int radius,int seed,boolean lit){
        int r=radius+2;
        
        g.pose().pushMatrix();g.pose().translate((float)(x),(float)(y));
        
        eternia.port.PortGui.blit(g,texture("gui/fissure_"+Math.floorMod(seed,6)+"_"+(lit?1:0)),
                -r,-r,2*r,2*r,0f,0f,32,32,32,32);
        g.pose().popMatrix();
    }
    static final int TAO=0xff6ddefa;
    String fmt(int n){return String.format(java.util.Locale.ROOT,"%,d",n);}
    void halo(GuiGraphicsExtractor g,int x,int y,double radius,int color){
        g.pose().pushMatrix();g.pose().translate((float)(x),(float)(y));
        float size=(float)(radius/64);
        g.pose().scale((float)(size),(float)(size));
        
        
        eternia.port.PortGui.blitTint(g,texture("gui/halo"),-64,-64,0f,0f,128,128,128,128,color|0xff000000);
        g.pose().popMatrix();
    }
    void meditate(GuiGraphicsExtractor g,int x,int y,int mx,int my){
        int color=TAO;
        String name="Tao";
        double now=System.nanoTime()/1e9;
        int bob=(int)Math.round(2*Math.sin(now*1.7));
        for(int n=0;n<32;n++){
            double a=n*2.4+now*.12;
            double distance=64+15*Math.sin(n*7+now*.5);
            int px=x+(int)(Math.cos(a)*distance*1.46),py=y+(int)(Math.sin(a)*distance);
            int alpha=85+(int)(70*Math.cos(now*1.8+n));
            g.fill(px,py,px+1,py+1,(alpha<<24)|0xffdfa5);
        }
        int gem=state.mode()==12?state.token():1+state.tier()*9+8;
        ItemStack held=minecraft.player.getMainHandItem();
        var model=held.get(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA);
        if(held.is(Artisans.GEM.get())&&model!=null&&java.util.Objects.requireNonNullElse(model.getFloat(0),0f).intValue()>0&&java.util.Objects.requireNonNullElse(model.getFloat(0),0f).intValue()<=63)gem=java.util.Objects.requireNonNullElse(model.getFloat(0),0f).intValue();
        if(state.mode()==10){
            text(g,x,y-93,"Draw Tao from the crystal",PAPER);
            halo(g,x,y-53,32,0xff9acbee);sprite(g,"gem",gem,x,y-53+bob,43);
            text(g,x,y-15,"Stored  "+fmt(state.misses())+" energy",PAPER);
            text(g,x,y,"Available draw  "+fmt(state.score()),GOLD);
            {
                int cx=x,draw=state.x(),tint=TAO;
                boolean hover=Math.abs(mx-cx)<=53&&my>=y+22&&my<=y+61;
                halo(g,cx,y+41,hover&&draw>0?31:27,draw==0?0xff756869:tint);
                text(g,cx,y+29,"Absorb",hover?PAPER:tint);
                text(g,cx,y+45,draw>0?fmt(draw):"Capped",PAPER);
            }
            text(g,x,y+72,"10 energy per Tao at perfect timing",PAPER);
            text(g,x,y+87,state.step()>0?"Resume breath "+(state.step()+1)+" / 6":"Select Absorb to begin",0xffd4abb1);
        }else if(state.mode()==11){
            boolean out=state.details()==1;
            if(down>=0&&!waiting)frame=(int)Math.min(300001,(System.nanoTime()-down)/1000000);
            double ms=down<0?0:frame;
            double f=ms/duration(state.x());
            double radius=out?Math.max(13,63-38*f):Math.min(70,25+38*f);
            int cy=y-4;
            text(g,x,y-100,out?"Breathe out":"Breathe in",PAPER);
            text(g,x,y-84,name+"   ·   "+(state.step()+1)+" of 6",color);
            halo(g,x,cy,out?25:63,0xffffd78a);
            halo(g,x,cy,radius,Math.abs(ms-duration(state.x()))<=18?0xfffff6d1:color);
            for(int k=0;k<12;k++){
                double a=k*Math.PI/6+now*.15,dist=radius*.89;
                int px=x+(int)Math.round(dist*Math.cos(a)),py=cy+(int)Math.round(dist*Math.sin(a));
                dot(g,px,py,1,0xfffcf3ca);
            }
            sprite(g,"gem",gem,x,cy+bob,(int)(20+radius*.23));
            text(g,x,y+75,waiting?"":down<0?(out?"Hold right to exhale":"Hold left to inhale"):"Release as the ripples meet",PAPER);
        }else{
            text(g,x,y-88,rank(state.score())+" meditation",GOLD);
            halo(g,x,y-37,39,color);sprite(g,"gem",gem,x,y-37,48);
            text(g,x,y+10,"+"+fmt(state.step())+" permanent "+name,color);
            text(g,x,y+29,String.format(java.util.Locale.ROOT,"%.2f%% absorbed",state.score()/100.0),PAPER);
            text(g,x,y+46,fmt(state.x())+" energy drawn",0xffe0a095);
            text(g,x,y+61,state.y()==0?"Crystal depleted":fmt(state.y())+" energy left",PAPER);
            text(g,x,y+85,"Click to close",GOLD);
        }
    }
    void excavation(GuiGraphicsExtractor g,int x,int y){
        int tier=state.tier(),step=state.step(),count=NODES[tier];
        boolean complete=state.mode()==5;
        g.fill(x-130,y-111,x+130,y+111,0xff231927);
        g.outline(x-128,y-109,256,218,0xffc98b54);
        g.outline(x-122,y-74,244,148,0xff754735);
        text(g,x-60,y-97,NAME[tier],COLOR[tier]|0xff000000);
        text(g,x+61,y-97,"Misses  "+state.misses()+" / 5",state.misses()>0?0xffffb995:PAPER);
        g.fill(x-120,y-83,x+120,y-80,0xff52353b);
        g.fill(x-120,y-83,x-120+240*step/count,y-80,GOLD);
        
        eternia.port.PortGui.blit(g,BED,x-120,y-72,0f,0f,240,144,240,144);
        int[] gems=Pockets.tiers(state.x(),tier);
        int alive=gems.length-(state.details()&7);
        int size=gems.length==2?94:gems.length==3?76:67;
        for(int i=0;i<gems.length;i++){
            int px=x+(2*i+1-gems.length)*112/gems.length;
            int py=y+(i%2==0?-1:1)*(gems.length==2?9:24);
            if(i<alive)sprite(g,"uncut",(complete&&i==0?state.y():gems[i])+1,px,py,size);

        }
        // Merge adjacent covered tiles on each row, exposing only excavated regions.
        for(int row=0;row<12;row++){
            int first=-1;
            for(int col=0;col<=20;col++){
                boolean covered=col<20 && owner[row*20+col]>=visibleStep;
                if(covered && first<0)first=col;
                if(!covered && first>=0){
                    eternia.port.PortGui.blit(g,CRUST,x-120+first*12,y-72+row*12,(float)first*12,(float)row*12,(col-first)*12,12,240,144);
                    first=-1;
                }
            }
        }
        long age=elapsed();
        if(struck&&age<450){
            double f=age/450.0;
            for(int i=0;i<16;i++){
                int dx=x+effectX+(int)(Math.cos(i*2.4)*f*28),dy=y+effectY+(int)(Math.sin(i*2.4)*f*20-44*f*(1-f)+f*f*10);
                int w=f>.65?1:2+i%3;
                g.fill(dx,dy,dx+w,dy+w,i%3==0?COLOR[tier]|0xff000000:i%2==0?0xffeca459:0xff864339);
                if(precise&&i%3==0)dot(g,dx,dy-3,1,0xffbfff58);
            }
        }
        if(complete&&age<1200){
            double f=age/1200.0;
            for(int i=0;i<18;i++){
                double a=i*2.4+f*2,r=13+Math.sin(Math.PI*f)*(36+i%5*5);
                int px=x+(int)(Math.cos(a)*r),py=y+(int)(Math.sin(a)*r*.78-18*f);
                dot(g,px,py,2,0xff36864a);dot(g,px,py,1,i%2==0?0xffdcff70:0xff80ff50);
            }
        }
        if(missed&&age<240)g.outline(x-121,y-73,242,146,0xffff5342);
        if(!complete){
            int through=end(tier,step);
            long now=System.nanoTime();
            long ms=(now-(now>=replayAt?replayAt:previewAt))/1000000;
            int pulse=ms<0?-1:(int)(ms/flash(tier)),index=0;
            for(int i=visibleStep;i<through;i=Technique.next(tier,i,state.y()),index++){
                boolean lit=(showing()&&index==pulse&&ms%flash(tier)<flash(tier)*.76);
                crack(g,x+points[i][0],y+points[i][1],(int)Math.round(radius(tier)),points[i][0]*17+points[i][1],lit);
            }
        }
        String message=showing()?(System.nanoTime()>=replayAt?"Helmet replay":"Watch the flashes"):"Repeat the order";
        if(!complete&&state.misses()==0)message+=tier==5?"   •   Flawless so far":"   •   "+state.score()+"/"+goal(tier)+" centres";
        if(!complete&&!showing()&&state.misses()==4)message="Last chance • repeat the order";
        if(!complete&&age<1100&&!result.isEmpty())message=result;
        if(!complete&&visibleStep>=end(tier,step))message="Clearing rock…";
        if(complete)message=alive+" recovered"+(state.y()>tier?"   •   "+NAME[tier]+" → "+NAME[state.y()]:"");
        text(g,x,y+79,message,complete||precise?GOLD:PAPER);
        int parts=Pockets.stages(tier),current=Pockets.stage(tier,step);
        long lootAge=(System.nanoTime()-lootAt)/1000000;
        if(find.count()>0&&lootAge<1500){
            Item material=Artisans.material(find.mineral());
            if(lootAge<590){
                double f=lootAge/590.0;
                int px=x+(int)(lootX*(1-f)),py=y+(int)(lootY*(1-f)+94*f-Math.sin(Math.PI*f)*18);
                icon(g,material,px,py,1.10f);
            }
            String label="+"+find.count()+" "+new ItemStack(material).getHoverName().getString();
            text(g,x+7,y+93,label,0xffb7f3d1);
            icon(g,material,x-font.width(label)/2-5,y+97,.8f);
        }else{
            text(g,x,y+93,"Stage "+current+"/"+parts+"   •   "+alive+(alive==1?" gem":" gems")+(!complete&&state.y()>0?"   •   "+(Technique.next(tier,step,state.y())-step)+" chips":""),0xffefb36e);
        }
    }
}
