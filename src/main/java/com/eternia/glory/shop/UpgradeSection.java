package com.eternia.glory.shop;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The upgrade wheel: pick an item you carry, what you want, and how many God Coins to risk. The server decides; this shows it. */
final class UpgradeSection implements ShopScreen.Section {
    private static final int ROW = 17, SPIN_MS = 3600;
    private int slot = -1, items = 1, coins = 1, top;
    private Item from, target;
    private EditBox search;
    private String query = "";
    private List<Item> list = List.of();
    private String listed = "";
    private int listX, listY, listW, listH;
    /** The inventory as it was when the wheel started, so it doesn't give the result away. */
    private List<ItemStack> frozen;
    private boolean waiting;
    private ShopSpin spin;
    private long started;
    private int lastTick;

    public String name() { return "Upgrade"; }
    public boolean idle() { return !waiting; }

    public void init(ShopScreen s) {
        search = s.widget(new EditBox(s.font(), 0, 0, 100, 14, Component.literal("Search items")));
        search.setHint(Component.literal("Search..."));
        search.setMaxLength(40);
        search.setValue(query);
        search.setResponder(q -> { query = q; top = 0; });
        search.visible = false;
    }

    private static List<ItemStack> carried() {
        var inventory = Minecraft.getInstance().player.getInventory();
        var out = new ArrayList<ItemStack>();
        for (int i = 0; i < 36; i++) out.add(inventory.getItem(i));
        return out;
    }

    private ItemStack input() {
        if (slot < 0) return ItemStack.EMPTY;
        ItemStack stack = (frozen != null ? frozen : carried()).get(slot);
        return stack.getItem() == from ? stack : ItemStack.EMPTY;
    }

    public void tick(ShopScreen s) {
        search.visible = s.showing(this);
        if (waiting && spin != null) {
            int step = (int) (turned() * 24);
            if (step != lastTick) { lastTick = step; ShopScreen.sound(SoundEvents.UI_BUTTON_CLICK.value(), 1.6f); }
            if (System.currentTimeMillis() - started >= SPIN_MS) {
                waiting = false; frozen = null;
                ShopScreen.sound(spin.won() ? SoundEvents.PLAYER_LEVELUP : SoundEvents.ANVIL_LAND, spin.won() ? 1 : .7f);
                if (input().isEmpty()) slot = -1;
                fit(s);
            }
        }
        if (!waiting && slot >= 0 && input().isEmpty()) slot = -1;
        if (!waiting) fit(s);
        refresh(s);
    }

    void spin(ShopSpin result) {
        if (result.chance() < 0) { waiting = false; frozen = null; spin = null; return; }   // refused: nothing was taken
        spin = result; started = System.currentTimeMillis(); lastTick = 0;
    }

    /** How far the marker has gone, in turns: fast at first, easing into the place the server chose. */
    private double turned() {
        double t = Math.min(1, (System.currentTimeMillis() - started) / (double) SPIN_MS);
        return (4 + spin.at()) * (1 - Math.pow(1 - t, 3));
    }

    /** An admin changed a price: list everything again. */
    void repriced() { listed = ""; }

    private void fit(ShopScreen s) {
        items = Math.clamp(items, 1, Math.max(1, input().getCount()));
        coins = Math.clamp(coins, s.odds.minimum(items), s.odds.maximum(items));
    }

    /** What can be won: dearer things first come nearest; a search also finds the cheaper ones. */
    private void refresh(ShopScreen s) {
        double worth = ItemValues.worth(input(), s.values);
        String key = from + "|" + worth + "|" + query;
        if (key.equals(listed)) return;
        listed = key;
        String q = query.trim().toLowerCase(Locale.ROOT);
        list = s.values.keySet().stream()
            .filter(i -> i != from || slot < 0)
            .filter(i -> q.isEmpty() ? s.values.get(i) >= worth : name(i).toLowerCase(Locale.ROOT).contains(q))
            .sorted(Comparator.<Item>comparingDouble(s.values::get).thenComparing(UpgradeSection::name)).toList();
        top = Math.clamp(top, 0, Math.max(0, list.size() - 1));
    }

    private static String name(Item item) { return new ItemStack(item).getHoverName().getString(); }

    private double chance(ShopScreen s, Item goal) {
        return goal == null ? 0 : s.odds.chance(ItemValues.worth(input(), s.values), s.values.getOrDefault(goal, 0.0), items, coins);
    }

