package eternia.settle.client;

import eternia.settle.Outline;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** The outline of a building while a Builder's Wand holds its plan: green where it fits, red where it does not. */
@EventBusSubscriber(modid = "eternia", value = Dist.CLIENT)
final class SettleView {
    private SettleView() {}
    @SubscribeEvent static void tick(ClientTickEvent.Post e) {
        var mc = Minecraft.getInstance(); if (mc.player == null || mc.level == null) return;
        var o = Outline.of(mc.player); if (o == null) return;
        int line = o.fits() ? 0xff6fe08a : 0xffe0604f, fill = o.fits() ? 0x2a6fe08a : 0x2ae0604f;
        for (var b : o.boxes()) Gizmos.cuboid(b, GizmoStyle.strokeAndFill(line, 2.5f, fill));
        if (o.door() != null) Gizmos.arrow(o.door().add(o.front()), o.door(), 0xffffd75e, 4);
    }
}
