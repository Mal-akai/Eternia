package eternia.dragonkind;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

final class Pilot {
    static boolean braking;
    private static int duration;
    static void tick(LocalPlayer p){
        var mc=Minecraft.getInstance();var o=mc.options;
        if(!WingFlap.eligible(p)||mc.gui.screen()!=null||p.isShiftKeyDown()){
            braking=false;return;
        }
        boolean slow=o.keyDown.isDown();
        if(slow&&(!braking||p.tickCount%3==0))net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new WingFlap.Brake());
        duration=slow?(braking?Math.min(60,duration+1):1):0;
        braking=slow;
        if(slow){
            double drag=Aerobatics.drag(duration);
            p.setDeltaMovement(p.getDeltaMovement().multiply(drag,1-2.4*(1-drag),drag));
            return;
        }
        var v=p.getDeltaMovement();
        double angle=FlightPath.steer(v.x,v.z,p.getYRot(),p.getXRot());
        if(angle!=0){
            double c=Math.cos(angle),s=Math.sin(angle);
            p.setDeltaMovement(v.x*c-v.z*s,v.y,v.z*c+v.x*s);
        }
    }
}
