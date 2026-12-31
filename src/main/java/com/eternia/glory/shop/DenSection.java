package com.eternia.glory.shop;

import com.eternia.glory.GloryMod;
import eternia.client.PaintedChoices;
import eternia.economy.Money;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Goldie's Den: three quick games for coins earned by playing. The server has decided before anything moves here. */
final class DenSection implements ShopScreen.Section {
    private static final String[] GAMES = {"derby", "heist", "reels"}, NAMES = {"Critter Derby", "Dragon Heist", "Lucky Reels"};
    private static final int[] LANES = {0xffe8b93c, 0xff7fb8d8, 0xffd08a4e, 0xffd0563c, 0xff8a7bb0}, STEPS = {1, 2, 5};
    private static final int NIGHT = 0xff121c2a, CREAM = 0xfffff4dc, DIM = 0xff93a5b4, STAGE = 112;
    private static final int RACE_MS = 5000, REEL_MS = 2600, GRAB_MS = 1300, CAUGHT_MS = 1900;

    private final DenStage stage = new DenStage();
    private final Random random = new Random();
    private int game, pick = -1, bet = 1;
    private boolean divine = true;
    /** What this visit has won or lost so far, in God Coins and in copper. */
    private long netDivine, netMoney;
    private boolean waiting;
    private ShopPlay play;
    private long started;
    private int beat, line;
    private double[] places = new double[5], swing = new double[5];
    private int[] resting = {Gamble.PIG, Gamble.EGG, Gamble.PIG};

    private record Scrap(double x, double y, double vx, double vy, int color, long born) {}
    private final List<Scrap> scraps = new ArrayList<>();
    private int stageX, stageY, stageW;

    public String name() { return "Gamble"; }
    public boolean idle() { return !waiting; }

    void play(ShopPlay p) {
        if (p.game().isEmpty()) { waiting = false; play = null; return; }   // refused: nothing was taken
        play = p; started = System.currentTimeMillis(); beat = 0; scraps.clear();
        for (int i = 0; i < GAMES.length; i++) if (GAMES[i].equals(p.game())) game = i;
        if (game == 0) for (int i = 0; i < 5; i++) { places[i] = i == p.shown()[0] ? 1 : .62 + random.nextDouble() * .33; swing[i] = random.nextDouble() * 6.3; }
        // Leaving with the loot has nothing to wait for.
        if (game == 1 && p.shown()[0] == 1 && p.won() > 0 && leaving) started -= GRAB_MS;
    }
    private boolean leaving;

    private int length() { return game == 0 ? RACE_MS : game == 2 ? REEL_MS : play.shown()[0] == 0 ? CAUGHT_MS : GRAB_MS; }
    private double at() { return play == null ? 1 : Math.min(1, (System.currentTimeMillis() - started) / (double) length()); }
    private boolean caught() { return game == 1 && play != null && play.shown()[0] == 0; }

