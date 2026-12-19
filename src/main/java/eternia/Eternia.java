package eternia;

import net.neoforged.fml.common.Mod;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;

@Mod("eternia")
public final class Eternia {
    public Eternia(IEventBus bus) {
        new eternia.artisans.Artisans(bus);
        new com.eternia.glory.GloryMod(bus);
        new com.eternia.dungeons.EterniaDungeons(bus);
        eternia.life.Souls.register(bus);
        new eternia.creature.Creatures(bus);
        eternia.forging.Forging.register(bus);
        eternia.artisans.Daps.install();
        eternia.dev.Smoke.install();
        NeoForge.EVENT_BUS.addListener(eternia.artisans.Pathways::register);
    }
}
