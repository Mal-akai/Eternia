package eternia.family;

import eternia.family.Kin.Person;
import eternia.family.Kin.Score;
import eternia.folk.Citizen;
import eternia.rewards.Rewards;
import eternia.text.Voice;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;

/** What grown relatives do all day: the fields at home, journeys that end with a roll of a d20, and a life of their own. */
final class Work {
    private Work() {}
    /** How long a journey takes, and how often somebody who lives on their own writes, in ticks. PROVISIONAL. */
    static final int AWAY = 12000, LETTER = 36000;

    /** A journey: what it is called, the score it is rolled on, and what is found. Each is an item and how many. */
    enum Trip {
        GATHER("gather", "the woods", Score.WIS, Map.of(Items.OAK_LOG, 24, Items.SWEET_BERRIES, 12, Items.HONEY_BOTTLE, 2, Items.WHEAT, 16, Items.BROWN_MUSHROOM, 6)),
        HUNT("hunt", "a hunt", Score.DEX, Map.of(Items.BEEF, 10, Items.LEATHER, 6, Items.FEATHER, 8, Items.BONE, 8, Items.STRING, 8)),
        MINE("mine", "the deep", Score.INT, Map.of(Items.COAL, 16, Items.RAW_IRON, 10, Items.RAW_COPPER, 16, Items.RAW_GOLD, 4, Items.REDSTONE, 12)),
        ROAM("roam", "an adventure", Score.CHA, Map.of(Items.EMERALD, 4, Items.ENDER_PEARL, 2, Items.EXPERIENCE_BOTTLE, 4, Items.GOLDEN_CARROT, 4, Items.MAP, 1));
        final String id, place; final Score score; final Map<Item, Integer> finds;
        Trip(String id, String place, Score score, Map<Item, Integer> finds) { this.id = id; this.place = place; this.score = score; this.finds = finds; }
        static Trip of(String id) { for (var t : values()) if (t.id.equals(id)) return t; return GATHER; }
    }

    static void leave(MinecraftServer s, Kin k, Person c, Trip t) { c.trip = t.id; c.back = s.overworld().getGameTime() + AWAY; Bodies.leave(s, c); k.setDirty(); }
    /** Back from a journey. 1 is a disaster, 20 a story for years, and everything between brings more the higher it is. */
    static void home(MinecraftServer s, Kin k, Person c) {
        var t = Trip.of(c.trip); var r = s.overworld().getRandom(); int d20 = 1 + r.nextInt(20), roll = d20 + c.mod(t.score) + Mood.of(c.mood).roll + (eternia.look.Trait.LUCKY.in(c.traits) ? 1 : 0);
        c.trip = ""; c.back = 0; var found = d20 == 1 ? List.<ItemStack>of() : finds(t, d20, roll, r);
        for (var x : found) c.pack(s, x);
        if (d20 == 1) c.rest = s.overworld().getGameTime() + 2 * Bodies.FAINT;
        Mood.add(c, d20 == 1 ? -12 : d20 == 20 ? 15 : 3, d20 == 1 ? "my journey went wrong" : d20 == 20 ? "my journey was the best ever" : "I saw new places");
        k.setDirty();
        String what = String.join(", ", found.stream().map(x -> "**" + x.getCount() + " " + x.getHoverName().getString() + "**").toList());
        for (var p : Family.ears(s, k, c)) Family.say(c, d20 == 1 ? "That went wrong" : d20 == 20 ? "You won't believe this!" : "Back from " + t.place,
            d20 == 1 ? "{-Rolled a 1.} No finds, one limp. I need to sit down for a while." : "Rolled **" + d20 + "**, **" + roll + "** in all. " + what + ". Talk to me and it's yours.").to(p);
    }
    static List<ItemStack> finds(Trip t, int d20, int roll, RandomSource r) {
        var out = new ArrayList<ItemStack>(); var all = new ArrayList<>(t.finds.entrySet()); all.sort(java.util.Comparator.comparing(e -> Item.getId(e.getKey())));
        int kinds = roll >= 18 ? 4 : roll >= 12 ? 3 : 2; double much = Math.clamp(.35 + roll * .045, .3, 1.5);
        while (out.size() < kinds && !all.isEmpty()) { var e = all.remove(r.nextInt(all.size())); out.add(new ItemStack(e.getKey(), Math.max(1, (int) Math.round(e.getValue() * much)))); }
        if (t == Trip.MINE && roll >= 15) out.add(new ItemStack(Items.DIAMOND, roll >= 20 ? 2 : 1));
        if (d20 == 20 || t == Trip.ROAM && roll >= 14) out.add(Rewards.satchel(d20 == 20 ? Rewards.Tier.UNCOMMON : Rewards.Tier.COMMON));
        return out;
    }

