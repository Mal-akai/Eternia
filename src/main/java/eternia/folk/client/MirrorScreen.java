package eternia.folk.client;

import com.mojang.blaze3d.platform.InputConstants;
import eternia.folk.Look;
import eternia.look.Gene;
import eternia.look.Self;
import eternia.look.Trait;
import eternia.race.Coat;
import eternia.race.Lineage;
import eternia.race.RaceLook;
import eternia.text.Emphasis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** The mirror: who the player's character is to look at. What is shown here is only a try until DONE is pressed. */
public final class MirrorScreen extends Screen {
    private static final int GOLD = 0xffeac27c, CREAM = 0xffeee6cd, MUTED = 0xffa39684, FRAME = 0xff5f4630, PANEL = 0xff1c1511, BUTTON = 0xff2a2019, OVER = 0xff453827, GREEN = 0xff6fe08a;
    private static final String[] TABS = {"Face", "Genes", "Race", "Clothes", "Traits", "Name"};
    private static final String[] HAIR = {"Short", "Parted", "Long", "Tied", "Shaggy", "Bob", "Balding"}, BEARD = {"None", "Full", "Long", "Whiskers"}, HEIGHT = {"Short", "Normal", "Tall"}, HAIRPIECE = {"Nothing", "Rose ribbons", "Gold circlet"};
    private static final int GENES = 1, TRAITS = 4, NAME = 5;
    private static final int FIGURE = 112, LINE = 19;
    private final boolean making; private final Screen back; private final boolean sealed;
    private int tab, look, height2, traits, style, hides; private int coins; private boolean own;
    private float turn = .35f; private boolean turning, sent;
    private EditBox name; private String typed;

    private MirrorScreen(boolean making, int coins, Screen back) {
        super(Component.literal("Roleplay: your character"));
        this.making = making; this.back = back; this.coins = coins;
        var me = Self.of(Minecraft.getInstance().player);
        sealed = me.made(); traits = sealed ? me.traits() : 0; height2 = me.height(); hides = Gene.hides(me.genes()); typed = me.name(); own = me.look() < 0 && sealed;
        style = Minecraft.getInstance().player.getData(RaceLook.STYLE) & ~Coat.DEMON;
        look = me.look() >= 0 ? me.look() : any(RandomSource.create());
    }
    public static void receive(Self.Mirror m) {
        if (Minecraft.getInstance().gui.screen() instanceof MirrorScreen now) now.coins = m.coins(); else Minecraft.getInstance().gui.setScreen(new MirrorScreen(m.making(), m.coins(), behind));
        behind = null;
    }
    private static Screen behind;
    private int genes() { return Gene.hide(Self.of(Minecraft.getInstance().player).genes(), hides); }
    /** Asks the server for the mirror; closing it goes back to {@code back}. */
    public static void open(Screen back) { behind = back; Minecraft.getInstance().player.connection.sendCommand("mirror"); }
    /** For the picture tour: another tab. */
    public MirrorScreen at(int tab) { this.tab = tab; if (name != null) name.visible = tab == NAME; return this; }

    private static int any(RandomSource r) {
        int beard = r.nextInt(4) == 0 ? 1 + r.nextInt(3) : 0;
        return new Look(r.nextInt(Look.SKINS.length), r.nextInt(6), r.nextInt(9), r.nextInt(Look.EYES.length), beard, Self.SUITS.get(r.nextInt(Self.SUITS.size())), r.nextInt(Self.DYES), false, 0).pack();
    }
    private int w() { return Math.min(420, width - 12); }
    private int h() { return Math.min(232, height - 8); }
    private int left() { return (width - w()) / 2; }
    private int top() { return (height - h()) / 2; }
    private int x() { return left() + FIGURE + 10; }
    private int room() { return w() - FIGURE - 20; }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { Minecraft.getInstance().gui.setScreen(back); }
    @Override public void removed() { SelfClient.trying = null; SelfClient.close = false; }
    @Override protected void init() {
        name = addRenderableWidget(new EditBox(font, x(), top() + 62, Math.min(190, room()), 18, Component.literal("Name")));
        name.setMaxLength(Self.LONGEST); name.setValue(typed); name.setResponder(s -> typed = s); name.visible = tab == NAME;
    }

