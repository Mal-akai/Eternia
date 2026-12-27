package eternia.codex;

import eternia.progress.ProgressAction;
import eternia.race.RaceLook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** Optional accessories over the player's skin. Selection persists with the character. */
final class AppearancePanel extends Screen {
    private final Screen back;
    private static final String[][] LABELS = {{"None", "Rose ribbons", "Gold circlet"}, {"None", "Ruby horns", "Ivory horns"}};
    AppearancePanel(Screen back) { super(Component.literal("Appearance")); this.back = back; }
    private int style() {
        var p = Minecraft.getInstance().player;
        return p == null ? 0 : p.getData(RaceLook.STYLE);
    }
    private int left() { return (width - 282) / 2; }
    private int top() { return (height - 150) / 2; }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { Minecraft.getInstance().gui.setScreen(back); }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt) {
        int x=left(), y=top(), style=style();
        g.fill(x-9,y-9,x+291,y+155,Codex.EDGE);
        g.fill(x-8,y-8,x+290,y+154,Codex.NIGHT);
        g.text(font,"A P P E A R A N C E",x,y,Codex.GOLD,true);
        for (int r=0;r<2;r++) {
            int row=y+22+48*r;
            g.text(font,r==0 ? "Feminine accessories · all races" : "Demonkind",x,row,Codex.CREAM,false);
            if (r==1 && (style&16)==0) { g.text(font,"Horns require Demonkind.",x,row+18,Codex.MUTED,false); continue; }
            for (int i=0;i<3;i++) {
                int l=x+95*i;
                boolean selected=((style>>(2*r))&3)==i;
                boolean over=mx>=l && mx<l+91 && my>=row+13 && my<row+34;
                g.fill(l,row+13,l+91,row+34,selected?0xff564226:over?0xff392f21:Codex.PANEL);
                g.text(font,LABELS[r][i],l+6,row+20,selected?Codex.GOLD:Codex.CREAM,false);
            }
        }
        g.text(font,"Changes save immediately. Check in third person.",x,y+115,Codex.MUTED,false);
        g.text(font,"‹ Back to Codex",x,y+136,Codex.GOLD,true);
    }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice) {
        int x=(int)e.x()-left(), y=(int)e.y()-top(), style=style();
        if (e.button()!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT || x<0 || x>=282) return false;
        if (y>=130 && y<150 && x<110) { onClose(); return true; }
        int r=y>=83?1:0;
        if (y<35+r*48 || y>=56+r*48 || x%95>=91 || (r==1 && (style&16)==0)) return false;
        int choice=(style & (r==0?12:3)) | (x/95 << (2*r));
        ClientPacketDistributor.sendToServer(new ProgressAction(ProgressAction.APPEARANCE,"",choice));
        return true;
    }
}
