package eternia.family;

import eternia.family.Kin.Person;
import eternia.family.Kin.Score;
import eternia.folk.Citizen;
import eternia.folk.Look;
import eternia.folk.Relatives;
import eternia.folk.TalkSync;
import eternia.look.Self;
import eternia.maker.Made;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Spending time with somebody of a city until they say yes, and talking to your own family. */
final class FamilyTalk {
    private FamilyTalk() {}
    private static TalkSync.Option o(String id, String label, String hint) { return Relatives.option(id, label, hint); }
    private static String any(RandomSource r, String... of) { return of[r.nextInt(of.length)]; }

    // ---- courting ----

    /** What each temper likes to hear, and what it does not. */
    private static final Map<String, String[]> TASTE = Map.of("cheerful", new String[] {"joke", "quiet"}, "grumpy", new String[] {"quiet", "praise"}, "shy", new String[] {"quiet", "boast"}, "gossip", new String[] {"boast", "quiet"},
        "proud", new String[] {"praise", "joke"}, "dreamy", new String[] {"boast", "joke"}, "brave", new String[] {"boast", "praise"}, "greedy", new String[] {"praise", "boast"});
    private static boolean free(AbstractVillager v) { return v instanceof Citizen c ? single(c) : v instanceof Villager && !v.isBaby(); }
    private static boolean single(Citizen c) { return c.made().isEmpty() && c.kin().isEmpty() && !c.slot.isEmpty() && !c.who().role().equals("child") && !Citizen.town.taken(c); }
    private static String key(ServerPlayer p, AbstractVillager c) { return p.getStringUUID() + "|" + Relatives.who(c).key(); }
    static int dates(ServerPlayer p, AbstractVillager c) { return Kin.of(p.level().getServer()).dates.getIntOr(key(p, c), 0); }

