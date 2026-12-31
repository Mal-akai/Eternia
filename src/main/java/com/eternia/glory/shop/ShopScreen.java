package com.eternia.glory.shop;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import eternia.economy.Money;
import eternia.client.PaintedChoices;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** /glory shop: a list of sections on the left, the chosen one on the right. Add a page by adding to {@link #sections}. */
public final class ShopScreen extends Screen {
    static final int INK = 0xff152737, SOFT = 0xff486071, GOLD = 0xffffda8b, SEA = 0xff146664, PALE = 0xffedf5f5, BAD = 0xffa81f1f, GOOD = 0xff0b6b2e;

    /** One page of the shop. It is drawn into the box given, and makes its own buttons as it draws. */
    interface Section {
        String name();
        void draw(ShopScreen s, GuiGraphicsExtractor g, int mx, int my, int x, int y, int w, int h);
        default void init(ShopScreen s) {}
        default void tick(ShopScreen s) {}
        default boolean scroll(double x, double y, double amount) { return false; }
        /** False while something is playing out that a click must not disturb. */
        default boolean idle() { return true; }
    }

    private record Hit(int x, int y, int w, int h, Runnable run) {}

    final UpgradeSection wheel = new UpgradeSection();
    final DenSection den = new DenSection();
    final List<Section> sections = List.of(new BankSection(), new AbilitySection(), wheel, new TrophySection(), den, new OrdinaryBankSection());
    private final List<Hit> hits = new ArrayList<>();
    final Map<Item, Double> values = new HashMap<>();
    UpgradeOdds odds = UpgradeOdds.DEFAULT;
    long bank, carried, ordinaryBank, ordinaryCarried;
    Gamble gamble = Gamble.DEFAULT;
    Heist heist = Heist.NONE;
    /** What the server said while a game was still playing out: shown when it is over, so the purse does not give it away. */
    private ShopOpen later;
    String notice = "";
    private Section open = sections.getLast();

    ShopScreen(ShopOpen o) {
        super(Component.literal("Eternia Currency"));
        update(o);
        for (Section s : sections) if (s.name().equals(o.page())) open = s;
    }

    void update(ShopOpen o) {
        if (!den.idle()) {
            // An admin's new prices may come first; the last message has the balances.
            later = later == null || !o.values().isEmpty() ? o : new ShopOpen(o.open(), o.odds(), o.bank(), o.carried(), o.ordinaryBank(), o.ordinaryCarried(), later.values(), o.notice(), o.gamble(), o.heist(), o.page());
            return;
        }
        odds = o.odds(); bank = o.bank(); carried = o.carried(); ordinaryBank = o.ordinaryBank(); ordinaryCarried = o.ordinaryCarried(); notice = o.notice(); gamble = o.gamble(); heist = o.heist();
        if (!o.values().isEmpty()) { values.clear(); values.putAll(o.values()); wheel.repriced(); }
    }

    long coins() { return bank + carried; }
    void send(ShopAct act) { notice = ""; ClientPacketDistributor.sendToServer(act); }
    boolean showing(Section s) { return open == s; }
    void show(int section) { open = sections.get(section); notice = ""; }

    @Override protected void init() { for (Section s : sections) s.init(this); }
    <T extends net.minecraft.client.gui.components.AbstractWidget> T widget(T w) { return addRenderableWidget(w); }
    net.minecraft.client.gui.Font font() { return font; }
    @Override public void tick() {
        for (Section s : sections) s.tick(this);
        if (later != null && den.idle()) { var o = later; later = null; update(o); }
    }
    @Override public boolean isPauseScreen() { return false; }

    private int panelW() { return Math.min(440, width - 8); }
    private int panelH() { return Math.min(236, height - 4); }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        hits.clear();
        int l = (width - panelW()) / 2, t = (height - panelH()) / 2, r = l + panelW(), b = t + panelH(), nav = l + 84;
        g.fill(l + 3, t + 4, r + 3, b + 4, 0x40223648);
        PaintedChoices.frame(g,l,t,r-l,b-t,false);
        PaintedChoices.rail(g,l+2,t+2,r-l-4,21);
        PaintedChoices.rail(g,l+2,t+24,nav-l-2,b-t-26);
        g.text(font, "Eternia Currency", l + 8, t + 7, GOLD, false);
        String purse = open instanceof OrdinaryBankSection ? "Ordinary bank: "+number(ordinaryBank)+"c" : "God Coins: "+number(bank)+" bank / "+number(carried)+" carried";
        purse=font.plainSubstrByWidth(purse,Math.max(0,r-l-142));
        g.text(font, purse, r - 8 - font.width(purse), t + 7, GOLD, false);
        int y = t + 29;
        for (Section s : sections) {
            boolean active = s == open;
            boolean hover = inside(mx, my, l + 4, y, 76, 24);
            PaintedChoices.card(g,l+4,y,76,24,false,active?2:hover?1:0);
            g.text(font, s.name(), l + 12, y + 8, active ? GOLD : INK, false);
            hits.add(new Hit(l + 4, y, 76, 24, () -> { if (open.idle()) { open = s; notice = ""; } }));
            y += 27;
        }
        open.draw(this, g, mx, my, nav + 8, t + 30, r - nav - 16, b - t - 36);
        super.extractRenderState(g, mx, my, dt);
    }

    static boolean inside(double x, double y, int l, int t, int w, int h) { return x >= l && x < l + w && y >= t && y < t + h; }
    static String number(long n) { return String.format(java.util.Locale.US, "%,d", n); }

    /** Wrapped text with the usual **key fact** marks. Returns the y below it. */
    int text(GuiGraphicsExtractor g, String text, int x, int y, int w) {
        for (var line : font.split(eternia.text.Emphasis.PAPER.of(text), w)) { g.text(font, line, x, y, INK, false); y += 10; }
        return y;
    }

    void button(GuiGraphicsExtractor g, int mx, int my, int x, int y, int w, int h, String label, boolean enabled, Runnable run) {
        boolean hover = enabled && inside(mx, my, x, y, w, h);
        PaintedChoices.card(g,x,y,w,h,false,!enabled?3:hover?1:2);
        g.text(font, label, x + (w - font.width(label)) / 2, y + (h - 7) / 2, enabled&&!hover?GOLD:INK, false);
        if (enabled) area(x, y, w, h, run);
    }

    void area(int x, int y, int w, int h, Runnable run) { hits.add(new Hit(x, y, w, h, run)); }

    static void sound(net.minecraft.sounds.SoundEvent sound, float pitch) { Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch)); }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        if (e.button() == InputConstants.MOUSE_BUTTON_LEFT) for (Hit hit : List.copyOf(hits)) if (inside(e.x(), e.y(), hit.x, hit.y, hit.w, hit.h)) {
            clearFocus();
            sound(SoundEvents.UI_BUTTON_CLICK.value(), 1);
            hit.run.run();
            return true;
        }
        return super.mouseClicked(e, doubleClick);
    }

    @Override public boolean mouseScrolled(double x, double y, double dx, double dy) { return open.scroll(x, y, dy) || super.mouseScrolled(x, y, dx, dy); }

    // ---- The simple pages ----
    static final class BankSection implements Section {
        public String name() { return "God Coins"; }
        public void draw(ShopScreen s, GuiGraphicsExtractor g, int mx, int my, int x, int y, int w, int h) {
            y = s.text(g, "**Your Glory bank**\nCoins in the bank are safe when you die. The shop spends **bank coins first**, then the ones you carry.", x, y, w) + 8;
            y = s.text(g, "In the bank: **" + number(s.bank) + "**\nCarried: **" + number(s.carried) + "**", x, y, w) + 8;
            s.button(g, mx, my, x, y, 104, 18, "Deposit all", s.carried > 0, () -> s.send(new ShopAct("deposit", Integer.MAX_VALUE)));
            y += 24;
            int bx = x;
            for (int n : new int[]{1, 10, 64}) {
                s.button(g, mx, my, bx, y, 76, 18, "Withdraw " + n, s.bank >= n, () -> s.send(new ShopAct("withdraw", n)));
                bx += 80;
            }
            s.text(g, s.notice, x, y + 26, w);
        }
    }

    /** Ordinary cash is deliberately segregated from God Coins, even though both share a screen. */
    static final class OrdinaryBankSection implements Section {
        public String name(){return "Coin Bank";}
        public void draw(ShopScreen s, GuiGraphicsExtractor g,int mx,int my,int x,int y,int w,int h){
            y=s.text(g,"**Ordinary coin bank**\nCopper, silver, gold and platinum. These coins buy everyday goods, never divine powers.",x,y,w)+5;
            int cell=Math.max(32,w/4);
            int ix=x;
            for (Money.Coin coin:Money.Coin.values()){
                g.fakeItem(new net.minecraft.world.item.ItemStack(Money.item(coin)),ix+3,y);
                g.text(s.font(),coin.value+"c",ix+21,y+5,SOFT,false);ix+=cell;
            }
            y+=23;
            y=s.text(g,"Bank: **"+Money.format(s.ordinaryBank)+"**\nCarried: **"+Money.format(s.ordinaryCarried)+"**",x,y,w)+5;
            int half=Math.max(60,(w-4)/2);
            s.button(g,mx,my,x,y,half,18,"Deposit all",s.ordinaryCarried>0,()->s.send(new ShopAct("ordinary_deposit",Integer.MAX_VALUE)));
            s.button(g,mx,my,x+half+4,y,half,18,"Make 10 silver",s.ordinaryCarried>=100,()->s.send(new ShopAct("ordinary_change",0)));
            y+=23;
            int step=Math.max(37,(w-8)/3);int bx=x;
            for(int n:new int[]{10,100,1000}){
                String name=n==10?"1 silver":n==100?"1 gold":"1 platinum";
                s.button(g,mx,my,bx,y,step,18,"Take "+name,s.ordinaryBank>=n,()->s.send(new ShopAct("ordinary_withdraw",n)));
                bx+=step+4;
            }
            s.text(g,s.notice,x,y+24,w);
        }
    }

    /** Small deterministic crafting supplies, deliberately not dragon scales or Epic trophies. */
    static final class TrophySection implements Section {
        public String name() { return "Materials"; }
        public void draw(ShopScreen s, GuiGraphicsExtractor g, int mx, int my, int x, int y, int w, int h) {
            y = s.text(g, "**Guild provisions** • Buy small crafting packs. Dragon scales and trophies stay on the upgrade wheel.", x, y, w) + 6;
            for (var offer : TrophyMarket.OFFERS) {
                g.fakeItem(new net.minecraft.world.item.ItemStack(offer.item()),x,y);
                g.text(s.font(),offer.count()+" × "+offer.name(),x+21,y+5,INK,false);
                int bw=72;
                s.button(g,mx,my,x+w-bw,y,bw,18,offer.coins()+" God Coins",s.coins()>=offer.coins() && s.values.containsKey(offer.item()),
                    () -> s.send(new ShopAct("materials_buy",0,1,offer.coins(),offer.id(),"")));
                y+=20;
            }
            s.text(g,s.notice,x,y+4,w);
        }
    }

    static final class AbilitySection implements Section {
        public String name() { return "Abilities"; }
        public void draw(ShopScreen s, GuiGraphicsExtractor g, int mx, int my, int x, int y, int w, int h) {
            y = s.text(g, "**Roll for a new ability**\nEvery roll shows **three abilities**. You keep your own unless you pick one and confirm.", x, y, w) + 8;
            y = s.text(g, "**2 coins:** normal odds.\n**6 coins:** each ability gets two tier rolls and keeps the better one.\n**10 coins:** all three are **Mythic or Transcendent**.\n**4 coins:** reroll your **race** (humankind only).", x, y, w) + 8;
            y = s.text(g, "{-Swapping loses your old ability's levels and evolution.}", x, y, w) + 8;
            s.button(g, mx, my, x, y, 130, 18, "Open ability rolls", true, () -> s.send(new ShopAct("gifts", 0)));
        }
    }
}
