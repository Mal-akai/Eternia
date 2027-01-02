package eternia.family;

import eternia.folk.Look;
import eternia.folk.Relatives;
import eternia.look.Gene;
import eternia.look.Self;
import eternia.look.Trait;
import eternia.maker.Made;
import eternia.race.Birth;
import eternia.race.Physiology;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Every family of the world: who somebody is, who their parents are, and what became of them. Players are in it too. */
public final class Kin extends SavedData {
    private static final SavedDataType<Kin> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath("eternia", "families"), Kin::new, CompoundTag.CODEC.xmap(Kin::load, Kin::save), null);
    public static final int DAY = 24000;

    /** How old they are. Somebody grows only while a player of their family is online. PROVISIONAL days (Claude's draft). */
    public enum Stage {
        BABY("baby", 0, .34), TODDLER("toddler", 1, .44), CHILD("child", 3, .56), TEEN("teenager", 7, .78), ADULT("grown up", 10, 1);
        public final String word; public final int day; final double size;
        /** After "your child, ". */
        String after() { return this == CHILD ? "still small" : word; }
        Stage(String word, int day, double size) { this.word = word; this.day = day; this.size = size; }
        static Stage of(long age) { var s = BABY; for (var x : values()) if (age >= (long) x.day * DAY) s = x; return s; }
    }
    /** The six scores of D&D, each from 3 to 20, and the work that asks for it. */
    public enum Score {
        STR("Strength", "hits harder"), DEX("Dexterity", "hunts better"), CON("Constitution", "takes more"), INT("Intelligence", "finds more in the deep"), WIS("Wisdom", "gathers more"), CHA("Charisma", "comes home with better stories");
        public final String title, use; Score(String title, String use) { this.title = title; this.use = use; }
    }

    public static final class Person {
        public int id, look, genes, traits, mum, dad, spouse, heir, twin;
        public String name = "", temper = "cheerful", race = "human", blood = "", job = "home", trip = "", account = "";
        public double size = 1;
        public long age, rest, back, taught = -1, treat = -1, talked = -1, news, felt = -1;
        /** How close they are to the family and how they feel, both 0 to 100; {@code why} is what they say about it. */
        public int heart, mood = 60;
        public String why = "";
        /** The day of the last hug, kiss, flower and game. */
        public CompoundTag done = new CompoundTag();
        public int[] scores = {10, 10, 10, 10, 10, 10};
        public UUID player, body, boss;
        /** {@code gone}: their story is over. {@code own}: they live somewhere else, a life of their own. */
        public boolean gone, own;
        public String dim = "minecraft:overworld", homeDim = "minecraft:overworld";
        public BlockPos at = BlockPos.ZERO, home = BlockPos.ZERO;
        public ListTag bag = new ListTag();
        public CompoundTag hand = new CompoundTag();

        public Stage stage() { return Stage.of(age); }
        public boolean grown() { return stage() == Stage.ADULT; }
        public boolean teen() { return stage().ordinal() >= Stage.TEEN.ordinal(); }
        public String first() { return name.split(" ")[0]; }
        public int mod(Score s) { return Math.floorDiv(scores[s.ordinal()] - 10, 2); }
        boolean child(int of) { return mum == of || dad == of; }
        /** Their height now: a little more every day. */
        double tall() {
            var s = stage(); if (s == Stage.ADULT) return size;
            var next = Stage.values()[s.ordinal() + 1]; double t = (age / (double) DAY - s.day) / (next.day - s.day);
            return size * (s.size + (next.size - s.size) * .8 * t);
        }
        /** What they look like now: no beard and no grown-up clothes before their time. */
        int seen() {
            var l = Look.of(look); if (grown()) return look;
            boolean small = !teen(); return new Look(l.skin(), l.hair() == 6 ? 0 : l.hair(), l.colour(), l.eyes(), 0, small ? Look.suit((id & 1) == 0 ? "tunic" : "gown") : l.suit(), l.dye(), l.ears(), 0).pack();
        }
        public long face() { return seen() & 0xffffffffL | (long) genes << 32; }
        String marks() { return race.equals("dragon") || race.equals("demon") || race.equals("beast") ? race + ":" + (race.equals("beast") ? blood : eternia.race.Blood.element(blood)) : ""; }

        private Person() {}
        private Person(CompoundTag t) {
            id = t.getIntOr("id", 0); look = t.getIntOr("look", 0); genes = t.getIntOr("genes", 0); traits = t.getIntOr("traits", 0); mum = t.getIntOr("mum", 0); dad = t.getIntOr("dad", 0); spouse = t.getIntOr("spouse", 0); heir = t.getIntOr("heir", 0); twin = t.getIntOr("twin", 0);
            felt = t.getLongOr("felt", -1); mood = t.getIntOr("mood", 60); why = t.getStringOr("why", ""); done = t.getCompoundOrEmpty("done").copy();
            name = t.getStringOr("name", "?"); temper = t.getStringOr("temper", "cheerful"); race = t.getStringOr("race", "human"); blood = t.getStringOr("blood", ""); job = t.getStringOr("job", "home"); trip = t.getStringOr("trip", ""); account = t.getStringOr("account", "");
            size = t.getDoubleOr("size", 1); age = t.getLongOr("age", 0); rest = t.getLongOr("rest", 0); back = t.getLongOr("back", 0); taught = t.getLongOr("taught", -1); treat = t.getLongOr("treat", -1); talked = t.getLongOr("talked", -1); news = t.getLongOr("news", 0); heart = t.getIntOr("heart", 0);
            t.getIntArray("scores").filter(a -> a.length == 6).ifPresent(a -> scores = a.clone());
            player = uuid(t, "player"); body = uuid(t, "body"); boss = uuid(t, "boss"); gone = t.getBooleanOr("gone", false); own = t.getBooleanOr("own", false);
            dim = t.getStringOr("dim", dim); homeDim = t.getStringOr("homeDim", dim); at = BlockPos.of(t.getLongOr("at", 0)); home = BlockPos.of(t.getLongOr("home", 0));
            bag = t.getListOrEmpty("bag").copy(); hand = t.getCompoundOrEmpty("hand").copy();
        }
        private CompoundTag save() {
            var t = new CompoundTag();
            t.putInt("id", id); t.putInt("look", look); t.putInt("genes", genes); t.putInt("traits", traits); t.putInt("mum", mum); t.putInt("dad", dad); t.putInt("spouse", spouse); t.putInt("heir", heir); t.putInt("twin", twin);
            t.putLong("felt", felt); t.putInt("mood", mood); t.putString("why", why); t.put("done", done.copy());
            t.putString("name", name); t.putString("temper", temper); t.putString("race", race); t.putString("blood", blood); t.putString("job", job); t.putString("trip", trip); t.putString("account", account);
            t.putDouble("size", size); t.putLong("age", age); t.putLong("rest", rest); t.putLong("back", back); t.putLong("taught", taught); t.putLong("treat", treat); t.putLong("talked", talked); t.putLong("news", news); t.putInt("heart", heart);
            t.putIntArray("scores", scores.clone()); put(t, "player", player); put(t, "body", body); put(t, "boss", boss); t.putBoolean("gone", gone); t.putBoolean("own", own);
            t.putString("dim", dim); t.putString("homeDim", homeDim); t.putLong("at", at.asLong()); t.putLong("home", home.asLong()); t.put("bag", bag.copy()); t.put("hand", hand.copy());
            return t;
        }
        private static UUID uuid(CompoundTag t, String k) { String s = t.getStringOr(k, ""); return s.isEmpty() ? null : UUID.fromString(s); }
        private static void put(CompoundTag t, String k, UUID u) { if (u != null) t.putString(k, u.toString()); }

        /** Puts something in their bag. False when it is full. */
        boolean pack(MinecraftServer s, ItemStack what) {
            if (what.isEmpty()) return true;
            for (int i = 0; i < bag.size(); i++) {
                var in = Made.read(s, bag.getCompoundOrEmpty(i));
                if (ItemStack.isSameItemSameComponents(in, what) && in.getCount() + what.getCount() <= in.getMaxStackSize()) { in.grow(what.getCount()); bag.set(i, Made.write(s, in)); return true; }
            }
            if (bag.size() >= 27) return false;
            bag.add(Made.write(s, what)); return true;
        }
    }
    /** A child on its way. */
    record Coming(int mum, int dad, long at) {}

    final Map<Integer, Person> all = new TreeMap<>();
    final List<Coming> coming = new ArrayList<>();
    /** How often a player has gone out with somebody, by "player|key of the person". */
    final CompoundTag dates;
    /** How many people have left a place in a city to marry. */
    final CompoundTag left;
    /** Whether every death is the last one. Off unless the people who run the server turn it on. */
    boolean mortal;
    private int next = 1;

    private Kin() { dates = new CompoundTag(); left = new CompoundTag(); }
    private Kin(CompoundTag t) {
        dates = t.getCompoundOrEmpty("dates").copy(); left = t.getCompoundOrEmpty("left").copy(); mortal = t.getBooleanOr("mortal", false); next = t.getIntOr("next", 1);
        for (var x : Made.tags(t, "people")) { var p = new Person(x); all.put(p.id, p); }
        for (var x : Made.tags(t, "coming")) coming.add(new Coming(x.getIntOr("mum", 0), x.getIntOr("dad", 0), x.getLongOr("at", 0)));
    }
    private static Kin load(CompoundTag t) { return new Kin(t); }
    private CompoundTag save() {
        var t = new CompoundTag(); var people = new ListTag(); var babies = new ListTag();
        for (var p : all.values()) people.add(p.save());
        for (var c : coming) { var x = new CompoundTag(); x.putInt("mum", c.mum); x.putInt("dad", c.dad); x.putLong("at", c.at); babies.add(x); }
        t.put("people", people); t.put("coming", babies); t.put("dates", dates.copy()); t.put("left", left.copy()); t.putBoolean("mortal", mortal); t.putInt("next", next);
        return t;
    }
    /** For the launch test: the same families after saving and loading. */
    static Kin again(Kin k) { return load(k.save()); }
    public static Kin of(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(TYPE); }

    public Person get(int id) { return all.get(id); }
    Person add() { var p = new Person(); p.id = next++; all.put(p.id, p); setDirty(); return p; }
    public List<Person> children(Person of) { return all.values().stream().filter(x -> of.id != 0 && x.child(of.id)).toList(); }
    /** The one they are married to, or null. */
    public Person spouse(Person of) { var s = get(of.spouse); return s == null || s.gone ? null : s; }
    /** Whether {@code of} is a parent, grandparent and so on of {@code who}. */
    boolean above(Person of, Person who) { return who != null && (who.child(of.id) || who.mum != 0 && above(of, get(who.mum)) || who.dad != 0 && above(of, get(who.dad))); }
    /** Brother or sister, by one parent or both. */
    boolean sibling(Person a, Person b) { return a != b && (a.mum != 0 && b.child(a.mum) || a.dad != 0 && b.child(a.dad)); }
    /** Family who live together: married, a parent, brother or sister, or somebody they or their spouse raised. */
    public boolean close(Person me, Person who) { return me != who && (who.spouse == me.id || me.child(who.id) || sibling(me, who) || above(me, who) || me.spouse != 0 && get(me.spouse) != null && above(get(me.spouse), who)); }

    /** This player's character, as the family knows them. Made the first time it is needed, and brought up to date. */
    public static Person me(ServerPlayer p) {
        var k = of(p.level().getServer()); Person me = known(p);
        var self = Self.of(p); var r = p.getRandom();
        if (me == null) { me = k.add(); me.player = p.getUUID(); me.scores = scores(r); me.temper = Relatives.temper(r); me.look = Relatives.look(r, false).pack(); me.age = Stage.ADULT.day * (long) DAY; me.traits = Trait.valid(self.traits()) ? self.traits() : Trait.roll(r); }
        me.name = Self.name(p); me.account = p.getGameProfile().name(); me.genes = self.genes();
        if (self.look() >= 0) me.look = self.look();
        if (Trait.valid(self.traits())) me.traits = self.traits();
        String race = Physiology.race(p); me.race = race.equals("dragon") || race.equals("demon") || race.equals("beast") || Birth.humankind(race) ? race : Birth.as(p);
        me.blood = eternia.race.Blood.of(p); me.size = me.race.equals("halfling") || eternia.race.Blood.kind(me.blood) == eternia.race.DragonKind.KOBOLD ? .75 : 1;
        k.setDirty();
        return me;
    }
    /** The same, or null for somebody who never had a family. */
    static Person known(ServerPlayer p) { for (var x : of(p.level().getServer()).all.values()) if (p.getUUID().equals(x.player)) return x; return null; }

    // ---- what a child gets from whom ----

    public static int[] scores(RandomSource r) { var s = new int[6]; for (int i = 0; i < 6; i++) { int sum = 0, low = 6; for (int d = 0; d < 4; d++) { int n = 1 + r.nextInt(6); sum += n; low = Math.min(low, n); } s[i] = sum - low; } return s; }
    /** Each score comes from one of the two, a little better or worse. */
    public static int[] scores(int[] a, int[] b, RandomSource r) { var s = new int[6]; for (int i = 0; i < 6; i++) s[i] = Math.clamp((r.nextBoolean() ? a : b)[i] + r.nextInt(5) - 2, 3, 18); return s; }
    /** One trait from each parent, three times in four. */
    static int traits(int a, int b, RandomSource r) {
        int mask = 0;
        for (int from : new int[] {a, b}) { var have = Trait.of(from); if (!have.isEmpty() && r.nextInt(4) > 0) mask |= have.get(r.nextInt(have.size())).bit(); }
        while (Integer.bitCount(mask) < Trait.OWN) mask |= 1 << r.nextInt(Trait.ALL.size());
        return mask;
    }
    /** Every feature of the face from one of the two. */
    public static int look(int a, int b, boolean elf, RandomSource r) {
        var x = Look.of(a); var y = Look.of(b);
        int skin = r.nextInt(3) == 0 ? (x.skin() + y.skin()) / 2 : r.nextBoolean() ? x.skin() : y.skin();
        return Self.allowed(new Look(skin, r.nextInt(7) == 6 ? x.hair() : r.nextInt(6), r.nextBoolean() ? x.colour() : y.colour(), r.nextBoolean() ? x.eyes() : y.eyes(), r.nextBoolean() ? x.beard() : y.beard(), Self.SUITS.get(r.nextInt(Self.SUITS.size())), r.nextInt(Self.DYES), false, 0).pack()) | (elf ? 1 << 24 : 0);
    }
    /** An elf and a halfling can have a human; everybody else is born as one of their parents. */
    private static void race(Person c, Person a, Person b, RandomSource r) {
        if ((a.race + b.race).matches("elfhalfling|halflingelf") && r.nextInt(5) == 0) { c.race = "human"; c.blood = ""; return; }
        var from = r.nextBoolean() ? a : b; c.race = from.race; c.blood = from.blood;
    }
    /** A new child of these two. */
    Person born(Person a, Person b, RandomSource r) {
        var c = add(); race(c, a, b, r);
        c.mum = a.id; c.dad = b == a ? 0 : b.id; c.scores = scores(a.scores, b.scores, r); c.traits = traits(a.traits, b.traits, r);
        c.genes = Gene.child(a.genes, b.genes, r); c.look = look(a.look, b.look, c.race.equals("elf"), r); c.temper = r.nextInt(3) == 0 ? (r.nextBoolean() ? a : b).temper : Relatives.temper(r);
        c.size = (c.race.equals("halfling") ? .72 : c.race.equals("elf") ? 1.02 : .95) + r.nextInt(7) / 100.0;
        String[] last = a.name.split(" "); String family = last.length > 1 ? last[last.length - 1] : b.name.contains(" ") ? b.name.substring(b.name.lastIndexOf(' ') + 1) : "";
        c.name = (fresh(c.race, List.of(a, b), r) + " " + family).strip();
        return c;
    }
    /** Somebody from nowhere, for a family that takes them in or marries them. */
    Person stranger(RandomSource r) {
        var c = add(); int k = r.nextInt(8); c.race = k == 0 ? "elf" : k == 1 ? "halfling" : "human"; c.scores = scores(r); c.traits = Trait.roll(r); c.genes = r.nextInt(4) == 0 ? Gene.roll(r) : 0; c.temper = Relatives.temper(r);
        c.look = Relatives.look(r, c.race.equals("elf")).pack(); c.size = c.race.equals("halfling") ? .75 : .97; c.name = Relatives.name(r, c.race) + " " + Relatives.family(r);
        return c;
    }
    /** A first name nobody in the family has. */
    String fresh(String race, List<Person> family, RandomSource r) {
        String people = race.equals("elf") || race.equals("halfling") ? race : "human", n = Relatives.name(r, people);
        for (int i = 0; i < 20; i++) { String t = n; if (all.values().stream().noneMatch(x -> x.first().equals(t) && family.stream().anyMatch(f -> f == x || close(f, x)))) break; n = Relatives.name(r, people); }
        return n;
    }

    static String race(Person p) {
        return switch (p.race) { case "dragon" -> eternia.race.Blood.kind(p.blood).title.toLowerCase(Locale.ROOT); case "beast" -> eternia.race.BeastKind.of(eternia.race.Blood.element(p.blood)) == null ? "beastkind" : eternia.race.BeastKind.of(eternia.race.Blood.element(p.blood)).title.toLowerCase(Locale.ROOT); case "demon" -> p.blood.isEmpty() ? "demon" : p.blood.toLowerCase(Locale.ROOT); default -> p.race; };
    }
}