    public boolean scroll(double x, double y, double amount) {
        if (!ShopScreen.inside(x, y, listX, listY, listW, listH)) return false;
        top = Math.clamp(top - (int) Math.signum(amount) * 2, 0, Math.max(0, list.size() - listH / ROW));
        return true;
    }

    public void draw(ShopScreen s, GuiGraphicsExtractor g, int mx, int my, int x, int y, int w, int h) {
        var font = s.font();
        int grid = 9 * ROW, right = x + grid + 10, rw = w - grid - 10;
        ItemStack in = input();
        double chance = chance(s, target);

        // The wheel, with what goes in on the left and what may come out on the right.
        int cx = x + grid / 2, cy = y + 40;
        wheel(g, cx, cy, waiting && spin != null || spin != null && !waiting ? spin.chance() : chance);
        well(g, x + 4, cy - 9); well(g, x + grid - 22, cy - 9);
        if (!in.isEmpty()) { g.item(in, x + 5, cy - 8); g.itemDecorations(font, in.copyWithCount(items), x + 5, cy - 8); }
        if (target != null) { var prize = new ItemStack(target); g.item(prize, x + grid - 21, cy - 8); g.itemDecorations(font, prize, x + grid - 21, cy - 8, items > 1 ? "" + items : null); }
        String middle = spin != null && !waiting ? spin.won() ? "WON!" : "Lost" : in.isEmpty() || target == null ? "?" : UpgradeOdds.percent(chance);
        g.text(font, middle, cx - font.width(middle) / 2, cy - 4, spin != null && !waiting ? spin.won() ? ShopScreen.GOOD : ShopScreen.BAD : ShopScreen.INK, false);

        String hint = !s.notice.isEmpty() ? "{-" + s.notice + "}" : in.isEmpty() ? "**1.** Click an item below."
            : target == null ? "**2.** Pick what you want." : "{-A miss loses the items and the coins.}";
        s.text(g, hint, x, y + 86, grid);

        // Your inventory: the main rows, then the hotbar.
        int gy = y + h - 4 * ROW - 3;
        var shown = frozen != null ? frozen : carried();
        for (int i = 0; i < 36; i++) {
            int index = i < 27 ? i + 9 : i - 27, sx = x + i % 9 * ROW, sy = gy + i / 9 * ROW + (i >= 27 ? 3 : 0);
            ItemStack stack = shown.get(index);
            boolean usable = ItemValues.worth(stack, s.values) > 0, hover = ShopScreen.inside(mx, my, sx, sy, ROW, ROW);
            g.fill(sx, sy, sx + 16, sy + 16, index == slot && !in.isEmpty() ? 0xffbf9550 : hover && usable ? 0xffffffff : 0xffc6d6d8);
            if (stack.isEmpty()) continue;
            g.item(stack, sx, sy);
            g.itemDecorations(font, stack, sx, sy);
            if (!usable) g.fill(sx, sy, sx + 16, sy + 16, 0xa0dae8e9);
            else if (!waiting) s.area(sx, sy, ROW, ROW, () -> {
                slot = index; from = stack.getItem(); items = stack.getCount(); coins = 1; spin = null; s.notice = "";
                if (target == from) target = null;
                top = 0; fit(s); refresh(s);
            });
            if (hover) g.setTooltipForNextFrame(font, stack, mx, my);
        }

        // What to win.
        search.setX(right); search.setY(y); search.setWidth(rw);
        listX = right; listY = y + 17; listW = rw; listH = (h - 17 - 62) / ROW * ROW;
        for (int i = 0; i < listH / ROW && top + i < list.size(); i++) {
            Item item = list.get(top + i);
            int ry = listY + i * ROW;
            boolean active = item == target, hover = ShopScreen.inside(mx, my, right, ry, rw, ROW - 1);
            g.fill(right, ry, right + rw, ry + ROW - 1, active ? ShopScreen.INK : hover ? 0xffffffff : ShopScreen.PALE);
            g.item(new ItemStack(item), right, ry);
            String odds = in.isEmpty() ? "" : UpgradeOdds.percent(chance(s, item));
            int room = rw - 24 - font.width(odds);
            String label = name(item);
            if (font.width(label) > room) label = font.plainSubstrByWidth(label, room - 6) + "...";
            g.text(font, label, right + 19, ry + 4, active ? ShopScreen.GOLD : ShopScreen.INK, false);
            g.text(font, odds, right + rw - 3 - font.width(odds), ry + 4, active ? ShopScreen.GOLD : ShopScreen.SEA, false);
            if (!waiting) s.area(right, ry, rw, ROW - 1, () -> { target = item; spin = null; s.notice = ""; });
        }
        if (list.isEmpty()) s.text(g, "Nothing found.", right + 2, listY + 4, rw);

        // How many items, how many coins, and the button.
        int least = s.odds.minimum(items), by = y + h - 59;
        boolean ready = !waiting && !in.isEmpty();
        stepper(s, g, mx, my, right, by, rw, "Items: " + items, ready && items > 1, ready && items < in.getCount(), n -> { items += n; spin = null; fit(s); });
        stepper(s, g, mx, my, right, by + 19, rw, "Coins: " + coins, ready && coins > least, ready && coins < s.odds.maximum(items) && coins < s.coins(), n -> { coins += n; spin = null; fit(s); });
        boolean afford = s.coins() >= coins;
        s.button(g, mx, my, right, by + 39, rw, 20, waiting ? "Spinning..." : !afford ? "Not enough coins" : "Spin for " + coins + (coins == 1 ? " coin" : " coins"),
            ready && target != null && afford && chance > 0, () -> start(s));
    }

