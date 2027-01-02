package eternia.folk;

import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.npc.villager.AbstractVillager;

/** The door between the people of the cities and {@code eternia.family}: a spouse or a child is a {@link Citizen} whose days follow other rules. */
public final class Relatives {
    private Relatives() {}
    public interface Rules {
        /** Every tick of a relative who is not talking. {@code second} is true once a second. */
        void tick(ServerLevel l, Citizen c, boolean second);
        /** Whether this can hurt them. */
        boolean fights(Citizen c, DamageSource s);
        /** What can be asked of ordinary people beside their trade. Their ids begin with "heart:". */
        void menu(ServerPlayer p, AbstractVillager c, List<TalkSync.Option> out);
        void open(ServerPlayer p, Citizen c);
        void pick(ServerPlayer p, AbstractVillager c, String id);
        /** How many people who had this place have left it to marry. */
        int left(Citizen c, String slot);
    }
    public static Rules rules;

    public static TalkSync.Option option(String id, String label, String hint) { return new TalkSync.Option(id, label, hint); }
    /** A relative's page: no friendship under the picture, only what they say. */
    public static void show(ServerPlayer p, Citizen c, String title, String text, List<TalkSync.Option> options) { Talk.made(p, c, title, text, options); }
    /** Somebody of the city answers, with the usual questions under it or with others. */
    public static void say(ServerPlayer p, AbstractVillager c, String text) { Talk.show(p, c, text); }
    public static void say(ServerPlayer p, AbstractVillager c, String text, List<TalkSync.Option> options) { Talk.show(p, c, text, options, 0, 0); }
    public static void shut(ServerPlayer p, AbstractVillager c) { Talk.shut(p, c); if (c instanceof Citizen x) x.goodbye(p); }

    /** 0 to 3, as in {@link Bonds}. */
    public static int level(ServerPlayer p, AbstractVillager c) { return Bonds.level(p, Persona.of(c).key()); }
    public static boolean first(ServerPlayer p, AbstractVillager c, String what) { return Bonds.first(p, Persona.of(c).key(), what); }
    public static boolean done(ServerPlayer p, AbstractVillager c, String what) { return Bonds.done(p, Persona.of(c).key(), what); }
    /** More friendship, and what a new level brings. Returns the line to say. */
    public static String grown(ServerPlayer p, AbstractVillager c, int points, String line) { return Talk.grown(p, c, Persona.of(c), points, line); }

    public static String line(AbstractVillager c, String kind, ServerPlayer p) { return Persona.of(c).line(kind, c.getRandom(), Talk.you(p)); }
    public static String name(RandomSource r, String people) { return Persona.name(r, people); }
    public static String family(RandomSource r) { return Lines.pick(Lines.strings(Lines.at("names"), "family"), r); }
    public static String temper(RandomSource r) { return Lines.TEMPERS.get(r.nextInt(Lines.TEMPERS.size())); }
    public static String temper(String id) { return Lines.text(Lines.temper(id), "title"); }
    /** What somebody is called: their name, and the key their friendships are kept under. */
    public static Persona who(AbstractVillager c) { return Persona.of(c); }
    /** Name and trade, for the sign over a villager's head. */
    public static String called(AbstractVillager c) { var w = Persona.of(c); return w.name() + ", " + w.title(); }
    /** Somebody new to look at. */
    public static Look look(RandomSource r, boolean elf) { return Look.roll(r, new String[] {"tunic", "gown", "doublet", "aproned", "merchant"}[r.nextInt(5)], -1, elf, false, false); }

    // ---- for the launch test ----
    public static String talk(ServerPlayer p, AbstractVillager c) { Talk.open(p, c); return Talk.said(p); }
    public static String answer(ServerPlayer p, AbstractVillager c, String option) { Talk.pick(p, c.getId(), option); return Talk.said(p); }
    public static void hush(ServerPlayer p) { Talk.close(p); }
    public static void befriend(ServerPlayer p, AbstractVillager c, int points) { Bonds.add(p, Persona.of(c).key(), points); }
}
