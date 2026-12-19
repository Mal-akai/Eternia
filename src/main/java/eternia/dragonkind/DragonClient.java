package eternia.dragonkind;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = Dragonkind.ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class DragonClient {
    @SubscribeEvent public static void colors(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item event){
        for(var entry:Engine.eggs.entrySet()){
            String key=entry.getKey();if(key.endsWith("_nest"))continue;
            int stage=Profiles.AGES.indexOf(key.substring(key.lastIndexOf('_')+1));
            int[] c=switch(key.split("_")[0]){
                case "inferno" -> new int[]{0x912d22,0xffae36};
                case "glacial" -> new int[]{0x3387c3,0xc6ffff};
                case "withered" -> new int[]{0x351742,0xb367ef};
                case "tempest" -> new int[]{0x7798a6,0xd5efe7};
                case "light" -> new int[]{0xfff3c4,0xe79b25};
                case "water" -> new int[]{0x16465d,0x76d6d6};
                case "lightning" -> new int[]{0x665521,0xffe060};
                case "thunder" -> new int[]{0x384151,0xc3c8d5};
                case "acid" -> new int[]{0x5a671c,0xd4f14a};
                case "psychic" -> new int[]{0x57205f,0xf18cda};
                case "poison" -> new int[]{0x173e2c,0x8bc65a};
                default -> new int[]{0x765032,0xaace64};
            };
            int rgb=c[0],amount=96-stage*14;
            int base=(((rgb>>16)*(256-amount))>>8)<<16|((((rgb>>8)&255)*(256-amount))>>8)<<8|((rgb&255)*(256-amount)>>8);
            int spots=key.contains("_female_")?(c[1]>>1&0x7f7f7f)+0x7f7f7f:key.contains("_male_")?c[1]:(c[1]>>1&0x7f7f7f)+0x404040;
            event.register((stack,index)->0xff000000|(index==0?base:spots),entry.getValue().get());
        }
    }
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Dragonkind.INFERNO.get(), ctx -> new eternia.model.client.GeoRenderer<>(ctx, 2.0f));
    }
    // Breath beam visual: to be redrawn with the 26.3 render pipeline (old version used GeckoLib bone tracking).
}
