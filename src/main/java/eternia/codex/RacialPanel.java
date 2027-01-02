package eternia.codex;

import eternia.creation.FirstBreath;
import eternia.race.Birth;
import eternia.race.Lineage;
import eternia.race.RaceSync;
import eternia.text.Emphasis;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public final class RacialPanel extends Screen {
    private static WeakReference<RacialPanel> active = new WeakReference<>(null);
    private static final int GREEN = 0xff93dbb6;
    private record Button(int y, String id) {}
    private final ArrayList<Button> buttons = new ArrayList<>();
    private RaceSync view;
    private boolean evolution;
    private int scroll, max;
    /** Where the two tabs start; the lineage card above them grows with its text. */
    private int tabs = 20;
    private int top() { return tabs+22; }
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
        tabs = lineage(g);
        final int TOP = top();
        int half = width/2;
        for (int i=0;i<2;i++) {
            boolean selected = evolution == (i==1);
            int x = i*half+4;
            g.fill(x,tabs,x+half-6,tabs+18,selected ? 0xff3b3020 : Codex.PANEL);
            if (selected) g.fill(x,tabs+17,x+half-6,tabs+18,Codex.GOLD);
            g.text(font,i==0 ? "Intrinsic skills" : "Evolutions",x+5,tabs+5,selected ? Codex.GOLD : Codex.CREAM,false);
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
            var detail = Emphasis.CHAT.of(row.detail());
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

    /** Who you are: species, subrace and what it gives. Returns the y just below the card. */
    private int lineage(GuiGraphicsExtractor g) {
        String race = view.race(), traits = "";
        if (Birth.humankind(race)) traits = Birth.traits(race) + "\n";
        if (race.equals(eternia.race.Lycan.LYCAN)) traits = "**Human by day**\n{+Every night the beast comes out:} stronger, faster, tougher\n{-You can't stop it}\n{-Gold hurts twice as much}\n**Cure:** a golden apple while you have Weakness\n";
        traits += Lineage.demon(race) + Lineage.dragon(race) + Lineage.beast(race);
        if (!eternia.race.Knack.about(race).isEmpty()) traits += eternia.race.Knack.about(race) + "\n";
        for (var kind : FirstBreath.KINDS)
            if (kind.id().equals(Birth.humankind(race) ? "human" : Lineage.base(race))) traits += kind.passive();
        var text = Emphasis.CHAT.of(traits.strip().replace("\n",", "));
        int h = 31 + (traits.isEmpty() ? 0 : font.wordWrapHeight(text,width-26)+3);
        g.fill(5,4,width-8,4+h,Codex.PANEL);
        g.fill(5,4,7,4+h,Codex.GOLD);
        int column = 14 + font.width("Subrace");
        g.text(font,"Species",12,8,Codex.MUTED,false);
        g.text(font,Lineage.species(race),12+column,8,Codex.GOLD,true);
        g.text(font,"Subrace",12,20,Codex.MUTED,false);
        String sub = Lineage.subrace(race) + (view.born().equals(race) ? "" : "  (born " + Lineage.subrace(view.born()) + ")");
        g.text(font,sub,12+column,20,Codex.CREAM,true);
        if (!traits.isEmpty()) g.textWithWordWrap(font,text,12,32,width-26,Codex.CREAM,false);
        return h + 8;
    }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
        if (e.button()!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) return false;
        if (e.y()>=tabs && e.y()<tabs+18) {
            evolution = e.x()>=width/2;
            scroll = 0;
            buttons.clear();
            return true;
        }
        if (e.y()>=top()) for (Button b : buttons) {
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
