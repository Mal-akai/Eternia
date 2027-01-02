package eternia.folk.client;

import com.mojang.blaze3d.platform.InputConstants;
import eternia.folk.Bonds;
import eternia.folk.TalkSync;
import eternia.text.Emphasis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** Talking: who it is and how well they like you on the left, what they say and your answers on the right. */
public final class TalkScreen extends Screen {
    private static final int INK = 0xff3a2a1c, FADED = 0xff7a6448, PAPER = 0xffe6d6ac, SHEET = 0xfff0e4c0, WOOD = 0xff4e3420, EDGE = 0xff2a1a0e, GOLD = 0xffeac27c, PALE = 0xffc8b48c, GREEN = 0xff3f7a34;
    private static final int SIDE = 92, ROW = 15;
    private TalkSync data;
    private long said = System.currentTimeMillis();
    private boolean told;

    private TalkScreen(TalkSync s) { super(Component.literal(s.name())); data = s; }

    public static void receive(TalkSync s) {
        var mc = Minecraft.getInstance();
        if (mc.gui.screen() instanceof TalkScreen open) {
            if (s.options().isEmpty()) { open.told = true; mc.gui.setScreen(null); }
            else { if (!s.text().equals(open.data.text())) open.said = System.currentTimeMillis(); open.data = s; }
        } else if (!s.options().isEmpty()) mc.gui.setScreen(new TalkScreen(s));
    }

    /** How long ago they began what they are saying, in ticks. */
    float spoken() { return (System.currentTimeMillis() - said) / 50f; }
    boolean with(net.minecraft.world.entity.Entity e) { return e.getId() == data.entity(); }
    @Override public boolean isPauseScreen() { return false; }
    /** The server forgets the talk however the page was closed. */
    @Override public void removed() { if (!told) { told = true; ClientPacketDistributor.sendToServer(new TalkSync.Pick(data.entity(), "")); } super.removed(); }
    @Override public void tick() { if (minecraft.level == null || minecraft.level.getEntity(data.entity()) == null) onClose(); }

    // Many answers stand in two columns, so that a small window holds them.
    private int columns() { return data.options().size() > 6 ? 2 : 1; }
    private int rows() { return (data.options().size() + columns() - 1) / columns(); }
    private int w() { return Math.min(396, width - 12); }
    private int h() { return Math.min(Math.max(150, rows() * ROW + 92), height - 8); }
    private int left() { return (width - w()) / 2; }
    private int top() { return Math.max(4, height - h() - 26); }
    private int sheetX() { return left() + SIDE + 6; }
    private int sheetW() { return w() - SIDE - 12; }
    private int optionsY() { return top() + h() - 6 - rows() * ROW; }
    private int optionW() { return (sheetW() + 2) / columns() - 2; }
    private int optionX(int i) { return sheetX() + i % columns() * (optionW() + 2); }
    private int optionY(int i) { return optionsY() + i / columns() * ROW; }
    private boolean over(int i, double mx, double my) { return mx >= optionX(i) && my >= optionY(i) && mx < optionX(i) + optionW() && my < optionY(i) + ROW - 2; }

