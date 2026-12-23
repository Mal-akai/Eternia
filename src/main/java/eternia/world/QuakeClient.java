package eternia.world;

import net.minecraft.client.Minecraft;

/** Shakes the camera during an earthquake, scaled by the player's own "screen effect" setting. */
final class QuakeClient {
    private QuakeClient() {}
    static float strength; static long until;
    static void install() {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(QuakeClient::shake);
    }
    static void receive(Quake q) {
        strength = q.strength();
        until = System.currentTimeMillis() + q.ticks() * 50L;
    }
    static void shake(net.neoforged.neoforge.client.event.ViewportEvent.ComputeCameraAngles e) {
        long now = System.currentTimeMillis();
        if (strength <= 0 || now > until) return;
        double scale = Minecraft.getInstance().options.screenEffectScale().get();
        float fade = Math.min(1f, (until - now) / 1500f);
        float s = (float) (strength * scale * fade);
        double t = now / 1000.0;
        e.setPitch(e.getPitch() + (float) (Math.sin(t * 37) * .9 + Math.sin(t * 23.1) * .5) * s);
        e.setYaw(e.getYaw() + (float) (Math.sin(t * 29.7) * .7) * s);
        e.setRoll(e.getRoll() + (float) (Math.sin(t * 41.3) * .6) * s);
    }
}
