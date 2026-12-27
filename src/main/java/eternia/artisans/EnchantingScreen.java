package eternia.artisans;

import java.util.*;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import eternia.text.Emphasis;

/** The enchanting table: item and ink on the left, what they can become below, and the pattern to trace on the right. */
final class EnchantingScreen extends AbstractContainerScreen<EnchantingMenu> {
    static final int W=304,H=220,LIST_X=8,LIST_Y=40,LIST_W=150,ROW=12,SHOWN=7,BOARD_X=234,BOARD_Y=70,SIDE_X=176,SIDE_Y=140;
    static void install(net.neoforged.bus.api.IEventBus bus){
        bus.addListener((net.neoforged.neoforge.client.event.RegisterMenuScreensEvent e)->e.register(EnchantingMenu.TYPE.get(),EnchantingScreen::new));
    }
    private List<Enchanting.Row> rows=List.of();
    private ItemStack item=ItemStack.EMPTY,ink=ItemStack.EMPTY;
    private String chosen="";
    private int scroll;
    private final List<Glyph.P> stroke=new ArrayList<>();
    private boolean drawing,passed;
    private int waiting;
    private String hint="";
    EnchantingScreen(EnchantingMenu menu,Inventory inventory,Component title){super(menu,inventory,title,W,H);}

    private boolean monarch(){return (RuneScreen.flags&1)!=0;}
    private Enchanting.Row row(){return rows.stream().filter(r->r.key().equals(chosen)).findFirst().orElse(null);}
    @Override protected void containerTick(){
        // The item changes when the server agrees. If it does not, let the player try again.
        if(passed&&++waiting>30){clear();hint="**That did not work.** No ink used.";}
        if(ItemStack.matches(item,menu.item())&&ItemStack.matches(ink,menu.ink())&&!(rows.isEmpty()&&!item.isEmpty()))return;
        boolean swapped=!ItemStack.isSameItem(item,menu.item());
        item=menu.item().copy();ink=menu.ink().copy();
        rows=menu.rows(minecraft.player,monarch());
        if(swapped){scroll=0;chosen="";}
        scroll=Math.clamp(scroll,0,Math.max(0,rows.size()-SHOWN));
        if(row()==null)chosen="";
        clear();
    }
    private void clear(){stroke.clear();drawing=passed=false;hint="";waiting=0;}

