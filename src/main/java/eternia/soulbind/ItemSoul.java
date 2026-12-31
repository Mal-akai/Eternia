package eternia.soulbind;

import eternia.fun.Fun;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The soul that grows in a thing people use and look after. Wear is what counts as use, whatever caused it, so every tool,
 * weapon and piece of armour works by itself, those of other mods too. It counts once in {@link #PACE} at most: hitting
 * faster does not help. The numbers are kept in the item, and written rarely, because each write restarts the block being mined.
 */
public final class ItemSoul {
    private ItemSoul() {}
    /** Ticks between two uses that count, how many it takes, and how many repairs. */
    public static final int PACE = 400, USES = 120, REPAIRS = 3;
    static final String CANT = "**Only gear can have a soul:** weapons, tools, armour and shields.";
    private static final String KEY = "eternia_soul";
    private static final TagKey<Item> BORN_AWAKE = TagKey.create(Registries.ITEM, Soulbound.id("born_awake"));
    private static final EquipmentSlot[] USED = {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    static void register() { NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> { if (e.getEntity() instanceof ServerPlayer p && p.isAlive()) tick(p); }); }

    // ---- what the item remembers -----------------------------------------------------------------------------------

    /** A copy: write changes with {@link #edit}. */
    static CompoundTag data(ItemStack s) {
        var c = s.get(DataComponents.CUSTOM_DATA);
        return c == null || !c.contains(KEY) ? new CompoundTag() : c.copyTag().getCompoundOrEmpty(KEY);
    }
    static boolean has(ItemStack s) { var c = s.get(DataComponents.CUSTOM_DATA); return c != null && c.contains(KEY); }
    static void edit(ItemStack s, java.util.function.Consumer<CompoundTag> change) {
        CustomData.update(DataComponents.CUSTOM_DATA, s, t -> { var d = t.getCompoundOrEmpty(KEY); change.accept(d); t.put(KEY, d); });
    }
    static boolean can(ItemStack s) { return !s.isEmpty() && s.getMaxStackSize() == 1 && (s.is(BORN_AWAKE) || s.isDamageableItem() && !s.is(Items.CARROT_ON_A_STICK) && !s.is(Items.WARPED_FUNGUS_ON_A_STICK)); }
    /** Sacred Relics have had a soul for ages. */
    static boolean awake(ItemStack s) { return s.is(BORN_AWAKE) || data(s).getBooleanOr("awake", false); }
    /** What the soul is called, or the item if its soul has no name. */
    static String name(ItemStack s) { return data(s).getString("name").orElseGet(() -> s.getHoverName().getString()); }

    /** The durability that one repair has to give back. */
    static int quarter(ItemStack s) { return Math.clamp(s.getMaxDamage() / 4, 1, 250); }
    static int repairs(ItemStack s, CompoundTag d) { return Math.min(REPAIRS, d.getIntOr("mended", 0) / quarter(s)); }
    /** 0 to 100: use is 70 of it, and each repair 10. */
    static int percent(ItemStack s) { var d = data(s); return awake(s) ? 100 : Math.min(USES, d.getIntOr("uses", 0)) * 70 / USES + repairs(s, d) * 10; }

    static String[] lines(ItemStack s) {
        if (!has(s)) return s.is(BORN_AWAKE) ? new String[]{"**It has an old soul.** {-Not bound yet:} others can loot it.", HOW} : new String[0];
        var d = data(s);
        String soul = d.contains("name") ? "Its soul: **" + name(s) + "**, " + Mood.of(d).word + "." : "**It has an old soul.**";
        if (d.contains("bond")) return new String[]{"**Soulbound to " + d.getStringOr("owner", "?") + ".** {+It stays when they die.}", soul};
        if (awake(s)) return new String[]{soul + " {-Not bound yet:} others can loot it.", HOW};
        int uses = Math.min(USES, d.getIntOr("uses", 0)), reps = repairs(s, d);
        return new String[]{"**Soul: " + percent(s) + "%.** " + (uses < USES ? "Use it" + (reps < REPAIRS ? " and repair it. " : ". ") : "Repair it. ") + "Repairs: **" + reps + " of " + REPAIRS + "**"};
    }
    private static final String HOW = "**To bind it:** right-click a **soul campfire** with **4 lit candles** around it.";

    // ---- growing ---------------------------------------------------------------------------------------------------

    private static final class Seen { final ItemStack[] item = new ItemStack[USED.length]; final int[] wear = new int[USED.length], counted = new int[USED.length]; int said = -10000; Seen() { java.util.Arrays.fill(counted, -PACE); } }
    private static final Map<ServerPlayer, Seen> SEEN = new WeakHashMap<>();

    static void tick(ServerPlayer p) {
        var seen = SEEN.computeIfAbsent(p, x -> new Seen());
        look(p, seen, 0);   // in the tick of the last hit on a block, so that writing does not disturb the next one
        if (p.tickCount % 10 == 0) for (int i = 1; i < USED.length; i++) look(p, seen, i);
        if (p.tickCount % 20 == 0) for (int i = 0; i < p.getInventory().getContainerSize(); i++) { var s = p.getInventory().getItem(i); if (has(s)) mended(p, s); }
    }
    private static void look(ServerPlayer p, Seen seen, int i) {
        var s = p.getItemBySlot(USED[i]);
        int wear = s.getDamageValue();
        boolean used = seen.item[i] == s && wear > seen.wear[i];
        seen.item[i] = s; seen.wear[i] = wear;
        if (!used || !can(s)) return;
        if (awake(s)) {
            if (wear >= s.getMaxDamage() * .9 && p.tickCount - seen.said > 2400) { seen.said = p.tickCount; say(p, s, Mood.TIRED); }
            return;
        }
        if (p.tickCount - seen.counted[i] < PACE / (1 + eternia.progress.Crafts.part(p, eternia.progress.Crafts.Kind.SOUL))) return;
        seen.counted[i] = p.tickCount;
        mended(p, s);   // what was repaired since the last time, before the wear is written anew
        int before = percent(s);
        edit(s, d -> { d.putInt("uses", Math.min(USES, d.getIntOr("uses", 0) + 1)); d.putInt("seen", wear); });
        if (before < 10 && percent(s) >= 10) Bonds.tell(p, "**Something stirs in your " + s.getHoverName().getString() + ".** Keep {+using} it and {+repairing} it, and it will get a **soul**.");
        ripe(p, s);
    }
    /** Counts what was repaired, however that was done: the wear is less than when it was written down. */
    private static void mended(ServerPlayer p, ItemStack s) {
        var d = data(s);
        if (awake(s) || !d.contains("seen")) return;
        int back = d.getIntOr("seen", 0) - s.getDamageValue(), had = repairs(s, d);
        if (back <= 0 || back < s.getMaxDamage() / 20 && s.getDamageValue() > 0) return;   // Mending works in crumbs: write them down together
        edit(s, x -> { x.putInt("mended", x.getIntOr("mended", 0) + back); x.putInt("seen", s.getDamageValue()); });
        int now = repairs(s, data(s));
        if (now > had) Bonds.tell(p, "Your **" + s.getHoverName().getString() + "** liked that. {+Repairs: " + now + " of " + REPAIRS + ".}");
        ripe(p, s);
    }
    private static void ripe(ServerPlayer p, ItemStack s) { var d = data(s); if (d.getIntOr("uses", 0) >= USES && repairs(s, d) >= REPAIRS) wake(p, s); }

    static void wake(ServerPlayer p, ItemStack s) {
        var r = p.getRandom();
        String name = NAMES[r.nextInt(NAMES.length)];
        edit(s, d -> { d.putBoolean("awake", true); d.putString("name", name); d.putInt("mood", r.nextInt(Mood.values().length)); d.remove("uses"); d.remove("mended"); d.remove("seen"); });
        var l = p.level();
        l.sendParticles(ParticleTypes.SOUL, p.getX(), p.getY() + 1, p.getZ(), 30, .5, .7, .5, .04);
        l.playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, net.minecraft.sounds.SoundSource.PLAYERS, .8f, 1.4f);
        Fun.cheer(p, "IT WOKE UP!", "Your **" + s.getHoverName().getString() + "** has a soul. Its name is **" + name + "**.", 0x7ff0e0);
        say(p, s, Mood.HELLO);
        Bonds.tell(p, HOW);
    }

    // ---- who it is -------------------------------------------------------------------------------------------------

    static void say(ServerPlayer p, ItemStack s, int when) {
        var d = data(s);
        if (d.contains("name")) p.sendSystemMessage(net.minecraft.network.chat.Component.literal("<" + name(s) + "> ").withColor(0x7ff0e0).append(net.minecraft.network.chat.Component.literal(Mood.of(d).lines[when]).withColor(0xe8f6f4)));
    }
    private static final String[] NAMES = {"Gerald", "Mildred", "Biscuit", "Big Dave", "Sir Pokes", "Ophelia", "Crumb", "Thunder Barry", "Pebble", "Aunt Vex", "Mortimer", "Duchess", "Kevin", "Old Tom", "Clementine", "Grimsby", "Pickles", "Lady Clank", "Bartholomew", "Moss", "Tuesday", "Brunhilda", "Socks", "The Professor"};

    /** How a soul talks. One line each for: waking up, being bound, a ritual that failed, almost breaking, coming home. */
    enum Mood {
        GRUMPY("grumpy", "Finally. Do you know how long I had to watch you miss?", "Fine. We are stuck together now. Don't make it weird.", "Your timing is awful. Again.", "I am falling apart here. Fix me.", "Took you long enough. That place smelled."),
        BRAVE("brave", "I am awake! Who do we fight first?", "Your battles are my battles!", "We do not give up! Once more!", "I can take one more hit. Maybe two!", "Nobody keeps me from my friend!"),
        DRAMATIC("dramatic", "I LIVE! Oh, the light! The colours! Your face!", "Two souls, one fate! Somebody write this down!", "Rejected! By my own hero! I shall never recover!", "Is this the end? Tell my story!", "Lost! Alone! For minutes! It felt like years!"),
        SLEEPY("sleepy", "Mmh. Is it morning already?", "Good. You're warm. I'm staying.", "Can we try again after a nap?", "So tired. And a bit cracked.", "I just closed my eyes and here I am."),
        SWEET("sweet", "Hello! You always took such good care of me.", "I'm so happy it's you.", "That's okay! We'll get it next time.", "I don't want to worry you, but I'm nearly broken.", "I missed you!"),
        SMUG("smug", "You may now say that you own something with taste.", "Naturally you chose me. Who wouldn't?", "One of us was very good at that. It wasn't you.", "Even I need a repair now and then. Barely.", "They tried to keep me. Understandable, really.");
        final String word; final String[] lines;
        Mood(String word, String... lines) { this.word = word; this.lines = lines; }
        static final int HELLO = 0, BOUND = 1, MISSED = 2, TIRED = 3, HOME = 4;
        static Mood of(CompoundTag d) { return values()[Math.floorMod(d.getIntOr("mood", 0), values().length)]; }
    }
}
