package eternia.look;

import eternia.dev.Mock;
import eternia.folk.Look;
import eternia.progress.PowerRarity;
import eternia.race.RaceLook;
import java.util.EnumMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Launch test: what a player may make of themselves at the mirror, and what they can't. CI requires "characters OK". */
public final class SelfTest {
    private SelfTest() {}
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }

    public static String test(ServerLevel l) {
        ServerPlayer p = null, q = null;
        try {
            for (String suit : new String[] {"king", "guard", "royalguard", "regal"}) check(Look.of(Self.allowed(new Look(1, 1, 1, 1, 0, Look.suit(suit), 15, true, 3).pack())).equals(new Look(1, 1, 1, 1, 0, 0, 0, false, 0)), "anybody can dress as " + suit);
            for (int suit : Self.SUITS) { int look = new Look(7, 6, 9, 5, 3, suit, 11, false, 0).pack(); check(Self.allowed(look) == look, "a look was changed: " + Look.SUITS[suit]); }
            check(Self.allowed(-5) == Self.OWN_SKIN && Self.clean("  §cMira \n{+x}  O'Neil-Ray 7 ").equals("cMira x O'Neil-Ray") && Self.clean("x").isEmpty() && Self.clean("a".repeat(90)).length() == Self.LONGEST, "names or skins get through");

            var r = RandomSource.create(7);
            var seen = new EnumMap<PowerRarity, Integer>(PowerRarity.class);
            for (int i = 0; i < 20000; i++) for (var g : Gene.list(Gene.roll(r))) seen.merge(g.rarity, 1, Integer::sum);
            check(seen.size() == PowerRarity.values().length && seen.get(PowerRarity.RARE) > seen.get(PowerRarity.EPIC) && seen.get(PowerRarity.EPIC) > seen.get(PowerRarity.LEGENDARY) && seen.get(PowerRarity.LEGENDARY) > seen.get(PowerRarity.TRANSCENDENT), "genes by rarity " + seen);
            for (var g : Gene.values()) { int n = Gene.with(0, g.part, g); check(Gene.of(n, g.part) == g && Gene.list(n).size() == 1 && Gene.seen(Gene.hide(n, 7), g.part) == null && Gene.of(Gene.hide(n, 7), g.part) == g, g + " is lost"); }
            for (int i = 0; i < 64; i++) check(Gene.otherEye(r.nextInt(), i % 6) != i % 6, "two eyes of one colour");
            int mum = Gene.with(0, Gene.Part.HAIR, Gene.VOID_HAIR), dad = Gene.with(0, Gene.Part.EYES, Gene.ECLIPSE_EYES), hers = 0, both = 0;
            for (int i = 0; i < 300; i++) { int child = Gene.child(mum, dad, r); if (Gene.of(child, Gene.Part.HAIR) == Gene.VOID_HAIR) hers++; if (Gene.list(child).contains(Gene.VOID_HAIR) && Gene.list(child).contains(Gene.ECLIPSE_EYES)) both++; }
            check(hers > 150 && hers < 250 && both > 80, "children got her hair " + hers + " times, both " + both);

            var at = l.getRespawnData().pos();
            p = Mock.join(l, "mirror", at.getX(), 300, at.getZ()); q = Mock.join(l, "mirror2", at.getX(), 300, at.getZ());
            Self.open(p); int genes = Self.of(p).genes(); check(Self.of(p).rolls() == 1, "no genes at birth");
            int look = new Look(2, 3, 4, 1, 0, Look.suit("gown"), 5, false, 0).pack(), two = Trait.STURDY.bit() | Trait.THRIFTY.bit();
            double health = p.getMaxHealth();
            Self.choose(p, new Self(look, Self.TALL, "Mira", Trait.STURDY.bit(), 0, 0), 1);
            check(!Self.of(p).made(), "one trait was enough");
            Self.choose(p, new Self(look, Self.TALL, "Mira", two, -1, 99), 1);
            check(Self.of(p).equals(new Self(look, Self.TALL, "Mira", two, Gene.hide(genes, 7), 1)) && p.getMaxHealth() == health + 2 && p.getScale() > 1.04 && (p.getData(RaceLook.STYLE) & 3) == 1, "the mirror made " + Self.of(p));
            Self.choose(p, new Self(-1, Self.NORMAL, "Mira", Trait.LUCKY.bit() | Trait.SWIFT.bit(), 0, 1), 4);
            check(Self.of(p).traits() == two && Self.of(p).look() == -1 && p.getData(RaceLook.STYLE) == 1, "traits changed, or a human grew horns");
            Self.choose(q, new Self(look, 1, "mira", two, 0, 1), 0);
            check(Self.of(q).name().isEmpty() && Self.of(q).made(), "two players with one name");
            Self.roll(p); Self.roll(p); int last = Self.of(p).genes(); Self.roll(p);
            check(Self.of(p).rolls() == Self.FREE && Self.of(p).genes() == last, "rolls without God Coins: " + Self.of(p).rolls());
            p = Mock.again(p);
            check(Self.of(p).name().equals("Mira") && Self.name(p).equals("Mira") && p.getAttribute(Attributes.MAX_HEALTH).hasModifier(net.minecraft.resources.Identifier.fromNamespaceAndPath("eternia", "trait_sturdy")), "forgotten after leaving");
            Self.forget(p); check(!Self.of(p).made() && p.getMaxHealth() == health, "a new soul is still somebody");
            return "characters OK: " + Self.SUITS.size() + " outfits, " + Trait.ALL.size() + " traits, " + Gene.values().length + " genes";
        } catch (Throwable t) { eternia.dev.Smoke.LOG.error("characters", t); return "characters FAILED: " + t.getMessage(); }
        finally { if (p != null) Mock.leave(p); if (q != null) Mock.leave(q); }
    }
}
