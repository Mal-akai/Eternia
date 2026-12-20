package eternia.progress;

import java.util.List;
import eternia.client.EterniaUi;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** Client only: the last state the server sent, the keys, and the ability bar on the HUD. */
public final class ProgressClient {
    private ProgressClient() {}
    static volatile ProgressSync state = new ProgressSync(0, List.of(), List.of("", "", ""), List.of(0, 0, 0), List.of(0, 0, 0), 0, 0, 0, false);
    static long receivedAt;

    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("eternia", "abilities"));
    static final KeyMapping TREE = new KeyMapping("key.eternia.skill_tree", com.mojang.blaze3d.platform.InputConstants.KEY_K, CATEGORY);
    static final KeyMapping[] CAST = {
        new KeyMapping("key.eternia.ability_1", com.mojang.blaze3d.platform.InputConstants.KEY_R, CATEGORY),
        new KeyMapping("key.eternia.ability_2", com.mojang.blaze3d.platform.InputConstants.KEY_G, CATEGORY),
        new KeyMapping("key.eternia.ability_3", com.mojang.blaze3d.platform.InputConstants.KEY_V, CATEGORY)};

    static void install(IEventBus bus) {
        bus.addListener((RegisterKeyMappingsEvent e) -> { e.register(TREE); for (var k : CAST) e.register(k); });
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(ProgressClient::keys);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(ProgressClient::hud);
        if (Boolean.getBoolean("eternia.smoke")) net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(eternia.dev.SmokeClient::tick);
    }

    /** Launch-test view of what the client was told it owns. */
    public static java.util.List<String> ownedForTest() { return state.nodes(); }

    static void receive(ProgressSync s) { state = s; receivedAt = System.currentTimeMillis(); }

    private static void keys(ClientTickEvent.Post e) {
        var mc = Minecraft.getInstance();
        if (mc.player == null) return;
        while (TREE.consumeClick()) {
            if (Boolean.getBoolean("eternia.smoke")) org.slf4j.LoggerFactory.getLogger("EterniaSmoke").info("Eternia smoke: skill tree key pressed (screen open: {})", mc.gui.screen() != null);
            if (mc.gui.screen() == null) mc.gui.setScreen(new TreeScreen());
        }
        for (int i = 0; i < CAST.length; i++)
            while (CAST[i].consumeClick()) if (mc.gui.screen() == null) ClientPacketDistributor.sendToServer(new ProgressAction(ProgressAction.CAST, "", i));
    }

    /** Shared Eternia brass medallions; small windows place the strip above vanilla HUD. */
    private static void hud(RenderGuiLayerEvent.Post e) {
        if (!e.getName().equals(VanillaGuiLayers.HOTBAR)) return;
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.isSpectator() || mc.gui.hud.isHidden()) return;
        var s = state;
        boolean any = false;
        for (String id : s.slots()) any |= !id.isEmpty();
        if (!any) return;
        GuiGraphicsExtractor g = e.getGuiGraphics();
        int size=24, step=28, totalW=s.slots().size()*step-4;
        int x=g.guiWidth()/2+98, y=g.guiHeight()-28;
        if(x+totalW+4>g.guiWidth()) { x=(g.guiWidth()-totalW)/2; y=g.guiHeight()-76; }
        double elapsed = Math.max(0,(System.currentTimeMillis()-receivedAt)/50.0);
        for(int i=0;i<s.slots().size();i++) {
            int bx=x+i*step;
            var a=Abilities.ALL.get(s.slots().get(i));
            String branch=a==null?"body":switch(a.fuel()) {case STAMINA->"force";case MANA->"magika";case TAO->"soul";};
            int color=a==null?EterniaUi.LOCK:EterniaUi.accent(branch);
            EterniaUi.medallion(g,bx,y,branch,a==null?EterniaUi.LOCK:EterniaUi.BRASS,color,a!=null);
            if(a==null)g.fill(bx+4,y+4,bx+20,y+20,EterniaUi.WELL);
            else {
                int total=s.cooldownTotal().get(i), left=(int)Math.max(0,s.cooldownLeft().get(i)-elapsed);
                if(total>0&&left>0) {
                    int h=Math.min(size-4,(int)((long)(size-4)*left/total));
                    if(h>0)g.fill(bx+2,y+size-2-h,bx+size-2,y+size-2,0xbb000000);
                    g.centeredText(mc.font,String.valueOf((left+19)/20),bx+size/2,y+8,EterniaUi.IVORY);
                }
            }
            String key=CAST[i].getTranslatedKeyMessage().getString();
            while(key.length()>1&&mc.font.width(key)>size-2)key=key.substring(0,key.length()-1);
            g.centeredText(mc.font,key,bx+size/2,y-10,EterniaUi.IVORY);
        }
    }
}