    public void tick(ShopScreen s) {
        if (s.showing(this)) stage.tick(waiting && play != null && game == 0, caught() && at() > .3);
        scraps.removeIf(c -> System.currentTimeMillis() - c.born > 1800);
        if (!waiting || play == null) return;
        double t = at();
        if (game == 0 && (int) (t * 26) != beat) { beat = (int) (t * 26); ShopScreen.sound(SoundEvents.NOTE_BLOCK_HAT.value(), beat % 2 == 0 ? 1.1f : 1.4f); }
        if (game == 1 && beat == 0) { beat = 1; ShopScreen.sound(SoundEvents.CHAIN_STEP, 1.5f); }
        if (caught() && beat == 1 && t > .3) { beat = 2; ShopScreen.sound(SoundEvents.ENDER_DRAGON_GROWL, 1.2f); }
        if (game == 2) for (int i = beat; i < 3; i++) if (t >= stop(i)) { beat = i + 1; ShopScreen.sound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 1 + .2f * i); }
        if (t >= 1) finish();
    }

    private void finish() {
        waiting = false;
        long change = play.won() > 0 ? play.won() - play.stake() : done() ? -play.stake() : 0;
        if (play.divine()) netDivine += change; else netMoney += change;
        if (game == 2) resting = play.shown();
        if (play.won() > 0) {
            long times = play.won() / play.stake();
            ShopScreen.sound(times >= Den.NEWS ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.PLAYER_LEVELUP, 1.1f);
            burst((int) Math.min(160, 30 + times * 8));
        } else if (done()) ShopScreen.sound(SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), .7f);
        else { ShopScreen.sound(SoundEvents.NOTE_BLOCK_CHIME.value(), 1 + .1f * line); burst(10); }
    }

    /** False while a heist goes on after a grab that worked. */
    private boolean done() { return play != null && (play.won() > 0 || game != 1 || play.shown()[0] == 0); }

    private void burst(int n) {
        for (int i = 0; i < n; i++) scraps.add(new Scrap(stageX + stageW / 2.0 + random.nextGaussian() * 30, stageY + STAGE * .6, random.nextGaussian() * 90, -60 - random.nextDouble() * 130,
            LANES[random.nextInt(4)] | 0xff000000, System.currentTimeMillis()));
    }

    // ---- What the page is made of
    private long purse(ShopScreen s) { return divine ? s.coins() : s.ordinaryBank + s.ordinaryCarried; }
    private static String coins(long n, boolean divine) { return divine ? ShopScreen.number(n) + (n == 1 ? " God Coin" : " God Coins") : ShopScreen.number(n) + "c"; }

    /** Finer than the wheel's: 47.5% must not read as 48%. */
    private static String percent(double chance) {
        return java.math.BigDecimal.valueOf(chance * 100).setScale(chance < .01 ? 2 : 1, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString() + "%";
    }

    /** 1, 2, 5, 10, 20, 50 and so on, ending at the largest bet allowed. */
    private void step(int way, int max) {
        int next = way > 0 ? max : 1;
        for (long ten = 1; ten <= max; ten *= 10) for (int s : STEPS) {
            long n = s * ten;
            if (way > 0 && n > bet) next = (int) Math.min(next, n);
            if (way < 0 && n < bet) next = (int) Math.max(next, n);
        }
        bet = next;
    }

    private void send(ShopScreen s, int slot) {
        if (waiting) return;
        waiting = true; play = null; leaving = game == 1 && slot == 1; scraps.clear();
        line = s.heist.done();
        s.send(new ShopAct("den", slot, bet, 0, divine ? "divine" : "coin", GAMES[game]));
    }

    public void draw(ShopScreen s, GuiGraphicsExtractor g, int mx, int my, int x, int y, int w, int h) {
        var font = s.font();
        boolean robbing = s.heist.on();
        if (robbing && !waiting) { game = 1; divine = s.heist.divine(); bet = (int) s.heist.stake(); line = s.heist.done(); }
        else if (!waiting) bet = Math.clamp(bet, 1, s.gamble.max(divine));
        int tab = (w - 8) / 3;
        for (int i = 0; i < 3; i++) {
            int n = i;
            boolean on = i == game;
            PaintedChoices.card(g, x + i * (tab + 4), y, tab, 17, false, on ? 2 : !robbing && ShopScreen.inside(mx, my, x + i * (tab + 4), y, tab, 17) ? 1 : 0);
            g.text(font, NAMES[i], x + i * (tab + 4) + (tab - font.width(NAMES[i])) / 2, y + 5, on ? ShopScreen.GOLD : ShopScreen.INK, false);
            if (!waiting && !robbing) s.area(x + i * (tab + 4), y, tab, 17, () -> { game = n; play = null; s.notice = ""; scraps.clear(); });
        }
        stageX = x; stageY = y + 20; stageW = w;
        g.fill(x, stageY, x + w, stageY + STAGE, NIGHT);
        g.enableScissor(x + 1, stageY + 1, x + w - 1, stageY + STAGE - 1);
        if (game == 0) derby(s, g, mx, my, x, stageY, w); else if (game == 1) heist(s, g, x, stageY, w); else reels(s, g, x, stageY, w);
        long now = System.currentTimeMillis();
        for (Scrap c : scraps) {
            double t = (now - c.born) / 1000.0;
            int px = (int) (c.x + c.vx * t), py = (int) (c.y + c.vy * t + 110 * t * t);
            g.fill(px, py, px + 2, py + 3, c.color);
        }
        g.disableScissor();
        g.outline(x, stageY, w, STAGE, 0xff8a6a34);

        int ty = stageY + STAGE + 4;
        s.text(g, says(s), x, ty, w);
        double back = game == 0 ? s.gamble.derby() : game == 1 ? s.gamble.heist() : s.gamble.reels();
        s.text(g, "Long run: **" + percent(back) + "** comes back. {-The Den keeps " + percent(1 - back) + ".}", x, ty + 11, w);

        // The bet.
        int by = y + h - 40, half = (w - 4) / 2;
        boolean free = !waiting && !robbing;
        s.button(g, mx, my, x, by, half, 16, "Coins: " + (divine ? "God Coins" : "Copper"), free, () -> { divine = !divine; bet = divine ? 1 : 10; play = null; s.notice = ""; });
        PaintedChoices.card(g, x + half + 4, by, half, 16, false, 0);
        s.button(g, mx, my, x + half + 4, by, 18, 16, "-", free && bet > 1, () -> step(-1, s.gamble.max(divine)));
        s.button(g, mx, my, x + w - 18, by, 18, 16, "+", free && bet < s.gamble.max(divine), () -> step(1, s.gamble.max(divine)));
        String stake = "Bet: " + coins(bet, divine);
        g.text(font, stake, x + half + 4 + (half - font.width(stake)) / 2, by + 4, ShopScreen.INK, false);

        by += 19;
        if (robbing && game == 1) {
            s.button(g, mx, my, x, by, half, 20, waiting ? "Shhh..." : "Grab more! (" + percent(s.gamble.grab(line)) + ")", !waiting, () -> send(s, 0));
            s.button(g, mx, my, x + half + 4, by, half, 20, "Leave with " + coins(s.heist.pot(), divine), !waiting, () -> send(s, 1));
            return;
        }
        boolean afford = purse(s) >= bet;
        String go = waiting ? game == 0 ? "Run, run, run!" : game == 1 ? "Shhh..." : "Spinning..." : !s.gamble.open() ? "The Den is closed" : !afford ? "Not enough coins"
            : game == 0 ? pick < 0 ? "Pick a racer" : "Bet on " + DenStage.name(pick) : game == 1 ? "Sneak in! (" + percent(s.gamble.grab(0)) + ")" : "SPIN!";
        s.button(g, mx, my, x, by, w - 96, 20, go, !waiting && s.gamble.open() && afford && (game != 0 || pick >= 0), () -> send(s, pick));
        long net = divine ? netDivine : netMoney;
        s.text(g, "This visit\n" + (net == 0 ? "**even**" : net > 0 ? "{++" + coins(net, divine) + "}" : "{-" + coins(net, divine) + "}"), x + w - 90, by + 1, 92);
    }

    /** The line under the stage: what just happened, or what to do. */
    private String says(ShopScreen s) {
        if (!s.notice.isEmpty()) return "{-" + s.notice + "}";
        if (play != null && !waiting && done()) {
            if (play.won() > 0) return "{+YOU WON " + coins(play.won(), play.divine()) + "!} It is in your bank.";
            return game == 0 ? play.shown()[0] == Gamble.HOUSE ? "{-The House wins!} Nobody gets paid." : "**" + DenStage.name(play.shown()[0]) + "** wins. {-You lost " + coins(play.stake(), play.divine()) + ".}"
                : game == 1 ? "{-IT WOKE UP!} You drop everything and run." : "{-No match.} You lost " + coins(play.stake(), play.divine()) + ".";
        }
        if (game == 0) return pick < 0 ? "**Click a racer.** If it wins, your bet is paid back many times." : "**" + DenStage.name(pick) + "** pays **" + Gamble.PAYS[pick] + "x** your bet.";
        if (game == 1) return s.heist.on() ? "You hold **" + coins(s.heist.pot(), s.heist.divine()) + "**. {-Wake it and you lose it all.}" : "Steal from a **sleeping dragon**. Leave before it wakes up!";
        return "**Match three.** Two pigs pay too.";
    }

    private void derby(ShopScreen s, GuiGraphicsExtractor g, int mx, int my, int x, int y, int w) {
        var font = s.font();
        int lane = 22, label = 116, from = x + label + 14, to = x + w - 16;
        double t = play != null && game == 0 ? at() : 0;
        for (int i = 0; i < 5; i++) {
            int ly = y + 1 + i * lane, n = i;
            boolean house = i == Gamble.HOUSE, on = i == pick, hover = !house && !waiting && ShopScreen.inside(mx, my, x, ly, w, lane - 1);
            g.fill(x + 1, ly, x + w - 1, ly + lane - 1, i % 2 == 0 ? 0xff2f5136 : 0xff345a3c);
            g.fill(x + label, ly + lane - 4, x + w - 1, ly + lane - 1, 0xff7a5a38);
            for (int k = 0; k < 6; k++) g.fill(to + k % 2 * 3, ly + k * 4 - 1, to + k % 2 * 3 + 3, ly + k * 4 + 3, k % 2 == 0 ? CREAM : 0xff222222);
            g.fill(x + 1, ly, x + label, ly + lane - 1, on ? 0xff6a5220 : hover ? 0xff33485e : 0xff1c2a3a);
            g.fill(x + 1, ly, x + 4, ly + lane - 1, LANES[i]);
            g.text(font, DenStage.name(i), x + 8, ly + 2, on ? ShopScreen.GOLD : CREAM, false);
            g.text(font, house ? "nobody is paid" : "pays " + Gamble.PAYS[i] + "x", x + 8, ly + 12, DIM, false);
            String odds = percent(s.gamble.racer(i));
            g.text(font, odds, x + label - 5 - font.width(odds), ly + 7, LANES[i], false);
            if (!house && !waiting) s.area(x, ly, w, lane - 1, () -> { pick = n; play = null; s.notice = ""; });
        }
        for (int i = 0; i < 5; i++) {
            double run = places[i] * t + Math.sin(t * 9 + swing[i]) * .09 * t * (1 - t) * 4;
            stage.racer(g, i, (int) (from + (to - from) * Math.clamp(run, 0, 1)), y + 1 + i * lane + lane - 4, 15);
        }
        if (play != null && !waiting && System.currentTimeMillis() / 250 % 2 == 0) g.outline(x + 1, y + 1 + play.shown()[0] * lane, w - 2, lane - 1, ShopScreen.GOLD);
    }

    private void heist(ShopScreen s, GuiGraphicsExtractor g, int x, int y, int w) {
        var font = s.font();
        int side = 104, room = w - side, floor = y + STAGE - 20;
        boolean awake = caught() && at() > .3;
        g.fillGradient(x, y, x + room, y + STAGE, awake ? 0xff5a1c12 : 0xff1a2136, awake ? 0xffa03c14 : 0xff3a2c22);
        // Its bed: the hoard gets smaller as you steal.
        int left = Gamble.POT.length - (waiting || s.heist.on() ? line : 0);
        var coin = new ItemStack(GloryMod.GOD_COIN.get());
        var gold = new ItemStack(Money.item(Money.Coin.GOLD));
        var pile = new Random(7);
        for (int i = 0; i < 10 + left * 7; i++) {
            int px = x + 2 + pile.nextInt(room - 18), py = floor + 2 - pile.nextInt(9) + (i % 3) * 3;
            g.fakeItem(i % 9 == 0 ? coin : gold, px, py);
        }
        stage.dragon(g, x + room / 2 + 4, floor + 6, 20);
        if (!awake) for (int i = 0; i < 3; i++) {
            double t = (System.currentTimeMillis() / 2400.0 + i / 3.0) % 1;
            g.text(font, i == 0 ? "z" : "Z", (int) (x + room * .2 + t * 14 + Math.sin(t * 6) * 3), (int) (y + 52 - t * 40), (int) (255 * (1 - t)) << 24 | 0xdfe9ff, false);
        } else g.text(font, Component.literal("ROAAAR!").withStyle(c -> c.withBold(true)), x + 8 + random.nextInt(3), y + 8 + random.nextInt(3), 0xffffdd63, true);
        // The pot, from the bottom up.
        int lx = x + room;
        g.fill(lx, y, x + w, y + STAGE, 0xff18222f);
        int steps = Gamble.POT.length;
        for (int i = 0; i < steps; i++) {
            int ly = y + STAGE - 1 - (i + 1) * 13 - 3;
            boolean have = s.heist.on() && i < line, next = i == (s.heist.on() ? line : 0);
            g.fill(lx + 2, ly, x + w - 2, ly + 12, have ? 0xff6a5220 : next ? 0xff33485e : 0xff1f2d3d);
            g.text(font, Gamble.POT[i] + "x", lx + 6, ly + 2, have || next ? ShopScreen.GOLD : CREAM, false);
            String odds = have ? "got it" : percent(s.gamble.grab(i));
            g.text(font, odds, x + w - 6 - font.width(odds), ly + 2, have ? ShopScreen.GOLD : next ? CREAM : DIM, false);
        }
    }

    private static ItemStack picture(int i) {
        return new ItemStack(switch (i) {
            case Gamble.PIG -> eternia.fun.Fun.minikin("goldie");
            case Gamble.SHROOM -> eternia.fun.Fun.minikin("shroom");
            case Gamble.COIN -> GloryMod.GOD_COIN.get();
            case Gamble.GEM -> Items.DIAMOND;
            default -> Items.DRAGON_EGG;
        });
    }

    private static double stop(int reel) { return .5 + reel * .25; }

    private void reels(ShopScreen s, GuiGraphicsExtractor g, int x, int y, int w) {
        var font = s.font();
        int side = 128, room = w - side, size = 56, gap = 6, left = x + (room - 3 * size - 2 * gap) / 2, top = y + (STAGE - 76) / 2;
        boolean mine = play != null && game == 2, won = mine && !waiting && play.won() > 0;
        long now = System.currentTimeMillis();
        g.fillGradient(x, y, x + room, y + STAGE, 0xff4a1f3a, 0xff241028);
        for (int i = 0; i < 22; i++) {   // the lamps round the machine
            boolean lit = (now / (won ? 90 : 350) + i) % 3 == 0;
            int px = x + 6 + i % 11 * (room - 14) / 10;
            g.fill(px, i < 11 ? y + 6 : y + STAGE - 9, px + 3, i < 11 ? y + 9 : y + STAGE - 6, lit ? 0xffffdd63 : 0xff7a4a3a);
        }
        double t = mine ? at() : 1;
        for (int r = 0; r < 3; r++) {
            int rx = left + r * (size + gap);
            g.fill(rx - 2, top - 2, rx + size + 2, top + 78, 0xffc8963c);
            g.fillGradient(rx, top, rx + size, top + 76, 0xffd8d2c4, 0xfffaf6ea);
            int shown = mine ? play.shown()[r] : resting[r];
            // Turns whole pictures and slows down onto the one the server drew.
            double p = mine ? Math.min(1, t / stop(r)) : 1, turned = (1 - Math.pow(1 - p, 2.4)) * (12 + 5 * r) - (12 + 5 * r);
            if (waiting && play == null) turned = -(now % 1000) / 1000.0 * 9;
            g.enableScissor(Math.max(rx, x + 1), top, rx + size, top + 76);
            int whole = (int) Math.floor(turned);
            for (int k = -1; k <= 1; k++) {
                int place = whole + k + (turned > whole + .5 ? 1 : 0);
                double off = turned - place;
                if (Math.abs(off) > 1) continue;
                var pose = g.pose();
                pose.pushMatrix();
                pose.translate(rx + size / 2f, (float) (top + 38 + off * 62));
                boolean pop = won && (play.won() / play.stake() != Gamble.PAIR || shown == Gamble.PIG);
                float big = pop ? 2.8f + .3f * (float) Math.sin(now / 90.0) : 2.6f;
                pose.scale(big, big);
                g.fakeItem(picture(place == 0 ? shown : Math.floorMod(place * 7 + r * 3, 5)), -8, -8);
                pose.popMatrix();
            }
            g.disableScissor();
            g.fillGradient(rx, top, rx + size, top + 14, 0x90402030, 0x00402030);
            g.fillGradient(rx, top + 62, rx + size, top + 76, 0x00402030, 0x90402030);
        }
        // What pays, and how often.
        int px = x + room;
        g.fill(px, y, x + w, y + STAGE, 0xff18222f);
        for (int i = 0; i <= Gamble.TRIPLE.length; i++) {
            int line = Gamble.TRIPLE.length - i, ly = y + 1 + i * 18 + 1;
            boolean hit = won && play.won() / play.stake() == Gamble.pays(line);
            if (hit) g.fill(px + 1, ly, x + w - 1, ly + 18, 0xff6a5220);
            g.fill(px + 3, ly + 1, px + 45, ly + 17, 0xffb9b2a0);
            for (int k = 0; k < (line == 0 ? 2 : 3); k++) g.fakeItem(picture(line == 0 ? Gamble.PIG : line - 1), px + 3 + k * 13, ly + 1);
            g.text(font, Gamble.pays(line) + "x", px + 60, ly + 5, hit ? ShopScreen.GOLD : CREAM, false);
            String odds = percent(s.gamble.line(line));
            g.text(font, odds, x + w - 5 - font.width(odds), ly + 5, DIM, false);
        }
    }

    /** Launch test: turns to a game and plays it with whatever coins the player has. */
    void demo(ShopScreen s, int which) {
        if (s.heist.on()) { send(s, 1); return; }
        game = which; pick = 0; divine = true; bet = 1; play = null;
        send(s, pick);
    }
}
