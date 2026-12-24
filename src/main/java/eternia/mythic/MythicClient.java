package eternia.mythic;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

/** Client only: the charge and strain meter on the right, and Aion's sense of distance. */
public final class MythicClient {
    private MythicClient() {}
    public static volatile MythicSync state = MythicSync.NONE;
    private static long receivedAt;

    public static void install() { NeoForge.EVENT_BUS.addListener(MythicClient::hud); }
    public static void receive(MythicSync s) { state = s; receivedAt = System.currentTimeMillis(); }

    static final int W = 130;

    private static void hud(RenderGuiLayerEvent.Post e) {
        if (!e.getName().equals(VanillaGuiLayers.HOTBAR)) return;
        var mc = Minecraft.getInstance();
        var s = state;
        var w = Mythic.ALL.get(s.ability());
        if (w == null || mc.player == null || mc.player.isSpectator() || mc.gui.hud.isHidden() || mc.getCameraEntity() != mc.player) return;
        GuiGraphicsExtractor g = e.getGuiGraphics();
        int x = g.guiWidth() - W - 6, y = g.guiHeight() - 116,   // above the ability keys
             color = 0xff000000 | w.color();
        g.fill(x - 3, y - 3, x + W + 3, y + 33, 0xb00b0f16);
        g.text(mc.font, w.name(), x, y, color, true);
        for (int i = 0; i < Strain.CHARGES; i++) {
            int bx = x + W - (Strain.CHARGES - i) * 9;
            g.fill(bx, y, bx + 7, y + 7, i < s.charges() ? color : 0xff2a2f38);
        }
        int percent = Strain.backlashPercent(s.strain());
        int heat = percent >= 60 ? 0xffff4455 : percent >= 25 ? 0xffffb040 : 0xff7fd08a;
        for (int i = 0; i < Strain.MAX; i++) g.fill(x + i * 13, y + 12, x + i * 13 + 12, y + 17, i < s.strain() ? heat : 0xff2a2f38);
        int left = s.readyTicks() - (int) ((System.currentTimeMillis() - receivedAt) / 50);
        String line = !s.ready().isEmpty() && left > 0 ? "Ready: " + Mythic.skill(s.ready()).name()
            : s.charges() == 0 ? "OVERCLOCK: always backlash" : "Strain " + s.strain() + ": " + percent + "% backlash";
        g.text(mc.font, mc.font.plainSubstrByWidth(line, W), x, y + 22, !s.ready().isEmpty() && left > 0 ? 0xffffffff : heat, true);
        if (w.id().equals(Distance.ID)) distance(mc, g);
    }

    /** Aion always knows how far away things are, and can tell when a wall is hollow behind. */
    private static void distance(Minecraft mc, GuiGraphicsExtractor g) {
        var hit = mc.player.pick(18, 1, false);
        if (hit.getType() == HitResult.Type.MISS || !(hit instanceof BlockHitResult b)) return;
        String text = String.format(java.util.Locale.ROOT, "%.1f m", hit.getLocation().distanceTo(mc.player.getEyePosition()));
        if (hollow(mc, b)) text += "  hollow behind";
        g.text(mc.font, text, g.guiWidth() / 2 + 8, g.guiHeight() / 2 + 6, 0xffb9c8ff, true);
    }

    /** Two open blocks in a row, one to four blocks behind the face you look at, under a roof (open sky is not a room). */
    private static boolean hollow(Minecraft mc, BlockHitResult b) {
        Vec3 in = Vec3.atLowerCornerOf(b.getDirection().getOpposite().getUnitVec3i());
        int open = 0;
        for (int i = 1; i <= 5; i++) {
            BlockPos q = BlockPos.containing(net.minecraft.world.phys.Vec3.atCenterOf(b.getBlockPos()).add(in.scale(i)));
            open = mc.level.getBlockState(q).isAir() && !mc.level.canSeeSky(q) ? open + 1 : 0;
            if (open == 2) return true;
        }
        return false;
    }
}
