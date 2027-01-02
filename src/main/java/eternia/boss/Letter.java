package eternia.boss;

import eternia.hunt.Bounties;
import eternia.text.Voice;
import eternia.world.Loaded;
import eternia.world.Seasons;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Strongly Worded Letter, which calls a boss. Without a name on it, it goes to whomever the Guild has a price on, or else to
 * the boss nearest the player's own level that they never beat. Named on an anvil after a boss, it goes to that one. The place,
 * hour and weather a boss waits for by itself don't matter to a letter; its world does, and swimmers need water.
 * One letter a day for a player and everybody near them, and it counts as a meeting, so nobody fights more bosses by writing. PROVISIONAL BALANCE.
 */
public final class Letter extends Item {
    Letter(Properties p) { super(p); }

    /** Ticks before the next letter of the same player, or of anybody who was near. */
    static final long WAIT = 24000;
    private static final String NEXT = "eternia_boss_letter";

    /** Somebody to write to. Rentfree, who has no spec, has {@code spec} null. */
    record To(String id, String name, int level, BossSpec spec) {
        ResourceKey<Level> dimension() { return spec == null ? Level.OVERWORLD : spec.dimension; }
        boolean swims() { return spec != null && spec.swims; }
    }
    static List<To> all() {
        var out = new ArrayList<To>(); out.add(new To("rentfree", "Rentfree", Ladder.RENTFREE, null));
        BossSpec.each(b -> out.add(new To(b.id, b.name, b.level(), b))); return out;
    }

    // ---- whom it is for -----------------------------------------------------------------------------------------
    /** Letters and digits only: nobody has to find the é of Déjà Vu on their keyboard. */
    static String plain(String s) {
        String t = Normalizer.normalize(s, Normalizer.Form.NFD).toLowerCase(Locale.ROOT).replace("&", "and").strip().replaceFirst("^(dear|to|the)\\s+", "");
        return t.replaceAll("[^a-z0-9]", "");
    }
    /** The boss meant by this name: the whole name, or a part of it that fits only one. Null when nobody fits. */
    static To named(String text) {
        String want = plain(text); if (want.isEmpty()) return null; var all = all();
        for (To t : all) if (plain(t.name).equals(want) || t.id.replace("_", "").equals(want)) return t;
        if (want.length() < 4) return null;
        var some = all.stream().filter(t -> plain(t.name).startsWith(want)).toList(); if (some.isEmpty()) some = all.stream().filter(t -> plain(t.name).contains(want)).toList();
        return some.size() == 1 ? some.getFirst() : null;
    }
    private static String written(ItemStack s) { var n = s.get(DataComponents.CUSTOM_NAME); return n == null ? "" : n.getString().strip(); }

    /** For a letter without a name, best first: whom the Guild wants, then those never beaten, each time the nearest to the player's level. */
    static List<To> anybody(ServerLevel w, ServerPlayer p) {
        String hunt = Bounties.wanted(p); int mine = Ladder.strength(p); var out = new ArrayList<To>(); for (To t : all()) if (t.dimension() == w.dimension()) out.add(t);
        out.sort(Comparator.<To>comparingInt(t -> t.id.equals(hunt) ? 0 : Ladder.wins(p, t.id) == 0 ? 1 : 2).thenComparingInt(t -> Math.abs(t.level - mine)).thenComparingInt(To::level)); return out;
    }