    /** For the launch test: the middle of an answer on the screen, or null. */
    public int[] spot(String id) { for (int i = 0; i < data.options().size(); i++) if (data.options().get(i).id().equals(id)) return new int[] {optionX(i) + optionW() / 2, optionY(i) + ROW / 2}; return null; }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float dt) { }   // the world stays in view
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        int x = left(), y = top(), w = w(), h = h();
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, EDGE);
        g.fill(x, y, x + w, y + h, WOOD);
        person(g, x + 6, y + 6, h - 12, mx, my);
        int sx = sheetX(), sw = sheetW(), end = optionsY() - 4;
        g.text(font, Component.literal(data.name()).withStyle(s -> s.withBold(true)), sx, y + 6, GOLD, true);
        g.text(font, data.title(), sx + sw - font.width(data.title()), y + 6, PALE, false);
        g.fill(sx, y + 18, sx + sw, end, SHEET);
        g.fill(sx, y + 18, sx + sw, y + 19, 0xfffffbe6);
        // The words come as they are spoken, fast enough not to wait for.
        int shown = (int) ((System.currentTimeMillis() - said) / 9), at = y + 23;
        for (var line : font.split(Emphasis.PAPER.of(data.text()), sw - 14)) {
            if (shown <= 0 || at + 9 > end) break;
            int room = shown; int[] n = {0};
            g.text(font, sink -> line.accept((i, style, c) -> n[0]++ >= room || sink.accept(i, style, c)), sx + 7, at, INK, false);
            shown -= n[0]; at += 10;
        }
        for (int i = 0; i < data.options().size(); i++) answer(g, i, over(i, mx, my));
    }

    private void person(GuiGraphicsExtractor g, int x, int y, int h, int mx, int my) {
        boolean made = data.temper().isEmpty();   // a character somebody made: nothing to say under the picture
        int w = SIDE - 6, floor = y + h - (made ? 3 : 44);
        g.fill(x, y, x + w, y + h, PAPER);
        g.fillGradient(x + 3, y + 3, x + w - 3, floor, 0xff9db3a8, 0xffcdbf94);
        if (minecraft.level != null && minecraft.level.getEntity(data.entity()) instanceof LivingEntity e) {
            // Close enough for a face: the belt is where the picture ends.
            float tall = Math.max(.5f, e.getBbHeight() / e.getScale());   // the picture is drawn at full size, children too
            int size = Math.round((floor - y) * (made ? .56f : .78f) / tall * 1.35f);
            InventoryScreen.extractEntityInInventoryFollowsMouse(g, x + 3, y + 3, x + w - 3, floor, size, .27f * tall - (e instanceof eternia.folk.Citizen c && c.act() == eternia.folk.Citizen.SIT ? .62f : 0), mx, my, e);
        }
        if (made) return;
        g.text(font, data.temper(), x + 5, floor + 4, FADED, false);
        String level = Bonds.title(data.level());
        g.text(font, Component.literal(level).withStyle(s -> s.withBold(true)), x + 5, floor + 15, data.level() > 0 ? GREEN : INK, false);
        int from = Bonds.needs(data.level()), to = Bonds.needs(data.level() + 1), bar = w - 10;
        float full = to <= from ? 1 : Math.clamp((data.points() - from) / (float) (to - from), 0, 1);
        g.fill(x + 5, floor + 27, x + 5 + bar, floor + 37, EDGE);
        g.fill(x + 6, floor + 28, x + 6 + Math.round((bar - 2) * full), floor + 36, 0xffc2525a);
        String n = to <= from ? "Best!" : data.points() + "/" + to;
        g.text(font, n, x + 5 + (bar - font.width(n)) / 2, floor + 28, 0xfffff4dc, true);
    }

    private void answer(GuiGraphicsExtractor g, int i, boolean over) {
        var o = data.options().get(i);
        int x = optionX(i), y = optionY(i), w = optionW();
        g.fill(x, y, x + w, y + ROW - 2, over ? GOLD : 0xff6a4a2e);
        int ink = over ? INK : o.id().startsWith("plot:") || o.id().startsWith("quest:") ? 0xffffce71 : 0xfffff0d0, room = w - 10 - font.width(o.label());
        g.text(font, o.label(), x + 5, y + 3, ink, false);
        String hint = o.hint().isEmpty() || room < 24 ? "" : font.width(o.hint()) <= room - 6 ? o.hint() : "";
        if (!hint.isEmpty()) g.text(font, hint, x + w - 5 - font.width(hint), y + 3, over ? 0xff6a4a2e : PALE, false);
        else if (over && !o.hint().isEmpty()) g.text(font, o.hint(), sheetX() + sheetW() - 6 - font.width(o.hint()), optionsY() - 14, FADED, false);   // too long for its row: above the answers
    }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        if (e.button() == InputConstants.MOUSE_BUTTON_LEFT) for (int i = 0; i < data.options().size(); i++) if (over(i, e.x(), e.y())) return pick(i);
        return super.mouseClicked(e, doubleClick);
    }
    /** The number keys answer too. */
    @Override public boolean keyPressed(KeyEvent e) {
        int n = e.key() - InputConstants.KEY_1;
        if (n >= 0 && n < Math.min(9, data.options().size())) return pick(n);
        if (minecraft.options.keyInventory.matches(e)) { onClose(); return true; }
        return super.keyPressed(e);
    }
    private boolean pick(int i) {
        minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1));
        ClientPacketDistributor.sendToServer(new TalkSync.Pick(data.entity(), data.options().get(i).id()));
        return true;
    }
}
