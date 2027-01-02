package eternia.codex;

import eternia.guide.Guide;
import eternia.guide.Quest;
import eternia.story.Plot;
import eternia.story.Story;
import eternia.text.Emphasis;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * The beginner guide, written for players who only skim. Quests: the whole game step by step, with the next step open.
 * Story: what happened in your stories so far, and what to do now.
 * Keys: what every key does, from the player's own key settings. Help: short answers for when something goes wrong.
 */
final class GuidePanel extends Screen {
    private static final String[] TABS = {"Quests", "Story", "Keys", "Help"};
    private static final int TOP = 26, GREEN = 0xff93dbb6, SKY = 0xff9fd0ff, CELL = 18;
    private int tab, scroll, max;
    /** The level and the step the player opened by hand; "" closes, null follows the next step. */
    private String level, step;
    private boolean placed;

    private record Hit(int x, int y, int w, int h, Runnable click) {}
    private final List<Hit> hits = new ArrayList<>();

    GuidePanel() { super(Component.literal("Guide")); }

    private static String key(String id) {
        var k = KeyMapping.get(id);
        return k == null ? "?" : k.getTranslatedKeyMessage().getString();
    }

    /** Marked text with the player's own keys filled in. */
    private static Component text(String s) {
        var m = java.util.regex.Pattern.compile("[%<](key\\.[A-Za-z0-9_.]+)[%>]").matcher(s);
        return Emphasis.CHAT.of(m.replaceAll(r -> java.util.regex.Matcher.quoteReplacement(key(r.group(1)))));
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        hits.clear();
        for (int i = 0; i < TABS.length; i++) {
            int x = tabX(i), right = tabX(i + 1) - 2, n = i;
            boolean on = i == tab, hover = Codex.inside(mx, my, x, 4, right - x, 17);
            g.fill(x, 4, right, 21, on ? 0xff3b3020 : hover ? 0xff2b2119 : Codex.PANEL);
            if (on) g.fill(x, 20, right, 21, Codex.GOLD);
            g.text(font, TABS[i], x + (right - x - font.width(TABS[i])) / 2, 9, on ? Codex.GOLD : Codex.CREAM, false);
            hits.add(new Hit(x, 4, right - x, 17, () -> { tab = n; scroll = 0; }));
        }
        g.enableScissor(0, TOP - 2, width, height);
        int y = TOP - scroll;
        y = switch (tab) { case 0 -> quests(g, mx, my, y); case 1 -> story(g, mx, my, y); case 2 -> keys(g, y); default -> help(g, y); };
        g.disableScissor();
        max = Math.max(0, y + scroll - height);
        scroll = Math.min(scroll, max);
        if (max > 0) {
            int h = height - TOP, bar = Math.max(10, h * h / (h + max)), top = TOP + (h - bar) * scroll / max;
            g.fill(width - 4, top, width - 2, top + bar, Codex.GOLD);
        }
    }

    private int tabX(int i) { return 4 + i * (width - 8) / TABS.length; }
    /** A click inside the scrolling part. */
    private void hit(int x, int y, int w, int h, Runnable click) { hits.add(new Hit(x, y, w, h, click)); }
    private boolean over(int mx, int my, int x, int y, int w, int h) { return my >= TOP && Codex.inside(mx, my, x, y, w, h); }

    // ---- Quests ----