    static void court(ServerPlayer p, AbstractVillager c, List<TalkSync.Option> out) {
        if (Relatives.who(c).role().equals("healer")) out.add(o("heart:adopt", "Does a child need a home?", "adopt a child"));
        var me = Kin.known(p); boolean married = me != null && Family.married(Kin.of(p.level().getServer()), me);
        if (!free(c) || married || Relatives.level(p, c) < 2) return;
        out.add(o("heart:date", "Shall we go for a walk?", Relatives.done(p, c, "date") ? "tomorrow again" : "good days together: " + Math.min(dates(p, c), Family.DATES) + " of " + Family.DATES));
        if (dates(p, c) >= Family.DATES) out.add(o("heart:ask", "Will you marry me?", Relatives.level(p, c) < 3 ? "dear friends first" : c instanceof Villager w && !w.getOffers().isEmpty() ? "a ring; they leave their trade" : "1 gold ingot and 1 diamond"));
    }
    static void courted(ServerPlayer p, AbstractVillager c, String id) {
        var k = Kin.of(p.level().getServer()); var r = c.getRandom();
        if (id.equals("heart:back")) { Relatives.say(p, c, Relatives.line(c, "chat", p)); return; }
        if (id.startsWith("heart:adopt") && Relatives.who(c).role().equals("healer")) {
            if (id.equals("heart:adopt")) { Relatives.say(p, c, "There is one who watches the gate every evening. **They need a home, not a hero.** Will you take them in?", List.of(o("heart:adopt!", "Yes. They come home with me", "a child of your family"), o("heart:back", "I can't, not now", ""))); return; }
            String no = Family.adopt(p); Relatives.say(p, c, no != null ? no : "I knew it when I saw you. They eat a lot and ask more. {+Good luck.}"); return;
        }
        if (!free(c) || Family.married(k, Kin.me(p)) || Relatives.level(p, c) < 2) { Relatives.say(p, c, "We had better not."); return; }
        switch (id) {
            case "heart:date" -> {
                if (Relatives.done(p, c, "date")) { Relatives.say(p, c, any(r, "Twice in one day? People will talk. {+Let them, tomorrow.}", "Tomorrow. I need something to look forward to.")); return; }
                Relatives.say(p, c, any(r, "With you? Gladly. Once around the square.", "I know a bench with a view of absolutely nothing. Come.", "Only if you walk slowly. I want it to last."), List.of(
                    o("heart:joke", "Tell a joke", ""), o("heart:praise", "Say what you like about them", ""), o("heart:boast", "Tell of your adventures", ""), o("heart:quiet", "Say nothing, just walk", "")));
            }
            case "heart:ask" -> {
                if (dates(p, c) < Family.DATES || Relatives.level(p, c) < 3) { Relatives.say(p, c, "I like where this is going. {-Not so fast.} **A few more days like these.**"); return; }
                if (!Family.giveRing(p)) { Relatives.say(p, c, "Is this...? You forgot the ring. {-1 gold ingot and 1 diamond.} I will pretend that I saw nothing."); return; }
                Relatives.shut(p, c); var b = Family.marry(p, c);
                Family.say(b, any(r, "Yes! YES!", "I thought you would never ask", "Took you long enough. Yes"), "I'll pack my things. Where you live, I live. **Talk to me** and say what we do first.").button("FAMILY", "/family").to(p);
                FamilyNet.refresh(p);
            }
            default -> {
                String what = id.substring(6); var taste = TASTE.getOrDefault(Relatives.who(c).temper(), new String[] {"quiet", "boast"});
                if (!List.of("joke", "praise", "boast", "quiet").contains(what) || !Relatives.first(p, c, "date")) { Relatives.say(p, c, "Tomorrow, {you}."); return; }
                boolean love = taste[0].equals(what), bad = taste[1].equals(what);
                if (!bad) { k.dates.putInt(key(p, c), dates(p, c) + 1); k.setDirty(); p.level().sendParticles(ParticleTypes.HEART, c.getX(), c.getEyeY() + .5, c.getZ(), love ? 7 : 2, .3, .2, .3, 0); }
                String line = switch (what) {
                    case "joke" -> love ? "HA! No. Stop. My ribs. {+Tell it again.}" : bad ? "...I see. Was that the end of it? {-Oh. It was.}" : "That was terrible. I am stealing it.";
                    case "praise" -> love ? "Go on. No, really, go on. {+I have all evening.}" : bad ? "Don't. {-Now I have to look at my shoes.}" : "You say that to everybody. ...Do you?";
                    case "boast" -> love ? "And then? AND THEN?! {+You can't stop there!}" : bad ? "Mhm. And the dragon was how big? {-Of course it was.}" : "You should write that down. Leave out the part with the bucket.";
                    default -> love ? "...\n\nThat was the best talk I had all week. {+Thank you.}" : bad ? "Are you angry? Did I say something? {-Say SOMETHING.}" : "It is nice, being quiet with somebody."; };
                int good = dates(p, c);
                line += good >= Family.DATES ? "\n\n{+You could ask them to marry you.} You need **1 gold ingot and 1 diamond**." : "\n\n**" + good + " of " + Family.DATES + " good walks.** Ask again tomorrow.";
                Relatives.say(p, c, Relatives.grown(p, c, love ? 8 : bad ? 0 : 4, line));
            }
        }
    }

    // ---- the family ----

    private static long today(ServerPlayer p) { return p.level().getServer().overworld().getGameTime() / Kin.DAY; }
    private static void more(ServerPlayer p, Citizen b, Person c, int n) { c.heart = Math.min(100, c.heart + n); p.level().sendParticles(ParticleTypes.HEART, b.getX(), b.getY() + b.getBbHeight() + .2, b.getZ(), 4, .25, .15, .25, 0); }

    private static boolean first(Person c, String what, long day) { if (c.done.getLongOr(what, -1) == day) return false; c.done.putLong(what, day); return true; }
    private static String again(Person c, String what, long day) { return c.done.getLongOr(what, -1) == day ? "once more" : "cheers them up"; }
    static boolean flower(ItemStack x) { return x.getItem() instanceof net.minecraft.world.item.BlockItem i && (i.getBlock().defaultBlockState().is(net.minecraft.tags.BlockTags.SMALL_FLOWERS) || i.getBlock() instanceof net.minecraft.world.level.block.DoublePlantBlock && i.getBlock().defaultBlockState().is(net.minecraft.tags.BlockTags.FLOWERS)); }

