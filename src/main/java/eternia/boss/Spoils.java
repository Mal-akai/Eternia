package eternia.boss;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import eternia.rewards.Rewards;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.crafting.ICustomIngredient;
import net.neoforged.neoforge.common.crafting.IngredientType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * What the loot of bosses is good for outside their own weapons and armour: magic ink, forged gear, spells, Guild quests and
 * the Trophy Hall of a settlement. Everything follows from the level of the boss ({@link Ladder}), so a new boss joins in by
 * itself. docs/BOSSES.md, "What the loot is good for". PROVISIONAL BALANCE: every number.
 */
public final class Spoils {
    private Spoils() {}
    private static final TagKey<Item> TROPHIES = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("eternia", "apex_parts"));

    /** The boss this material or trophy is from, or null for anything else. */
    public static BossSpec boss(ItemStack s) { return s.getItem() instanceof BossItem b ? b.from() : null; }
    /** One of the one-a-fight pieces that show who was beaten. */
    public static boolean trophy(ItemStack s) { return boss(s) != null && s.is(TROPHIES); }
    /** One of the two things that gear is made of. */
    public static boolean material(ItemStack s) { return boss(s) != null && !s.is(TROPHIES); }
    public static BossSpec spec(String id) { return BossSpec.ALL.get(id); }

    // ---- magic ink ----------------------------------------------------------------------------------------------
    /** The quality of ink made from a boss of this level: the same steps as the satchel of a first win, 1 Uncommon to 5 Mythic. */
    public static int ink(int level) { return Ladder.satchel(level, true).ordinal(); }

    /** In recipes: any material, not a trophy, from a boss whose ink has this quality. */
    public record Part(int tier) implements ICustomIngredient {
        static final MapCodec<Part> CODEC = Codec.intRange(1, 5).fieldOf("tier").xmap(Part::new, Part::tier);
        @Override public boolean test(ItemStack s) { return material(s) && ink(boss(s).level()) == tier; }
        @Override public Stream<Holder<Item>> items() { return BossSpec.all().stream().filter(b -> ink(b.level()) == tier).flatMap(b -> b.items.stream()).map(i -> new ItemStack(i.get())).filter(Spoils::material).map(s -> (Holder<Item>) s.getItem().builtInRegistryHolder()); }
        @Override public boolean isSimple() { return false; }
        @Override public IngredientType<?> getType() { return PART.get(); }
    }
    private static final DeferredRegister<IngredientType<?>> TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.INGREDIENT_TYPES, "eternia");
    static final DeferredHolder<IngredientType<?>, IngredientType<Part>> PART = TYPES.register("boss_part", () -> new IngredientType<>(Part.CODEC));
    static void register(IEventBus bus) { TYPES.register(bus); }

    // ---- forged gear --------------------------------------------------------------------------------------------
    /** Set on a forged weapon that carries a trophy: the id of its boss. */
    public static final String CARRIES = "inlayBoss";
    /** What a trophy adds to the strikes of a forged weapon, in percent. */
    public static int strike(int level) { return 5 + level / 10; }
    /** What a material adds to the toughness of a forged piece of armour. */
    public static double tough(int level) { return Math.round((.5 + 1.5 * level / Ladder.TOP) * 10) / 10.0; }
    /** The weapon that is made from this boss, which has its trick, or null. */
    public static BossItem.Weapon weapon(BossSpec b) { for (var i : b.items) if (i.get() instanceof BossItem.Weapon w) return w; return null; }
    /** The trick in words, in one line. */
    public static String trick(BossSpec b) { var w = weapon(b); return w == null ? b.trick : String.join(" ", w.lines()); }
    private static BossSpec carried(ItemStack s) {
        var d = s.get(DataComponents.CUSTOM_DATA); if (d == null || !d.contains(CARRIES)) return null;
        return BossSpec.ALL.get(d.copyTag().getStringOr(CARRIES, ""));
    }
    /** Whether this is that weapon of a boss, or a forged one that carries the trophy of the same boss. For tricks that are always on. */
    static boolean like(ItemStack s, net.neoforged.neoforge.registries.DeferredItem<? extends Item> weapon) {
        if (s.is(weapon)) return true; var b = carried(s); return b != null && b.items.contains(weapon);
    }
    /** After every blow with any item: a forged weapon with a trophy does what the weapon of that boss does. */
    public static void struck(ItemStack s, LivingEntity foe, LivingEntity by) {
        if (!(by instanceof ServerPlayer p) || foe == p || s.getItem() instanceof BossItem.Weapon) return;
        var b = carried(s); if (b == null) return;
        var w = weapon(b); if (w != null) w.strike(p, foe, p.getAttackStrengthScale(.5f) > .8f);
    }

    // ---- spells -------------------------------------------------------------------------------------------------
    /** How much stronger a spell gets that burns a material of this level, in percent. */
    public static int fire(int level) { return 20 + level * 3 / 5; }
    /** What this player would burn with a spell: a material in the other hand. Empty for nothing. */
    public static ItemStack fuel(ServerPlayer p) { var s = p.getOffhandItem(); return material(s) ? s : ItemStack.EMPTY; }

    // ---- Guild --------------------------------------------------------------------------------------------------
    /** How far above and below their own level the Guild sends somebody. */
    static final int UP = 4, DOWN = 14;
    /** Bosses the Guild may put a price on for this player: those that turn up by themselves, in worlds the player has seen, near their level. Never empty. */
    public static List<BossSpec> wanted(ServerPlayer p) {
        int mine = Ladder.strength(p); var out = new ArrayList<BossSpec>(); BossSpec near = null;
        for (var b : BossSpec.all()) {
            if (b.place == null || !seen(p, b)) continue;
            if (b.level() <= mine + UP && b.level() >= mine - DOWN) out.add(b);
            if (near == null || Math.abs(b.level() - mine) < Math.abs(near.level() - mine)) near = b;
        }
        if (out.isEmpty() && near != null) out.add(near);
        return out;
    }
    private static boolean seen(ServerPlayer p, BossSpec b) {
        if (b.dimension == net.minecraft.world.level.Level.OVERWORLD) return true;
        var a = p.level().getServer().getAdvancements().get(Identifier.withDefaultNamespace(b.dimension == net.minecraft.world.level.Level.END ? "story/enter_the_end" : "story/enter_the_nether"));
        return a != null && p.getAdvancements().getOrStartProgress(a).isDone();
    }
    public static Rewards.Tier pays(BossSpec b) { return Ladder.satchel(b.level(), true); }

    // ---- what a player reads ------------------------------------------------------------------------------------
    /** The lines under a material or trophy. */
    static List<String> uses(BossSpec b, boolean trophy) {
        int n = b.level();
        return trophy ? List.of("Forged weapon: +" + strike(n) + "% strikes" + (trick(b).isEmpty() ? "" : " and the trick of its weapon"), "Trophy Hall of your city: hang it there")
            : List.of("2 and Common ink: " + Rewards.Tier.values()[ink(n)].title() + " Magic Ink", "Forged armor: +" + tough(n) + " toughness", "In your other hand: your next scroll spell is free and " + fire(n) + "% stronger");
    }
    /** The same for the Codex. */
    static String page(BossSpec b) {
        int n = b.level(); String trick = trick(b);
        return "**Its materials** make {+" + Rewards.Tier.values()[ink(n)].title() + " Magic Ink}, fit into **forged armor** and feed **spells**. **Its trophy** goes on a **forged weapon** ({+" + strike(n) + "% stronger}" + (trick.isEmpty() ? "" : ", and " + Character.toLowerCase(trick.charAt(0)) + trick.substring(1).replaceAll("[.]$", "")) + ") or into your city's **Trophy Hall**.";
    }

    // ---- launch test --------------------------------------------------------------------------------------------
    public static String test(ServerLevel w) {
        var bad = new ArrayList<String>(); int parts = 0, tricks = 0;
        for (var b : BossSpec.all()) {
            int m = 0, t = 0;
            for (var i : b.items) { var s = new ItemStack(i.get()); if (material(s)) m++; else if (trophy(s)) t++; }
            if (m < 2 || t != 1) bad.add(b.id + " has " + m + " materials and " + t + " trophies"); parts += m;
            if (weapon(b) != null) tricks++;
        }
        for (int tier = 1; tier <= 5; tier++) {
            int n = tier; String name = Rewards.Tier.values()[n].name().toLowerCase(java.util.Locale.ROOT);
            var key = net.minecraft.resources.ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath("eternia", "boss_ink/" + name));
            var found = w.getServer().getRecipeManager().byKey(key); if (found.isEmpty()) { bad.add("no recipe for " + name + " ink"); continue; }
            var recipe = (net.minecraft.world.item.crafting.CraftingRecipe) found.get().value(); var common = item("eternia_artisans:magic_ink"); int made = 0;
            for (var b : BossSpec.all()) for (var i : b.items) {
                var s = new ItemStack(i.get()); var in = net.minecraft.world.item.crafting.CraftingInput.of(3, 1, List.of(s, s.copy(), common.copy()));
                boolean fits = recipe.matches(in, w), should = material(s) && ink(b.level()) == n;
                if (fits != should) bad.add(s.getItem() + (fits ? " makes " : " does not make ") + name + " ink");
                if (fits && made++ == 0 && !BuiltInRegistries.ITEM.getKey(recipe.assemble(in).getItem()).getPath().equals(name + "_magic_ink")) bad.add("the recipe for " + name + " ink makes " + recipe.assemble(in));
            }
            if (made == 0) bad.add("no boss makes " + name + " ink");
            if (new Part(n).items().count() != made) bad.add(name + " ink shows other items than it takes");
        }
        // A forged blade with a trophy strikes like the weapon of that boss.
        var p = eternia.dev.Mock.join(w, "spoils", w.getRespawnData().pos().getX(), 230, w.getRespawnData().pos().getZ());
        try {
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            var foe = net.minecraft.world.entity.EntityTypes.IRON_GOLEM.create(w, net.minecraft.world.entity.EntitySpawnReason.EVENT); foe.snapTo(p.getX() + 1.5, p.getY(), p.getZ()); foe.setNoGravity(true); w.addFreshEntity(foe);
            var blade = new ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD); var d = new CompoundTag(); d.putString(CARRIES, "tollbert"); blade.set(DataComponents.CUSTOM_DATA, CustomData.of(d));   // slows
            for (int i = 0; i < 40; i++) p.tick();
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, blade); for (int i = 0; i < 40; i++) p.doTick();
            p.attack(foe); if (!foe.hasEffect(net.minecraft.world.effect.MobEffects.SLOWNESS)) bad.add("a blade with Tollbert's trophy does not slow");
            foe.removeAllEffects(); p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY); String spell = "spell_rime_splinter";
            eternia.artisans.PlayerPoints.learn(p, spell); foe.snapTo(p.getX(), p.getY(), p.getZ() + 5); p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, foe.getBoundingBox().getCenter());
            double[] harm = new double[2], paid = new double[2]; var part = item("eternia:tarrasque_plate"); part.setCount(3);
            for (int i = 0; i < 2; i++) {
                p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, i == 0 ? ItemStack.EMPTY : part); foe.setHealth(foe.getMaxHealth()); foe.damageCooldownTime = 0; eternia.progress.Progress.recharged(p); eternia.artisans.PlayerPoints.fill(p);
                int mana = eternia.artisans.PlayerPoints.mana(p); eternia.progress.Progress.smokePress(p, spell); harm[i] = foe.getMaxHealth() - foe.getHealth(); paid[i] = mana - eternia.artisans.PlayerPoints.mana(p);
            }
            if (harm[0] <= 0 || harm[1] < harm[0] * 1.5 || paid[0] <= 0 || paid[1] != 0 || part.getCount() != 2) bad.add("a spell did " + harm[0] + " for " + paid[0] + " Mana and with a boss material " + harm[1] + " for " + paid[1] + ", " + part.getCount() + " of 3 left");
            foe.discard();
            if (wanted(p).stream().anyMatch(b -> b.level() > Ladder.strength(p) + UP)) bad.add("the Guild sends a beginner to " + wanted(p).stream().map(b -> b.id).toList());
            if (wanted(p).isEmpty()) bad.add("the Guild wants nobody");
        } finally { eternia.dev.Mock.leave(p); }
        return "boss spoils " + (bad.isEmpty() ? "OK: " + parts + " materials, " + tricks + " tricks for forged weapons" : "FAILED: " + bad);
    }
    private static ItemStack item(String id) { return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id))); }
}