    private int quests(GuiGraphicsExtractor g, int mx, int my, int y) {
        var player = Minecraft.getInstance().player;
        if (player == null) return y;
        Set<String> done = Guide.done(player);
        Quest next = Guide.next(done);
        long finished = Quest.ALL.stream().filter(q -> done.contains(q.id())).count();
        int w = width - 13;
        // How far along the whole game you are.
        g.text(font, text(next == null ? "{+You finished the whole guide! Now make your own story.}" : "Do the **gold** step. Then do the next one."), 5, y, Codex.CREAM, false);
        String count = finished + " / " + Quest.ALL.size();
        g.text(font, count, 5 + w - font.width(count), y, Codex.GOLD, false);
        g.fill(5, y + 11, 5 + w, y + 14, 0xff3d3424);
        g.fill(5, y + 11, 5 + (int) (w * finished / Quest.ALL.size()), y + 14, GREEN);
        y += 19;
        var levels = new LinkedHashMap<String, List<Quest>>();
        for (Quest q : Quest.ALL) levels.computeIfAbsent(q.level(), l -> new ArrayList<>()).add(q);
        String openLevel = level != null ? level : next == null ? "" : next.level(), openStep = step != null ? step : next == null ? "" : next.id();
        for (var l : levels.entrySet()) {
            String name = l.getKey();
            int n = (int) l.getValue().stream().filter(q -> done.contains(q.id())).count(), all = l.getValue().size();
            boolean open = name.equals(openLevel), hover = over(mx, my, 5, y, w, 17);
            g.fill(5, y, 5 + w, y + 17, hover ? 0xff3b3020 : 0xff2a2215);
            g.text(font, (open ? "▾ " : "▸ ") + name, 10, y + 5, n == all ? GREEN : Codex.GOLD, true);
            String c = n == all ? "✔" : n + " / " + all;
            g.text(font, c, w - 1 - font.width(c), y + 5, n == all ? GREEN : Codex.CREAM, false);
            hit(5, y, w, 17, () -> { level = open ? "" : name; step = open || next == null || !next.level().equals(name) ? "" : null; });
            y += 19;
            if (!open) continue;
            for (Quest q : l.getValue()) {
                boolean finishedStep = done.contains(q.id()), now = q == next, big = q.id().equals(openStep);
                int color = finishedStep ? GREEN : now ? Codex.GOLD : Codex.CREAM, top = y;
                if (big && now && !placed) { placed = true; scroll = Math.max(0, y + scroll - TOP - 21); }
                int bottom = big ? card(null, q, y, finishedStep) : y + 15;
                boolean on = over(mx, my, 9, y, w - 4, 15);
                g.fill(9, y, 5 + w, bottom, on && !big ? 0xff2b2119 : Codex.PANEL);
                g.fill(9, y, now ? 12 : 11, bottom, color);
                if (big) { card(g, q, y, finishedStep); if (!finishedStep) button(g, mx, my, q, bottom); }
                else g.text(font, finishedStep ? "✔" : "☐", 16, y + 4, color, false);
                g.text(font, Component.literal(q.title()).withStyle(s -> s.withBold(big)), big ? 40 : 28, big ? y + 8 : y + 4, color, false);
                String note = finishedStep ? "Done" : now ? "DO THIS NOW" : "";
                int noteX = 5 + w - 5 - font.width(note);
                if (big && (now || finishedStep) && noteX > 48 + font.width(Component.literal(q.title()).withStyle(s -> s.withBold(true)))) g.text(font, note, noteX, y + 8, color, false);
                hit(9, top, w - 4, big ? 24 : 15, () -> { level = name; step = big ? "" : q.id(); });
                y = bottom + 2;
            }
            y += 3;
        }
        return y + 4;
    }

