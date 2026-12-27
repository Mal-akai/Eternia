package eternia.codex;

import eternia.race.RaceSync;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public final class RacialPanel extends Screen {
    private static WeakReference<RacialPanel> active = new WeakReference<>(null);
    private static final int TOP = 42, GREEN = 0xff93dbb6;
    private record Button(int y, String id) {}
    private final ArrayList<Button> buttons = new ArrayList<>();
    private RaceSync view;
    private boolean evolution;
    private int scroll, max;
    private long refresh;

    RacialPanel() {
        super(Component.literal("Racial Progression"));
        active = new WeakReference<>(this);
    }

    public static void receive(RaceSync view) {
        var panel = active.get();
        if (panel != null) panel.view = view;
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        long now = System.currentTimeMillis();
        if (now >= refresh) {
            ClientPacketDistributor.sendToServer(new RaceSync.Request(""));
            refresh = now + 1000;
        }
        buttons.clear();
        if (view == null) {
            g.text(font,"Reading your lineage...",8,8,Codex.MUTED,false);
            return;
        }
        g.text(font,view.race(),7,6,Codex.GOLD,true);
        int half = width/2;
        for (int i=0;i<2;i++) {
            boolean selected = evolution == (i==1);
            int x = i*half+4;
            g.fill(x,20,x+half-6,38,selected ? 0xff3b3020 : Codex.PANEL);
            if (selected) g.fill(x,37,x+half-6,38,Codex.GOLD);
            g.text(font,i==0 ? "Intrinsic skills" : "Evolutions",x+5,25,selected ? Codex.GOLD : Codex.CREAM,false);
        }
        g.enableScissor(0,TOP,width,height);
        int y = TOP-scroll;
        boolean empty = true;
        for (var row : view.rows()) {
            if (row.id().isEmpty() != evolution) continue;
            empty = false;
            boolean ready = row.state().equals("Unlock"), learned = row.state().equals("Learned");
            int accent = ready ? Codex.GOLD : learned ? GREEN : evolution ? Codex.EDGE : Codex.MUTED;
            int right = width-8, x = right-56;
            int titleW = evolution ? width-26 : x-16;
            var title = Component.literal(row.title());
            var detail = Component.literal(row.detail());
            int below = y+6+Math.max(12,font.wordWrapHeight(title,titleW))+3;
            int bottom = below+font.wordWrapHeight(detail,width-26)+(row.percent()>=0 ? 12 : 6);
            g.fill(5,y,right,bottom,Codex.PANEL);
            g.fill(5,y,7,bottom,accent);
            g.textWithWordWrap(font,title,12,y+6,titleW,accent,false);
            if (!evolution) {
                if (ready) {
                    boolean hover = my >= TOP && Codex.inside(mx,my,x,y+2,54,15);
                    g.fill(x,y+2,x+54,y+17,hover ? 0xff77582a : 0xff48351b);
                    buttons.add(new Button(y+2,row.id()));
                }
                g.text(font,row.state(),x+(54-font.width(row.state()))/2,y+6,accent,false);
            }
            g.textWithWordWrap(font,detail,12,below,width-26,Codex.CREAM,false);
            if (row.percent() >= 0) {
                g.fill(12,bottom-7,right-6,bottom-4,0xff493a30);
                g.fill(12,bottom-7,12+(right-18)*row.percent()/100,bottom-4,row.percent()==100 ? GREEN : Codex.GOLD);
            }
            y = bottom+4;
        }
        if (empty) g.textWithWordWrap(font,Component.literal(evolution ? "No further evolution is available for this form." :
            "No intrinsic skills available for this form."),8,TOP+8,width-16,Codex.MUTED,false);
        g.disableScissor();
        max = Math.max(0,y+scroll-height);
        scroll = Math.min(scroll,max);
        if (max > 0) {
            int h = height-TOP, bar = Math.max(10,h*h/(h+max)), top = TOP+(h-bar)*scroll/max;
            g.fill(width-4,top,width-2,top+bar,Codex.GOLD);
        }
    }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
        if (e.button()!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) return false;
        if (e.y()>=20 && e.y()<38) {
            evolution = e.x()>=width/2;
            scroll = 0;
            buttons.clear();
            return true;
        }
        if (e.y()>=TOP) for (Button b : buttons) {
            if (Codex.inside(e.x(),e.y(),width-64,b.y,54,15)) {
                ClientPacketDistributor.sendToServer(new RaceSync.Request(b.id));
                return true;
            }
        }
        return false;
    }

    @Override public boolean mouseScrolled(double x,double y,double sx,double sy) {
        scroll = Math.clamp(scroll-(int)Math.signum(sy)*26,0,max);
        return true;
    }
}