    /** One step of work in the fields around their home: the nearest ripe crop, cut and sown again. False when there is none. */
    static boolean farm(ServerLevel l, Citizen b, Person c) {
        BlockPos best = null; double near = 1e9;
        for (var q : BlockPos.betweenClosed(c.home.offset(-12, -3, -12), c.home.offset(12, 3, 12))) {
            if (!eternia.world.Loaded.at(l, q)) continue;
            var st = l.getBlockState(q); if (!(st.getBlock() instanceof CropBlock crop) || !crop.isMaxAge(st)) continue;
            double d = b.distanceToSqr(q.getX() + .5, q.getY(), q.getZ() + .5); if (d < near) { near = d; best = q.immutable(); }
        }
        if (best == null) return false;
        if (near > 7) { b.getNavigation().moveTo(best.getX() + .5, best.getY(), best.getZ() + .5, 1); return true; }
        var st = l.getBlockState(best); var crop = (CropBlock) st.getBlock(); boolean sown = false; var s = l.getServer();
        b.getLookControl().setLookAt(net.minecraft.world.phys.Vec3.atCenterOf(best)); b.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
        var seed = crop.asItem();
        for (int i = eternia.look.Trait.GREEN_THUMB.in(c.traits) && b.getRandom().nextInt(10) == 0 ? 2 : 1; i > 0; i--) for (var drop : Block.getDrops(st, l, best, null)) {
            if (!sown && drop.is(seed)) { drop.shrink(1); sown = true; }
            if (!c.pack(s, drop)) { Block.popResource(l, best, drop); }
        }
        l.setBlock(best, crop.getStateForAge(0), 3); l.levelEvent(2001, best, Block.getId(st)); Kin.of(s).setDirty();
        return true;
    }

    /** Everything in their bag goes to this player. */
    static int empty(ServerPlayer p, Person c) {
        int n = 0; var s = p.level().getServer();
        for (int i = 0; i < c.bag.size(); i++) { var x = eternia.maker.Made.read(s, c.bag.getCompoundOrEmpty(i)); if (!x.isEmpty()) { n += x.getCount(); Rewards.give(p, x); } }
        c.bag = new net.minecraft.nbt.ListTag(); Kin.of(s).setDirty(); return n;
    }

    // ---- a life of their own ----

    private static final String[] NEWS = {
        "I have a room over a bakery. I smell of bread. **Everyone likes me now.**", "I tried to cook your stew. The fire brigade says hello.", "I got a promotion! I don't know what the job is, but I am very good at it.",
        "Somebody asked me where I learned to be so stubborn. I said: **from the best.**", "I bought a goat. The goat disagrees.", "I found your old face on a wanted poster. It was somebody else. **Probably.**", "The roof leaks, the neighbours sing, and I have never been happier."};

    /** Now and then a letter with something small in it; sometimes a wedding, and then grandchildren. */
    static void own(MinecraftServer s, Kin k, Person c) {
        long now = s.overworld().getGameTime();
        if (c.news == 0) { c.news = now + LETTER; return; }
        if (!c.grown() || now < c.news) return;
        var r = s.overworld().getRandom(); var ears = Family.ears(s, k, c); if (ears.isEmpty()) return;
        c.news = now + LETTER + r.nextInt(LETTER / 2);
        if (k.spouse(c) == null && r.nextInt(2) == 0) {
            var b = k.stranger(r); b.age = c.age; b.own = true; b.news = Long.MAX_VALUE; b.spouse = c.id; c.spouse = b.id; k.setDirty();
            for (var p : ears) Family.say(c, "I got married!", "This is **" + b.name + "**, a " + Kin.race(b) + ". You would like them. " + Family.born(b)).button("SEE", "/family").to(p);
            return;
        }
        if (k.spouse(c) instanceof Person b && k.children(c).size() < 3 && r.nextInt(2) == 0) {
            var child = k.born(c, b, r); child.own = true; child.news = Long.MAX_VALUE; k.setDirty();
            for (var p : ears) Family.say(child, "You are a grandparent!", "**" + child.name + "** is here. " + Family.born(child)).button("SEE", "/family").to(p);
            return;
        }
        for (var p : ears) {
            var gift = finds(Trip.values()[r.nextInt(3)], 8, 4, r).getFirst();
            Rewards.give(p, gift); Family.say(c, "A letter from " + c.first(), NEWS[r.nextInt(NEWS.length)] + " {+" + gift.getCount() + " " + gift.getHoverName().getString() + "} for you.").to(p);
        }
    }
}
