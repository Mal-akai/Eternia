package eternia.dev;

import eternia.city.Capital;
import eternia.city.Citizens;
import eternia.city.CityPlan;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** A real client visit to a generated (and restarted) Veyr. Opt-in only. */
public final class VeyrLayoutTour {
    private VeyrLayoutTour() {}
    private record Shot(String name,double x,double z,double feet,float yaw,float pitch) {}
    private static final Shot[] SHOTS={
        new Shot("palace-throne",.5,-92.5,1.1,180,-6),
        new Shot("palace-council",17.5,-97.5,1,155,3),
        new Shot("palace-gallery",30.5,-97.5,7,145,3),
        new Shot("palace-kitchen",-21.5,-95.5,1,35,8),
        new Shot("bastion-exterior",-64.5,-87.5,1,180,-4),
        new Shot("bastion-watch",-64.5,-98.5,1.1,180,4),
        new Shot("bastion-training",-65.5,-101.5,1,270,4)
    };
    private static int t,shot;
    private static double startZ;
    public static void install(){NeoForge.EVENT_BUS.addListener(VeyrLayoutTour::tick);}
    private static void op(String s){SmokeClient.op(Minecraft.getInstance(),s);}
    private static void tick(ClientTickEvent.Post event){
        var mc=Minecraft.getInstance();var server=mc.getSingleplayerServer();
        if(mc.player==null||mc.level==null||server==null||!Capital.ready(server.overworld()))return;
        t++;
        int floor=Citizens.floor(server.overworld());
        if(t==1)Smoke.LOG.info("Veyr layout: real client joined the normal city");
        if(t==20)server.execute(()->eternia.creation.Creation.complete(server.getPlayerList().getPlayers().getFirst(),0,"warrior"));
        if(t==60){op("gamemode creative");op("weather clear");op("time set 3500");op("gamerule spawn_mobs false");op("disaster natural false");}
        if(t==100){mc.gui.setScreen(null);op("execute in minecraft:overworld run tp @s 0.5 "+(floor+1)+" -8.5 180 0");}
        if(t==145){startZ=mc.player.getZ();mc.options.keyUp.setDown(true);}
        if(t==185){mc.options.keyUp.setDown(false);Smoke.LOG.info("Veyr layout WALK {}: {} blocks",mc.player.getZ()<startZ-1?"OK":"FAILED",startZ-mc.player.getZ());}
        if(t<220)return;
        if(!mc.gui.hud.isHidden())mc.gui.hud.toggle();
        if(t%10==0)mc.gui.hud.getChat().clearMessages(true);
        int k=(t-220)%160;
        if(shot>=SHOTS.length){if(k==15){Smoke.LOG.info("Veyr layout TOUR OK");mc.stop();}return;}
        var s=SHOTS[shot];
        if(k==0){
            mc.gui.setScreen(null);
            int y=floor+CityPlan.grade((int)Math.floor(s.x),(int)Math.floor(s.z));
            op("execute in minecraft:overworld run tp @s "+s.x+" "+(y+s.feet)+" "+s.z+" "+s.yaw+" "+s.pitch);
        }
        if(k==110)Smoke.LOG.info("Eternia UI step {}",s.name);
        if(k==159)shot++;
    }
}
