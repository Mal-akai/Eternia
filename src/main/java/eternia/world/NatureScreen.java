package eternia.world;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.ArrayList;
import static eternia.world.NatureControl.Action.*;

/** A compact field console. All displayed state is server supplied; local choices never mutate the world. */
public final class NatureScreen extends Screen {
    static final int W=328,H=214, BG=0xff18221e, PANEL=0xff25362d, EDGE=0xff687a58, GOLD=0xffe6c987, WHITE=0xffede9dc, GREEN=0xffa5d5a2, DIM=0xff9eafa3, RED=0xffffa27f;
    private NatureControl.View view;
    private final ArrayList<Hit> hits=new ArrayList<>();
    private int tab,magnitude=3,radius=64,x,y,mx,my;
    private NatureControl.Action confirm;
    private boolean preview=false;
    private record Hit(int x,int y,int w,int h,Runnable action){boolean has(double a,double b){return a>=x&&a<x+w&&b>=y&&b<y+h;}}
    private NatureScreen(NatureControl.View v){super(Component.literal("Nature Control"));view=v;}
    static void receive(NatureControl.View v){
        Minecraft mc=Minecraft.getInstance();
        if(v.open())mc.gui.setScreen(new NatureScreen(v));
        else if(mc.gui.screen() instanceof NatureScreen s && s.view.ticket()==v.ticket()){s.view=v;s.confirm=null;}
    }
    public static void preview(int page){
        if(!eternia.dev.Smoke.ACTIVE)return;
        var screen=new NatureScreen(new NatureControl.View(0,true,"Spring • day 3/7 • mild here","No climate event","Soil moisture 48%  •  temperature 0.72","No active influences","Stable ground",true,true,"Choose a system to test."));
        screen.tab=page;screen.preview=true;Minecraft.getInstance().gui.setScreen(screen);
    }
    @Override public boolean isPauseScreen(){return false;}
    private void rect(GuiGraphicsExtractor g,int a,int b,int w,int h,int color){g.fill(x+a,y+b,x+a+w,y+b+h,color);}
    private void label(GuiGraphicsExtractor g,String s,int a,int b,int limit,int color){
        g.text(font,font.plainSubstrByWidth(s,limit),x+a,y+b,color,false);
    }
    private void button(GuiGraphicsExtractor g,int a,int b,int w,String name,int tone,Runnable run){
        Hit h=new Hit(x+a,y+b,w,17,run);hits.add(h);
        rect(g,a,b,w,17,h.has(mx,my)?GOLD:EDGE);rect(g,a+1,b+1,w-2,15,h.has(mx,my)?0xff4b5942:PANEL);
        String s=font.plainSubstrByWidth(name,w-5);
        label(g,s,a+(w-font.width(s))/2,b+4,w-4,tone);
    }
    private void action(GuiGraphicsExtractor g,int a,int b,int w,String name,NatureControl.Action act){
        boolean danger=NatureControl.danger(act), armed=confirm==act;
        button(g,a,b,w,armed?"Confirm "+name:name,armed?RED:danger?GOLD:WHITE,()->{
            if(danger&&!armed){confirm=act;return;}
            boolean confirmed=armed;confirm=null;
            if(!preview)ClientPacketDistributor.sendToServer(new NatureControl.Input(view.ticket(),act.ordinal(),magnitude,radius,confirmed));
        });
    }
    private void row(GuiGraphicsExtractor g,int y,String[] labels,NatureControl.Action[] actions){
        int w=(W-22)/labels.length;for(int i=0;i<labels.length;i++)action(g,10+i*w,y,w-3,labels[i],actions[i]);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mouseX,int mouseY,float delta){
        x=(width-W)/2;y=(height-H)/2;mx=mouseX;my=mouseY;hits.clear();
        g.fill(0,0,width,height,0xab0a100d);
        rect(g,-2,-2,W+4,H+4,EDGE);rect(g,0,0,W,H,BG);
        rect(g,0,0,W,20,PANEL);label(g,"ETERNIA  /  NATURE CONTROL",9,6,W-18,GOLD);
        label(g,view.season(),10,26,W-20,WHITE);label(g,view.soil(),10,37,W-20,GREEN);
        for(int i=0;i<5;i++){int n=i;button(g,10+i*62,49,59,new String[]{"Climate","Disasters","Ecology","Genesis","Biomes"}[i],tab==i?GOLD:DIM,()->{tab=n;confirm=null;});}
        if(tab==0){
            row(g,73,new String[]{"Spring","Summer","Autumn","Winter"},new NatureControl.Action[]{SPRING,SUMMER,AUTUMN,WINTER});
            row(g,93,new String[]{"Clear sky","Rain","Thunder"},new NatureControl.Action[]{CLEAR,RAIN,THUNDER});
            row(g,113,new String[]{"Heatwave","Drought","Deluge","Cold snap"},new NatureControl.Action[]{HEATWAVE,DROUGHT,DELUGE,COLD_SNAP});
            row(g,133,new String[]{"Long winter","No summer","End climate"},new NatureControl.Action[]{LONG_WINTER,YEAR_WITHOUT_SUMMER,CLIMATE_CLEAR});
            label(g,"Local influence  •  "+radius+" blocks / 10 min",10,155,225,DIM);
            button(g,254,151,28,"−",GOLD,()->radius=Math.max(16,radius-16));button(g,284,151,28,"+",GOLD,()->radius=Math.min(128,radius+16));
            row(g,171,new String[]{"Cold","Heat","Wet","Dry","Remove"},new NatureControl.Action[]{LOCAL_COLD,LOCAL_HEAT,LOCAL_WET,LOCAL_DRY,LOCAL_CLEAR});
        }else if(tab==1){
            label(g,"Magnitude "+magnitude+" / 10",10,77,150,WHITE);
            button(g,178,72,64,"−",GOLD,()->{magnitude=Math.max(1,magnitude-1);confirm=null;});
            button(g,247,72,64,"+",GOLD,()->{magnitude=Math.min(10,magnitude+1);confirm=null;});
            row(g,93,new String[]{"Shake","Fissure","Mountain","Volcano"},new NatureControl.Action[]{SHAKE,SPLIT,SMASH,VOLCANO});
            row(g,113,new String[]{"Wake volcano","Tornado","Dust devil"},new NatureControl.Action[]{WAKE,TORNADO,DUST});
            row(g,133,new String[]{view.natural()?"Random: ON":"Random: OFF",view.protection()?"Builds: protected":"Protect builds","Stop events"},new NatureControl.Action[]{NATURAL,PROTECT,STOP});
            label(g,view.ground(),10,158,W-20,DIM);
            label(g,"Terrain changes are permanent. Shake only preserves land.",10,174,W-20,RED);
        }else if(tab==2){
            label(g,"Spawn mature samples on nearby open natural soil.",10,75,W-20,DIM);
            row(g,89,new String[]{"Sunpetal","Frostbell","Rainreed"},new NatureControl.Action[]{SUNPETAL,FROSTBELL,RAINREED});
            row(g,109,new String[]{"Emberbloom","Moonwort","Silverfern"},new NatureControl.Action[]{EMBERBLOOM,MOONWORT,SILVERFERN});
            row(g,131,new String[]{"All six samples","Sample ground","Test growth"},new NatureControl.Action[]{GARDEN,SAMPLE,GROW});
            row(g,151,new String[]{"Herd","Predators","Shooting star"},new NatureControl.Action[]{HERD,PREDATORS,METEOR});
            label(g,"Right-click a mature plant with an empty hand to forage.",10,176,W-20,GREEN);
        }else if(tab==3){
            label(g,"Radius "+Math.min(radius,64)+"  |  strength "+magnitude+" blocks",10,76,180,WHITE);
            button(g,190,72,28,"R−",GOLD,()->{radius=Math.max(16,Math.min(64,radius)-16);confirm=null;});
            button(g,220,72,28,"R+",GOLD,()->{radius=Math.min(64,radius+16);confirm=null;});
            button(g,250,72,28,"S−",GOLD,()->{magnitude=Math.max(1,magnitude-1);confirm=null;});
            button(g,280,72,28,"S+",GOLD,()->{magnitude=Math.min(10,magnitude+1);confirm=null;});
            row(g,93,new String[]{"Preview","Meadow","Desert","Marsh","Tundra"},new NatureControl.Action[]{GEN_PREVIEW,GEN_MEADOW,GEN_DESERT,GEN_MARSH,GEN_TUNDRA});
            row(g,113,new String[]{"Forest","Raise","Lower","Level"},new NatureControl.Action[]{GEN_FOREST,GEN_RAISE,GEN_LOWER,GEN_LEVEL});
            row(g,133,new String[]{"Pause","Resume","Cancel","Undo","Discard undo"},new NatureControl.Action[]{GEN_PAUSE,GEN_RESUME,GEN_CANCEL,GEN_UNDO,GEN_DISCARD});
            label(g,"Preview locks the area. Surface only; skips builds and mobs.",10,156,W-20,DIM);
            label(g,"Undo is session-only; growing plants and changed blocks may remain.",10,172,W-20,RED);
        }else{
            label(g,"Paint actual biome palette in a 20-block surface band.",10,75,W-20,WHITE);
            label(g,"Radius "+Math.min(radius,64)+" blocks",10,94,180,DIM);
            button(g,190,90,28,"−",GOLD,()->{radius=Math.max(16,Math.min(64,radius)-16);confirm=null;});
            button(g,220,90,28,"+",GOLD,()->{radius=Math.min(64,radius+16);confirm=null;});
            action(g,250,90,61,"Preview",GEN_PREVIEW);
            row(g,111,new String[]{"Plains","Forest","Desert","Swamp","Snowy plains"},new NatureControl.Action[]{GEN_BIOME_PLAINS,GEN_BIOME_FOREST,GEN_BIOME_DESERT,GEN_BIOME_SWAMP,GEN_BIOME_SNOWY_PLAINS});
            row(g,133,new String[]{"Pause","Resume","Cancel","Undo","Discard undo"},new NatureControl.Action[]{GEN_PAUSE,GEN_RESUME,GEN_CANCEL,GEN_UNDO,GEN_DISCARD});
            label(g,"Changes climate and biome colors. Does not regenerate terrain.",10,157,W-20,DIM);
            label(g,"Surface brush and biome paint are separate undoable jobs.",10,172,W-20,GREEN);
        }
        String notice=confirm==null?view.notice():"Click the highlighted action again to confirm.";
        var lines=font.split(Component.literal(notice),252);
        for(int i=0;i<Math.min(2,lines.size());i++)g.text(font,lines.get(i),x+10,y+194+i*9,confirm==null?GREEN:RED,false);
        action(g,269,192,49,"Refresh",REFRESH);
    }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){
        if(e.button()!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT)return false;
        for(Hit hit:hits)if(hit.has(e.x(),e.y())){hit.action.run();hits.clear();return true;}
        return false;
    }
}
