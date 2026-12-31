package eternia.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Part of the launch test in {@link eternia.land.LandTest} that needs the inside of this package: local climate against a drought, and a volcano put to sleep. */
public final class WeatherCheck {
    private WeatherCheck() {}
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }
    public static void run(ServerLevel l, BlockPos at) {
        var before = Disasters.climate(l);
        try {
            Disasters.begin(l, Disasters.Climate.DROUGHT); check(Influences.felt(l, at) == Disasters.Climate.DROUGHT, "no drought to begin with");
            Influences.sustain(l, "check", "check", at, 128, 0, .9f, 60_000); check(Influences.felt(l, at) == Disasters.Climate.NONE, "a wet place still feels the drought"); check(Influences.felt(l, at.offset(300, 0, 0)) == Disasters.Climate.DROUGHT, "the drought is over everywhere");
        } finally { Influences.remove(l, "check"); Disasters.begin(l, before); }
        var s = new Volcanoes.Site(); s.at = at.offset(20, 5, 0); s.size = 5; s.active = true; s.until = l.getGameTime() + 40000; s.next = l.getGameTime() + 5; Volcanoes.sites(l).add(s);
        try {
            double awake = eternia.land.Lands.tap(l, at); check(Math.abs(awake - 1e6) < 1, "a waking volcano gives " + awake); check(s.next >= l.getGameTime() + 1200 && s.until <= l.getGameTime() + 6000, "it is not vented");
            Volcanoes.lull(l, at, 128, 40); check(!s.active && s.until >= l.getGameTime() + 40L * Volcanoes.DAY, "it does not sleep"); double asleep = eternia.land.Lands.tap(l, at); check(Math.abs(asleep - 5e5) < 1, "a sleeping volcano gives " + asleep);
            check(eternia.land.Lands.tap(l, at.offset(100, 0, 0)) == 0, "heat without a volcano");
        } finally { Volcanoes.sites(l).remove(s); }
    }
}
