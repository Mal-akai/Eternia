package eternia.dragonkind;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Original brass-bound field journal. No dependency on missing legacy atlas PNGs or Curios. */
@EventBusSubscriber(modid="eternia",value=Dist.CLIENT)
public final class AtlasScreen extends Screen {
    private static final int INK=0xff32291f, PAPER=0xffe2d2aa, PAPER_DARK=0xffcfba8e,
        PAGE_EDGE=0xff9d8154, BRASS=0xffb18a51, GOLD=0xffe7c68b, CASE=0xff1c2427,
        SHADOW=0xff101416, IVORY=0xffeee6ce, MUTED=0xff9b9e92;
    private static final int[] FIELD={0,1,2,3,4,5,6,7,8,9,26,27,10,11,24,25};
    private static final int[] BROODS={12,13,14,15,16,17,18,19,20,21,22,23};
    private static final int[] COLORS={0xffb54b30,0xff4c8eac,0xff80643d,0xff49958c,
        0xffbd933b,0xff674a83,0xff3f74a9,0xffc39d38,0xff647b91,0xff748938,0xffa06c99,0xff446b43};
    private static final String[] MARKS={
        "  x  x "," xxxxx ","xxx xxx","xxxxx  "," xxx   ","  xx   "};
    private static final String[][] SIGILS={
        {"  x  "," xxx ","xx xx"," xxx ","  x  "}, {"x x x"," xxx ","xxxxx"," xxx ","x x x"},
        {" xxx ","xxxxx","xx xx","xxxxx"," xxx "}, {"  xx "," xx  ","xxxxx","   xx"," xx  "},
        {"  x  ","x x x"," xxx ","x x x","  x  "}, {" xxx ","xx   ","xx   ","xx  x"," xxx "},
        {"  x  "," xxx "," xxx ","xxxxx"," xxx "}, {"  xxx","  xx "," xxx ","xx   ","x    "},
        {"xxxxx"," x x ","xxxxx"," x x ","  x  "}, {" x x ","  x  ","xxxxx"," xxx ","  x  "},
        {" xxx ","x   x","x x x","x   x"," xxx "}, {"x   x"," x x ","  x  "," x x ","x   x"}
    };

    private int category, selected=0, listOffset, textOffset;
    private int left,top,w,h,navW,navRight,rightX,rightW,footer;
    private int totalRows;
    private record Row(FormattedCharSequence text,int color){}
    private AtlasScreen(){super(Component.literal("Dragonkind | Field Atlas"));}

