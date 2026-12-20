package eternia.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Shared original Eternia interface palette and pixel motifs. Client only; no gameplay rules. */
public final class EterniaUi {
    private EterniaUi() {}
    public static final int INK=0xff101416, SLATE=0xff1c2427, WELL=0xff11191c, EDGE=0xff644e35,
        BRASS=0xffb18a51, GOLD=0xffe7c68b, IVORY=0xffeee6ce, MUTED=0xffa0a7a4,
        LOCK=0xff596467, READY=0xff98c8a0, WARN=0xffd48b79, TAO=0xff74c9bb,
        MANA=0xff94b6f4, STAMINA=0xffdcb16b, BODY=0xffd28b75;

    /** Bevel, dark recess and fine metal corners; integer geometry stays crisp at any GUI scale. */
    public static void frame(GuiGraphicsExtractor g,int x,int y,int w,int h,int fill,int trim) {
        if (w<6 || h<6) return;
        g.fill(x+2,y+2,x+w+2,y+h+2,0x99000000);
        g.fill(x,y,x+w,y+h,INK);
        g.outline(x,y,w,h,trim);
        g.fill(x+2,y+2,x+w-2,y+h-2,fill);
        g.horizontalLine(x+3,x+w-4,y+2,0xff41423b);
        for(int dx:new int[]{0,w-3}) for(int dy:new int[]{0,h-3})
            g.fill(x+dx,y+dy,x+dx+3,y+dy+3,trim);
    }

    /** Original pixel glyphs for the four disciplines. cx,cy are the glyph centre. */
    public static void glyph(GuiGraphicsExtractor g,int cx,int cy,String type,int c) {
        switch(type) {
            case "body" -> { // shield
                g.fill(cx-5,cy-5,cx+6,cy-2,c); g.fill(cx-4,cy-2,cx+5,cy+2,c);
                g.fill(cx-3,cy+2,cx+4,cy+4,c); g.fill(cx-1,cy+4,cx+2,cy+6,c);
                g.fill(cx-1,cy-3,cx+1,cy+2,WELL);
            }
            case "force" -> { // diagonal blade with guard
                for(int i=-4;i<=4;i++) g.fill(cx+i,cy-i,cx+i+2,cy-i+2,c);
                g.fill(cx-5,cy+1,cx-3,cy+5,c); g.fill(cx-3,cy+3,cx+1,cy+5,c);
                g.fill(cx-5,cy+5,cx-3,cy+7,c);
            }
            case "magika" -> { // four-point crystal
                g.fill(cx-1,cy-6,cx+2,cy+7,c); g.fill(cx-6,cy-1,cx+7,cy+2,c);
                g.fill(cx-3,cy-3,cx+4,cy+4,c); g.fill(cx,cy,cx+1,cy+1,IVORY);
            }
            default -> { // soul, concentric flame/halo
                g.fill(cx-3,cy-5,cx+4,cy-3,c); g.fill(cx-5,cy-3,cx-3,cy+4,c);
                g.fill(cx+4,cy-3,cx+6,cy+4,c); g.fill(cx-3,cy+4,cx+4,cy+6,c);
                g.fill(cx-1,cy-2,cx+2,cy+3,c); g.fill(cx,cy-4,cx+1,cy-2,c);
            }
        }
    }
    public static int accent(String branch) {
        return switch(branch) {case "body" -> BODY; case "force" -> STAMINA; case "magika" -> MANA; default -> TAO;};
    }

    public static void medallion(GuiGraphicsExtractor g,int x,int y,String branch,int trim,int glyph,boolean active) {
        frame(g,x,y,24,24,active?SLATE:WELL,trim);
        g.fill(x+4,y+4,x+20,y+20,0xff202a2b);
        g.horizontalLine(x+5,x+18,y+4,0xff38413e);
        glyph(g,x+12,y+11,branch,glyph);
        if(active) g.fill(x+9,y+21,x+15,y+22,trim);
    }
}
