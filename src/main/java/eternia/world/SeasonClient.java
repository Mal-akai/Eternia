package eternia.world;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BiomeTags;

/** Applies the synced season on the client and redraws terrain colours when the look changes. */
final class SeasonClient {
    private SeasonClient() {}
    static int lastSeason = -1, lastClimate = -1, lastStage = -1;

    static void receive(SeasonSync s) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        SeasonClock.CLIENT.clear();
        mc.level.registryAccess().lookupOrThrow(Registries.BIOME).listElements()
            .filter(h -> h.is(BiomeTags.IS_OVERWORLD)).forEach(h -> SeasonClock.CLIENT.add(h.value()));
        SeasonClock.clientOffset = s.offset(); SeasonClock.clientCapital=s.capital();
        SeasonClock.clientSeason = s.season(); SeasonClock.clientProgress = s.progress(); SeasonClock.clientClimate = s.climate();
        SeasonClock.clientDay = s.day(); SeasonClock.clientClimateLeft = s.climateLeftMs(); SeasonClock.clientFault = s.fault();
        SeasonClock.clientFaultEdge = s.faultEdge(); SeasonClock.clientActivity = s.activity(); SeasonClock.clientInfluence = s.influence(); SeasonClock.clientBody = s.body(); SeasonClock.clientSoil = s.soil();
        // Repaint chunk colours when the season, the climate event or a third of the season changes, not every sync.
        int stage = (int) (s.progress() * 3);
        if (s.season() != lastSeason || s.climate() != lastClimate || stage != lastStage) {
            boolean first = lastSeason < 0;
            lastSeason = s.season(); lastClimate = s.climate(); lastStage = stage;
            if (!first && mc.levelExtractor != null) mc.levelExtractor.allChanged();
        }
    }
}
