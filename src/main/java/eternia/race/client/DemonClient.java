package eternia.race.client;

import eternia.race.DemonLook;
import eternia.vfx.PoseHolder;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/**
 * A demon wearing a creature: everyone sees only the creature, moving exactly as the demon does. The demon itself looks
 * out through its eyes, so the body is not drawn in first person and never catches the crosshair ({@code WornBodyMixin}).
 */
@EventBusSubscriber(modid = "eternia", value = Dist.CLIENT)
public final class DemonClient {
    private DemonClient() {}
    static final ContextKey<Boolean> INSIDE = new ContextKey<>(HalfDragonClient.id("possessing"));
    /** Bodies worn this tick, by entity id. */
    private static final Set<Integer> WORN = new HashSet<>();

    @SubscribeEvent static void state(RegisterRenderStateModifiersEvent e) {
        e.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override public <T extends Avatar & net.minecraft.client.entity.ClientAvatarEntity> void accept(T avatar, AvatarRenderState state) {
                var look = avatar.getExistingDataOrNull(DemonLook.TYPE);
                // Inside a creature, or inside another player: only the body shows, and no weapon floats above it.
                if (look != null && look.host() >= 0 || avatar.getVehicle() instanceof Player && !eternia.race.Knack.rides(avatar)) state.setRenderData(INSIDE, true);
            }
        });
    }

    @SubscribeEvent static void draw(RenderLivingEvent.Pre<?, ?, ?> e) {
        LivingEntityRenderState s = e.getRenderState();
        if (s.getRenderData(INSIDE) != null || s instanceof PoseHolder h && hidden(h.eternia$entity())) e.setCanceled(true);
    }

    @SubscribeEvent static void tick(ClientTickEvent.Post e) {
        var level = Minecraft.getInstance().level;
        if (level == null) { WORN.clear(); DemonLook.wornHere = -1; return; }
        Set<Integer> now = new HashSet<>();
        int mine = -1;
        for (var p : level.players()) {
            var look = p.getExistingDataOrNull(DemonLook.TYPE);
            if (look == null || look.host() < 0 || !(level.getEntity(look.host()) instanceof LivingEntity body)) continue;
            now.add(look.host());
            if (p == Minecraft.getInstance().player) mine = look.host();
            body.noPhysics = true;
            body.setPos(p.getX(), p.getY(), p.getZ());
            body.xo = body.xOld = p.xo; body.yo = body.yOld = p.yo; body.zo = body.zOld = p.zo;
            body.setYRot(p.getYRot()); body.yRotO = p.yRotO;
            body.setXRot(p.getXRot()); body.xRotO = p.xRotO;
            body.yHeadRot = p.yHeadRot; body.yHeadRotO = p.yHeadRotO;
            body.yBodyRot = p.yBodyRot; body.yBodyRotO = p.yBodyRotO;
        }
        DemonLook.wornHere = mine;
        for (int id : WORN) if (!now.contains(id) && level.getEntity(id) instanceof LivingEntity body) { body.noPhysics = false; body.setPos(body.position()); }
        WORN.clear(); WORN.addAll(now);
    }

    /** The player is looking out of this body. */
    private static boolean hidden(int id) { return id >= 0 && id == DemonLook.wornHere && Minecraft.getInstance().options.getCameraType().isFirstPerson(); }
}