    private String sought; private int[] spot;
    /** For the launch test: where the button with these words is, or null. */
    public int[] spot(String words) { sought = words; spot = null; page(); sought = null; return spot; }

    // ---- what can be clicked: drawn and hit in the same pass ----
    private GuiGraphicsExtractor g; private int mx, my; private Runnable hit;
    private boolean over(int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    private void box(int x, int y, int w, int h, boolean on, boolean usable, Runnable act) {
        boolean over = usable && over(x, y, w, h);
        if (g != null) { if (on) eternia.client.PaintedChoices.card(g, x, y, w, h, true, 2); else { g.fill(x, y, x + w, y + h, over ? OVER : usable ? BUTTON : PANEL); g.outline(x, y, w, h, FRAME); } }
        if (over) hit = act;
    }
    private void word(int x, int y, int w, int h, String s, boolean on, boolean usable, Runnable act) {
        if (s.equals(sought)) spot = new int[] {x + w / 2, y + h / 2};
        box(x, y, w, h, on, usable, act);
        if (g != null) g.text(font, s, x + (w - font.width(s)) / 2, y + (h - 8) / 2, on ? GOLD : usable ? CREAM : MUTED, false);
    }
    private void swatch(int x, int y, int s, int colour, boolean on, Runnable act) {
        boolean over = over(x, y, s, s);
        if (g != null) { g.fill(x, y, x + s, y + s, on ? GOLD : over ? CREAM : 0xff000000); g.fill(x + (on ? 2 : 1), y + (on ? 2 : 1), x + s - (on ? 2 : 1), y + s - (on ? 2 : 1), 0xff000000 | colour); }
        if (over) hit = act;
    }
    private void text(String s, int x, int y, int colour) { if (g != null) g.text(font, s, x, y, colour, false); }
    private void lines(String s, int x, int y, int w) { if (g != null) for (var row : font.split(Emphasis.CHAT.of(s), w)) { g.text(font, row, x, y, CREAM, false); y += 10; } }
    private void with(int skin, int hair, int colour, int eyes, int beard, int suit, int dye) { look = new Look(skin, hair, colour, eyes, beard, suit, dye, false, 0).pack(); own = false; }

    private void swatches(String title, int[] of, int count, int now, int y, java.util.function.IntConsumer act) {
        text(title, x(), y + 4, MUTED);
        int s = Math.min(16, (room() - 52) / count - 2);
        for (int i = 0; i < count; i++) { int k = i; swatch(x() + 52 + i * (s + 2), y, s, of[i], !own && now == i, () -> act.accept(k)); }
    }
    private void words(String title, String[] of, int now, int y, java.util.function.IntConsumer act) {
        text(title, x(), y + 4, MUTED);
        int w = (room() - 52) / of.length;
        for (int i = 0; i < of.length; i++) { int k = i; word(x() + 52 + i * w, y, w - 2, 16, of[i], now == i, true, () -> act.accept(k)); }
    }

    /** A title with its words in rows of three; returns where the next one starts. */
    private int choices(String title, java.util.List<String> of, int now, int y, java.util.function.IntConsumer act) {
        text(title, x(), y, MUTED);
        int w = room() / 3;
        for (int i = 0; i < of.size(); i++) { int n = i; word(x() + i % 3 * w, y + 10 + i / 3 * 16, w - 2, 15, of.get(i), now == i, true, () -> act.accept(n)); }
        return y + 14 + (of.size() + 2) / 3 * 16;
    }
    private void page() {
        int l = left(), t = top(), x = x(), room = room();
        var k = Look.of(look);
        int tw = room / TABS.length;
        for (int i = 0; i < TABS.length; i++) { int n = i; boolean todo = i == TRAITS && !sealed && !Trait.valid(traits); word(x + i * tw, t + 8, tw - 2, 18, TABS[i] + (todo ? " !" : ""), tab == i, true, () -> at(n)); }
        int y = t + 34;
        switch (tab) {
            case 0 -> {
                swatches("Skin", Look.SKINS, Look.SKINS.length, k.skin(), y, i -> with(i, k.hair(), k.colour(), k.eyes(), k.beard(), k.suit(), k.dye()));
                text("Hair", x, y + LINE + 4, MUTED);
                int hw = (room - 52) / 4;
                for (int i = 0; i < HAIR.length; i++) { int n = i; word(x + 52 + i % 4 * hw, y + LINE + i / 4 * 17, hw - 2, 15, HAIR[i], !own && k.hair() == i, true, () -> with(k.skin(), n, k.colour(), k.eyes(), k.beard(), k.suit(), k.dye())); }
                y += LINE * 2 + 17;
                swatches("Colour", Look.COLOURS, Look.COLOURS.length, k.colour(), y, i -> with(k.skin(), k.hair(), i, k.eyes(), k.beard(), k.suit(), k.dye()));
                swatches("Eyes", Look.EYES, Look.EYES.length, k.eyes(), y + LINE, i -> with(k.skin(), k.hair(), k.colour(), i, k.beard(), k.suit(), k.dye()));
                words("Beard", BEARD, own ? -1 : k.beard(), y + LINE * 2, i -> with(k.skin(), k.hair(), k.colour(), k.eyes(), i, k.suit(), k.dye()));
                words("Height", HEIGHT, height2, y + LINE * 3, i -> height2 = i);
            }
            case GENES -> {
                int genes = genes();
                lines("**What you were born with.** Nobody can choose these, and your {+children can inherit them}.", x, y - 2, room);
                for (var part : Gene.Part.values()) {
                    var gene = Gene.of(genes, part); int gy = y + 22 + part.ordinal() * 36; boolean seen = (hides >> part.ordinal() & 1) == 0;
                    if (g != null) {
                        g.fill(x, gy, x + room, gy + 33, PANEL); g.fill(x, gy, x + 2, gy + 33, gene == null ? MUTED : 0xff000000 | gene.rarity.color());
                        g.text(font, Component.literal(gene == null ? switch (part) { case HAIR -> "Hair: nothing unusual"; case EYES -> "Eyes: nothing unusual"; default -> "Skin: nothing unusual"; } : gene.title).withStyle(st -> st.withBold(gene != null)), x + 7, gy + 4, gene == null ? MUTED : CREAM, false);
                        if (gene != null) { String r = gene.rarity.label(); g.text(font, r, x + room - 6 - font.width(r), gy + 4, 0xff000000 | gene.rarity.color(), false); small(gene.about, x + 7, gy + 18, room - 62, MUTED); }
                    }
                    if (gene != null) { int bit = 1 << part.ordinal(); word(x + room - 46, gy + 15, 42, 15, seen ? "Hide" : "Show", false, true, () -> hides ^= bit); }
                }
                int left = Self.FREE - Self.of(Minecraft.getInstance().player).rolls();
                word(x, y + 134, room / 2 + 20, 18, left > 0 ? "Roll again (" + left + " free)" : "Roll again: " + Self.PRICE + " God Coins", false, left > 0 || coins >= Self.PRICE, () -> ClientPacketDistributor.sendToServer(new Self.Roll()));
                if (over(x, y + 134, room / 2 + 20, 18) && g != null) { var tip = font.split(Component.literal("Replaces all three. Chance for each: " + Gene.odds()), 190); g.setTooltipForNextFrame(font, tip, mx, my); }
            }
            case 2 -> {
                String race = eternia.progress.ProgressClient.snapshot().race();
                var coat = Coat.of(race);
                lines(race.isEmpty() ? "**You choose your race next.** What it gives you grows on this body: long ears, scales, wings, a tail or demon marks." : "**" + Lineage.species(race) + "**, " + Lineage.subrace(race) + "\n" + shows(race), x, y, room);
                int at = y + 42;
                if (!coat.coats().isEmpty()) at = choices(coat.coat(), coat.coats().stream().map(Coat.Shade::name).toList(), Coat.coat(style), at, n -> style = style & ~Coat.COATS | n << Coat.COAT);
                if (!coat.shapes().isEmpty()) at = choices(coat.part(), coat.shapes(), Coat.shape(style), at, n -> style = style & ~Coat.SHAPES | n << Coat.SHAPE);
                choices("In your hair", java.util.List.of(HAIRPIECE), style & 3, at, n -> style = style & ~3 | n);
            }
            case 3 -> {
                swatches("Colour", Look.DYES, Self.DYES, k.dye(), y, i -> with(k.skin(), k.hair(), k.colour(), k.eyes(), k.beard(), k.suit(), i));
                int cols = 3, cw = room / cols;
                for (int i = 0; i < Self.SUITS.size(); i++) { int suit = Self.SUITS.get(i); String s = Look.SUITS[suit]; word(x + i % cols * cw, y + 24 + i / cols * 17, cw - 2, 15, Character.toUpperCase(s.charAt(0)) + s.substring(1), !own && k.suit() == suit, true, () -> with(k.skin(), k.hair(), k.colour(), k.eyes(), k.beard(), suit, k.dye())); }
            }
            case TRAITS -> {
                lines(sealed ? "**Who you are.** Traits stay for life, and your children can inherit them." : "**Choose two.** {-They stay for life.} Your children can inherit them.", x, y - 2, room);
                int cw = room / 2;
                for (int i = 0; i < Trait.ALL.size(); i++) {
                    var tr = Trait.ALL.get(i); int tx = x + i % 2 * cw, ty = y + 21 + i / 2 * 20; boolean on = tr.in(traits);
                    if (tr.title.equals(sought)) spot = new int[] {tx + 9, ty + 9};
                    box(tx, ty, cw - 2, 18, on, !sealed, () -> { if (tr.in(traits)) traits ^= tr.bit(); else if (Integer.bitCount(traits) < Trait.OWN) traits |= tr.bit(); });
                    if (g != null) { g.text(font, Component.literal(tr.title).withStyle(s -> s.withBold(true)), tx + 4, ty + 1, on ? GOLD : CREAM, false); small(tr.effect, tx + 4, ty + 11, cw - 8, on ? GREEN : MUTED); }
                }
            }
            default -> {
                lines("**Your name in Eternia.** People call you this. Leave it empty to use your player name.", x, y, room);
                String all = sealed || Trait.valid(traits) ? "You are {+" + Trait.names(traits).replace(", ", "} and {+") + "}.\n" + String.join("\n", Trait.of(traits).stream().map(z -> z.joke).toList()) : "{-You have not chosen your two traits yet.}";
                int ly = y + 56; for (String line : all.split("\n")) { lines(line, x, ly, room); ly += 11; }
            }
        }
        int by = t + h() - 26;
        boolean ready = sealed || Trait.valid(traits);
        word(l + 8, by - 20, FIGURE - 8, 16, own ? "Your own skin" : "Use my own skin", own, true, () -> own = !own);
        word(l + 8, by, FIGURE - 8, 18, "Surprise me", false, true, () -> { look = any(RandomSource.create()); own = false; });
        if (!making || back != null) word(x, by, 60, 18, "Cancel", false, true, this::onClose);
        String done = !ready ? "Choose " + (Trait.OWN - Integer.bitCount(traits)) + (traits == 0 ? " traits" : " more trait") : making ? "This is me" : "Done";
        int dw = 110; if (ready && g != null) g.fill(x + room - dw - 1, by - 1, x + room - 1, by + 19, GREEN);
        word(x + room - dw, by, dw - 2, 18, done, ready, true, ready ? this::send : () -> at(TRAITS));
    }
    /** What everybody sees of this race. */
    private static String shows(String race) {
        return switch (Lineage.base(race)) {
            case "dragon" -> "Your {+scales, horns, wings and tail} grow over your skin. Their shade is yours to choose.";
            case "beast" -> "You have the parts of {+your own animal}, and only of that one. How they look is yours to choose.";
            case "demon" -> "{+Marks} cover the skin you choose, more with every tier.";
            case "elf" -> "Your {+long ears} take the colour of your skin.";
            case "vampire" -> "A {+pale shade} lies over your skin, and your ears are long.";
            case "lycan" -> "You look as you choose by day. {-Every night the beast comes out.}";
            case "ghoul" -> "{+Dead flesh} lies over the skin you choose.";
            case "skeleton" -> "{-Bones have no skin.} Your face and clothes come back when you are alive again.";
            case "halfling" -> "You are {+small}, whatever height you choose.";
            case "lizardfolk" -> "Your {+hide, snout and crest} cover the skin you choose.";
            default -> "A human looks exactly as you choose.";
        };
    }
    /** Half-size is unreadable: the text shrinks only as far as it must. */
    private void small(String s, int x, int y, int w, int colour) {
        float k = Math.min(.85f, (float) w / font.width(s));
        g.pose().pushMatrix(); g.pose().translate(x, y); g.pose().scale(k, k); g.text(font, s, 0, 0, colour, false); g.pose().popMatrix();
    }
    private void send() {
        if (sent) return; sent = true;
        ClientPacketDistributor.sendToServer(new Self.Made(new Self(own ? Self.OWN_SKIN : look, height2, typed, traits, genes(), 0), style));
        if (making) Minecraft.getInstance().gui.setScreen(null); else onClose();
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        int l = left(), t = top(), w = w(), h = h();
        eternia.client.PaintedChoices.rail(g, l - 2, t - 2, w + 4, h + 4);   // the same wood as the White Room's other pages
        eternia.client.PaintedChoices.rail(g, l + 6, t + 6, FIGURE - 4, h - 54);
        figure(g, l + 8, t + 8, l + FIGURE, t + h - 50);
        this.g = g; this.mx = mx; this.my = my; page(); this.g = null;
        super.extractRenderState(g, mx, my, dt);
    }
    private void figure(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1) {
        var me = Minecraft.getInstance().player; if (me == null) return;
        SelfClient.trying = own ? -1L : look | (long) genes() << 32; SelfClient.style = style | (Lineage.base(eternia.progress.ProgressClient.snapshot().race()).equals("demon") ? Coat.DEMON : 0); SelfClient.close = tab <= GENES;
        try {
            var s = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(me).createRenderState(me, 1);
            s.shadowPieces.clear(); s.outlineColor = 0; s.nameTag = null;
            if (s instanceof LivingEntityRenderState v) { v.bodyRot = 180 + turn * Mth.RAD_TO_DEG; v.yRot = 0; v.xRot = 0; v.boundingBoxHeight /= v.scale; v.scale = 1; v.walkAnimationSpeed = 0; }
            if (s instanceof net.minecraft.client.renderer.entity.state.HumanoidRenderState v) v.isCrouching = false;
            float tall = 1 + (float) Self.HEIGHTS[height2]; boolean near = tab <= GENES;   // a face is looked at from close by
            g.entity(s, Math.round((y1 - y0) * (near ? .78f : .47f) * tall), new Vector3f(0, near ? 1.42f : 1 / tall, 0), new Quaternionf().rotateZ((float) Math.PI), null, x0, y0, x1, y1);
        } finally { SelfClient.trying = null; SelfClient.style = -1; }
    }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
        if (e.button() != InputConstants.MOUSE_BUTTON_LEFT) return super.mouseClicked(e, twice);
        mx = (int) e.x(); my = (int) e.y(); hit = null; page();
        if (hit != null) { hit.run(); hit = null; Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1)); return true; }
        if (over(left() + 8, top() + 8, FIGURE - 8, h() - 58)) { turning = true; return true; }
        return super.mouseClicked(e, twice);
    }
    @Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) { if (!turning) return super.mouseDragged(e, dx, dy); turn -= (float) dx * .035f; return true; }
    @Override public boolean mouseReleased(MouseButtonEvent e) { turning = false; return super.mouseReleased(e); }
}
