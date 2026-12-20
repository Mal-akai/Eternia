package eternia.dragonkind;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid = "eternia",value=Dist.CLIENT)
public final class AtlasScreen extends Screen {
 static final String[] ID="inferno glacial earth tempest light withered water lightning thunder acid psychic poison".split(" ");
 static final int INK=0xff392622,RED=0xff873a29,GOLD=0xffae7738;
 static final int[] ORDER={0,1,2,3,4,5,6,7,8,9,26,27,10,11,25,12,13,14,15,16,17,18,19,20,21,22,23,24};
 static final String[] notes={"Watch the jaw","Tracks and territory","The five ages","The brood chamber","Break the formation","Follow at a distance","Anatomy","Wing binding","The harness","Wind and lift","The falling star","The folded guard"};
 private int page=-1;
 private int left,top;
 private AtlasScreen(){super(Component.literal("Dragonkind | Field Atlas"));}
 @SubscribeEvent public static void open(PlayerInteractEvent.RightClickItem event){
  if(!event.getLevel().isClientSide()||event.getEntity()!=Minecraft.getInstance().player)return;
  var book=event.getItemStack().get(DataComponents.WRITTEN_BOOK_CONTENT);
  if(book==null||!book.author().equals("Eternia")||!book.title().raw().equals("Dragonkind Field Guide"))return;
  event.setCanceled(true);event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
  Minecraft.getInstance().gui.setScreen(new AtlasScreen());
 }
 @Override protected void init(){left=(width-308)/2;top=(height-216)/2;}
 private void text(GuiGraphicsExtractor g,String s,int x,int y,int c){g.text(font,s,left+x,top+y,c,false);}
 private void mid(GuiGraphicsExtractor g,String s,int x,int y,int c){text(g,s,x-font.width(s)/2,y,c);}
 private void rect(GuiGraphicsExtractor g,int x,int y,int w,int h,int c){g.fill(left+x,top+y,left+x+w,top+y+h,c);}
 private void icon(GuiGraphicsExtractor g,String id,int x,int y,int size){
  eternia.port.PortGui.blit(g,Identifier.fromNamespaceAndPath(Dragonkind.ID,"textures/item/"+id+".png"),left+x,top+y,size,size,0f,0f,16,16,16,16);
 }
 private void line(GuiGraphicsExtractor g,int x,int y){
  rect(g,x-58,y,116,1,GOLD);rect(g,x-4,y-1,9,3,RED);rect(g,x-1,y-2,3,5,RED);rect(g,x,y,1,1,0xffffcb65);
 }
 private void binding(GuiGraphicsExtractor g){
  rect(g,0,4,308,212,0x99000000);rect(g,0,0,308,212,0xff28151c);
  rect(g,2,2,304,208,0xff753324);rect(g,4,4,300,204,0xffbf7a38);
  for(int side=0;side<2;side++){
   int x=7+147*side;
   rect(g,x,7,147,199,0xffad753d);rect(g,x,6,147,197,0xffd1a568);
   rect(g,x+2,7,143,193,0xffe6c589);rect(g,x+4,9,139,189,0xfff2d9a2);
   for(int i=0;i<8;i++)rect(g,side==0?153-i:154+i,7,1,194,((84-10*i)<<24)|0x603318);
   for(int a=0;a<2;a++)for(int b=0;b<2;b++){
    int cx=x+6+a*134,cy=12+b*182;
    rect(g,cx-(a*9),cy,10,1,GOLD);rect(g,cx,cy-(b*9),1,10,GOLD);rect(g,cx-1,cy-1,3,3,RED);
   }
  }
  rect(g,152,4,3,202,0xff704432);rect(g,278,1,13,17,0xff803428);rect(g,283,4,3,9,0xffe3aa46);
 }
 private int select(int x,int y){
  if(y>=178&&y<=198)return x<94?Math.max(-1,page-1):x>211?(page+1)%ORDER.length:-1;
  if(page>=0||y<34||y>=174)return -2;
  int i=(y-34)/10+(x>=160?14:0);
  return i<ORDER.length?i:-2;
 }
 @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float partial){
  super.extractRenderState(g,mx,my,partial);
  binding(g);
  int hover=select(mx-left,my-top);
  if(page<0){
   mid(g,"E T E R N I A",80,16,RED);mid(g,"The twelve broods",228,16,RED);
   line(g,80,29);line(g,228,29);
   for(int i=0;i<ORDER.length;i++){
    int k=ORDER[i],x=i<14?20:168,y=35+i%14*10;
    if(hover==i)rect(g,x-1,y-1,122,10,0x44a96427);
    if(k>=12&&k<24)icon(g,ID[k-12]+"_scale",x,y-1,10);
    else text(g,""+(i+1),x,y,GOLD);
    text(g,FieldGuide.entries.get(k)[0],x+17,y,hover==i?RED:INK);
   }
  }else{
   int k=ORDER[page];
   var entry=FieldGuide.entries.get(k);
   boolean beast=k>=12&&k<24;
   String id=beast?ID[k-12]:ID[k%12];
   mid(g,beast?"Bestiary":"Field journal",80,16,RED);
   mid(g,entry[0],228,16,RED);line(g,80,29);line(g,228,29);
   if(k==3){
    rect(g,21,39,118,78,INK);rect(g,23,41,114,19,0xff85b7c0);
    rect(g,23,60,114,55,0xff825034);rect(g,23,60,114,4,0xff799040);
    for(int j=0;j<55;j++)rect(g,23+j*37%107,65+j*13%48,5,2,0xff63402d);
    for(int j=0;j<21;j++)rect(g,31+j*3,60+Math.min(j*2,29),10,14,INK);
    for(int j=-8;j<=8;j++)rect(g,100+j*4,73+j*j/4,4,30-j*j/4,INK);
    for(int j=0;j<3;j++)for(int n=0;n<=j;n++)rect(g,78+j*19-n*3,91+n*4,6+6*n,4,0xfff0ad39);
    icon(g,"inferno_nest_egg",94,80,18);
   }else if(k==27){
    rect(g,21,39,118,78,0xff201c30);
    for(int j=0;j<12;j++){
     double theta=j*Math.PI/6;
     icon(g,ID[j]+"_scale",74+(int)(45*Math.cos(theta)),72+(int)(30*Math.sin(theta)),12);
    }
    icon(g,"light_wings",64,62,32);
   }else if(k==26){
    rect(g,21,39,118,78,INK);
    for(int j=0;j<5;j++)rect(g,23,41+15*j,114,14,0xff304259+j*0x080804);
    for(int j=0;j<4;j++){
     rect(g,31+j*10,50+j*13,17,2,0xffabc9d2);
     rect(g,108-j*6,61+j*13,12,2,0xffabc9d2);
    }
    for(int j=0;j<4;j++){
     rect(g,79-j*3,46+j*3,3,3,0xffffcd60);
     rect(g,79+j*3,46+j*3,3,3,0xffffcd60);
    }
    rect(g,79,50,3,40,0xffffcd60);
    icon(g,"light_wings",65,73,30);
    mid(g,"CTRL",80,104,0xffffe6a7);
   }else if(k==7){
    String[] parts={"scale","heart","scale","claw","","claw","scale","blood","scale"};
    for(int i=0;i<9;i++){
     int x=45+i%3*24,y=45+i/3*24;
     rect(g,x,y,22,22,0xffa07a50);rect(g,x+1,y+1,20,20,0xffdfc38e);
     if(i==4)g.item(new ItemStack(Items.ELYTRA),left+x+3,top+y+3);
     else icon(g,"inferno_"+parts[i],x+3,y+3,16);
    }
   }else{
    eternia.port.PortGui.blit(g,Identifier.fromNamespaceAndPath(Dragonkind.ID,"textures/atlas/"+id+".png"),left+21,top+39,118,78,0f,0f,118,78,118,78);
   }
   mid(g,beast?"Hoard of "+entry[0]:k<12?notes[k]:entry[0],80,124,RED);
   if(beast){
    var h=Hoard.of(id);int x=38;
    for(var block:java.util.List.of(h.stone(),h.vein(),h.light(),h.prize())){
     g.item(new ItemStack(block),left+x,top+141);x+=23;
    }
   }else{
    if(k==7)id="inferno";
    icon(g,id+"_nest_egg",42,139,20);icon(g,id+"_heart",70,139,20);icon(g,id+"_wings",98,139,20);
   }
   int y=38;
   for(String paragraph:entry[1].split("\n")){
    if(paragraph.isEmpty()){y+=4;continue;}
    for(var row:font.split(Component.literal(paragraph),119)){
     g.text(font,row,left+168,top+y,paragraph.equals("Wings")?RED:INK,false);y+=9;
    }
   }
   mid(g,"- "+(page+1)+" -",228,163,GOLD);
  }
  line(g,80,176);line(g,228,176);
  text(g,page<0?"Close":"< Back",24,184,RED);mid(g,"Index",127,184,INK);
  text(g,page==ORDER.length-1?"Index >":"Next >",245,184,RED);
 }
 private void go(int n){
  if(n==page)return;
  page=n;
  if(minecraft.player!=null)minecraft.player.playSound(net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN,.55f,1f);
 }
 @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event,boolean doubleClick){double x=event.x(),y=event.y();int button=event.button();
  if(button!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT||x<left||x>=left+308)return false;
  if(page<0&&y-top>=178&&y-top<=198&&x-left<94){onClose();return true;}
  int n=select((int)x-left,(int)y-top);if(n< -1)return false;go(n);return true;
 }
 @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent event){
  int code=event.key();
  int right=com.mojang.blaze3d.platform.InputConstants.KEY_RIGHT,leftKey=com.mojang.blaze3d.platform.InputConstants.KEY_LEFT,home=com.mojang.blaze3d.platform.InputConstants.KEY_HOME;
  if(code==right||code==leftKey||code==home){go(code==home?-1:code==right?(page+1)%ORDER.length:Math.max(-1,page-1));return true;}
  return super.keyPressed(event);
 }
}
