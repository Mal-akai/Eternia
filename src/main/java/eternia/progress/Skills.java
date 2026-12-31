package eternia.progress;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Universal Skills (Noxys, 20 Dec 2026): skills anyone can realistically learn, whatever their affinity, taught by
 * scrolls. The Force techniques of the old Arts tree and Magic Sense are Universal Skills. Magika spells
 * are not: they belong to the circuit system. One scroll item carries the skill it teaches in its custom data.
 */
public final class Skills {
    private Skills() {}
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("eternia");
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "eternia");
    public static final DeferredItem<Item> BOOK = ITEMS.registerItem("skill_book", Book::new, () -> new Item.Properties().stacksTo(1));
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("skills", () -> CreativeModeTab.builder()
        .title(Component.translatable("itemGroup.eternia_skills"))
        .icon(() -> book("magic_sense"))
        .displayItems((params, out) -> { for (String id : universal()) out.accept(book(id)); })
        .build());

    /**
     * Every Eternia item in one place (Noxys 21 Dec: "I'm not seeing a lot of the implemented items in the creative
     * tabs"): all items of every Eternia module, found automatically, so nothing new is ever missing from creative.
     */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ALL_TAB = TABS.register("everything", () -> CreativeModeTab.builder()
        .title(Component.translatable("itemGroup.eternia_everything"))
        .icon(() -> book("magic_sense"))
        .displayItems((params, out) -> {
            var items = new java.util.ArrayList<net.minecraft.resources.Identifier>();
            for (var key : net.minecraft.core.registries.BuiltInRegistries.ITEM.keySet())
                if (key.getNamespace().startsWith("eternia")) items.add(key);
            items.sort(java.util.Comparator.comparing(net.minecraft.resources.Identifier::toString));
            for (var key : items) {
                var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(key);
                if (item == null || item == BOOK.get()) continue;
                try { out.accept(new net.minecraft.world.item.ItemStack(item)); } catch (Exception ignored) { }
            }
            for (String id : universal()) out.accept(book(id));
        })
        .build());

    /** Launch-test: how many Eternia items exist, by module. */
    public static String census() {
        var count = new java.util.TreeMap<String, Integer>();
        for (var key : net.minecraft.core.registries.BuiltInRegistries.ITEM.keySet())
            if (key.getNamespace().startsWith("eternia")) count.merge(key.getNamespace(), 1, Integer::sum);
        return "items by module " + count + " (all in the Eternia Everything tab)";
    }

    static void register(IEventBus bus) { ITEMS.register(bus); TABS.register(bus); }

    /** Every Universal Skill: Force techniques (Stamina) and Magic Sense. */
    public static List<String> universal() {
        var out = new ArrayList<String>();
        out.add("magic_sense");
        for (var a : Abilities.ALL.values()) if ((a.fuel() == Ability.Fuel.STAMINA || Abilities.DATA_SKILLS.containsKey(a.id())) && !a.id().startsWith("gift_") && !a.id().startsWith("birth_") && Mastery.previous(a.id()) == null && !eternia.race.Physiology.intrinsic(a.id())) out.add(a.id());
        return out;
    }

    /** What a skill needs before it can be learned; null if nothing. PROVISIONAL. */
    public static String requirement(ServerPlayer p, String id) {
        if (eternia.magic.Magic.of(id) != null) return eternia.magic.Magic.blocked(p, id);
        if (id.equals("magic_sense") && eternia.artisans.PlayerPoints.manaMax(p) < 20) return "Magic Sense needs at least 20 maximum Mana (Magikas).";
        var j = Abilities.DATA_SKILLS.get(id);
        if (j != null && j.has("mana") && eternia.artisans.PlayerPoints.manaMax(p) < j.get("mana").getAsInt())
            return "Needs at least " + j.get("mana").getAsInt() + " maximum Mana (Magikas).";
        if (j != null && j.has("stamina") && eternia.artisans.PlayerPoints.staminaMax(p) < j.get("stamina").getAsInt())
            return "Needs at least " + j.get("stamina").getAsInt() + " maximum Stamina.";
        return null;
    }

    public static ItemStack book(String skill) {
        var stack = new ItemStack(BOOK.get());
        var tag = new CompoundTag(); tag.putString("skill", skill);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        stack.set(DataComponents.ITEM_MODEL, net.minecraft.resources.Identifier.fromNamespaceAndPath("eternia", "scroll/" + ScrollArt.seal(skill)));
        var a = Abilities.ALL.get(skill);
        if (a != null) stack.set(DataComponents.CUSTOM_NAME, Component.literal((eternia.magic.Magic.of(skill) != null ? "Spell Scroll: " : "Skill Scroll: ") + a.name()).withColor(0xffeac27c));
        return stack;
    }

    static String skillOf(ItemStack stack) { return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr("skill", ""); }

    static final class Book extends Item {
        Book(Properties p) { super(p); }

        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            var stack = player.getItemInHand(hand);
            if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
            String id = skillOf(stack);
            var a = Abilities.ALL.get(id);
            if (a == null || !universal().contains(id)) { p.sendOverlayMessage(Component.literal("The scroll is blank")); return InteractionResult.FAIL; }
            if (eternia.artisans.PlayerPoints.skills(p).contains(id)) { p.sendOverlayMessage(Component.literal("You already know " + a.name())); return InteractionResult.FAIL; }
            String need = requirement(p, id);
            if (need != null) { p.sendOverlayMessage(Component.literal(need)); return InteractionResult.FAIL; }
            eternia.artisans.PlayerPoints.learn(p, id);
            Progress.autoSlot(p, id);
            Progress.sync(p);
            if (!p.isCreative()) stack.shrink(1);
            level.playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 1f);
            int box = Progress.slots(p).indexOf(id);
            var where = box < 0 ? Component.literal("Put it on a key in Codex > Skills.") : Component.literal("Its key is ").append(Component.keybind("key.eternia.ability_" + (box + 1)).withStyle(net.minecraft.ChatFormatting.BOLD)).append(".");
            p.sendSystemMessage(Component.literal("You learned ").append(Component.literal(a.name()).withStyle(net.minecraft.ChatFormatting.BOLD)).append(". ").append(where).withColor(0xffeac27c));
            return InteractionResult.CONSUME;
        }

        @Override public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
            var a = Abilities.ALL.get(skillOf(stack));
            if (a == null) return;
            var magic = eternia.magic.Magic.of(a.id());
            lines.accept(magic == null ? Component.literal("Universal Skill").withColor(0xff9fd0ff)
                : Component.literal(magic.title).withColor(magic.color).withStyle(net.minecraft.ChatFormatting.BOLD).append(Component.literal("  •  " + magic.people).withStyle(s -> s.withBold(false))));
            for (String sentence : a.description().split("(?<=\\.) ")) lines.accept(eternia.text.Emphasis.CHAT.of(sentence).withColor(0xffeee6cd));
            lines.accept(Component.literal("Costs " + a.cost() + " " + a.fuel().name().charAt(0) + a.fuel().name().substring(1).toLowerCase() + "  •  recharge " + a.cooldownTicks() / 20 + "s").withColor(0xff7f8f9a));
            if (magic != null) lines.accept(Component.literal(magic.description(a.id())).withColor(0xff7f8f9a));
            lines.accept(Component.literal("Use to learn it.").withColor(0xff7f8f9a));
        }
    }
}
