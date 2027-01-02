package eternia.text;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client only: draws what a {@link Voice} says. Framed messages slide in on the right, newest below; the world's own words
 * stand over the sky in the middle. They wait while another screen is open, so nothing is missed behind a menu. A message
 * with buttons is answered with the key shown on it, or with the mouse while the chat is open.
 */
public final class Messages {
    private Messages() {}
    private static final KeyMapping ANSWER = new KeyMapping("key.eternia.answer", InputConstants.KEY_X, eternia.codex.Keys.CATEGORY);
    private static final int PAD = 11, CREST = 32, GAP = 3, MOST = 2, WIDE = 200, SIDE = 40, END = 16, NOTICED = 2500;
    /** Marks the chat's copy of a message, which only shows while the chat is open. */
    private static final String LOG = "Eternia";

    record Act(String label, String command) {}
    static final class Card {
        final MessageNet.Message from; final Voice voice; final String sender, title, face; final Component text; final List<Act> acts;
        /** Milliseconds it has been on the screen, and may be. */
        float age, life;
        /** Where it stands now, on its way to where it belongs; and where its buttons were drawn last. */
        float y = -1, waited; int times = 1;
        final List<int[]> spots = new ArrayList<>();
        float big = 1; int laid, width, height, button; List<FormattedCharSequence> lines, heads;
        /** In the list of old messages: when it came, in words. Nothing in it moves or runs out. */
        String when;

        Card(Voice voice, MessageNet.Message m) {
            from = m; this.voice = voice; sender = m.sender(); title = m.title(); face = m.face(); acts = new ArrayList<>();
            MutableComponent rest = Component.empty();
            m.text().visit((style, s) -> {
                if (style.getClickEvent() instanceof ClickEvent.RunCommand run) acts.add(new Act(s.strip().replaceAll("^\\[|]$", ""), run.command()));
                else rest.append(Component.literal(s).withStyle(style));
                return Optional.empty();
            }, Style.EMPTY);
            text = acts.isEmpty() ? m.text() : rest;
            int letters = title.length() + text.getString().length();
            life = Mth.clamp(2600 + letters * 62, 4200, 14000);
            if (!acts.isEmpty()) life = Math.max(life, 20000);
        }
        boolean urgent() { return voice == Voice.DANGER || voice != Voice.STORY && !acts.isEmpty(); }
        boolean same(Card c) { return voice == c.voice && title.equals(c.title) && sender.equals(c.sender) && text.getString().equals(c.text.getString()); }
        /** What to do now in a story: only the newest counts, and it doesn't wait behind other news. */
        boolean goal() { return voice == Voice.STORY && title.isEmpty() && sender.equals(voice.sender); }
        boolean follows(Card next) { return voice == Voice.STAFF && !acts.isEmpty() && next.acts.stream().noneMatch(a -> a.command.startsWith("/quest join")) && !title.isEmpty() && title.equals(next.title) || voice == Voice.STORY && next.voice == voice && !same(next) && (sender.equals("New quest") && title.equals(next.sender) || !acts.isEmpty() && (sender.equals(next.sender) || sender.equals(next.title) || !next.acts.isEmpty() && acts.getFirst().command.equals(next.acts.getFirst().command))); }
        /** Who goes first when several wait: what hurts, what to do now, what wants an answer or comes from the staff, and then the rest. */
        int rank() { return voice == Voice.DANGER ? 0 : goal() ? 1 : voice == Voice.STAFF || !acts.isEmpty() ? 2 : 3; }
        void lay(Font font, int most) {
            if (laid == most * 64 + crest) return;
            laid = most * 64 + crest;
            int room = most - PAD * 2 - crest - 7, wide = font.width(sender);
            heads = title.isEmpty() ? List.of() : font.split(bold(title), room);
            for (var l : heads) wide = Math.max(wide, font.width(l));
            lines = text.getString().isBlank() ? List.of() : font.split(text, room);
            for (var l : lines) wide = Math.max(wide, font.width(l));
            int row = acts.isEmpty() ? 0 : -4;
            for (int i = 0; i < acts.size(); i++) row += buttonWidth(font, i, acts.get(i)) + 4;
            int side = PAD * 2 + crest + 7;
            width = Math.max(Math.min(most, Math.max(80, side + wide)), side + row);
            button = PAD - 1 + head() + lines.size() * 10 + 2;
            height = Math.max(PAD * 2 + crest - 4, button + (acts.isEmpty() ? 0 : 17) + PAD - 3);
        }
        /** As a banner: everything in the middle, and the title in larger letters. */
        void wide(Font font, int most, float large) {
            if (laid == -most) return;
            laid = -most;
            int room = most - SIDE - END, wide = font.width(sender);
            big = font.width(bold(title)) * large > room ? 1 : large;   // a long title stays in one line
            heads = title.isEmpty() ? List.of() : font.split(bold(title), (int) (room / big));
            for (var l : heads) wide = Math.max(wide, Math.round(font.width(l) * big));
            lines = text.getString().isBlank() ? List.of() : font.split(text, room);
            for (var l : lines) wide = Math.max(wide, font.width(l));
            int row = acts.isEmpty() ? 0 : -4;
            for (int i = 0; i < acts.size(); i++) row += buttonWidth(font, i, acts.get(i)) + 4;
            width = Math.max(120, Math.max(wide, row) + SIDE + END);
            button = PAD - 1 + 11 + heads.size() * (Math.round(9 * big) + 1) + 2 + lines.size() * 10 + 1;
            height = button + (acts.isEmpty() ? 0 : 17) + PAD - 3;
        }
        int head() { return (sender.isEmpty() && when == null ? 0 : 11) + (heads.isEmpty() ? 0 : heads.size() * 10 + 2); }
    }

