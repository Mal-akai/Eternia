package eternia.artisans;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.network.PacketDistributor;

final class RuneScreen extends Screen {
    static int tao,max,ambient,flags,stamina,staminaMax,mana,manaMax,freeRanks,workers,fieldMagika,bodyPoints,bodyGain,magikaGain;
    static void install(){net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(RuneScreen::bar);}
    static void receive(Signal s){
        if(s.mode()==32){tao=s.tier();max=s.step();ambient=s.misses();}
        else if(s.mode()==43){flags=s.token();stamina=s.tier();staminaMax=s.step();mana=s.misses();manaMax=s.score();freeRanks=s.x();workers=s.y();fieldMagika=s.details();}
        else if(s.mode()==44){bodyPoints=s.token();bodyGain=s.tier();magikaGain=s.step();}
        else Minecraft.getInstance().gui.setScreen(new RuneScreen(s));
    }
    // Draw above the playfield instead of squeezing labels between the hotbar and hearts.
    // Tao, personal mana and stamina are separate reserves; no changes to their server balances.
    static void bar(RenderGuiLayerEvent.Pre e){
        var mc=Minecraft.getInstance();
        if(e.getName().equals(VanillaGuiLayers.EXPERIENCE_LEVEL)){
            if(max>0&&mc.player!=null&&!mc.player.isSpectator())e.setCanceled(true);
            return;
        }
        if(!e.getName().equals(VanillaGuiLayers.CONTEXTUAL_INFO_BAR))return;
        if(max<=0||mc.player==null||mc.gui.hud.isHidden()||mc.player.isSpectator())return;
        // Leave the mounted jump meter available while charging.
        if(mc.player.getJumpRidingScale()<=0)e.setCanceled(true);
        var g=e.getGuiGraphics();
        int x=8,y=8,w=Math.min(152,g.guiWidth()-16);
        if(w<106)return;
        int row=23;
        g.fill(x-1,y-1,x+w+1,y+3*row+1,0xff56442e);
        g.fill(x,y,x+w,y+3*row,0xe80a1119);
        g.fill(x+1,y+1,x+w-1,y+2,0xffbe9b62);
        meter(g,mc,x+5,y+4,w-10,tao,max,tao>max?0xffe46579:0xff76e0ce,tao>max?"Tao !":"Tao",false,0);
        meter(g,mc,x+5,y+4+row,w-10,mana,manaMax,0xffa597ff,"Mana",(flags&1)==0,1);
        meter(g,mc,x+5,y+4+row*2,w-10,stamina,staminaMax,0xffe7b76c,"Stamina",false,2);
    }
    static void meter(GuiGraphicsExtractor g,Minecraft mc,int x,int y,int w,int n,int cap,int color,String label,boolean dormant,int kind){
        int muted=0xff93a1ae;
        int glyph=dormant?muted:color;
        // Each reserve has a distinctive shape, not just a colour.
        int cx=x+4,cy=y+4;
        if(kind==0){
            g.fill(cx-1,cy-3,cx+2,cy+4,glyph);
            g.fill(cx-3,cy-1,cx+4,cy+2,glyph);
        }else if(kind==1){
            g.outline(cx-3,cy-3,7,7,glyph);
            g.fill(cx-1,cy-1,cx+2,cy+2,glyph);
        }else{
            g.fill(cx-3,cy-3,cx+2,cy,glyph);
            g.fill(cx-1,cy,cx+4,cy+3,glyph);
        }
        g.text(mc.font,label,x+12,y,dormant?muted:0xfff4e9d1,false);
        String value=dormant?"Native":n+"/"+cap;
        int vw=mc.font.width(value);
        int room=w-14-mc.font.width(label);
        float scale=Math.min(1f,Math.max(.55f,(float)room/Math.max(1,vw)));
        var pose=g.pose();pose.pushMatrix();
        pose.translate(x+w-vw*scale,y+(1-scale)*4);pose.scale(scale,scale);
        g.text(mc.font,value,0,0,dormant?muted:glyph,false);
        pose.popMatrix();
        int by=y+11;
        g.fill(x,by,x+w,by+7,0xff443d38);
        g.fill(x+1,by+1,x+w-1,by+6,0xff151f2a);
        int fill=cap<=0?0:(int)((long)(w-2)*Math.clamp(n,0,cap)/cap);
        if(fill>0){
            g.fill(x+1,by+1,x+1+fill,by+6,glyph);
            g.fill(x+1,by+4,x+1+fill,by+6,0x44000000);
            g.fill(x+1,by+1,x+1+fill,by+2,0x55ffffff);
        }
        if(dormant)for(int k=3;k<w-2;k+=5)g.fill(x+k,by+2,x+k+1,by+5,0xff2c3640);
    }
    static final int CREAM=0xfff6edd9, GOLD=0xfff6c472, SKY=0xff87ebdf, MUTED=0xffa8bcc8,ROSE=0xffffa393;
    final Signal s;
    final int[] ids=new int[18];
    final java.util.List<Glyph.P> stroke=new java.util.ArrayList<>();
    int count,index,mask;
    boolean drawing,passed;
    String hint="Hold left and trace from gold";
    RuneScreen(Signal s){
        super(Component.literal(s.mode()==33?"Tao Allocation":"Rune Writing"));this.s=s;
        if(tree()||attributes()){mask=s.tier();return;}
        if(practice()){count=18;for(int i=0;i<18;i++)ids[i]=i<11?i:i-11;return;}
        for(int i=0;i<(gear()?11:Formula.values().length);i++)if(value(i)>0)ids[count++]=i;
    }
    boolean tree(){return s.mode()==33;}
    boolean attributes(){return s.mode()==36;}
    boolean practice(){return s.mode()==35;}
    boolean gear(){return practice()?index<11:s.tier()==0;}
    int value(int i){return practice()?1:gear()?(s.step()>>>(i*3))&7:(s.step()>>>i)&1;}
    int ink(){return Formula.inkFor(value(ids[index]));}
    int glyph(){return gear()?(ids[index]==10?17:ids[index]):10+ids[index];}
    public boolean isPauseScreen(){return false;}
    static void line(GuiGraphicsExtractor g,double ax,double ay,double bx,double by,float w,int color){
        double len=Math.hypot(bx-ax,by-ay);if(len<.01)return;
        var pose=g.pose();pose.pushMatrix();
        pose.translate((float)(ax),(float)(ay));pose.rotate((float)Math.atan2(by-ay,bx-ax));
        pose.scale((float)((float)len),(float)(w*.5f));g.fill(0,-1,1,1,color);pose.popMatrix();
    }
    void circle(GuiGraphicsExtractor g,int x,int y,double r,int color){
        for(int j=0;j<64;j++){
            double a=j*Math.PI/32,b=(j+1)*Math.PI/32;
            line(g,x+Math.cos(a)*r,y+Math.sin(a)*r,x+Math.cos(b)*r,y+Math.sin(b)*r,1,color);
        }
    }
    void label(GuiGraphicsExtractor g,int x,int y,String msg,int color){g.centeredText(font,msg,x,y,color);}
    void tab(GuiGraphicsExtractor g,int x,int y,int radius,String msg,int tint,boolean hot){
        g.fill(x-radius,y-10,x+radius,y+10,hot?tint:0xff30465a);
        g.fill(x-radius+1,y-9,x+radius-1,y+9,hot?0xff213846:0xff142635);
        label(g,x,y-4,msg,tint);
    }
    void plot(GuiGraphicsExtractor g,int x,int y,java.util.List<Glyph.P> points,int color,float weight){
        for(int k=1;k<points.size();k++){
            var a=points.get(k-1);var b=points.get(k);
            line(g,x+a.x(),y+a.y(),x+b.x(),y+b.y(),weight,color);
        }
    }
    static final String[] branches={"Body","Expression","Craft"};
    static final String[][] nodes={{"Stride I","Stride II"},{"Rank II","Rank III"},{"Runes III–IV","Runes V"}};
    void allocation(GuiGraphicsExtractor g,int x,int y,int mx,int my){
        int left=Soul.budget(s.step())-Soul.used(mask)-s.misses();
        label(g,x,y-95,"T A O    /    A L L O C A T I O N",GOLD);
        label(g,x,y-77,s.step()+" maximum Tao   •   "+left+" points free",CREAM);
        for(int b=0;b<3;b++){
            int cx=x+96*(b-1);int lv=Soul.rank(mask,b);
            line(g,x,y-62,cx,y-43,1,lv>0?SKY:0xff47657a);
            line(g,cx,y-34,cx,y+27,1,lv>1?SKY:0xff47657a);
            g.fill(cx-42,y-46,cx+42,y-28,0xff101e29);
            label(g,cx,y-42,branches[b],GOLD);
            for(int k=0;k<2;k++){
                int cy=y-11+34*k;
                tab(g,cx,cy,43,nodes[b][k],lv>k?SKY:MUTED,lv>k||Math.abs(mx-cx)<43&&Math.abs(my-cy)<11);
            }
        }
        label(g,x,y+44,"Use your character menu (J).",MUTED);
        label(g,x,y+58,"Committed development is permanent.",MUTED);
        tab(g,x,y+84,79,"Apply allocation",SKY,Math.abs(mx-x)<=79&&Math.abs(my-y-84)<=10);
    }
    void body(GuiGraphicsExtractor g,int x,int y,int mx,int my){
        int free=Soul.budget(s.step())-Body.used(mask)-s.misses();
        label(g,x,y-96,"S O U L    /    A T T R I B U T E S",GOLD);
        label(g,x,y-80,free+" points available  •  "+s.step()+" maximum Tao",CREAM);
        for(int i=0;i<Body.NAMES.length;i++){
            int cy=y-57+i*20,lv=Body.rank(mask,i);
            g.fill(x-139,cy-9,x+139,cy+9,i%2==0?0xff172b39:0xff142431);
            g.text(font,Body.NAMES[i],x-133,cy-4,CREAM);
            g.text(font,Body.STEPS[i],x-17,cy-4,MUTED);
            tab(g,x+80,cy,9,"−",lv>0?SKY:MUTED,lv>0);
            label(g,x+103,cy-4,""+lv,GOLD);
            tab(g,x+126,cy,9,"+",lv<10&&free>0?SKY:MUTED,lv<10&&free>0);
        }
        tab(g,x,y+90,79,"Apply attributes",SKY,Math.abs(mx-x)<=79&&Math.abs(my-y-90)<=10);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        int x=width/2,y=height/2;
        g.fill(0,0,width,height,0x9b040910);
        g.fill(x-153,y-108,x+153,y+108,0xff977554);
        g.fill(x-152,y-107,x+152,y+107,0xff101e29);
        if(tree()){allocation(g,x,y,mx,my);return;}
        if(attributes()){body(g,x,y,mx,my);return;}
        if(count==0)return;
        int i=ids[index],cx=x-74,cy=y-8,rx=x+69;
        Formula f=gear()?null:Formula.values()[i];
        int tint=gear()?SKY:f.color;
        label(g,x,y-95,practice()?"R U N E    /    P R A C T I C E":"R U N E    /    W R I T I N G",GOLD);
        g.fill(cx-64,cy-64,cx+65,cy+65,0xff0b1521);
        circle(g,cx,cy,60,0xff375267);circle(g,cx,cy,55,0xff203541);
        line(g,cx-57,cy,cx+57,cy,1,0xff1e3141);line(g,cx,cy-57,cx,cy+57,1,0xff1e3141);
        var shape=Glyph.guide(glyph());
        plot(g,cx,cy,shape,0xff263d51,8);
        plot(g,cx,cy,shape,0xff7d97aa,1.6f);
        var start=shape.getFirst();var end=shape.getLast();
        int ax=cx+(int)start.x(),ay=cy+(int)start.y();
        int bx=cx+(int)end.x(),by=cy+(int)end.y();
        g.fill(bx-3,by-3,bx+4,by+4,0xff74bbff);
        circle(g,ax,ay,6,GOLD);
        var dir=start.along(shape.get(1),.36);
        double angle=Math.atan2(dir.y()-start.y(),dir.x()-start.x());
        for(double side:new double[]{-.58,.58})
            line(g,cx+dir.x(),cy+dir.y(),cx+dir.x()-7*Math.cos(angle+side),cy+dir.y()-7*Math.sin(angle+side),2,GOLD);
        if(!drawing&&!passed){
            double remaining=(System.nanoTime()/1e9%4)/3.5*Glyph.length(shape);
            for(int j=1;j<shape.size();j++){
                var prev=shape.get(j-1);double len=prev.dist(shape.get(j));
                if(remaining<=len){
                    var bead=prev.along(shape.get(j),remaining/len);
                    int u=cx+(int)Math.round(bead.x()),v=cy+(int)Math.round(bead.y());
                    g.fill(u-3,v-3,u+4,v+4,0x88ffc77a);g.fill(u-1,v-1,u+2,v+2,CREAM);break;
                }
                remaining-=len;
            }
        }
        plot(g,cx,cy,stroke,0x443cdec9,5);
        plot(g,cx,cy,stroke,passed?SKY:drawing?CREAM:ROSE,2);
        label(g,rx,y-64,gear()?Runes.NAMES[i]:f.title,tint);
        label(g,rx,y-47,gear()?"Equipment • Rank "+value(i):f.element+" • "+f.command,CREAM);
        label(g,rx,y-30,gear()?(i==8||i==10?"Charge • 20 Mana":"Etched into gear"):s.tier()==1?"Seal • "+f.cost+" Mana":"Grimoire page",MUTED);
        if(practice())label(g,rx,y-12,"Practice • no cost",GOLD);
        else label(g,rx,y-12,ink()+" ink / "+s.misses()+" held",ink()<=s.misses()?GOLD:ROSE);
        for(int j=-1;j<=1;j++)tab(g,rx+j*43,y+12,19,j==0?(index+1)+"/"+count:j<0?"<":">",CREAM,j!=0&&Math.abs(mx-rx-j*43)<19&&Math.abs(my-y-12)<10);
        label(g,rx,y+36,"Right-click to clear",MUTED);
        label(g,x,y+62,hint,passed?SKY:CREAM);
        boolean ready=passed&&(practice()||ink()<=s.misses());
        tab(g,x,y+86,102,practice()?(passed?"Next pattern":"Trace the pattern"):ink()>s.misses()?"More ink needed":passed?"Inscribe":"Trace the pattern",ready?SKY:MUTED,ready);
    }
    void reset(){
        stroke.clear();drawing=passed=false;hint="Hold left and trace from gold";
    }
    void add(double mx,double my){
        var p=new Glyph.P(mx-width/2+74,my-height/2+8);
        if(Math.abs(p.x())>65||Math.abs(p.y())>65||stroke.size()>=512){
            reset();hint="Stay inside the drawing area";return;
        }
        if(stroke.isEmpty()||p.dist(stroke.getLast())>=1.5)stroke.add(p);
    }
    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event,boolean doubleClick){double mx=event.x(),my=event.y();int button=event.button();
        double x=mx-width/2,y=my-height/2;
        if(attributes()){
            if(button!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT)return false;
            for(int i=0;i<Body.NAMES.length;i++){
                if(Math.abs(y+57-i*20)>9)continue;
                int lv=Body.rank(mask,i);
                int delta=Math.abs(x-80)<=9?-1:Math.abs(x-126)<=9?1:0;
                if(delta==0||lv+delta<0||lv+delta>10)return true;
                int next=mask+(delta<<(4*i));
                if(Body.used(next)+s.misses()<=Soul.budget(s.step()))mask=next;
                return true;
            }
            if(Math.abs(x)<=79&&Math.abs(y-90)<=10){
                net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new Signal(37,0,0,0,0,0,mask,0));onClose();
            }
            return true;
        }
        if(tree()){
            if(button!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT)return false;
            for(int b=0;b<3;b++)for(int k=1;k<=2;k++){
                if(Math.abs(x-96*(b-1))>43||Math.abs(y+45-34*k)>10)continue;
                int current=Soul.rank(mask,b),target=current==k?k-1:k;
                int next=mask+((target-current)<<(2*b));
                if(Soul.valid(next,s.step())&&Soul.used(next)+s.misses()<=Soul.budget(s.step()))mask=next;
                return true;
            }
            if(Math.abs(x)<=79&&Math.abs(y-84)<=10){
                net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new Signal(34,0,0,0,0,0,mask,0));onClose();
            }
            return true;
        }
        if(button==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT){reset();return true;}
        if(button!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT||count==0)return false;
        if(Math.abs(x+74)<=64&&Math.abs(y+8)<=64){
            reset();drawing=true;hint="Follow the line in one stroke";add(mx,my);return true;
        }
        if(Math.abs(y-12)<=10&&Math.abs(Math.abs(x-69)-43)<=19){
            index=Math.floorMod(index+(x<69?-1:1),count);reset();return true;
        }
        if(practice()){
            if(Math.abs(y-86)<=10&&Math.abs(x)<=102&&passed){index=(index+1)%count;reset();}
            return true;
        }
        if(Math.abs(y-86)<=10&&Math.abs(x)<=102&&passed&&ink()<=s.misses()){
            var a=Glyph.pack(stroke);
            net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new Signal(31,s.token(),a[0],a[1],a[2],a[3],ids[index],a[4],a[5]));
            onClose();return true;
        }
        return false;
    }
    @Override public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event,double dx,double dy){double x=event.x(),y=event.y();int b=event.button();
        if(b!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT||!drawing)return false;
        add(x,y);return true;
    }
    @Override public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event){double x=event.x(),y=event.y();int b=event.button();
        if(b!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT||!drawing)return false;
        add(x,y);drawing=false;
        passed=stroke.size()>=4&&Glyph.matches(glyph(),Glyph.pack(stroke));
        hint=passed?(practice()?"Pattern complete • well drawn":"Pattern complete • ready to inscribe"):"Trace again from gold • no ink spent";
        return true;
    }
}