    /** Who they are to this player. */
    static String relation(Kin k, Person me, Person c) {
        if (me != null) {
            if (c.spouse == me.id) return "Your spouse";
            if (c.child(me.id) || me.spouse != 0 && c.child(me.spouse)) return "Your child, " + c.stage().after();
            if (k.above(me, c)) return "Your grandchild, " + c.stage().after();
            if (me.child(c.id)) return "Your parent";
            if (k.above(c, me)) return "Your grandparent";
            if (k.sibling(me, c)) return "Your sibling, " + c.stage().after();
        }
        if (me != null && k.get(c.spouse) instanceof Person x && k.close(me, x)) return "Married to " + x.first();
        if (me != null && k.spouse(me) instanceof Person x && k.above(c, x)) return "Your spouse's " + (x.child(c.id) ? "parent" : "grandparent");
        for (int id : new int[] {c.spouse, c.mum, c.dad}) if (k.get(id) instanceof Person x && x.player != null) return (id == c.spouse ? "Married to " : "Child of ") + x.first();
        return "";
    }
    static String murmur(Person c, RandomSource r) {
        return switch (c.stage()) {
            case BABY -> any(r, "Ba!", "Gaa?", "Pfff.", "Nom.", "Ah-BA!"); case TODDLER -> any(r, "Why?", "Again!", "Mine.", "Up! UP!", "No!", "Dog!", "I found a stone.");
            case CHILD -> any(r, "The floor is lava!", "Can dragons swim?", "I wasn't doing anything.", "When I'm big I'll have ten swords.", "I named that cloud.", "Are we there yet?");
            case TEEN -> any(r, "I'm NOT tired.", "You wouldn't understand.", "Did you see that? Nobody saw that.", "Five more minutes.", "I could do that. Easily."); default -> any(r, "Quiet day. I like those.", "Did anybody feed the dog?", "We need more shelves.", "Smells like rain."); };
    }
    private static String hello(ServerPlayer p, Citizen b, Person c, RandomSource r) {
        return switch (c.stage()) {
            case BABY -> any(r, "Ba-ba! *grabs your nose*", "Gaaah. *very serious look*", "*sneezes, and is surprised by it*"); case TODDLER -> any(r, "UP!", "Look! Look! LOOK! A beetle!", "I did a run! I fell! I did a run!");
            case CHILD -> any(r, "{you}! Watch this! ...You weren't watching.", "Can I hold the sword? Can I? Only the handle?", "I counted to a hundred. I left some out."); case TEEN -> any(r, "What? ...Oh, hi.", "I can come along. I'm practically grown up.", "You're back! I mean. Whatever.");
            default -> Relatives.line(b, "friend", p); }; }

    private static List<TalkSync.Option> menu(ServerPlayer p, Kin k, Person me, Person c) {
        var out = new ArrayList<TalkSync.Option>(); long day = today(p); boolean spouse = c.spouse == me.id, elder = me.child(c.id), adult = c.grown();
        out.add(o("chat", c.stage() == Kin.Stage.BABY ? "Hold them for a while" : "How are you?", Mood.of(c.mood).word)); out.add(o("care", "Show that you care", c.stage() == Kin.Stage.TODDLER || c.stage() == Kin.Stage.CHILD ? "a hug, food, a game" : spouse ? "a kiss, a flower, food" : "a hug, a flower, food"));
        if (!c.bag.isEmpty()) out.add(o("bag", "What have you got there?", c.bag.size() + " kinds of things"));
        if (spouse) out.add(o("baby", "Shall we have a child?", Family.why(k, me, c) != null ? "not now" : "the raven brings it"));
        if (!spouse && !elder && c.stage().ordinal() >= Kin.Stage.CHILD.ordinal()) out.add(o("teach", "Let me teach you something", c.taught == day ? "tomorrow again" : "a score goes up"));
        out.add(c.job.equals("follow") && p.getUUID().equals(c.boss) ? o("wait", "Wait here", "") : o("follow", "Come with me", c.teen() ? "fights beside you" : ""));
        out.add(o("home", "This is your home", "they live here"));
        if (c.teen()) {
            out.add(o("work", "Work around the house", switch (c.job) { case "farm" -> "now: the fields"; case "chop" -> "now: wood"; case "fish" -> "now: fishing"; case "cook" -> "now: cooking"; case "guard" -> "now: on guard"; default -> "fields, wood, fish, food, guard"; }));
            out.add(o("trip", "Go on a journey", "about 10 minutes")); out.add(o("hand", "Take this", "what you hold"));
        }
        out.add(o("dress", "Put on something else", ""));
        if (!spouse && !adult) out.add(o("names", "Another name", ""));
        if (!spouse && !elder && adult) out.add(o("own", "Live your own life", "they move out and write"));
        out.add(o("bye", "See you later", ""));
        return out;
    }
    private static void show(ServerPlayer p, Kin k, Person me, Citizen b, Person c, String text) { Relatives.show(p, b, relation(k, me, c), text, menu(p, k, me, c)); }