    private static final int BUTTON_W = 66, BUTTON_H = 14;
    private void button(GuiGraphicsExtractor g, int mx, int my, Quest q, int bottom) {
        int x = width - 8 - BUTTON_W - 5, y = bottom - BUTTON_H - 4;
        boolean hover = over(mx, my, x, y, BUTTON_W, BUTTON_H);
        g.fill(x, y, x + BUTTON_W, y + BUTTON_H, hover ? 0xff4a3d22 : 0xff2a2215);
        g.outline(x, y, BUTTON_W, BUTTON_H, hover ? Codex.GOLD : 0xff73624d);
        g.text(font, "I did this", x + (BUTTON_W - font.width("I did this")) / 2, y + 3, hover ? Codex.GOLD : Codex.MUTED, false);
        hits.add(0, new Hit(x, y, BUTTON_W, BUTTON_H, () -> net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new Guide.Tick(q.id()))));
    }

    /** An open step below its title. Returns its bottom; draws nothing without {@code g}. */
    private int card(GuiGraphicsExtractor g, Quest q, int y, boolean done) {
        if (g != null) g.fakeItem(stack(q.icon()), 18, y + 4);
        int w = width - 8 - 34 - 8;
        y += 25;
        var player = Minecraft.getInstance().player;
        int n = 1;
        for (String s : q.steps()) {
            y = line(g, "" + n++, Codex.GOLD, text(s), y, w) + 3;
        }
        if (q.id().equals("hunt") && !done) y = line(g, "", Codex.GOLD, text("**So far: " + Guide.kills(player) + " of 10**"), y, w) + 3;
        if (!q.grid().isEmpty()) y = recipe(g, q.grid(), y + 1, w) + 5;
        y = line(g, "TIP", SKY, text(q.tip()), y + 1, w) + 4;
        return done ? y : y + BUTTON_H + 3;
    }

    private int line(GuiGraphicsExtractor g, String mark, int color, Component text, int y, int w) {
        if (g == null) return y + font.wordWrapHeight(text, w);
        g.text(font, Component.literal(mark).withStyle(s -> s.withBold(true)), 36 - font.width(mark) - mark.length(), y, color, false);
        return g.textWithWordWrap(font, text, 42, y, w, mark.equals("TIP") ? SKY : Codex.CREAM, false);
    }

    /** The recipe as it lies in a crafting table, what it makes, and a shopping list. */
    private int recipe(GuiGraphicsExtractor g, List<String> grid, int y, int w) {
        int x = 42, bottom = y + 3 * CELL + 1, listX = x + 3 * CELL + 44, listY = y + 1;
        Map<String, Integer> need = new LinkedHashMap<>();
        for (String id : grid.subList(0, 9)) if (!id.isEmpty()) need.merge(id, 1, Integer::sum);
        if (g != null) {
            for (int i = 0; i < 9; i++) {
                int cx = x + i % 3 * CELL, cy = y + i / 3 * CELL;
                g.fill(cx, cy, cx + CELL - 1, cy + CELL - 1, 0xff3d3424);
                if (!grid.get(i).isEmpty()) g.fakeItem(stack(grid.get(i)), cx, cy);
            }
            g.text(font, "→", x + 3 * CELL + 4, y + CELL + 5, Codex.GOLD, false);
            g.fill(x + 3 * CELL + 15, y + CELL - 2, x + 3 * CELL + 36, y + 2 * CELL + 1, 0xff4a3d22);
            g.fakeItem(stack(grid.get(9)), x + 3 * CELL + 18, y + CELL);
        }
        var lines = new ArrayList<Component>();
        need.forEach((id, n) -> lines.add(Emphasis.CHAT.of("**" + n + "x** " + name(id))));
        for (var l : lines) {
            if (g == null) listY += font.wordWrapHeight(l, x + w - listX);
            else listY = g.textWithWordWrap(font, l, listX, listY, x + w - listX, Codex.CREAM, false);
            listY += 1;
        }
        return Math.max(bottom, listY);
    }

    private static String name(String id) {
        return switch (id) {
            case "minecraft:oak_planks" -> "planks (any wood)";
            case "minecraft:oak_log" -> "logs (any wood)";
            case "eternia:fire_mote" -> "motes (any kind)";
            default -> stack(id).getHoverName().getString();
        };
    }
    private static final Map<String, ItemStack> STACKS = new java.util.HashMap<>();
    static ItemStack stack(String id) {
        return STACKS.computeIfAbsent(id, i -> i.equals("eternia:skill_book") ? eternia.progress.Skills.book("spell_wayfarers_pulse")
            : new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(i))));
    }

    // ---- Story ----

    /** The first story and the side stories: what happened so far, and what to do now. */
    private int story(GuiGraphicsExtractor g, int mx, int my, int y) {
        var p = Minecraft.getInstance().player;
        if (p == null) return y;
        int w = width - 13;
        for (var q : eternia.maker.Quests.views(p)) y = made(g, mx, my, y, q) + 4;
        for (var tale : Plot.TALES) {
            int at = Story.chapterNumber(p, tale);
            for (int i = 0; i < tale.chapters().size() && i <= at; i++) y = chapter(g, mx, my, y, p, tale, i, at) + 4;
            if (!tale.side() && at >= tale.chapters().size()) y = g.textWithWordWrap(font, text(Plot.NEXT), 10, y + 2, w - 14, Codex.CREAM, false) + 8;
        }
        return y;
    }
    private int chapter(GuiGraphicsExtractor g, int mx, int my, int y, net.minecraft.world.entity.player.Player p, Plot.Tale tale, int i, int at) {
        int w = width - 13; var c = tale.chapters().get(i); boolean now = i == at, over = i < at;
        g.fill(5, y, 5 + w, y + 17, 0xff2a2215);
        g.text(font, Component.literal((tale.side() ? "Side story: " : "Your first story: ") + c.title()).withStyle(s -> s.withBold(true)), 10, y + 5, over ? GREEN : tale.side() ? SKY : Codex.GOLD, true);
        if (over) g.text(font, "✔", w - 7, y + 5, GREEN, false);
        y = g.textWithWordWrap(font, text(c.about()), 10, y + 22, w - 14, Codex.MUTED, false) + 4;
        for (var s : c.steps()) {
            if (!Story.done(p, tale, s.id())) break;
            String pick = Story.pick(p, tale, s.id());
            y = note(g, "✔", GREEN, s.note() + s.choices().stream().filter(x -> x.id().equals(pick)).map(x -> " You said: **" + x.label() + ".**").findFirst().orElse(""), y, w);
        }
        if (!now) return y;
        var s = Story.step(p, tale); boolean wait = Story.watching(p, tale);
        String goal = wait ? "**Listen.**" : s == null ? "It starts in the city of **Veyr**, all by itself." : s.goal() + (s.count() > 0 ? " **" + Story.count(p, tale) + " / " + s.count() + "**" : "");
        y = note(g, "▸", Codex.GOLD, goal, y, w);
        if (wait) return y;
        press(g, mx, my, 20, y, "Show me the way", () -> { net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new Story.Way(tale.id())); Minecraft.getInstance().gui.setScreen(null); });
        return y + BUTTON_H + 4;
    }
    /** A small gold button. Returns where it ends. */
    private int press(GuiGraphicsExtractor g, int mx, int my, int x, int y, String label, Runnable click) {
        int bw = font.width(label) + 14; boolean hover = over(mx, my, x, y, bw, BUTTON_H);
        g.fill(x, y, x + bw, y + BUTTON_H, hover ? 0xff4a3d22 : 0xff2a2215);
        g.outline(x, y, bw, BUTTON_H, Codex.GOLD);
        g.text(font, label, x + 7, y + 3, Codex.GOLD, false);
        hit(x, y, bw, BUTTON_H, click);
        return x + bw;
    }
    /** A quest from the people who run this server. */
    private int made(GuiGraphicsExtractor g, int mx, int my, int y, eternia.maker.Quests.View q) {
        int w = width - 13;
        g.fill(5, y, 5 + w, y + 17, 0xff2a2215);
        g.text(font, Component.literal(q.title()).withStyle(s -> s.withBold(true)), 10, y + 5, GREEN, true);
        String at = "Step " + q.step() + " of " + q.steps(); g.text(font, at, w - 1 - font.width(at), y + 5, Codex.CREAM, false);
        y += 22;
        if (!q.about().isEmpty()) y = g.textWithWordWrap(font, text(q.about().replace("{you}", Minecraft.getInstance().getUser().getName())), 10, y, w - 14, Codex.MUTED, false) + 4;
        y = note(g, "▸", Codex.GOLD, q.goal(), y, w);
        int x = press(g, mx, my, 20, y, "Show me the way", () -> { Minecraft.getInstance().player.connection.sendCommand("quest way " + q.id()); Minecraft.getInstance().gui.setScreen(null); });
        boolean sure = q.id().equals(drop);
        press(g, mx, my, x + 4, y, sure ? "Really give up?" : "Give up", () -> { if (sure) Minecraft.getInstance().player.connection.sendCommand("quest drop " + q.id()); drop = sure ? "" : q.id(); });
        return y + BUTTON_H + 4;
    }
    /** The quest whose "Give up" was clicked once. */
    private String drop = "";
    private int note(GuiGraphicsExtractor g, String mark, int color, String words, int y, int w) {
        var t = text(words); int h = font.wordWrapHeight(t, w - 24) + 7;
        g.fill(9, y, 5 + w, y + h, Codex.PANEL);
        g.fill(9, y, 11, y + h, color);
        g.text(font, mark, 15, y + 4, color, false);
        g.textWithWordWrap(font, t, 27, y + 4, w - 24, Codex.CREAM, false);
        return y + h + 2;
    }

    // ---- Keys ----

    private static final String[][] KEYS = {
        {"key.eternia.character", "**Open this book.** **Player** is all about you. **Library** is all about the world."},
        {"key.inventory", "**Open your bag.** Wear armour and craft small things."},
        {"key.eternia.ability_1", "**Use the skill in box 1.** At the start this is your power."},
        {"key.eternia.ability_2", "**Use the skill in box 2.**"},
        {"key.eternia.ability_3", "**Use the skill in box 3.**"},
        {"key.eternia.ability_4", "**Use the skill in box 4.**"},
        {"key.eternia.ability_5", "**Use the skill in box 5.**"},
        {"key.eternia.loadout_next", "**Swap all 5 boxes** for another set. You have 3 sets."},
        {"key.eternia.body", "**Did you die?** Get your things back."},
        {"key.use", "**Hold it with a sword** to stop **arrows**. {-Holding does not stop hits!} Press it **just before** a hit to block it. **Perfect timing** is a **parry**: they stumble, and your next hit is **stronger**. {-Missed? Wait a moment before you try again.}"},
        {eternia.combat.Moves.KEY, "**Dodge** the way you are walking. For a moment {+nothing can hit you}. Dodge a hit just in time and your next one is **stronger**. Costs **Stamina**."},
        {"key.attack", "**Click** for a quick hit. **Hold** on a target and let go when the bar is **gold** for a **heavy strike**: it **breaks a guard**, but a quick hit stops it. {-Don't hammer it:} every rushed hit is **weak** and costs **Stamina**."},
        {"key.eternia.sword_stab", "**Stab your sword into the ground** so nothing can push you. Falling next to a wall? Stab the **wall** and slide down. Falling on a **monster**? Hold it to land **sword first**."},
        {"key.eternia.skill_tree", "**Open the Soul Tree.** It works after the **last step** of the guide."},
        {"key.eternia.word", "**Use your Word.** That is for the very end."},
        {"key.eternia.word_next", "**Pick another Word power.** Also for later."},
    };

    private int keys(GuiGraphicsExtractor g, int y) {
        int cap = 0;
        for (String[] k : KEYS) cap = Math.max(cap, font.width(key(k[0])));
        cap = Math.min(cap + 10, 90);
        for (String[] k : KEYS) {
            var text = text(k[1]);
            int w = width - cap - 30, h = Math.max(18, font.wordWrapHeight(text, w) + 8);
            g.fill(5, y, width - 8, y + h, Codex.PANEL);
            g.fill(9, y + 3, 9 + cap, y + 15, 0xff3b3020);
            g.outline(9, y + 3, cap, 12, Codex.GOLD);
            String name = font.plainSubstrByWidth(key(k[0]), cap - 4);
            g.text(font, name, 9 + (cap - font.width(name)) / 2, y + 5, Codex.GOLD, false);
            g.textWithWordWrap(font, text, cap + 16, y + 5, w, Codex.CREAM, false);
            y += h + 2;
        }
        return g.textWithWordWrap(font, text("Want other keys? Press **Esc**, then **Options**, **Controls**, **Key Binds**. Look for **Eternia**."), 8, y + 4, width - 20, Codex.MUTED, false) + 6;
    }

    // ---- Help ----

    private static final String[][] HELP = {
        {"What are the black shapes in Discovery?", "Creatures you have **not met yet**! {+Look at one from close by} and it gets a name and a page: **how strong** it is, **where it lives** and **how to beat it**.\n**Click a black shape** to read where to look for it. Hidden creatures don't count until they come out."},
        {"I died! What now?", "{+Your things wait in your body and never vanish.} Monsters can't take them. {+You keep your skills, levels and points.}\nPress **%key.eternia.body%** and pick one:\n**1. Soul Run.** It is free! You become a ghost and race to your body.\n**2. Send a Guild dog** for **5 silver**, or bribe one with **8 bones** or **4 meat**.\n**3. Walk there** and touch your body. A **friend** can click it too.\n{-Did a player kill you?} They can take your things! For **1 minute** only **you** can fetch your body: walk there."},
        {"What are the zones?", "{+Safe zone,} the city: you lose **nothing** if you die, and nobody can fight you.\n**Wild zone,** most of the world: you leave a **body**. {-A player who kills you can loot it!} **Soulbound** things stay yours.\n{-Dead zone,} dragon dens, Epic dungeons and worse: **no Soul Run, no dogs.** Walk back, or a **friend holds right-click** on your body to revive you.\nA **big warning** tells you when you walk into another zone."},
        {"How do I keep an item forever?", "Give it a **soul**, then **bind** it!\n**1.** **Use** it a lot and **repair it 3 times**. Point at it to see its soul grow. One day {+it wakes up!}\n**2.** Put down a **soul campfire** and **4 lit candles** around it.\n**3.** Right-click the fire with the item. Two lights fly in circles. Press **%key.sneak%** when they **touch**. Do it **5 times**.\n{+It stays with you when you die, and nobody can take it.} You can bind **3 things**. Type **/soulbound** to see them or let one go."},
        {"How do I win the Soul Run?", "**Look** where you want to fly and hold **%key.forward%**. Hold **%key.sprint%** to go faster.\nFly through all **10 lights**. Each one pushes the {-Reaper} back. {-Miss one and he jumps closer!}\n**Caught?** You lose a little **Tao**. After **3 tries** your things come home by themselves."},
        {"My skill does nothing", "**1.** Wait until its box is **bright** again.\n**2.** Look at your bars. You need enough **Stamina** or **Mana**.\n**3.** Look **at a monster** and go closer."},
        {"What are the 3 bars?", "**Orange is Stamina.** You use it to run, **dodge** and **strike hard**. Take it slow and it fills up.\n**Purple is Mana.** You use it for magic. It fills up slowly.\n**Teal is Tao,** the energy of your soul. Eat, or beat monsters. A seal keeps it at 10 until the **last step** of the guide.\n{-Are you a demon? Mana is your life. At 0 you die!}"},
        {"How do I put a skill in a box?", "Press **%key.eternia.character%** and click **Skills**. Click the **skill**, then click a **box** at the bottom. **Right-click** a box to empty it."},
        {"How do I get stronger?", "**1.** Use your **power** a lot. It levels up.\n**2.** **Fight and mine** for body points. **Use magic** for magic points. Spend them in **Character**.\n**3.** Make better **armour** and put **magic** on it.\n**4.** Much later you do the **last step** of the guide. Then your **soul** grows by itself, with no points."},
        {"What can my body do?", "Press **%key.eternia.character%** and click **Racial**. It shows your body's own skills and what you can **turn into**."},
        {"What is a satchel?", "A bag full of **loot**. Hold it and **right-click**. Get them from **monsters**, from **quests**, and **1 every day**. Sometimes it turns into a **better one**!"},
        {"Where is my money?", "Type **/currency shop** to open your **bank**. You get coins from **quests** and **merchants**. The coins are **copper**, **silver**, **gold** and **platinum**. Platinum is worth the most."},
        {"What is a God Coin?", "The rarest divine currency. It comes from **Legendary satchels**. Type **/glory shop** to spend it on a **new power**. {-The upgrade wheel can eat your items.}"},
        {"Can I build my own city?", "Yes! Craft a **City Banner** and put it down in a **flat, open** place. {+Settlers come, gather and build by themselves.}\n**Right-click the banner** for your page. The **Builder's Wand** places buildings.\nIn a hurry? A **Trade Post** orders **wood, stone, food and metal** from Veyr for coins.\n{-No food or no repairs, and people leave.} An empty city is a **ruin**, and anyone can claim it."},
        {"How do I protect my city?", "From **Village** on, **raiders, storms and earthquakes** come. You always get **3 minutes of warning**.\nOpen the **Safety** page at your banner. Every danger has an answer from {+science} and one from {+magic}, such as the **Arc Tower** or the **Ward Stone**.\n{-Not protected yet?} Fight the raiders yourself and **fill the City Store**, so that everything gets mended."},
        {"Can I change the land?", "Yes, with **science** or **magic**. The **Land Shaper** makes **forests, deserts, hills and lakes**, and it heals what bombs left. It needs a **big power plant** and **solid copper blocks** to carry the power.\nThe **Rite Stone** does the same with **Mana, a gift and 3 spells**. Friends can give Mana too.\n{+Your builds are never touched.} Every land you make gets a **name**."},
        {"Does the world remember me?", "Yes! Found a city, beat **raiders**, defeat a **dragon**, calm a **volcano** or make new land. {+People will talk about you.}\nType **/chronicle** to read every great deed."},
        {"Can I get a statue?", "Yes! Defeat a **dragon** or a **mythical beast**, calm a **volcano**, grow your settlement to a **City** or be **first** to understand a late technology. {+The nearest city carves you.}\nType **/statues** to find them all. Lay a **flower** at somebody's feet for a little **luck**."},
        {"Can I gamble?", "Yes! Type **/glory gamble**. Bet on a **race**, rob a **sleeping dragon** or spin the **reels**. The page shows **every chance**. {-Only bet coins you can lose.}"},
        {"I have a Mythic power", "It has **4 charges**. **Sleep** to fill them. Every use adds **strain**: too much, and your power goes wrong. **Sit still** for a minute to calm down. {-With 0 charges it hurts you.}"},
        {"A present! A golden pig!", "**Present:** touch it. {+It is full of prizes!}\n**Golden pig:** hit it! Every hit drops treasure. **Hit 8** is the big one. It runs away after a while, so be quick."},
        {"What is the Gobbler?", "A **prize machine**. Put it down and **right-click** it with a **Lucky Token**. {+You always win something.} Get tokens from **presents**, the **golden pig** and by beating **5 monsters in a row**."},
        {"Is there a story?", "Yes! Your **first story** starts by itself in the city **Veyr** and shows you around. At the end you get a **Homelight**. **Side stories** wait in other cities. Talk to people with a gold **!** over their head.\nClick **Story** up here to read what happened and what to do now. Type **/story** and {+lights show you the way}."},
        {"Somebody gave me a quest", "It stands at the top of **Story**, up here. Type **/quest** and {+lights show you the way}.\n**Looking for a hidden spot?** Read the riddle. {+Warmer} means you are close. Stand on the spot and **hold %key.sneak%** to dig it up."},
        {"Where is the city?", "In a new world you start in **Veyr**. It is at **X 0, Z 0**. **Shops and stalls** stand round the tower, the **Guild** just west, the **forge** south. **Homes** are far west, the **palace** north, the **harbour** east. {+Monsters can't hurt you there, and you lose nothing if you die.} {-You can't dig or build there.} No city? Then your world is older than the city."},
        {"How do I join a Great House?", "Eight **Great Houses** stand beside the palace in **Veyr**. {+Anyone can join one.}\n**1.** Do a **favour** for **3 people** in the city. Right-click them and click **Can I help you?**\n**2.** Ask **Oswin Vale** in the palace to make you a **citizen**.\n**3.** Talk to the **Head** of a house and do the **first task**.\nThen do **house work** every day to rise from **Member** to **Fellow** and **Steward**. Each house gives you something: more crops, more ore, better forging. Type **/veyr** to see all eight."},
        {"The ground is shaking!", "An **earthquake**! {+Run to a flat, open place.} Stay away from cliffs. Is a mountain **smoking**? {-Run! It is a volcano.}"},
        {"How do I win a fight?", "{+Players, monsters and bosses: the rules are the same.}\n**Quick hit** beats **heavy strike**. **Heavy strike** beats **guard**. **Guard** beats **quick hit**.\n**Quick hit:** click when your weapon is ready. **Heavy strike:** hold, and let go when the bar is gold. **Guard:** %key.use% with a sword, just before the hit.\n{+Dodge} with **%key.eternia.dodge%**. On time, it beats everything.\n{+Fool them:} start a heavy strike, then guard instead.\n**Watch your Stamina.** Dodges, heavy strikes, blocks and **rushed hits** use it up. {+A hit that waits for your weapon is free.} {-Stamina empty?} No dodge, no heavy strike, and your guard breaks."},
        {"Can I leave during a fight?", "{-No. Leaving the game counts as losing.} Wait **10 seconds** after the last hit. If your **connection breaks**, nothing happens to you.\nA player killed you? For **10 seconds** after you wake up nobody can hurt you, until you attack. The death screen tells you **how to do better**."},
        {"Someone keeps blocking!", "Use a **heavy strike**: hold the attack button, let go when the bar is **gold**. It **breaks any guard** and knocks shields down. {-They can dodge it, and a quick hit stops it.}"},
        {"Can I fight my friend?", "Yes! Type **/duel** and their name. They click **ACCEPT**. {+Nobody dies and nobody loses items.} {-Without /duel it is a real fight, and the winner can take your things!}"},
        {"I am too hot or too cold", "Click **World** on the left. The **Today** page tells you what is wrong. **Hot?** Find shade or water. **Cold?** Stand near a fire and wear leather."},
        {"I am lost", "Do you have a **Homelight**? Hold it and **hold right-click**: {+it brings you home to Veyr}, once a day. You get it at the end of your **first story**. Lost it? **Garran** in Veyr makes you a new one.\n**Before you leave home**, press **F3** and write down your **X** and **Z**. Later, walk until the numbers are the same again."},
        {"What is my Word?", "A **secret power** deep in your soul. You learn its name after the **last step** of the guide. You can forget about it for now."},
    };

    private int help(GuiGraphicsExtractor g, int y) {
        int w = width - 26;
        for (String[] h : HELP) {
            var parts = new ArrayList<Component>();
            int bottom = y + 18;
            for (String p : h[1].split("\n")) { var t = text(p); parts.add(t); bottom += font.wordWrapHeight(t, w) + 2; }
            g.fill(5, y, width - 8, bottom + 2, Codex.PANEL);
            g.fill(5, y, 7, bottom + 2, Codex.GOLD);
            g.text(font, Component.literal(h[0]).withStyle(s -> s.withBold(true)), 12, y + 5, Codex.GOLD, false);
            int at = y + 18;
            for (var t : parts) at = g.textWithWordWrap(font, t, 12, at, w, Codex.CREAM, false) + 2;
            y = bottom + 6;
        }
        return y;
    }

    // ---- Mouse ----

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
        for (var h : List.copyOf(hits))
            if (Codex.inside(e.x(), e.y(), h.x(), h.y(), h.w(), h.h()) && (e.y() >= TOP || h.y() == 4)) { h.click().run(); return true; }
        return false;
    }

    @Override public boolean mouseScrolled(double x, double y, double sx, double sy) {
        scroll = Math.clamp(scroll - (int) Math.signum(sy) * 24, 0, max);
        return true;
    }

    /** For the launch test. */
    @Override public String toString() { return TABS[tab]; }
}