    @SubscribeEvent public static void open(PlayerInteractEvent.RightClickItem event){
        var mc=Minecraft.getInstance();
        if(!event.getLevel().isClientSide()||event.getEntity()!=mc.player)return;
        var book=event.getItemStack().get(DataComponents.WRITTEN_BOOK_CONTENT);
        if(book==null||!"Eternia".equals(book.author())||!"Dragonkind Field Guide".equals(book.title().raw()))return;
        event.setCanceled(true);
        event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
        mc.gui.setScreen(new AtlasScreen());
    }
    @Override protected void init(){
        w=Math.min(480,width-14);h=Math.min(300,height-14);
        left=(width-w)/2;top=(height-h)/2;navW=Math.max(91,Math.min(155,w/3));
        navRight=left+navW;rightX=navRight+15;rightW=left+w-10-rightX;footer=top+h-22;
        clamp();
    }
    @Override public boolean isPauseScreen(){return false;}
    private boolean hit(double x,double y,int a,int b,int sw,int sh){return x>=a&&x<a+sw&&y>=b&&y<b+sh;}
    private int[] entries(){return category==0?FIELD:BROODS;}
    private int listRows(){return Math.max(1,(footer-(top+39))/13);}
    private int textRows(){return Math.max(1,(footer-(top+53))/10);}
    private void clamp(){
        listOffset=Math.clamp(listOffset,0,Math.max(0,entries().length-listRows()));
        textOffset=Math.clamp(textOffset,0,Math.max(0,totalRows-textRows()));
    }
    private String trim(String text,int max){
        if(font.width(text)<=max)return text;
        while(text.length()>1&&font.width(text+"…")>max)text=text.substring(0,text.length()-1);
        return text+"…";
    }
    private void text(GuiGraphicsExtractor g,String s,int x,int y,int c,int width){
        g.text(font,trim(s,width),x,y,c,false);
    }
    private void button(GuiGraphicsExtractor g,int x,int y,int bw,int bh,String label,boolean active,boolean enabled,int mx,int my){
        int edge=enabled?(active?GOLD:BRASS):0xff776c56;
        g.fill(x,y,x+bw,y+bh,active?0xff393526:hit(mx,my,x,y,bw,bh)&&enabled?0xff313835:CASE);
        g.outline(x,y,bw,bh,edge);
        g.centeredText(font,trim(label,bw-4),x+bw/2,y+(bh-8)/2,enabled?IVORY:MUTED);
    }
    private void paper(GuiGraphicsExtractor g,int x,int y,int pw,int ph){
        g.fill(x+1,y+2,x+pw+1,y+ph+2,0xff8d714a);
        g.fill(x,y,x+pw,y+ph,PAPER_DARK);
        g.fill(x+2,y+2,x+pw-2,y+ph-2,PAPER);
        g.horizontalLine(x+4,x+pw-5,y+3,0xfff4e4bd);
        g.horizontalLine(x+4,x+pw-5,y+ph-4,PAGE_EDGE);
        for(int dx:new int[]{3,pw-5})for(int dy:new int[]{3,ph-5})g.fill(x+dx,y+dy,x+dx+2,y+dy+2,PAGE_EDGE);
    }
    private static void pixels(GuiGraphicsExtractor g,String[] shape,int x,int y,int scale,int color){
        for(int row=0;row<shape.length;row++)for(int col=0;col<shape[row].length();col++)
            if(shape[row].charAt(col)=='x')g.fill(x+col*scale,y+row*scale,x+(col+1)*scale,y+(row+1)*scale,color);
    }
    private void emblem(GuiGraphicsExtractor g,int x,int y,int affinity){
        // Self-contained original clan seal; never attempts a missing texture.
        int c=COLORS[affinity];
        g.fill(x,y,x+26,y+26,SHADOW);g.outline(x,y,26,26,BRASS);
        g.fill(x+2,y+2,x+24,y+24,CASE);
        pixels(g,MARKS,x+3,y+3,2,c);
        pixels(g,SIGILS[affinity],x+12,y+12,2,GOLD);
        g.fill(x+4,y+21,x+10,y+22,c);
    }
    private List<Row> layout(String content){
        var rows=new ArrayList<Row>();
        for(String p:content.split("\\n",-1)){
            if(p.isBlank()){rows.add(new Row(null,INK));continue;}
            boolean heading=p.equals("Wings");
            var component=Component.literal(p);
            if(heading)component.withStyle(net.minecraft.ChatFormatting.BOLD);
            for(var row:font.split(component,rightW-4)) rows.add(new Row(row,heading?0xff875726:INK));
        }
        return rows;
    }
    private boolean valid(int i){return i>=0&&i<FieldGuide.entries.size();}
    private void choose(int i){
        if(!valid(i))return;
        selected=i;textOffset=0;
        category=i>=12&&i<24?1:0;
        int[] list=entries();
        for(int pos=0;pos<list.length;pos++)if(list[pos]==i){
            if(pos<listOffset)listOffset=pos;
            if(pos>=listOffset+listRows())listOffset=pos-listRows()+1;
            break;
        }
        clamp();
        if(minecraft.player!=null)minecraft.player.playSound(net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN,.55f,1f);
    }
    private void switchCategory(int i){if(i!=category){category=i;listOffset=0;choose(entries()[0]);}}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float partial){
        g.fill(0,0,width,height,0xcb101416);
        g.fill(left+3,top+4,left+w+3,top+h+4,0xaa000000);
        g.fill(left,top,left+w,top+h,SHADOW);g.outline(left,top,w,h,BRASS);
        g.fill(left+2,top+2,left+w-2,top+h-2,CASE);
        g.horizontalLine(left+5,left+w-6,top+19,BRASS);
        text(g,"Dragonkind Field Atlas",left+8,top+7,GOLD,w-40);
        button(g,left+w-22,top+4,16,13,"X",false,true,mx,my);
        paper(g,left+5,top+22,navW-5,h-27);
        paper(g,navRight+4,top+22,w-navW-9,h-27);
        g.fill(navRight,top+23,navRight+3,top+h-5,0xff6b563b);
        int bx=left+8,tw=(navW-14)/2;
        button(g,bx,top+25,tw,12,"Field",category==0,true,mx,my);
        button(g,bx+tw+3,top+25,tw,12,"Broods",category==1,true,mx,my);

        clamp();
        int[] list=entries();
        for(int i=0;i<listRows()&&listOffset+i<list.length;i++){
            int id=list[listOffset+i],y=top+39+i*13;
            if(!valid(id))continue;
            boolean current=id==selected,hover=hit(mx,my,bx,y,navW-13,12);
            if(current||hover)g.fill(bx,y,bx+navW-13,y+12,current?0xffbca677:0xffd4bf93);
            if(id>=12&&id<24)g.fill(bx+2,y+3,bx+6,y+9,COLORS[id-12]);
            else g.fill(bx+2,y+4,bx+5,y+8,current?INK:PAGE_EDGE);
            text(g,FieldGuide.entries.get(id)[0],bx+9,y+2,current?INK:0xff5c4834,navW-24);
        }

        button(g,bx,footer,21,14,"<",false,listOffset>0,mx,my);
        button(g,navRight-29,footer,21,14,">",false,listOffset+listRows()<list.length,mx,my);
        String range=(listOffset+1)+"-"+Math.min(list.length,listOffset+listRows())+"/"+list.length;
        g.centeredText(font,range,left+navW/2,footer+3,INK);

        if(valid(selected)){
            var entry=FieldGuide.entries.get(selected);
            boolean species=selected>=12&&selected<24;
            int accent=species?COLORS[selected-12]:0xff875726;
            text(g,entry[0],rightX,top+29,INK,rightW-(species?31:0));
            if(species)emblem(g,rightX+rightW-26,top+24,selected-12);
            else text(g,"Field notes",rightX,top+39,0xff875726,rightW);
            g.horizontalLine(rightX,rightX+rightW-1,top+49,accent);
            var rows=layout(entry[1]);
            totalRows=rows.size();clamp();
            int y=top+53;
            // textRows uses the actual writing area (not the outer panel height)
            int visible=Math.min(textRows(),Math.max(0,totalRows-textOffset));
            for(int i=0;i<visible;i++){
                Row row=rows.get(textOffset+i);
                if(row.text()!=null)g.text(font,row.text(),rightX,y,row.color(),false);
                y+=10;
            }
            int last=Math.max(1,(totalRows+textRows()-1)/textRows());
            int page=Math.min(last,1+textOffset/textRows());
            if(textOffset>=Math.max(0,totalRows-textRows()))page=last;
            button(g,rightX,footer,43,14,"< Page",false,textOffset>0,mx,my);
            button(g,rightX+rightW-43,footer,43,14,"Page >",false,textOffset+textRows()<totalRows,mx,my);
            g.centeredText(font,page+" / "+last,rightX+rightW/2,footer+3,INK);
        }
        super.extractRenderState(g,mx,my,partial);
    }

    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event,boolean doubleClick){
        if(event.button()!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT)return super.mouseClicked(event,doubleClick);
        double x=event.x(),y=event.y();
        if(hit(x,y,left+w-22,top+4,16,13)){onClose();return true;}
        if(!hit(x,y,left,top,w,h))return false;
        int bx=left+8,tw=(navW-14)/2;
        if(hit(x,y,bx,top+25,tw,12)){switchCategory(0);return true;}
        if(hit(x,y,bx+tw+3,top+25,tw,12)){switchCategory(1);return true;}
        int[] list=entries();
        if(hit(x,y,bx,footer,21,14)){listOffset-=listRows();clamp();return true;}
        if(hit(x,y,navRight-29,footer,21,14)){listOffset+=listRows();clamp();return true;}
        if(hit(x,y,rightX,footer,43,14)){textOffset-=textRows();clamp();return true;}
        if(hit(x,y,rightX+rightW-43,footer,43,14)){textOffset+=textRows();clamp();return true;}
        for(int i=0;i<listRows()&&listOffset+i<list.length;i++)
            if(hit(x,y,bx,top+39+i*13,navW-13,12)){choose(list[listOffset+i]);return true;}
        return true;
    }
    @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent event){
        int code=event.key();
        if(code==com.mojang.blaze3d.platform.InputConstants.KEY_HOME){category=0;listOffset=0;choose(FIELD[0]);return true;}
        if(code==com.mojang.blaze3d.platform.InputConstants.KEY_LEFT||code==com.mojang.blaze3d.platform.InputConstants.KEY_RIGHT){
            int[] list=entries();int i=0;while(i<list.length&&list[i]!=selected)i++;
            choose(list[Math.floorMod(i+(code==com.mojang.blaze3d.platform.InputConstants.KEY_RIGHT?1:-1),list.length)]);return true;
        }
        return super.keyPressed(event);
    }
}