    private void box(GuiGraphicsExtractor g,int x,int y,int w,int h){g.fill(x-1,y-1,x+w+1,y+h+1,0xff375267);g.fill(x,y,x+w,y+h,0xff0b1521);}
    private String fit(String s,int w){return font.width(s)<=w?s:font.plainSubstrByWidth(s,w-font.width("…"))+"…";}
    @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my){
        // Drawn before the slots, relative to the window's corner.
        g.fill(-1,-1,W+1,H+1,0xff977554);g.fill(0,0,W,H,0xff101e29);
        g.text(font,title.copy().withStyle(net.minecraft.ChatFormatting.BOLD),8,5,RuneScreen.GOLD,false);
        for(var slot:menu.slots)box(g,slot.x,slot.y,16,16);
        int tier=Ink.tier(menu.ink());
        if(tier<0){
            g.text(font,"← Item, then ink",52,18,RuneScreen.MUTED,false);
            g.text(font,"Better ink: stronger",52,28,RuneScreen.MUTED,false);
        }else{
            g.text(font,Ink.label(tier).copy().withStyle(net.minecraft.ChatFormatting.BOLD),52,18,RuneScreen.CREAM,false);
            g.text(font,Emphasis.CHAT.of(tier<5?"Up to **level "+new String[]{"I","II","III","IV","V"}[tier]+"**":tier==5?"**Max level +1**":"**Max level +2**"),52,28,RuneScreen.MUTED,false);
        }
        list(g,mx-leftPos,my-topPos);
        var row=row();
        if(row==null||row.locked()!=null){
            box(g,BOARD_X-64,BOARD_Y-64,129,129);
            g.centeredText(font,"The pattern to trace",BOARD_X,BOARD_Y-8,RuneScreen.MUTED);
            g.centeredText(font,"shows up here",BOARD_X,BOARD_Y+4,RuneScreen.MUTED);
        }else RuneScreen.board(g,BOARD_X,BOARD_Y,row.mark(),stroke,drawing,passed);
        details(g,row);
    }
    private void list(GuiGraphicsExtractor g,int mx,int my){
        box(g,LIST_X,LIST_Y,LIST_W,ROW*SHOWN);
        if(rows.isEmpty()){
            String[] steps=menu.item().isEmpty()?new String[]{"**1.** Put in your **item**","**2.** Put in your **ink**","**3.** Pick a line here","**4.** Trace the pattern"}
                :new String[]{"This item is as good","as it can get."};
            for(int i=0;i<steps.length;i++)g.text(font,Emphasis.CHAT.of(steps[i]),LIST_X+6,LIST_Y+10+i*14,RuneScreen.CREAM,false);
            return;
        }
        boolean bar=rows.size()>SHOWN;int w=LIST_W-(bar?4:0);
        for(int i=0;i<SHOWN&&scroll+i<rows.size();i++){
            var r=rows.get(scroll+i);int y=LIST_Y+i*ROW;boolean on=r.key().equals(chosen);
            if(on||at(mx,my)==scroll+i)g.fill(LIST_X,y,LIST_X+w,y+ROW,on?0xff2c5560:0xff1c3141);
            g.text(font,fit(r.name().getString(),w-8),LIST_X+4,y+2,r.locked()!=null?0xff6f8290:on?RuneScreen.SKY:RuneScreen.CREAM,false);
            // The mark has the color of the ink it still needs.
            if(r.locked()!=null)g.fill(LIST_X,y+1,LIST_X+2,y+ROW-1,missing(r.locked()));
        }
        if(bar){
            int h=ROW*SHOWN,size=Math.max(8,h*SHOWN/rows.size()),y=LIST_Y+(h-size)*scroll/(rows.size()-SHOWN);
            g.fill(LIST_X+LIST_W-3,LIST_Y,LIST_X+LIST_W,LIST_Y+h,0xff142635);g.fill(LIST_X+LIST_W-3,y,LIST_X+LIST_W,y+size,RuneScreen.MUTED);
        }
    }
    private static int missing(Component locked){
        return locked.getSiblings().stream().map(c->c.getStyle().getColor()).filter(Objects::nonNull).findFirst().map(c->0xff000000|c.getValue()).orElse(RuneScreen.ROSE);
    }
    private void details(GuiGraphicsExtractor g,Enchanting.Row row){
        int w=W-SIDE_X-6,y=SIDE_Y;
        if(row==null)return;
        y=lines(g,row.name().copy().withStyle(net.minecraft.ChatFormatting.BOLD),y,w,RuneScreen.GOLD);
        if(!row.does().isEmpty())y=lines(g,Emphasis.CHAT.of(row.does()),y,w,RuneScreen.CREAM);
        y+=3;
        if(row.locked()!=null){lines(g,row.locked().copy().withStyle(net.minecraft.ChatFormatting.BOLD),y,w,RuneScreen.ROSE);return;}
        int mana=Enchanting.mana(row,RuneScreen.manaMax);
        boolean poor=RuneScreen.mana<mana&&!minecraft.player.hasInfiniteMaterials();
        y=lines(g,Component.literal("Costs 1 ink"+(mana>0?" and "+mana+" Mana":"")),y,w,RuneScreen.MUTED);
        if(poor)lines(g,Component.literal("Not enough Mana yet").withStyle(net.minecraft.ChatFormatting.BOLD),y,w,RuneScreen.ROSE);
        else lines(g,Emphasis.CHAT.of(hint.isEmpty()?"**Hold left click** and trace from gold to blue":hint),y,w,passed?RuneScreen.SKY:RuneScreen.CREAM);
    }
    private int lines(GuiGraphicsExtractor g,Component text,int y,int w,int color){
        for(var line:font.split(text,w)){g.text(font,line,SIDE_X,y,color,false);y+=9;}
        return y;
    }

    /** The list line under this point (window coordinates), or -1. */
    private int at(double x,double y){
        if(x<LIST_X||x>=LIST_X+LIST_W||y<LIST_Y||y>=LIST_Y+ROW*SHOWN)return -1;
        int i=scroll+(int)((y-LIST_Y)/ROW);
        return i<rows.size()?i:-1;
    }
    private void add(double mx,double my){
        var p=new Glyph.P(mx-leftPos-BOARD_X,my-topPos-BOARD_Y);
        if(Math.abs(p.x())>65||Math.abs(p.y())>65||stroke.size()>=512){clear();hint="Stay inside the box";return;}
        if(stroke.isEmpty()||p.dist(stroke.getLast())>=1.5)stroke.add(p);
    }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){
        double x=e.x()-leftPos,y=e.y()-topPos;
        if(e.button()==InputConstants.MOUSE_BUTTON_LEFT&&menu.getCarried().isEmpty()){
            int i=at(x,y);
            if(i>=0){chosen=rows.get(i).key();clear();return true;}
            var row=row();
            if(row!=null&&row.locked()==null&&Math.abs(x-BOARD_X)<=64&&Math.abs(y-BOARD_Y)<=64){clear();drawing=true;hint="Follow the line in **one go**";add(e.x(),e.y());return true;}
        }
        return super.mouseClicked(e,twice);
    }
    @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy){
        if(!drawing)return super.mouseDragged(e,dx,dy);
        add(e.x(),e.y());return true;
    }
    @Override public boolean mouseReleased(MouseButtonEvent e){
        if(!drawing)return super.mouseReleased(e);
        add(e.x(),e.y());
        if(!drawing)return true; // the last point left the box
        drawing=false;
        var row=row();
        passed=row!=null&&stroke.size()>=4&&Glyph.matches(row.mark(),Glyph.pack(stroke));
        hint=passed?"**Enchanting...**":"**Try again** from gold. No ink used.";
        if(passed)ClientPacketDistributor.sendToServer(new EnchantingMenu.Write(menu.containerId,row.key(),Glyph.pack(stroke)));
        return true;
    }
    @Override public boolean mouseScrolled(double mx,double my,double sx,double sy){
        if(at(mx-leftPos,my-topPos)<0)return super.mouseScrolled(mx,my,sx,sy);
        scroll=Math.clamp(scroll-(int)Math.signum(sy),0,Math.max(0,rows.size()-SHOWN));
        return true;
    }

    /** Launch test: where the line for this enchantment is, then the points of its pattern, all in screen coordinates. */
    double[][] path(String key){
        for(int i=0;i<rows.size();i++)if(rows.get(i).key().equals(key)){
            scroll=Math.clamp(i,0,Math.max(0,rows.size()-SHOWN));
            var points=new ArrayList<double[]>();
            points.add(new double[]{leftPos+LIST_X+20,topPos+LIST_Y+(i-scroll)*ROW+6});
            for(var p:Glyph.sample(Glyph.guide(rows.get(i).mark())))points.add(new double[]{leftPos+BOARD_X+p.x(),topPos+BOARD_Y+p.y()});
            return points.toArray(double[][]::new);
        }
        return new double[0][];
    }
}
