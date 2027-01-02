package eternia.boss;

import eternia.forging.Forging;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Everything about a boss that is not its fight: size, numbers, place, texts and items. Each group of bosses has a class
 * of its own (LandBosses, SeaBosses, DeepBosses, HighBosses) that makes its specs, so nobody edits a shared list. The
 * codex, the playtest menu, the creative tab, the commands, the arrivals and the launch test read them from here.
 * Models, pictures, names, loot and recipes are files, written by tools/boss_kit.py. How to: docs/BOSSES.md.
 */
public final class BossSpec {
    /** Health and attack at level 1, which launch tests of fights use. The real ones come from {@link #level}. */
    public static final double HEALTH = Ladder.HEALTH, ATTACK = Ladder.ATTACK;

    static final Map<String, BossSpec> ALL = new LinkedHashMap<>();
    static final Map<String, PropType> PROPS = new LinkedHashMap<>();
    public record PropType(Supplier<EntityType<Prop>> type, int blows, Supplier<Block> bits, boolean glows) { }

    public final String id, name, epithet;
    DeferredHolder<EntityType<?>, ? extends EntityType<? extends Boss>> type;
    float width = 2, height = 2.5f, shadow = 1.2f; boolean fireproof, glows = true;
    boolean swims;
    private int level; int color = 0xff7a3d;
    ResourceKey<Level> dimension = Level.OVERWORLD; Place place; String title = "", words = "", lives = "", beat = "", where = "", about = "", prize = "", armour = "", trick = "";
    final List<DeferredItem<? extends Item>> items = new ArrayList<>();

    private BossSpec(String id, String name, String epithet) { this.id = id; this.name = name; this.epithet = epithet; }
    /** {@code name} is what people call it, {@code epithet} what stands under the name when the fight begins. */
    public static BossSpec of(String id, String name, String epithet) { var s = new BossSpec(id, name, epithet); if (ALL.put(id, s) != null) throw new IllegalStateException("two bosses called " + id); return s; }
    static BossSpec of(EntityType<?> type) { var s = ALL.get(BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath()); if (s == null) throw new IllegalStateException("no spec for " + type); return s; }
    /** The level of the boss with this id, Rentfree included. */
    public static int levelOf(String id) { var s = ALL.get(id); return s == null ? Ladder.RENTFREE : s.level(); }
    public static java.util.Collection<BossSpec> all() { return java.util.Collections.unmodifiableCollection(ALL.values()); }

    /** The class of the boss, and how wide and high it is in blocks. */
    public <T extends Boss> BossSpec body(EntityType.EntityFactory<T> maker, float width, float height) {
        this.width = width; this.height = height; shadow = width * .6f;
        @SuppressWarnings("unchecked") var make = (EntityType.EntityFactory<Boss>) (EntityType.EntityFactory<?>) maker;
        type = Bosses.ENTITIES.registerEntityType(id, make, MobCategory.MONSTER, b -> { b.sized(width, height).eyeHeight(height * .75f).nameTagOffset(height * 1.25f).clientTrackingRange(10).updateInterval(1); return fireproof ? b.fireImmune() : b; });
        return this;
    }
    /**
     * Its step on the {@link Ladder}, 1 to 100, and no other boss may have it. Health, attack, pace, weapons, armour, points,
     * coins and satchels follow from it. Every new boss goes above the last one of its group (docs/BOSSES.md says which
     * numbers belong to whom). Comes before its weapons and armour.
     */
    public BossSpec level(int n) { if (n < 1 || n > Ladder.TOP || level != 0) throw new IllegalStateException(id + " can't have level " + n); level = n; return this; }
    boolean placed() { return level > 0; }
    public int level() { return Math.max(1, level); }
    /** Takes no harm from fire and lava. */
    public BossSpec fireproof() { fireproof = true; return this; }
    /** Its texture has no part that shines in the dark. */
    public BossSpec dull() { glows = false; return this; }
    /** It lives in water, so the launch test gives it a pool instead of a floor. */
    public BossSpec swims() { swims = true; return this; }
    /** The colour of its circles and lines on the floor: bright, so they can be seen on its own ground. */
    public BossSpec color(int rgb) { color = rgb; return this; }
    /** Another world than the Overworld. */
    public BossSpec in(ResourceKey<Level> dimension) { this.dimension = dimension; return this; }
    /** Turns up by itself in such a place. {@code title} and {@code words} tell players near it; {way} becomes the direction, such as "north-east". Without this it only comes when code or a command calls it. */
    public BossSpec arrives(Place place, String title, String words) { this.place = place; this.title = title; this.words = words; return this; }
    /** Its Codex page, each a sentence or two with Emphasis marks: what it is, how to beat it, where to find it, what its special item does; and a few words for the line "Lives in". */
    public BossSpec codex(String about, String beat, String where, String prize, String lives) { this.about = about; this.beat = beat; this.where = where; this.prize = prize; this.lives = lives; return this; }