    private static final KeyMapping READ = new KeyMapping("key.eternia.messages", InputConstants.KEY_M, eternia.codex.Keys.CATEGORY);
    /** What Systemus says: one banner at a time, at the top of the screen in the middle. */
    private static final LinkedList<Card> BANNERS = new LinkedList<>();
    /** Where the boss bars of this picture end, and how far down and to the right the banner reaches, 0 without one. */
    private static int bars, bannerDown, bannerRight;
    private static final LinkedList<Card> WAITING = new LinkedList<>();
    private static final List<Card> SHOWN = new ArrayList<>();
    private static final ArrayDeque<Card> OMENS = new ArrayDeque<>();
    private static long last, rang;
    /** How large the cards are drawn against the rest of the screen. */
    private static float small = 1;
    /** How wide a crest or a face is: one real pixel finer than the letters, so it takes little room and stays sharp. */
    private static int crest = CREST;
    /** How far the cards have slid out of the way of big words in the middle of the screen, 0 to 1. */
    private static float cover;
    private static boolean chatting;

    static void install(IEventBus bus) {
        bus.addListener((RegisterKeyMappingsEvent e) -> { e.register(ANSWER); e.register(READ); });
        bus.addListener((RegisterGuiLayersEvent e) -> e.registerAboveAll(Identifier.fromNamespaceAndPath("eternia", "messages"), Messages::draw));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingIn e) -> MessageLog.open());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> { clear(); MessageLog.close(); });
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, (net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent.BossEventProgress e) -> bars = e.getY() + 8);
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener((ScreenEvent.MouseButtonPressed.Pre e) -> { if (e.getScreen() instanceof ChatScreen && click(e.getMouseX(), e.getMouseY())) e.setCanceled(true); });
    }

    /** Takes everything off the screen. */
    public static void clear() { WAITING.clear(); SHOWN.clear(); OMENS.clear(); BANNERS.clear(); }

    private static void tick() {
        var mc = Minecraft.getInstance();
        boolean open = mc.gui.screen() instanceof ChatScreen;
        if (open != chatting) { chatting = open; mc.gui.hud.getChat().rescaleChat(); }   // the copies come and go with the chat
        while (READ.consumeClick()) if (mc.player != null && mc.gui.screen() == null) { mc.gui.setScreen(new MessageScreen()); net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new MessageNet.Opened()); }
        MessageLog.tick();
        while (ANSWER.consumeClick()) if (!BANNERS.isEmpty() && press(mc, BANNERS.peek())) continue; else for (int i = SHOWN.size() - 1; i >= 0; i--) {
            if (press(mc, SHOWN.get(i))) break;
        }
    }
    private static boolean press(Minecraft mc, Card c) {
        int n = mc.player != null && mc.player.isShiftKeyDown() ? 1 : 0;
        if (c.acts.size() <= n || c.age <= 500 || c.age >= c.life) return false;   // never the one that has just come up under a finger
        answer(c, n); return true;
    }
    static boolean reads(net.minecraft.client.input.KeyEvent e) { return READ.matches(e); }
    static String readKey() { return READ.getTranslatedKeyMessage().getString().toUpperCase(java.util.Locale.ROOT); }
    private static boolean click(double x, double y) {
        if (!BANNERS.isEmpty() && click(BANNERS.peek(), x, y)) return true;
        for (var c : SHOWN) if (click(c, x, y)) return true;
        return false;
    }
    static boolean click(Card c, double x, double y) {
        for (int i = 0; i < c.spots.size(); i++) {
            int[] s = c.spots.get(i);
            if (x >= s[0] && y >= s[1] && x < s[2] && y < s[3] && (c.when != null || c.age < c.life)) { answer(c, i); return true; }
        }
        return false;
    }
    private static void answer(Card c, int n) {
        var mc = Minecraft.getInstance();
        if (mc.player == null) return;
        String command = c.acts.get(n).command;
        c.life = c.age;
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
        mc.player.connection.sendCommand(command.startsWith("/") ? command.substring(1) : command);
    }

    static void receive(MessageNet.Message m) {
        var mc = Minecraft.getInstance();
        if (m.voice() < 0 || m.voice() >= Voice.values().length) return;
        var card = new Card(Voice.values()[m.voice()], m);
        write(mc, card, m.text());
        MessageLog.add(m);
        if (card.voice == Voice.SYSTEMUS) {
            for (var c : BANNERS) if (c.same(card) && c.age < c.life) { c.times++; c.age = Math.min(c.age, 400); return; }
            if (BANNERS.size() > 5) BANNERS.remove(1);   // a long queue tells old news; what falls out can still be read on the page
            if (card.acts.isEmpty()) card.life = Math.min(card.life, 10000);
            BANNERS.add(card);
            return;
        }
        if (card.voice == Voice.WORLD) {
            for (var o : OMENS) if (o.same(card)) return;
            if (OMENS.size() > 2) OMENS.removeLast();
            OMENS.add(card);
            return;
        }
        // The next step of a story takes the place of the one before it, whose button would do the same.
        for (var c : SHOWN) if (c.follows(card)) c.life = Math.min(c.life, c.age);
        WAITING.removeIf(c -> c.follows(card));
        for (var c : SHOWN) if (c.same(card) && c.age < c.life) { c.times++; c.age = Math.min(c.age, 400 + c.text.getString().length() * 14f); return; }
        for (var c : WAITING) if (c.same(card)) { c.times++; return; }
        if (card.goal()) { WAITING.removeIf(Card::goal); for (var c : SHOWN) if (c.goal()) c.life = Math.min(c.life, c.age); }
        queue(card, false);
    }
    /** Behind everything that matters as much, or in front of it. */
    private static void queue(Card card, boolean first) {
        int i = 0;
        for (var c : WAITING) { if (first ? c.rank() >= card.rank() : c.rank() > card.rank()) break; i++; }
        WAITING.add(i, card);
    }
    /** Makes room for something else. Whatever could not be read yet comes back later. */
    private static void aside(Card c) {
        if (c.age >= c.life) return;
        if (c.age * 2 < c.life) { var again = new Card(c.voice, c.from); again.times = c.times; queue(again, true); }
        c.life = c.age;
    }

    /** The chat keeps a copy, with the sender in front and a bar in their colour. Who has the chat closed doesn't see it. */
    private static void write(Minecraft mc, Card c, Component text) {
        var chat = mc.gui.hud.getChat();
        var line = Component.empty();
        if (!c.sender.isEmpty()) line.append(Component.literal(c.sender + "  ").withColor(c.voice.paper ? 0xd9be88 : c.voice.color));
        if (!c.title.isEmpty()) line.append(Component.literal(c.title + (c.text.getString().isBlank() ? "" : "  ")).withStyle(s -> s.withBold(true).withColor(0xfff2c8)));
        // Ink meant for paper can't be read on the chat's black: everything but the buttons turns pale there.
        if (c.voice.paper) text.visit((style, s) -> { line.append(Component.literal(s).withStyle(style.getClickEvent() != null ? style : style.withColor(style.isBold() ? 0xffce71 : 0xe8dcc4))); return Optional.empty(); }, Style.EMPTY);
        else line.append(text);
        var copy = new GuiMessage(mc.gui.hud.getGuiTicks(), line, null, GuiMessageSource.SYSTEM_SERVER, new GuiMessageTag(c.voice.paper ? 0xd9be88 : c.voice.color, null, null, LOG));
        chat.logChatMessage(copy);
        chat.addMessageToDisplayQueue(copy);
        chat.addMessageToQueue(copy);
    }
    /** For ChatCopyMixin. */
    public static boolean hides(GuiMessage m) { return m.tag() != null && LOG.equals(m.tag().logTag()) && !(Minecraft.getInstance().gui.screen() instanceof ChatScreen); }

    private static int bossAt = -100; private static boolean bossNear;
    /** Whether an angry boss or mythical beast is near. The life bar stands where the messages would. */
    private static boolean boss(Minecraft mc) {
        int t = mc.player.tickCount; if (Math.abs(t - bossAt) < 10) return bossNear; bossAt = t; bossNear = false;
        for (var e : mc.level.entitiesForRendering()) if ((eternia.boss.Bosses.is(e) || e instanceof eternia.mythical.MythicalBeast) && e instanceof net.minecraft.world.entity.Mob m && m.isAlive() && m.isAggressive() && m.distanceToSqr(mc.player) < 40 * 40) bossNear = true;
        return bossNear;
    }

    // ---- drawing ----

    /** Their size follows the screen, not the interface: a large interface would fill the view with them. Returns how large that is. */
    static float measure(Minecraft mc) {
        int gui = Math.max(1, mc.getWindow().getGuiScale()); dots = Math.min(gui, Math.max(2, Math.round(mc.getWindow().getHeight() / 540f)) + eternia.vfx.VisualSettings.messages());
        crest = CREST * Math.max(1, dots - 1) / dots;
        return small = dots / (float) gui;
    }
    private static int dots = 2;

    private static void draw(GuiGraphicsExtractor g, DeltaTracker partial) {
        var mc = Minecraft.getInstance();
        long now = System.currentTimeMillis();
        float step = Math.min(100, now - last); last = now;
        int bar = bars; bars = bannerDown = bannerRight = 0;
        if (mc.player == null || mc.gui.hud.isHidden() || mc.getCameraEntity() != mc.player) return;
        boolean wait = mc.gui.screen() != null && !(mc.gui.screen() instanceof ChatScreen);
        // Nobody can read a letter with a sword at their throat: in a fight with a player or a boss only danger and questions show.
        boolean fight = eternia.combat.Clash.known(mc.player) || boss(mc);
        if (fight) for (int i = SHOWN.size() - 1; i >= 0; i--) if (!SHOWN.get(i).urgent()) { var c = SHOWN.remove(i); if (c.age < c.life * .6f) { c.age = 0; c.y = -1; queue(c, true); } }
        measure(mc);
        banner(g, mc, step, bar, wait || fight);
        if (fight && !OMENS.isEmpty()) OMENS.peek().age = 0;   // told again when it is over
        else if (!wait) omen(g, mc, step);
        measure(mc);
        int across = (int) (g.guiWidth() / small), most = Math.min(WIDE, (int) (across * .46f));
        int top = mc.player.getActiveEffects().isEmpty() ? 6 : mc.player.getActiveEffects().stream().anyMatch(x -> !x.getEffect().value().isBeneficial()) ? 56 : 30, end = (int) (g.guiHeight() / small) - 54;
        if (bannerRight > g.guiWidth() - (most + 8) * small) top = Math.max(top, bannerDown + 3);
        top = (int) (top / small);
        // Big words and key tips stand in the middle, where a small screen has no room beside the messages.
        boolean narrow = g.guiWidth() < 740; int tip = narrow ? eternia.fun.Cheer.tip() : -1;
        if (tip >= 0) end = Math.min(end, (int) (tip / small) - 4);
        boolean loud = narrow && eternia.fun.Cheer.up();
        cover = Mth.clamp(cover + (loud ? step : -step) / 180f, 0, 1);
        if (loud || cover > 0) wait = true;
        int y = top;
        for (int i = 0; i < SHOWN.size(); i++) { var c = SHOWN.get(i); c.lay(mc.font, most); y += c.height + GAP; if (i > 0 && tip >= 0 && y > end + GAP && c.y >= 0) aside(c); }
        while (!wait && (OMENS.isEmpty() || fight) && SHOWN.size() <= MOST && !WAITING.isEmpty()) {
            Card c = null;
            for (var x : WAITING) if (!fight || x.urgent()) { c = x; break; }
            if (c == null || SHOWN.size() == MOST && c.rank() > 1) break;   // two are enough to read; danger and what to do now may be the third
            c.lay(mc.font, most);
            if (!SHOWN.isEmpty() && y + c.height > end) {
                for (var o : List.copyOf(SHOWN)) if (o.rank() > c.rank() && o.rank() > 1 && o.age > NOTICED) aside(o);   // less than this waits for more
                break;
            }
            WAITING.remove(c); SHOWN.add(c); y += c.height + GAP;
            if (now - rang > 250) { rang = now; ring(mc, c.voice); }
        }
        y = top;
        g.pose().pushMatrix(); g.pose().scale(small, small);
        for (var it = SHOWN.iterator(); it.hasNext();) {
            var c = it.next();
            if (!wait) c.age += step;
            if (c.age > c.life + 260) { it.remove(); continue; }
            c.y = c.y < 0 ? y : Math.abs(c.y - y) < .6f ? y : c.y + (y - c.y) * Math.min(1, step / 70f);
            y += c.height + GAP;
            float in = 1 - Mth.clamp(c.age / 240f, 0, 1), out = Mth.clamp((c.age - c.life) / 240f, 0, 1);
            card(g, mc, c, across - c.width - 4 + Math.round(Math.min(1, in * in * in + out * out + cover * cover) * (c.width + 12)), Math.round(c.y));
        }
        g.pose().popMatrix();
    }

    /** Systemus: a plate of dark glass between two blades. It drops in below the boss bars, says its piece and is gone. */
    private static void banner(GuiGraphicsExtractor g, Minecraft mc, float step, int bar, boolean wait) {
        if (BANNERS.isEmpty()) return;
        var c = BANNERS.peek(); var font = mc.font; var v = c.voice;
        if (c.age == 0 && (wait || mc.gui.hud.titleTime > 0 || !OMENS.isEmpty() && OMENS.peek().age > 0 || eternia.fun.Cheer.now() || eternia.death.DeathClient.state()[0] > 0)) return;   // one thing at a time
        if (c.age == 0) { ring(mc, v); if (BANNERS.size() > 2 && c.acts.isEmpty()) c.life = Math.min(c.life, 3600); }
        if (!wait) c.age += step;
        if (c.age > c.life + 260) { BANNERS.poll(); return; }
        float big;
        c.wide(font, (int) Mth.clamp(g.guiWidth() * .35f / small, 210, 330), (dots + 1f) / dots); big = c.big;
        int w = c.width, h = c.height, high = Math.max(Math.max(4, bar), com.eternia.dungeons.client.ClientDungeonHud.bottom());
        float in = 1 - Mth.clamp(c.age / 260f, 0, 1), out = Mth.clamp((c.age - c.life) / 240f, 0, 1);
        bannerDown = (int) (high + (h + 4) * small); bannerRight = (int) (g.guiWidth() / 2f + (w / 2f + 16) * small);
        int mid = (int) (g.guiWidth() / small / 2), x = mid - w / 2, y = (int) (high / small) - Math.round((in * in * in + out * out) * (h + high / small + 8));
        g.pose().pushMatrix(); g.pose().scale(small, small); g.nextStratum();
        int wy = y + h / 2 - 16;
        g.blit(RenderPipelines.GUI_TEXTURED, art("wing"), x - 14, wy, 0, 0, 20, 32, 40, 32);
        g.blit(RenderPipelines.GUI_TEXTURED, art("wing"), x + w - 6, wy, 20, 0, 20, 32, 40, 32);
        frame(g, art(v.art), x, y, w, h);
        emblem(g, mc, c, x + 6, y + (h - CREST) / 2);
        mid = x + SIDE + (w - SIDE - END) / 2;
        int ty = y + PAD - 2;
        String from = c.sender + (c.times > 1 ? "  x" + c.times : "");
        g.text(font, from, mid - font.width(from) / 2, ty, 0xff000000 | v.color, true); ty += 11;
        for (var l : c.heads) {
            g.pose().pushMatrix(); g.pose().translate(mid, ty); g.pose().scale(big, big); g.text(font, l, -font.width(l) / 2, 0, 0xff000000 | v.title, true); g.pose().popMatrix();
            ty += Math.round(9 * big) + 1;
        }
        ty += 2;
        for (var l : c.lines) { g.text(font, l, mid - font.width(l) / 2, ty, 0xffe9e2d4, true); ty += 10; }
        int row = -4; for (int i = 0; i < c.acts.size(); i++) row += buttonWidth(font, i, c.acts.get(i)) + 4;
        buttons(g, mc, c, mid - row / 2, y + c.button, x, y);
        g.pose().popMatrix();
    }

    static void card(GuiGraphicsExtractor g, Minecraft mc, Card c, int x, int y) {
        var font = mc.font; var v = c.voice;
        int w = c.width, h = c.height;
        g.nextStratum();
        frame(g, art(v == Voice.WORLD ? "staff" : v.art), x, y, w, h);
        int cx = x + PAD - 1, cy = y + Math.min(PAD - 2, (h - crest) / 2);
        face(g, mc, c, cx, cy);
        int tx = cx + crest + 7, ty = y + PAD - 1;
        boolean shade = !v.paper;
        if (!c.sender.isEmpty() || c.when != null) {
            g.text(font, c.sender, tx, ty, 0xff000000 | v.color, shade);
            if (c.times > 1 || c.when != null) { String n = (c.times > 1 ? "x" + c.times : "") + (c.when == null ? "" : (c.times > 1 ? "  " : "") + c.when); g.text(font, n, x + w - PAD - font.width(n), ty, 0xff000000 | v.color, shade); }
            ty += 11;
        }
        for (var l : c.heads) { g.text(font, l, tx, ty, 0xff000000 | v.title, shade); ty += 10; }
        if (!c.heads.isEmpty()) ty += 2;
        int shown = c.when != null ? 9999 : (int) ((c.age - 160) / 11);   // written while you look, faster than anybody reads
        for (var line : c.lines) {
            if (shown <= 0) break;
            int room = shown; int[] n = {0};
            g.text(font, sink -> line.accept((i, style, ch) -> n[0]++ >= room || sink.accept(i, style, ch)), tx, ty, v.paper ? 0xff3a2a1c : 0xffe9e2d4, shade);
            shown -= n[0]; ty += 10;
        }
        buttons(g, mc, c, tx, y + c.button, x, y);
    }
    /** The answers, and how long is left to give one. */
    private static void buttons(GuiGraphicsExtractor g, Minecraft mc, Card c, int bx, int by, int x, int y) {
        var font = mc.font; int w = c.width, h = c.height;
        c.spots.clear();
        for (int i = 0; i < c.acts.size(); i++) {
            var a = c.acts.get(i); int bw = buttonWidth(font, i, a) - (c.when != null && i < 2 ? font.width(cap(i)) + 7 : 0);
            boolean over = (c.when != null || mc.gui.screen() instanceof ChatScreen) && mouse(mc, bx, by, bw, 15);
            slab(g, over ? 16 : 0, bx, by, bw);
            int lx = bx + 6;
            if (i < 2 && c.when == null) {   // the key that gives this answer, on a little cap
                String key = cap(i); int kw = font.width(key) + 5;
                g.fill(lx - 2, by + 2, lx - 2 + kw, by + 13, 0xff1a0d0a); g.fill(lx - 1, by + 3, lx - 3 + kw, by + 11, 0xfff0dfb6); g.fill(lx - 1, by + 11, lx - 3 + kw, by + 12, 0xff9a7446);
                g.text(font, key, lx + 1, by + 3, 0xff2a1710, false); lx += kw + 2;
            }
            g.text(font, bold(a.label), lx, by + 4, over ? 0xff2a1710 : 0xfffff2c8, !over);
            c.spots.add(new int[] {(int) (bx * small), (int) (by * small), (int) ((bx + bw) * small), (int) ((by + 15) * small)}); bx += bw + 4;
        }
        if (!c.acts.isEmpty() && c.when == null && c.age < c.life) {   // how long is left to answer
            int full = w - PAD * 2, left = Math.round(full * (1 - c.age / c.life));
            g.fill(x + PAD, y + h - 8, x + PAD + full, y + h - 7, 0x60000000); g.fill(x + PAD, y + h - 8, x + PAD + left, y + h - 7, 0xff000000 | c.voice.color);
        }
    }
    private static String cap(int i) { String key = ANSWER.getTranslatedKeyMessage().getString().toUpperCase(java.util.Locale.ROOT); return i == 0 ? key : "\u21e7" + key; }
    private static int buttonWidth(Font font, int i, Act a) { return font.width(bold(a.label)) + 12 + (i < 2 ? font.width(cap(i)) + 7 : 0); }
    private static boolean mouse(Minecraft mc, int x, int y, int w, int h) {
        double mx = mc.mouseHandler.getScaledXPos(mc.getWindow()), my = mc.mouseHandler.getScaledYPos(mc.getWindow());
        return mx >= x * small && my >= y * small && mx < (x + w) * small && my < (y + h) * small;
    }
    static Component bold(String s) { return Component.literal(s).withStyle(x -> x.withBold(true)); }

    private static void face(GuiGraphicsExtractor g, Minecraft mc, Card c, int x, int y) {
        g.pose().pushMatrix(); g.pose().translate(x, y); g.pose().scale(crest / (float) CREST, crest / (float) CREST);
        emblem(g, mc, c, 0, 0);
        g.pose().popMatrix();
    }
    private static void emblem(GuiGraphicsExtractor g, Minecraft mc, Card c, int x, int y) {
        String[] f = c.face.split(":", 2);
        switch (f[0]) {
            case "look" -> { niche(g, x, y); eternia.folk.client.Face.draw(g, Long.parseLong(f[1]), x + 4, y + 4, 24); }
            case "player" -> {
                var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(UUID.fromString(f[1]));
                if (info == null) crest(g, "voice", x, y); else { niche(g, x, y); PlayerFaceExtractor.extractRenderState(g, info.getSkin(), x + 4, y + 4, 24); }
            }
            case "item" -> {
                niche(g, x, y);
                var item = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(f[1])));
                g.pose().pushMatrix(); g.pose().translate(x + 4, y + 4); g.pose().scale(1.5f, 1.5f); g.item(item, 0, 0); g.pose().popMatrix();
            }
            case "crest" -> crest(g, f[1], x, y);
            default -> crest(g, c.voice == Voice.FOLK ? "voice" : c.voice.art, x, y);
        }
    }
    static void crest(GuiGraphicsExtractor g, String name, int x, int y) { g.blit(RenderPipelines.GUI_TEXTURED, art("crest_" + name), x, y, 0, 0, CREST, CREST, CREST, CREST); }
    /** A sunk square with a brass edge, for a face or an item. */
    private static void niche(GuiGraphicsExtractor g, int x, int y) {
        g.fill(x + 1, y + 1, x + 31, y + 31, 0xff2a1710); g.fill(x + 2, y + 2, x + 30, y + 30, 0xffa97a38); g.fill(x + 2, y + 2, x + 29, y + 3, 0xfff0d08a); g.fill(x + 2, y + 2, x + 3, y + 29, 0xfff0d08a);
        g.fill(x + 3, y + 3, x + 29, y + 29, 0xff1a0d0a); g.fillGradient(x + 4, y + 4, x + 28, y + 28, 0xff3a3230, 0xff231a1a);
    }

    static Identifier art(String name) { return Identifier.fromNamespaceAndPath("eternia", "textures/gui/message/" + name + ".png"); }
    /** Corners of 16, and 32 in between that repeat: nothing is stretched, so every pixel keeps its size. */
    static void frame(GuiGraphicsExtractor g, Identifier t, int x, int y, int w, int h) {
        for (int py = 0; py < h;) {
            int ph = py == 0 ? 16 : py >= h - 16 ? h - py : Math.min(32, h - 16 - py), v = py == 0 ? 0 : py >= h - 16 ? 48 : 16;
            for (int px = 0; px < w;) {
                int pw = px == 0 ? 16 : px >= w - 16 ? w - px : Math.min(32, w - 16 - px), u = px == 0 ? 0 : px >= w - 16 ? 48 : 16;
                g.blit(RenderPipelines.GUI_TEXTURED, t, x + px, y + py, u, v, pw, ph, 64, 64);
                px += pw;
            }
            py += ph;
        }
    }
    private static void slab(GuiGraphicsExtractor g, int u, int x, int y, int w) {
        var t = art("button");
        for (int[] row : new int[][] {{0, 0, 8}, {8, 9, 7}}) {
            g.blit(RenderPipelines.GUI_TEXTURED, t, x, y + row[0], u, row[1], 4, row[2], 48, 16);
            for (int px = 4; px < w - 4; px += 8) g.blit(RenderPipelines.GUI_TEXTURED, t, x + px, y + row[0], u + 4, row[1], Math.min(8, w - 4 - px), row[2], 48, 16);
            g.blit(RenderPipelines.GUI_TEXTURED, t, x + w - 4, y + row[0], u + 12, row[1], 4, row[2], 48, 16);
        }
    }

    /** The world speaks: a line in large letters, one below it, and the eye between two thorns. */
    private static void omen(GuiGraphicsExtractor g, Minecraft mc, float step) {
        if (OMENS.isEmpty() || mc.gui.hud.titleTime > 0 || OMENS.peek().age > 0 && eternia.fun.Cheer.up()) return;   // big words over it: it goes on after them
        var c = OMENS.peek();
        if (c.age == 0 && !BANNERS.isEmpty() && BANNERS.peek().age > 0) return;
        if (c.age == 0 && (!SHOWN.isEmpty() && (c.waited += step) < 6000 || eternia.fun.Cheer.now())) return;   // one thing at a time
        if (c.age == 0) ring(mc, c.voice);
        c.age += step;
        float life = OMENS.size() > 1 ? Math.min(c.life, 3600) : c.life;
        if (c.age > life) { OMENS.poll(); return; }
        float seen = Math.min(Mth.clamp(c.age / 700f, 0, 1), Mth.clamp((life - c.age) / 600f, 0, 1));
        int alpha = Math.max(8, (int) (255 * seen)) << 24, mid = g.guiWidth() / 2, y = g.guiWidth() < 620 ? 84 : 32, most = Math.min(300, g.guiWidth() - 40);
        g.nextStratum();
        float size = Math.min(1.5f, most / (float) Math.max(1, mc.font.width(c.title)));
        var title = Component.literal(c.title).withStyle(s -> s.withItalic(true));
        g.pose().pushMatrix(); g.pose().translate(mid, y); g.pose().scale(size, size);
        int tw = mc.font.width(title);
        for (int[] o : new int[][] {{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) g.text(mc.font, title, -tw / 2 + o[0], o[1], alpha | 0x1a1210, false);
        g.text(mc.font, title, -tw / 2, 0, alpha | c.voice.title, false);
        g.pose().popMatrix();
        y += 15;
        int open = Math.round(88 * Mth.clamp(c.age / 900f, 0, 1));   // the thorns grow out of the eye
        g.blit(RenderPipelines.GUI_TEXTURED, art("omen"), mid - open, y, 88 - open, 0, open * 2, 15, 176, 15, ARGB.white((int) (255 * seen)));
        y += 17;
        if (!c.text.getString().isBlank()) for (var line : mc.font.split(c.text, most)) {
            int w = mc.font.width(line);
            g.fill(mid - w / 2 - 3, y - 1, mid + w / 2 + 3, y + 9, ARGB.color((int) (90 * seen), 0x0a0806));
            g.text(mc.font, line, mid - w / 2, y, alpha | 0xf0e8d8, true); y += 10;
        }
    }

    private static void ring(Minecraft mc, Voice v) {
        SoundEvent s; float pitch = 1, loud = .5f;
        switch (v) {
            case SYSTEMUS -> { s = SoundEvents.AMETHYST_BLOCK_CHIME; pitch = 1.3f; loud = 1; }
            case GUILD, STORY -> { s = SoundEvents.BOOK_PAGE_TURN; loud = .9f; }
            case CITY -> { s = SoundEvents.BELL_BLOCK; pitch = 1.1f; loud = .25f; }
            case SOUL -> { s = SoundEvents.SOUL_ESCAPE.value(); loud = .8f; }
            case DANGER -> { s = SoundEvents.NOTE_BLOCK_BASEDRUM.value(); pitch = .6f; loud = .9f; }
            case COIN -> { s = SoundEvents.CHAIN_PLACE; pitch = 1.6f; loud = .6f; }
            case SCIENCE -> { s = SoundEvents.COMPARATOR_CLICK; pitch = 1.4f; }
            case STAFF -> { s = SoundEvents.NOTE_BLOCK_BELL.value(); pitch = 1.2f; }
            case WORLD -> { s = SoundEvents.BELL_RESONATE; pitch = .7f; loud = .35f; }
            default -> { return; }
        }
        mc.getSoundManager().play(SimpleSoundInstance.forUI(s, pitch, loud));
    }

    /** For the launch test: what stands on the screen now. */
    public static String shown() {
        var out = new StringBuilder();
        for (var c : BANNERS) out.append("BANNER: ").append(c.title).append("; ");
        for (var c : SHOWN) out.append(c.voice).append(": ").append(c.title).append(c.acts.isEmpty() ? "" : " " + c.acts.stream().map(Act::label).toList()).append("; ");
        for (var c : OMENS) out.append(c.voice).append(": ").append(c.title).append("; ");
        return out.toString();
    }
}
