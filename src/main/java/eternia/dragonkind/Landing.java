package eternia.dragonkind;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;

@EventBusSubscriber(modid = "eternia",value=Dist.CLIENT)
public final class Landing {
    private static long sampled=Long.MIN_VALUE;
    private static double strength;
    @SubscribeEvent public static void camera(ViewportEvent.ComputeCameraAngles event){
        var viewer=event.getCamera().entity();
        if(viewer==null)return;
        double option=Minecraft.getInstance().options.damageTiltStrength().get();
        if(option<=0)return;
        if(viewer instanceof net.minecraft.client.player.AbstractClientPlayer p){
            var camera=Minecraft.getInstance().options.getCameraType();
            double lean=camera.isFirstPerson()?.18:camera.isMirrored()?-.34:.34;
            event.setRoll(event.getRoll()+(float)(option*lean*FlightView.bank(p,event.getPartialTick())
                +RollView.camera(p,event.getPartialTick())));
        }
        long now=viewer.level().getGameTime();
        if(now!=sampled){
            sampled=now;strength=0;
            for(var d:viewer.level().getEntitiesOfClass(InfernoDragon.class,viewer.getBoundingBox().inflate(30))){
                strength=Math.max(strength,d.shock(viewer));
            }
        }
        if(strength<=0)return;
        double phase=(now%100+event.getPartialTick())*Math.PI*.48;
        event.setPitch(event.getPitch()+(float)(strength*option*Math.sin(phase)));
        event.setRoll(event.getRoll()+(float)(strength*option*.55*Math.cos(phase)));
    }
}