    static void open(ServerPlayer p, Citizen b) {
        var k = Kin.of(p.level().getServer()); var c = Bodies.person(k, b); if (c == null) return;
        var me = Kin.known(p);
        if (me == null || !k.close(me, c)) { Relatives.show(p, b, relation(k, me, c), c.teen() ? Relatives.line(b, "hello", p) : murmur(c, b.getRandom()), List.of(o("bye", "Goodbye", ""))); return; }
        show(p, k, me, b, c, c.rest > p.level().getGameTime() ? "Ow. I'm all right. **Give me two minutes.**" : hello(p, b, c, b.getRandom()));
    }
    static void pick(ServerPlayer p, Citizen b, String id) {
        var s = p.level().getServer(); var k = Kin.of(s); var c = Bodies.person(k, b); var me = Kin.known(p); var r = b.getRandom();
        if (id.equals("bye") || c == null || me == null || !k.close(me, c)) { Relatives.shut(p, b); return; }
        long day = today(p); String say = null; boolean small = !c.teen(); k.setDirty();
        switch (id) {
            case "chat" -> {
                boolean first = c.talked != day; if (first) { c.talked = day; more(p, b, c, 4); Mood.add(c, 3, ""); }
                say = c.stage() == Kin.Stage.BABY || c.why.isEmpty() ? "" : "I'm **" + Mood.of(c.mood).word + "**. " + Character.toUpperCase(c.why.charAt(0)) + c.why.substring(1) + ".\n\n";
                say += c.teen() ? Relatives.line(b, "chat", p) : c.stage() == Kin.Stage.BABY ? any(r, "*falls asleep on your arm. You can't move now.*", "*drools on your armour, happily*") : murmur(c, r) + " " + any(r, "And then I sneezed.", "Do you know how many legs a spider has? **All of them.**", "I drew you. You are the tall one.");
                if (first && c.stage().ordinal() >= Kin.Stage.CHILD.ordinal() && c.heart >= 50 && Mood.of(c.mood).ordinal() >= Mood.HAPPY.ordinal() && r.nextInt(3) == 0) {
                    var gift = new ItemStack(small ? List.of(Items.DANDELION, Items.POPPY, Items.FEATHER, Items.COOKIE).get(r.nextInt(4)) : List.of(Items.BREAD, Items.PUMPKIN_PIE, Items.APPLE, Items.HONEY_BOTTLE).get(r.nextInt(4)));
                    say += "\n\nOh, and this is for you: {+" + gift.getHoverName().getString() + "}."; eternia.rewards.Rewards.give(p, gift);
                }
            }
            case "bag" -> { int n = Work.empty(p, c); say = n == 0 ? "Nothing yet." : "Here! {+" + n + " things.} I carried them all myself."; }
            case "baby" -> { if (c.spouse != me.id) return; String no = Family.expect(k, me, c, s); say = no != null ? no : any(r, "Yes. Yes! Let's tell the raven.", "I hoped you would ask. {+I'll build a cradle.}"); }
            case "treat" -> {
                var held = p.getMainHandItem();
                if (!held.has(DataComponents.FOOD)) say = small ? "That's not food. I licked it." : "**Hold something to eat** and I'm yours.";
                else if (c.treat == day) say = "I'm full up to here. **Tomorrow.**";
                else { held.consume(1, p); c.treat = day; more(p, b, c, 6); Mood.add(c, 6, "you brought me something to eat"); b.heal(6); say = any(r, "Mmmh! Is there more?", "You remembered!", "*chews. nods. chews.*"); }
            }
            case "teach" -> {
                if (c.taught == day) { say = "My head is full. **Tomorrow.**"; break; }
                var out = new ArrayList<TalkSync.Option>(); for (var x : Score.values()) out.add(o("teach:" + x.ordinal(), x.title + ": " + c.scores[x.ordinal()], c.scores[x.ordinal()] >= 20 ? "as good as it gets" : x.use)); out.add(o("back", "Another time", ""));
                Relatives.show(p, b, relation(k, me, c), "**What do I learn today?** It stays with me for good.", out); return;
            }
            case "follow" -> { Bodies.place(c, b.level(), b.blockPosition()); c.job = "follow"; c.boss = p.getUUID(); b.up(); say = small ? "Yay! Where?" : "Right behind you."; }
            case "wait" -> { c.job = "home"; c.home = b.blockPosition(); c.homeDim = c.dim = b.level().dimension().identifier().toString(); b.home = c.home; say = small ? "I'll count to a hundred!" : "I'll be around here."; }
            case "home" -> { c.job = "home"; c.home = b.blockPosition(); c.homeDim = c.dim = b.level().dimension().identifier().toString(); b.home = c.home; say = small ? "All of it? MINE?" : "I like it. **I live here now.** Put a bed close by and I'll use it."; }
            case "care" -> {
                var out = new ArrayList<TalkSync.Option>(); boolean spouse = c.spouse == me.id;
                out.add(o("hug", "Give them a hug", again(c, "hug", day))); if (spouse) out.add(o("kiss", "A kiss", again(c, "kiss", day)));
                out.add(o("flower", "A flower for you", c.done.getLongOr("flower", -1) == day ? "tomorrow again" : "hold a flower")); out.add(o("treat", "Something to eat", c.treat == day ? "tomorrow again" : "hold food"));
                if (c.stage() == Kin.Stage.TODDLER || c.stage() == Kin.Stage.CHILD) out.add(o("play", "Which hand is it in?", again(c, "play", day)));
                out.add(o("back", "Another time", "")); Relatives.show(p, b, relation(k, me, c), c.stage() == Kin.Stage.BABY ? "*looks at you with very big eyes*" : switch (Mood.of(c.mood)) { case MISERABLE -> "{-...} Hm?"; case SAD -> "I've been better. {-Much better.}"; case FINE -> "Yes?"; case HAPPY -> "{+You have that look.} What is it?"; case OVERJOYED -> "{+Today is the best day!} What is it? What is it?"; }, out); return;
            }
            case "hug" -> { boolean first = first(c, "hug", day); more(p, b, c, first ? 4 : 0); if (first) Mood.add(c, 7, "you hugged me"); say = switch (c.stage()) {
                case BABY -> "*holds on to your ear with surprising strength*"; case TODDLER -> any(r, "TIGHTER!", "*hugs your knee*", "Again! Again!"); case CHILD -> any(r, "Mmmf. You smell like adventure.", "I can lift you! ...Almost!", "Hihi! Your nose is cold!"); case TEEN -> any(r, "Not in front of people! ...Okay. {+One more second.}", "Ugh. {+Fine.} ...Thanks.", "*pats your back exactly twice*");
                default -> first ? any(r, "I needed that. {+More than I thought.}", "*doesn't let go first*", "Careful, my ribs! {+...Don't stop.}") : any(r, "Another one? I won't say no.", "You are very cuddly today."); }; }
            case "kiss" -> { if (c.spouse != me.id) return; boolean first = first(c, "kiss", day); more(p, b, c, first ? 5 : 0); if (first) { Mood.add(c, 9, "you kissed me"); p.level().sendParticles(ParticleTypes.CHERRY_LEAVES, b.getX(), b.getY() + 2.4, b.getZ(), 14, .5, .2, .5, 0); } say = first ? any(r, "{+...} What was I going to say? It was important.", "*goes red up to the ears*", "You still do that as if it was the first time.") : any(r, "Greedy. {+I like it.}", "The soup is burning. {+Let it.}"); }
            case "flower" -> {
                var held = p.getMainHandItem();
                if (!flower(held)) say = small ? "That's not a flower. I know flowers." : "**Hold a flower** first. Any will do.";
                else if (c.done.getLongOr("flower", -1) == day) say = "I still have the one from today. **Look.**";
                else { String n = held.getHoverName().getString(); held.consume(1, p); first(c, "flower", day); more(p, b, c, 6); Mood.add(c, 9, "you gave me a flower"); say = "**" + n + "**! " + switch (c.stage()) { case BABY -> "*eats it*"; case TODDLER -> "Mine! *puts it in your hair*"; case CHILD -> "I'll put it in a book and sit on the book."; case TEEN -> "What am I supposed to do with... {+it's nice.} Thanks."; default -> any(r, "For me? {+You remembered that I like them.}", "I'll find a vase. {+The good one.}"); }; }
            }
            case "play" -> {
                if (c.stage() != Kin.Stage.TODDLER && c.stage() != Kin.Stage.CHILD) return;
                Relatives.show(p, b, relation(k, me, c), "Two small fists. One of them hides a pebble. **Which hand?**", List.of(o("hand:left", "Left", ""), o("hand:right", "Right", ""), o("back", "I give up", ""))); return;
            }
            case "hand:left", "hand:right" -> {
                if (c.stage() != Kin.Stage.TODDLER && c.stage() != Kin.Stage.CHILD) return;
                boolean first = first(c, "play", day), won = r.nextBoolean(); more(p, b, c, first ? 5 : 0); if (first) Mood.add(c, 9, "we played the hand game");
                say = won ? any(r, "How did you KNOW?", "You looked! You LOOKED!", "...Best of three.") : any(r, "HA! Nobody beats me!", "It was in my POCKET! Hihihi!", "Wrong! You have to call me captain now.");
            }
            case "work" -> {
                if (!c.teen()) return; var out = new ArrayList<TalkSync.Option>();
                out.add(o("farm", "Look after the fields", "cuts and sows")); out.add(o("chop", "Chop wood", "and plants new trees")); out.add(o("fish", "Go fishing", "needs water near home")); out.add(o("cook", "Cook for us", "a fire, and a chest next to it")); out.add(o("guard", "Guard the house", "fights monsters"));
                if (Chores.ALL.contains(c.job) || c.job.equals("guard")) out.add(o("idle", "Take a break", "")); out.add(o("back", "Nothing today", ""));
                Relatives.show(p, b, relation(k, me, c), "What is there to do? I stay within **12 blocks** of my home.", out); return;
            }
            case "idle" -> { c.job = "home"; Bodies.dress(s, k, c, b); say = "Finally. {+Feet up.}"; }
            case "farm", "chop", "fish", "cook", "guard" -> { if (!c.teen()) return; c.job = id; Bodies.dress(s, k, c, b); b.up(); say = switch (id) {
                case "farm" -> "I cut what is ripe within **12 blocks** of my home and sow again. **Ask me for the harvest.**"; case "chop" -> "I fell the trees within **12 blocks** of my home and plant new ones. {+I never touch a house.} **Ask me for the wood.**";
                case "fish" -> "Water within **12 blocks** of my home, and quiet. **Ask me for the fish.** Or the boot. Sometimes it is a boot."; case "cook" -> "Put raw food in a **chest or barrel next to a furnace, smoker or campfire**. I cook it and put it back. No fuel needed.";
                default -> "Nothing gets past me. **If I go down, I get up again.**"; } + (Mood.of(c.mood) == Mood.MISERABLE ? " {-But not while I feel like this.}" : ""); }
            case "trip" -> {
                if (!c.teen()) return;
                var out = new ArrayList<TalkSync.Option>(); for (var t : Work.Trip.values()) out.add(o("trip:" + t.id, switch (t) { case GATHER -> "Gather in the woods"; case HUNT -> "Go hunting"; case MINE -> "Dig in the deep"; case ROAM -> "Find an adventure"; }, t.score.title + " " + (c.mod(t.score) >= 0 ? "+" : "") + c.mod(t.score)));
                out.add(o("back", "Stay here", "")); Relatives.show(p, b, relation(k, me, c), "About **ten minutes**. The dice decide how it goes: a **d20** and what I'm good at. Where to?", out); return;
            }
            case "hand" -> {
                if (!c.teen()) return; var had = Made.read(s, c.hand); var held = p.getMainHandItem();
                ItemStack one = held.isEmpty() ? ItemStack.EMPTY : held.split(1); c.hand = one.isEmpty() ? new net.minecraft.nbt.CompoundTag() : Made.write(s, one); Bodies.dress(s, k, c, b);
                if (!had.isEmpty()) eternia.rewards.Rewards.give(p, had);
                say = one.isEmpty() ? "You want it back? Here." : "**" + one.getHoverName().getString() + "**. I hit for **" + (Math.round(Bodies.blow(b, c) * 10) / 10.0) + "** with this.";
            }
            case "dress" -> {
                var l = Look.of(c.look); c.look = new Look(l.skin(), l.hair(), l.colour(), l.eyes(), l.beard(), Self.SUITS.get(r.nextInt(Self.SUITS.size())), r.nextInt(Self.DYES), l.ears(), 0).pack();
                Bodies.dress(s, k, c, b); say = small ? "I look like a wizard. A SMALL wizard." : any(r, "Hm. Yes. This one.", "I feel like a duke.", "Did my grandfather own this?");
            }
            case "names" -> {
                if (c.grown()) return; var out = new ArrayList<TalkSync.Option>(); var k2 = new java.util.TreeSet<String>(); while (k2.size() < 6) k2.add(k.fresh(c.race, List.of(me), r)); for (String n : k2) out.add(o("name:" + n, n, ""));
                out.add(o("back", "Keep " + c.first(), "")); Relatives.show(p, b, relation(k, me, c), "Any other name: **/family name " + c.id + " ...**", out); return;
            }
            case "own" -> Relatives.show(p, b, relation(k, me, c), "A place of my own? **I'll write, and send you things.** Maybe I find somebody. You can always call me: **/family**.", List.of(o("own!", "Go and make me proud", "moves out"), o("back", "Stay a while longer", "")));
            case "own!" -> { if (!c.grown() || c.spouse == me.id) return; Work.empty(p, c); Relatives.shut(p, b); Bodies.leave(s, c); c.own = true; c.news = 0; Family.say(c, "Off I go", "Thank you. For everything. **I'll write.**").to(p); FamilyNet.refresh(p); return; }
            default -> {
                if (id.startsWith("teach:") && c.taught != day && c.stage().ordinal() >= Kin.Stage.CHILD.ordinal() && c.spouse != me.id) {
                    int i = Integer.parseInt(id.substring(6)); if (c.scores[i] >= 20) { say = "You can't teach me more of that. **Nobody can.**"; break; }
                    c.scores[i]++; c.taught = day; more(p, b, c, 3); Mood.add(c, 4, "I learned something"); Bodies.dress(s, k, c, b); say = any(r, "Again! ...Oh! OH! I get it!", "Like this? Like THIS?", "So that's how you do it.") + " {+" + Score.values()[i].title + " " + c.scores[i] + ".}";
                } else if (id.startsWith("trip:") && c.teen()) {
                    Relatives.shut(p, b); Work.leave(s, k, c, Work.Trip.of(id.substring(5))); Family.say(c, "Off to " + Work.Trip.of(c.trip).place, "Back in **about ten minutes**. Don't touch my things.").to(p); FamilyNet.refresh(p); return;
                } else if (id.startsWith("name:") && !c.grown()) { Family.name(p, c.id, id.substring(5)); say = "**" + c.first() + "**. " + c.first() + "! That's me!"; }
                else say = hello(p, b, c, r);
            }
        }
        if (say != null) show(p, k, me, b, c, say);
        FamilyNet.refresh(p);
    }
}