    // ---- sending it -----------------------------------------------------------------------------------------------
    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        ItemStack s = player.getItemInHand(hand); String why = Rush.asks(plain(written(s))) >= 0 && s.getCount() < Rush.LETTERS && !p.hasInfiniteMaterials() ? "A letter to **everybody** has to go to **three bosses**. Hold **" + Rush.LETTERS + " letters** with this name." : send(p.level(), p, written(s));
        if (!why.isEmpty()) { Voice.WORLD.say("The letter stays in your hand", why).to(p); p.getCooldowns().addCooldown(s, 40); return InteractionResult.FAIL; }
        s.consume(Rush.asks(plain(written(s))) < 0 ? 1 : Rush.LETTERS, p); return InteractionResult.SUCCESS;
    }
    /** Calls the boss. Returns "" when it came, or else what is in the way. */
    static String send(ServerLevel w, ServerPlayer p, String name) {
        if (!p.isAlive() || p.isSpectator()) return "**You can't write** like this.";
        if (w.getDifficulty() == Difficulty.PEACEFUL) return "No boss comes to a **peaceful** world.";
        To to = null; int rush = Rush.asks(plain(name));
        if (!name.isEmpty() && rush < 0) { to = named(name); if (to == null) return "**Nobody is called \"" + name.replaceAll("[*{}_]", "") + "\".** Write the name of **one boss** on it at an **anvil**."; }
        long left = p.getPersistentData().getCompoundOrEmpty(Player.PERSISTED_NBT_TAG).getLongOr(NEXT, 0) - w.getGameTime();
        if (left > 0) { long min = (left + 1199) / 1200; return "**One letter a day** for you and everyone near you. You can send the next in **" + min + " minute" + (min == 1 ? "" : "s") + "**."; }
        if (to != null && to.dimension() != w.dimension()) return "**" + to.name + "** lives in **" + world(to.dimension()) + "**. Send the letter from there.";
        if (Rush.near(w, p.position()) || !w.getEntitiesOfClass(Mob.class, new AABB(p.blockPosition()).inflate(Bosses.APART, 96, Bosses.APART), Bosses::is).isEmpty()) return "**Another boss is near.** Beat it first, or go **" + Bosses.APART + " blocks** away.";
        boolean roof = w.dimensionType().hasCeiling(); if (!roof && indoors(w, p)) return "Go **outside**. A letter needs **open sky**.";
        if (rush >= 0) return Rush.start(w, p, rush);
        BlockPos dry = null, wet = null; boolean water = false, ground = false;
        for (To t : to != null ? List.of(to) : anybody(w, p)) {
            if (t.swims() ? !water : !ground) { if (t.swims()) { water = true; wet = spot(w, p, t, roof); } else { ground = true; dry = spot(w, p, t, roof); } }
            BlockPos at = t.swims() ? wet : dry; if (at == null || !t.swims() && t.spec != null && !Place.fits(t.spec, w, at) && (at = spot(w, p, t, roof)) == null) continue;
            if (come(w, p, t, at)) return "";
        }
        return to != null && to.swims() ? "**" + to.name + "** swims. Stand beside **deep, open water**." : NO_ROOM;
    }
    /** Under a roof or the ground. Water overhead is no roof: whoever calls a swimmer may well be swimming. */
    private static boolean indoors(ServerLevel w, ServerPlayer p) {
        int x = p.getBlockX(), z = p.getBlockZ(), y = p.getBlockY() + 1;
        return w.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) > y && w.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) > y;
    }
    static final String NO_ROOM = "There is **no room** here. Find **flat, open ground** without buildings.";
    static BlockPos spot(ServerLevel w, ServerPlayer p, BossSpec b) { return spot(w, p, new To(b.id, b.name, b.level(), b), w.dimensionType().hasCeiling()); }
    private static String world(ResourceKey<Level> d) { return d == Level.NETHER ? "the Nether" : d == Level.END ? "the End" : "the Overworld"; }
    /** Any ground of this world with room for it, however much it would like a ruin at midnight. */
    private static BlockPos spot(ServerLevel w, ServerPlayer p, To t, boolean roof) {
        BossSpec b = t.spec == null ? BossSpec.all().stream().filter(x -> !x.swims).findFirst().orElseThrow() : t.spec;
        Place place = t.swims() ? Place.water(x -> true, 3) : roof ? Place.near(x -> true) : Place.land(x -> true);
        for (int i = 0; i < (roof ? 10 : 3); i++) { BlockPos at = place.find(b, w, p, w.getRandom()); if (at != null && w.isPositionEntityTicking(at)) return at; }
        return null;
    }
    private static boolean come(ServerLevel w, ServerPlayer p, To t, BlockPos at) {
        Mob it = t.spec == null ? Bosses.arrive(w, Vec3.atBottomCenterOf(at)) : Bosses.arrive(w, Vec3.atBottomCenterOf(at), t.spec); if (it == null) return false;
        long now = w.getGameTime(); Bosses.note(p, t.spec == null ? Bosses.NEXT : "eternia_boss_next_" + t.id, now + Bosses.AGAIN, w);
        for (ServerPlayer q : w.players()) if (q == p || q.distanceToSqr(p) < Bosses.APART * Bosses.APART) {          // friends fight it too, so ten of them can't call ten a day
            owes(q, now + WAIT);
        }
        fly(w, p, it);
        for (var q : w.players()) if (q.position().distanceTo(it.position()) < Bosses.HEARD)
            Voice.WORLD.say(t.name + " got " + (q == p ? "your" : "a") + " letter", (q == p ? "" : "**" + p.getScoreboardName() + "** wrote it. ") + "**" + t.name + "** is coming, **" + Bosses.way(q.position(), at) + "** of you." + Ladder.verdict(t.level, q)).to(q);
        return true;
    }
    /** No letter of this player before then. */
    static void owes(ServerPlayer q, long until) { var kept = q.getPersistentData().getCompoundOrEmpty(Player.PERSISTED_NBT_TAG); kept.putLong(NEXT, Math.max(until, kept.getLongOr(NEXT, 0))); q.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept); }
    /** The letter burns and flies to whoever it is for. */
    static void fly(ServerLevel w, ServerPlayer p, Mob it) {
        w.playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.4f, .8f); w.playSound(null, p.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, .7f, 1.4f);
        Vec3 from = p.getEyePosition().add(p.getLookAngle().scale(.8)), way = it.position().subtract(from);
        w.sendParticles(ParticleTypes.FLAME, from.x, from.y, from.z, 18, .15, .15, .15, .02);
        for (double d = 0; d < way.length(); d += .8) { Vec3 q = from.add(way.scale(d / way.length())).add(0, Math.sin(d / way.length() * Math.PI) * 4, 0); w.sendParticles(ParticleTypes.END_ROD, q.x, q.y, q.z, 1, .05, .05, .05, 0); }
    }

    // ---- what it says ----------------------------------------------------------------------------------------------
    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
        String name = written(stack); To to = name.isEmpty() ? null : named(name);
        int rush = Rush.asks(plain(name));
        if (rush >= 0) {
            out.accept(Component.literal("Reply all.").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            out.accept(Component.literal("For: three bosses, the last near " + (rush == 0 ? "your level" : "level " + rush)).withStyle(ChatFormatting.DARK_AQUA));
            for (String l : List.of("Use: they come one after another, without a rest.", "Fight all three for a big prize.", "Takes " + Rush.LETTERS + " letters, and then an hour before your next.")) out.accept(Component.literal(l).withStyle(ChatFormatting.BLUE));
            return;
        }
        out.accept(Component.literal(to != null ? "Dear " + to.name + ", put up your fists." : "To whom it may concern: fight me.").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        if (to != null) out.accept(Component.literal("For: " + to.name + ", level " + to.level + (to.dimension() == Level.OVERWORLD ? "" : ", in " + world(to.dimension())) + (to.swims() ? ", beside deep water" : "")).withStyle(ChatFormatting.DARK_AQUA));
        else if (!name.isEmpty()) out.accept(Component.literal("No boss has this name.").withStyle(ChatFormatting.RED));
        else out.accept(Component.literal("Use: calls a boss near your level that you never beat.").withStyle(ChatFormatting.BLUE));
        if (to != null) out.accept(Component.literal("Use: calls it, at any hour and in any weather.").withStyle(ChatFormatting.BLUE));
        else out.accept(Component.literal("Write a boss's name on it at an anvil to choose one.").withStyle(ChatFormatting.BLUE));
        if (to == null) out.accept(Component.literal("Write Everybody on 3 letters: three bosses in a row, for a big prize.").withStyle(ChatFormatting.BLUE));
        out.accept(Component.literal("One letter a day (20 minutes) for you and everyone near you.").withStyle(ChatFormatting.BLUE));
    }

    // ---- the launch test ---------------------------------------------------------------------------------------------
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }
    private static net.minecraft.world.item.crafting.CraftingInput grid(Item price) { return net.minecraft.world.item.crafting.CraftingInput.of(2, 2, List.of(new ItemStack(net.minecraft.world.item.Items.PAPER), new ItemStack(net.minecraft.world.item.Items.FEATHER), new ItemStack(net.minecraft.world.item.Items.INK_SAC), new ItemStack(price))); }
    /** On a floor in the air at {@code at}, which reaches 22 blocks each way: names, whom an unnamed one reaches, what stops it, and that it costs a day. */
    static String test(ServerLevel w, BlockPos at) {
        for (To t : all()) { check(named(t.name) != null && named(t.name).id.equals(t.id), "a letter to " + t.name + " goes to " + named(t.name)); check(named(t.name.toUpperCase(Locale.ROOT)).id.equals(t.id), "capitals matter in " + t.name); }
        check(named("deja vu").id.equals("deja_vu") || named("deja vu").name.startsWith("D"), "accents matter"); check(named("Rain Supr").id.equals("supreme"), "a part of a name is not enough"); check(named("Steve") == null && named("") == null && named("the") == null, "a letter to nobody arrives");
        var p = eternia.dev.Mock.join(w, "writer", at.getX() + .5, at.getY(), at.getZ() + .5); var was = w.getDifficulty();
        try {
            w.getServer().setDifficulty(Difficulty.NORMAL, true); p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            var first = anybody(w, p).getFirst(); int near = Math.abs(first.level - Ladder.strength(p)); for (To t : anybody(w, p)) check(Math.abs(t.level - Ladder.strength(p)) >= near, "not the nearest to the player's level: " + first.name);
            Ladder.pay(p, first.id, first.name, 1); check(!anybody(w, p).getFirst().id.equals(first.id), "it writes to " + first.name + " again, who is beaten");
            ItemStack s = new ItemStack(Bosses.LETTER.get(), 3); p.setItemInHand(InteractionHand.MAIN_HAND, s);
            s.set(DataComponents.CUSTOM_NAME, Component.literal("Steve")); s.use(w, p, InteractionHand.MAIN_HAND); check(s.getCount() == 3, "a letter to nobody is used up");
            s.set(DataComponents.CUSTOM_NAME, Component.literal("Hot Potato")); var far = named("Hot Potato"); if (far.dimension() != w.dimension()) check(send(w, p, "Hot Potato").contains("lives in"), "it reaches another world");
            var over = p.blockPosition().above(3); var air = w.getBlockState(over);
            w.setBlock(over, net.minecraft.world.level.block.Blocks.WATER.defaultBlockState(), 2); check(!indoors(w, p), "a swimmer is indoors"); w.setBlock(over, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 2); check(indoors(w, p), "a stone roof is open sky"); w.setBlock(over, air, 2);
            s.set(DataComponents.CUSTOM_NAME, Component.literal("weathercock")); boolean sent = false; for (int i = 0; i < 12 && !sent; i++) sent = s.use(w, p, InteractionHand.MAIN_HAND).consumesAction();
            check(sent && s.getCount() == 2, "the letter was not sent: " + send(w, p, "weathercock"));
            var came = w.getEntitiesOfClass(Mob.class, new AABB(at).inflate(40, 20, 40), Bosses::is); check(came.size() == 1 && came.getFirst() instanceof Boss b && b.spec().id.equals("weathercock"), "these came: " + came);
            came.getFirst().discard(); for (To t : List.of(named("rentfree"), first)) { p.getPersistentData().remove(Player.PERSISTED_NBT_TAG); String why = ""; for (int i = 0; i < 12; i++) { why = send(w, p, t.name); if (why.isEmpty()) break; } check(why.isEmpty(), t.name + " did not come: " + why); w.getEntitiesOfClass(Mob.class, new AABB(at).inflate(60, 20, 60), x -> true).forEach(Mob::discard); }
            check(send(w, p, "weathercock").contains("One letter a day"), "a second letter the same day");
            for (String id : List.of("strongly_worded_letter", "strongly_worded_letter_from_loot")) {
                var found = w.getServer().getRecipeManager().byKey(ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, net.minecraft.resources.Identifier.fromNamespaceAndPath("eternia", "boss/" + id))); check(found.isPresent(), "no recipe " + id);
                var recipe = (net.minecraft.world.item.crafting.CraftingRecipe) found.get().value(); int takes = 0;
                for (var b : BossSpec.all()) for (var i : b.items) takes += recipe.matches(grid(i.get()), w) ? 1 : 0;
                check(recipe.matches(grid(net.minecraft.world.item.Items.DIAMOND), w) == (takes == 0) && !recipe.matches(grid(net.minecraft.world.item.Items.DIRT), w) && recipe.assemble(grid(net.minecraft.world.item.Items.DIAMOND)).is(Bosses.LETTER.get()), id + " takes the wrong things");
                check(takes == 0 || takes >= 2 * BossSpec.all().size(), id + " takes only " + takes + " materials");
            }
            return "boss letter OK: " + all().size() + " names, the first goes to " + first.name;
        } finally { eternia.dev.Mock.leave(p); w.getServer().setDifficulty(was, true); }
    }
}