    // ---- items ------------------------------------------------------------------------------------------------
    /** Any item of your own. The others here are shorter ways to the usual ones. */
    public <I extends Item> DeferredItem<I> item(String id, Function<Item.Properties, I> make, Supplier<Item.Properties> props) { var i = Bosses.ITEMS.registerItem(id, make, props); items.add(i); return i; }
    /** Something it drops that other things are made of. The tooltip says which boss it is from. */
    public DeferredItem<BossItem> material(String id, Rarity rarity, String joke) { return item(id, p -> new BossItem(p, this, joke, List.of(), 0, false, null), () -> new Item.Properties().rarity(rarity)); }
    /** Its special item: used with a right click, never used up, ready again after {@code wait} ticks. */
    public DeferredItem<BossItem> special(String id, String joke, List<String> lines, int wait, BossItem.Use use) { return item(id, p -> new BossItem(p, null, joke, lines, wait, false, use), () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)); }
    /** The same, but one is gone with each use. */
    public DeferredItem<BossItem> charge(String id, String joke, List<String> lines, int wait, BossItem.Use use) { return item(id, p -> new BossItem(p, null, joke, lines, wait, true, use), () -> new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)); }
    /** A sword or axe. Its damage follows from the level of the boss and its speed. List it as such in tools/boss_kit.py, or it can't guard. {@code struck} may be null. */
    public DeferredItem<BossItem.Weapon> weapon(String id, double speed, int uses, Rarity rarity, TagKey<Item> mends, String joke, List<String> lines, BossItem.Struck struck) {
        if (!placed()) throw new IllegalStateException(this.id + " needs its level before its weapons");
        return item(id, p -> new BossItem.Weapon(p, joke, lines, struck), () -> new Item.Properties().sword(new ToolMaterial(BlockTags.INCORRECT_FOR_IRON_TOOL, uses, 7, 2.5f, 15, mends), 0, -2.4f).attributes(Forging.legacyStats(Ladder.blade(level, speed), speed)).rarity(rarity));
    }
    /** Four pieces of armour, {@code <id>_helmet} to {@code <id>_boots}, with one trick for whoever wears them all. Draw them with boss_kit's {@code armour}. */
    public void armour(String joke, BossArmour.Trick trick) { armour = String.join(" ", trick.lines); BossArmour.make(this, joke, trick); }
    /** Harm that an item of this boss does as a plain number, written as for level 1 and raised to its own level. Put the result into the tooltip too. */
    public double gear(double harm) { return Math.round(harm * Ladder.power(level()) / Ladder.power(1)); }
    /** What a forged tool does that carries the trophy of this boss, when that is no {@link #weapon}'s trick. */
    public BossSpec trick(String does) { trick = does; return this; }
    /** An item tag under eternia:repairs/, for weapons and armour. Write its file with boss_kit's repairs=. */
    public static TagKey<Item> mends(String name) { return TagKey.create(net.minecraft.core.registries.Registries.ITEM, net.minecraft.resources.Identifier.fromNamespaceAndPath("eternia", "repairs/" + name)); }
    /** Something it sets down in the fight, {@link Boss#prop}: smashed after so many blows, however strong they are. */
    public PropType prop(String id, float width, float height, int blows, Supplier<Block> bits, boolean glows) {
        var t = Bosses.ENTITIES.registerEntityType(id, Prop::new, MobCategory.MISC, b -> b.sized(width, height).fireImmune().noSave().clientTrackingRange(8));
        var out = new PropType(t::get, blows, bits, glows); PROPS.put(id, out); return out;
    }

    AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, health()).add(Attributes.ATTACK_DAMAGE, attack()).add(Attributes.KNOCKBACK_RESISTANCE, 1)
            .add(Attributes.MOVEMENT_SPEED, .3).add(Attributes.FOLLOW_RANGE, Boss.SIGHT).add(Attributes.STEP_HEIGHT, 1.6);
    }
    static void each(Consumer<BossSpec> work) { ALL.values().forEach(work); }
    /** Every item made for it. */
    public List<Item> loot() { return items.stream().<Item>map(DeferredItem::get).toList(); }
    public double health() { return Ladder.health(level()); }
    public double attack() { return Ladder.attack(level()); }
    public String lives() { return lives; }
    /** The Codex page in one piece. */
    public String page() { return "**Level " + level() + ". " + epithet + ".** Meant for **" + Ladder.meant(level()) + "**. " + about + "\n**How to beat it:** " + beat + "\n**Where to find it:** " + where + " Or call it with a **Strongly Worded Letter**: write its name on one at an **anvil**." + "\n**Prize:** " + prize + (armour.isEmpty() ? "" : "\n**Armour,** all four pieces: " + armour) + "\n**First win:** {+" + Ladder.points(level()) + " Physical and " + Ladder.points(level()) + " Magika Points}, {+" + Ladder.coins(level()) + " God Coin" + (Ladder.coins(level()) == 1 ? "" : "s") + "} and {+" + Ladder.satchel(level(), true).title() + " Satchel}. A third of the points after that.\n" + Spoils.page(this); }
}
