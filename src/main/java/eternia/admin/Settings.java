package eternia.admin;

import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;

/** Everything about the world that is either on or off, one click each. */
enum Settings {
    PVP("Players can hurt each other", "Off: nobody can fight anybody, except in a **/duel**.", GameRules.PVP),
    KEEP_INVENTORY("Keep everything when you die", "On: no body to fetch, no Soul Run, {-no looting}.", GameRules.KEEP_INVENTORY),
    MONSTERS("Monsters appear", "Off: no new monsters in the wild.", GameRules.SPAWN_MONSTERS),
    MOB_DAMAGE("Creatures break blocks", "Creepers, Endermen, dragons and more. Off also {-stops villagers farming}.", GameRules.MOB_GRIEFING),
    TNT("TNT explodes", "Off: lit TNT does nothing.", GameRules.TNT_EXPLODES),
    DISASTERS("Disasters happen by themselves", "Earthquakes, volcanoes, droughts and hard winters.", s -> eternia.world.Seasons.state(s.overworld()).disasters, (s, on) -> { var st = eternia.world.Seasons.state(s.overworld()); st.disasters = on; st.setDirty(); }),
    DISASTER_BUILDS("Disasters break buildings", "Off: quakes and volcanoes only change natural land.", s -> eternia.world.Seasons.state(s.overworld()).wreckBuilds, (s, on) -> { var st = eternia.world.Seasons.state(s.overworld()); st.wreckBuilds = on; st.setDirty(); }),
    POWERS("Abilities can cause disasters", "And turn the seasons.", s -> eternia.world.Seasons.state(s.overworld()).powers, (s, on) -> { var st = eternia.world.Seasons.state(s.overworld()); st.powers = on; st.setDirty(); }),
    TIME("Time passes", "Off: the sun stands still.", GameRules.ADVANCE_TIME),
    WEATHER("Weather changes", "Off: it stays as it is now.", GameRules.ADVANCE_WEATHER),
    WHITELIST("Only invited players can join", "Invite with **Invite a player** below. {-Everyone else who is here now is sent out.}", MinecraftServer::isUsingWhitelist, (s, on) -> { s.setUsingWhitelist(on); s.kickUnlistedPlayers(); }),
    TRAIL("Remember who changes what", "{-Off: griefing can't be undone.} Keeps " + Trail.DAYS + " days.", s -> Trail.on(), (s, on) -> { Staff.of(s).data.putBoolean("noTrail", !on); Staff.of(s).setDirty(); Trail.on(on); });

    final String title, hint; private final Predicate<MinecraftServer> get; private final BiConsumer<MinecraftServer, Boolean> set;
    Settings(String title, String hint, Predicate<MinecraftServer> get, BiConsumer<MinecraftServer, Boolean> set) { this.title = title; this.hint = hint; this.get = get; this.set = set; }
    Settings(String title, String hint, GameRule<Boolean> rule) { this(title, hint, s -> s.overworld().getGameRules().get(rule), (s, on) -> s.overworld().getGameRules().set(rule, on, s)); }
    String id() { return name().toLowerCase(Locale.ROOT); }
    boolean on(MinecraftServer s) { return get.test(s); }
    void set(MinecraftServer s, boolean on) { set.accept(s, on); }
    /** A list of invited players only exists on a real server. */
    boolean here(MinecraftServer s) { return this != WHITELIST || s.isDedicatedServer(); }
}
