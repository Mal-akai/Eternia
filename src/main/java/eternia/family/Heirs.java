package eternia.family;

import eternia.artisans.PlayerPoints;
import eternia.creation.Creation;
import eternia.family.Kin.Person;
import eternia.family.Kin.Score;
import eternia.family.Kin.Stage;
import eternia.look.Self;
import eternia.text.Voice;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Playing on as your child (GOD/Noxys, 2 Jan 2027: "maybe you can even play as your kid if you perm die or something or rp
 * die"). An ordinary death changes nothing. Only when a character is gone for good (the Final Draught, /family end, an
 * admin, or any death while the server is set to mortal) does a child of theirs take over: their face, race, traits and
 * scores, with the parent's gift, belongings and home.
 */
public final class Heirs {
    private Heirs() {}
    private static final String FATAL = "vesperFinalPending";
    /** The body stat each score trains: see {@link PlayerPoints#grantRank}. */
    private static final int[] STAT = {2, 0, 3, 5, 6, 4};
    private static final Map<UUID, Long> SURE = new HashMap<>();

    static void listen(IEventBus game) {
        game.addListener((PlayerEvent.PlayerRespawnEvent e) -> { if (!e.isEndConquered() && e.getEntity() instanceof ServerPlayer p && !Creation.pending(p) && Kin.of(p.level().getServer()).mortal) fatal(p); });
    }
    /** This character's story ends. What happens then is settled a moment later, see {@link #pass}. */
    static void fatal(ServerPlayer p) { PlayerPoints.journal(p).putBoolean(FATAL, true); PlayerPoints.save(p); }

    /** Everybody who could carry on, the one who would come first. Somebody chosen, then children before grandchildren, the oldest first. */
    static List<Person> heirs(Kin k, Person me) {
        var out = new ArrayList<Person>();
        for (var c : k.all.values()) if (c.player == null && !c.gone && c.stage().ordinal() >= Stage.CHILD.ordinal() && k.above(me, c)) out.add(c);
        out.sort(java.util.Comparator.comparing((Person c) -> c.id != me.heir).thenComparing(c -> !c.child(me.id)).thenComparing(c -> -c.age));
        return out;
    }
    static String choose(ServerPlayer p, int id) {
        var k = Kin.of(p.level().getServer()); var me = Kin.me(p); var c = heirs(k, me).stream().filter(x -> x.id == id).findFirst().orElse(null);
        if (c == null) return "Only a child or grandchild of yours who is **at least a child**, not a baby or toddler.";
        me.heir = id; k.setDirty(); return "If your story ends, **" + c.name + "** carries on.";
    }
    /** The player ends their own character. Asks twice. */
    static String end(ServerPlayer p) {
        if (Creation.pending(p)) return "Your story has not begun.";
        var heirs = heirs(Kin.of(p.level().getServer()), Kin.me(p)); long now = p.level().getServer().getTickCount();
        if (SURE.getOrDefault(p.getUUID(), -1L) < now) {
            SURE.put(p.getUUID(), now + 400);
            Voice.DANGER.say("End this character for good?", heirs.isEmpty() ? "{-You have no child who could carry on.} You start again **as a new soul, with nothing**."
                : "You play on as **" + heirs.getFirst().name + "**. Things, money and home stay. {-Levels, skills and ranks are gone.}").button("END IT", "/family end").to(p);
            return null;
        }
        SURE.remove(p.getUUID()); fatal(p); return null;
    }

    /** The character is gone. True if a child carried on; false means a new soul, as always. */
    public static boolean pass(ServerPlayer p) {
        var s = p.level().getServer(); var k = Kin.of(s); var me = Kin.known(p); if (me == null) return false;
        me = Kin.me(p); var all = heirs(k, me);
        if (all.isEmpty()) return false;
        var c = all.getFirst(); var j = PlayerPoints.journal(p);
        String gift = j.getStringOr("mythic", ""); if (gift.isEmpty()) gift = j.getStringOr("package", "");
        ended(p); Bodies.leave(s, c); if (!c.trip.isEmpty()) c.trip = ""; Work.empty(p, c);
        // The years pass for the whole family, until the heir is grown up.
        long years = Math.max(0, (long) Stage.ADULT.day * Kin.DAY - c.age); c.age += years;
        if (years > 0) for (var x : k.all.values()) if (x != c && !x.gone && x.player == null && k.above(me, x)) { x.age += years; if (Bodies.body(s, x) instanceof eternia.folk.Citizen b) Bodies.dress(s, k, x, b); }
        c.own = false; c.player = p.getUUID(); c.body = c.boss = null; k.setDirty();
        PlayerPoints.reincarnate(p, true);
        Self.set(p, new Self(c.look & ~(1 << 24), c.size > 1 ? Self.TALL : Self.NORMAL, c.name, c.traits, c.genes, Self.FREE));
        Creation.inherit(p, c.race, c.blood, gift, calling(c));
        for (var x : Score.values()) for (int i = Math.min(4, c.mod(x)); i > 0; i--) PlayerPoints.grantRank(p, STAT[x.ordinal()]);
        var l = Bodies.level(s, c.homeDim);
        if (l != null && !c.home.equals(net.minecraft.core.BlockPos.ZERO)) p.teleportTo(l, c.home.getX() + .5, c.home.getY(), c.home.getZ() + .5, Set.of(), 0, 0, false);
        p.setHealth(p.getMaxHealth());
        Voice.STORY.say("You are " + c.name + " now", "**" + me.name + "** is gone. " + (years > 0 ? "The years passed, and you grew up. " : "") + "You are " + Family.born(c).replace("**A ", "**a ") + " {+Their things, their money and their gift are yours.}").to(p);
        for (var o : s.getPlayerList().getPlayers()) if (o != p) Voice.CITY.say("A new name in an old house", "**" + me.name + "** is gone. **" + c.name + "** carries on.").to(o);
        FamilyNet.refresh(p);
        return true;
    }
    /** The background that fits what they are best at. */
    private static String calling(Person c) {
        int best = 0; for (int i = 1; i < 6; i++) if (c.scores[i] > c.scores[best]) best = i;
        return c.job.equals("farm") ? "farmer" : new String[] {"warrior", "rogue", "guard", "scholar", "hunter", "adventurer"}[best];
    }
    /** What the family remembers of a character who is gone: a name in the tree. */
    public static void ended(ServerPlayer p) {
        var k = Kin.of(p.level().getServer()); var me = Kin.known(p); if (me == null) return;
        if (k.spouse(me) instanceof Person b) b.spouse = 0; me.spouse = 0;
        me.gone = true; me.player = null; k.coming.removeIf(x -> x.mum() == me.id || x.dad() == me.id); k.setDirty();
    }
}