    void start(ShopScreen s) {
        if (waiting || input().isEmpty() || target == null) return;
        frozen = carried().stream().map(ItemStack::copy).toList();
        waiting = true; spin = null;
        s.send(new ShopAct("upgrade", slot, items, coins, BuiltInRegistries.ITEM.getKey(from).toString(), BuiltInRegistries.ITEM.getKey(target).toString()));
    }

    /** Minus and plus around a number. Holding Shift steps by ten. */
    private static void stepper(ShopScreen s, GuiGraphicsExtractor g, int mx, int my, int x, int y, int w, String label, boolean less, boolean more, java.util.function.IntConsumer change) {
        int step = Minecraft.getInstance().hasShiftDown() ? 10 : 1;
        g.fill(x, y, x + w, y + 16, ShopScreen.PALE);
        s.button(g, mx, my, x, y, 18, 16, "-", less, () -> change.accept(-step));
        s.button(g, mx, my, x + w - 18, y, 18, 16, "+", more, () -> change.accept(step));
        g.text(s.font(), label, x + (w - s.font().width(label)) / 2, y + 4, ShopScreen.INK, false);
    }

    private static void well(GuiGraphicsExtractor g, int x, int y) {
        g.fill(x, y, x + 18, y + 18, 0xffbf9550);
        g.fill(x + 1, y + 1, x + 17, y + 17, 0xffc6d6d8);
    }

    private void wheel(GuiGraphicsExtractor g, int cx, int cy, double chance) {
        var pose = g.pose();
        int parts = 180;
        for (int i = 0; i < parts; i++) {
            boolean gold = (i + .5) / parts < chance || i == 0 && chance > 0;
            pose.pushMatrix();
            pose.translate(cx, cy);
            pose.rotate((float) ((i + .5) / parts * Math.PI * 2));
            g.fill(-1, -39, 1, -28, gold ? 0xffe0a92e : i % 15 == 0 ? 0xff2d4a60 : ShopScreen.INK);
            pose.popMatrix();
        }
        if (spin == null) return;
        pose.pushMatrix();
        pose.translate(cx, cy);
        pose.rotate((float) (turned() * Math.PI * 2));
        g.fill(-1, -42, 1, -24, 0xffc22f2f);
        g.fill(-3, -43, 3, -40, 0xffc22f2f);
        pose.popMatrix();
    }

    /** Launch test: choose the first usable item and something a little dearer. */
    void demo(ShopScreen s) {
        var have = carried();
        for (int i = 0; i < 36 && slot < 0; i++) if (ItemValues.worth(have.get(i), s.values) > 0) { slot = i; from = have.get(i).getItem(); items = have.get(i).getCount(); }
        coins = 5; fit(s); refresh(s);
        target = list.stream().filter(i -> s.values.get(i) > ItemValues.worth(input(), s.values) * 1.2).findFirst().orElse(null);
    }
}
