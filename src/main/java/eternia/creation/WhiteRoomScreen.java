package eternia.creation;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** White Room wishes. The race wheel is spun once; only the final seal commits a character. */
public final class WhiteRoomScreen extends Screen {
    static final int INK = 0xff152737, GOLD = 0xffffda8b, SEA = 0xff146664;
    int scroll, limit;
    boolean waiting;
    int plan = -1;
    boolean replacing;
    private static final int[] PRICES = {0, 2, 6, 10, Creation.RACE_PRICE};
    private static final String[] PLANS = {"Free reroll", "Standard", "Fortune", "Ultimate+", "Race reroll"};
    private static final int RACE = 4;
    /** The pages in order, then the two that are only visited. */
    private static final int INTRO = 0, BODY = 1, GIFT = 2, PAST = 3, SEAL = 4, WHEEL = 5, REROLL = 6;
    private int firstPlan() { return data.rerollsLeft() > 0 ? 0 : 1; }
    private boolean canBuy() { return plan >= firstPlan() && PRICES[plan] <= data.coins() && !waiting && (plan != RACE || canReroll()); }
    /** Everybody who is what they were born as. The server also refuses half-dragons who were turned by hearts. */
    private boolean canReroll() { return eternia.race.Birth.humankind(data.birth()) || demon() || dragon() || beast(); }
    private boolean dragon() { return eternia.race.Lineage.base(data.birth()).equals("dragon"); }
    private boolean beast() { return eternia.race.Lineage.base(data.birth()).equals("beast"); }
    private boolean demon() { return eternia.race.Lineage.base(data.birth()).equals("demon"); }
    /** The body whose wheel was spun already, or -1. */
    private int spun() {
        if (data.birth().isEmpty()) return -1;
        String kind = eternia.race.Birth.humankind(data.birth()) ? "human" : eternia.race.Lineage.base(data.birth());
        for (int i = 0; i < FirstBreath.KINDS.size(); i++) if (FirstBreath.KINDS.get(i).id().equals(kind)) return i;
        return -1;
    }
    CreationOpen data;
    final boolean preview;
    int stage, power = -1, past = -1, lineage = -1;
    final long born = System.currentTimeMillis();

    public WhiteRoomScreen(CreationOpen data, boolean preview, int stage) {
        super(Component.literal("The White Room"));
        this.data = data; this.preview = preview; this.stage = data.exchange() ? (data.names().isEmpty() ? REROLL : GIFT) : stage;
        if (spun() >= 0) lineage = spun();
    }

    void update(CreationOpen next) {
        boolean asked = spinning;
        waiting = spinning = false;
        if (data.equals(next)) return;
        boolean first = data.birth().isEmpty() && !next.birth().isEmpty();
        data = next;
        power = -1;
        scroll = 0;
        plan = -1; replacing = false;
        if (spun() >= 0) lineage = spun();
        if (first || asked && data.notice().startsWith("{+")) { turn(); return; }
        stage = data.birth().isEmpty() ? Math.min(stage, BODY) : data.notice().isEmpty() ? GIFT : REROLL;
    }

    // ---- The race wheel ----
    private static final int SPIN_MS = 4200, TURNS = 5;
    /** The server was asked for a race and has not answered yet. */
    private boolean spinning;
    private java.util.List<eternia.race.Lineage.Slice> wheel = java.util.List.of();
    private eternia.race.Lineage.Slice won;
    /** Where on the wheel it stops, from 0 to 1. The server chose the race; the place inside its part is only for show. */
    private double stop;
    private long started;
    private int lastTick;

    /** Shows the race the server gave. A body with a single race has nothing to spin for. */
    private void turn() {
        stage = WHEEL;
        wheel = eternia.race.Lineage.wheel(FirstBreath.KINDS.get(lineage).id());
        won = eternia.race.Lineage.slice(data.birth());
        stop = (won.from() + won.percent() * (.02 + .96 * Math.random())) / 100;
        started = System.currentTimeMillis() - (wheel.size() > 1 ? 0 : SPIN_MS);
        lastTick = 0;
    }
    private boolean turning() { return stage == WHEEL && won != null; }
    /** How far the wheel has gone, in turns: fast at first, easing into its stop. */
    private double turned() {
        double t = Math.clamp((System.currentTimeMillis() - started) / (double) SPIN_MS, 0, 1);
        return (TURNS + stop) * (1 - Math.pow(1 - t, 3));
    }
    private static void sound(SoundEvent sound, float pitch) { Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch)); }

    @Override public void tick() {
        super.tick();
        if (!turning()) return;
        int step = (int) (turned() * 24);
        if (step != lastTick) { lastTick = step; sound(SoundEvents.UI_BUTTON_CLICK.value(), 1.6f); }
        if (System.currentTimeMillis() - started >= SPIN_MS) { won = null; scroll = 0; sound(SoundEvents.PLAYER_LEVELUP, 1); }
    }

    /** What the pointer stands on now. */
    private eternia.race.Lineage.Slice under(double at) {
        double place = (at - Math.floor(at)) * 100;
        for (var s : wheel) if (place < s.from() + s.percent()) return s;
        return wheel.getLast();
    }

    /** Drawn in pixels of two, like the rest of the art. The wheel turns under a pointer that stands still at the top. */
    private void wheel(GuiGraphicsExtractor g, int cx, int cy, int r) {
        double at = turned();
        for (int y = -r; y < r; y += 2) {
            int from = -r, color = 0;
            for (int x = -r; x <= r; x += 2) {
                int c = x == r ? 0 : pixel(x + 1, y + 1, r, at);
                if (c == color) continue;
                if (color != 0) g.fill(cx + from, cy + y, cx + x, cy + y + 2, color);
                from = x; color = c;
            }
        }
        for (int i = 0; i < 5; i++) {
            g.fill(cx - 10 + i * 2, cy - r - 8 + i * 4, cx + 10 - i * 2, cy - r - 4 + i * 4, 0xff2a1d18);
            if (i < 4) g.fill(cx - 8 + i * 2, cy - r - 6 + i * 4, cx + 8 - i * 2, cy - r - 2 + i * 4, i == 0 ? 0xfffff0b8 : GOLD);
        }
    }
    private int pixel(int x, int y, int r, double at) {
        double d = Math.sqrt(x * x + y * y);
        if (d > r) return 0;
        if (d > r - 2) return 0xff2a1d18;
        if (d > r - 6) return y < 0 ? 0xffe0a94e : 0xffa8743a;
        if (d > r - 8 || d < 10 && d > 7) return 0xff2a1d18;
        if (d <= 7) return y < 0 ? 0xffffe29a : 0xffbf9550;
        double place = at + Math.atan2(x, -y) / (Math.PI * 2);
        var slice = under(place);
        // A dark line where one part ends and the next begins, unless the part is too thin to have one.
        double edge = ((place - Math.floor(place)) * 100 - slice.from()) / 100 * Math.PI * 2 * d;
        if (wheel.size() > 1 && slice.percent() > 2 && edge < 2) return 0xff2a1d18;
        int c = slice.color() & 0xffffff;
        return 0xff000000 | (d > r - 14 ? mix(c, 0, 50) : y < -r / 3 ? mix(c, 0xffffff, 26) : c);
    }

    /** The parts of the wheel with their odds, the one under the pointer marked. */
    private void legend(GuiGraphicsExtractor g, int x, int y, int w) {
        g.text(font, "The wheel picks your race...", x, y, INK, false);
        var now = under(turned());
        int row = wheel.size() > 7 ? 13 : 20, inset = (row - 10) / 2;
        y += wheel.size() > 7 ? 13 : 18;
        for (var s : wheel.stream().sorted((a, b) -> b.percent() - a.percent()).toList()) {
            eternia.client.PaintedChoices.card(g, x, y, w, row > 13 ? row - 2 : row, true, s == now ? 2 : 0);
            g.fill(x + 14, y + inset, x + 22, y + inset + 8, 0xff2a1d18);
            g.fill(x + 15, y + inset + 1, x + 21, y + inset + 7, s.color());
            String odds = s.percent() + "%";
            g.text(font, s.name(), x + 28, y + inset, s == now ? GOLD : INK, false);
            g.text(font, odds, x + w - 24 - font.width(odds), y + inset, s == now ? GOLD : INK, false);
            y += row;
        }
    }

    @Override public boolean shouldCloseOnEsc() { return true; }
    @Override public boolean isPauseScreen() { return false; }

    // ---- Drawing ----
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        int horizon = height * 3 / 5;
        if (!preview) { g.fill(0, 0, width, height, 0x70ffffff); stages(g, mx, my); super.extractRenderState(g, mx, my, dt); return; }
        // Preview: the painted scene. Sky white, faintly bluer near the horizon.
        for (int y = 0; y < height; y += 2) {
            int t = Math.min(255, Math.abs(y - horizon) * 255 / Math.max(1, horizon));
            int c = 0xff000000 | mix(0xe6ecf2, 0xffffff, t);
            g.fill(0, y, width, y + 2, c);
        }
        g.horizontalLine(0, width, horizon, 0xffdfe5eb);
        ripples(g, horizon);
        silhouette(g, width / 2, horizon);
        stages(g, mx, my);
        super.extractRenderState(g, mx, my, dt);
    }

    static int mix(int a, int b, int t) {
        int r = ((a >> 16 & 255) * (255 - t) + (b >> 16 & 255) * t) / 255, gg = ((a >> 8 & 255) * (255 - t) + (b >> 8 & 255) * t) / 255,
            bb = ((a & 255) * (255 - t) + (b & 255) * t) / 255;
        return r << 16 | gg << 8 | bb;
    }

    void ripples(GuiGraphicsExtractor g, int horizon) {
        double time = (System.currentTimeMillis() - born) / 1000.0;
        int cx = width / 2, cy = height - 18;
        for (int k = 0; k < 4; k++) {
            double r = ((time * 40 + k * 70) % 280);
            int alpha = (int) (120 * (1 - r / 280));
            if (alpha <= 0) continue;
            int color = alpha << 24 | 0x9aa8b6;
            for (int a = 0; a < 180; a++) {
                double ang = a * Math.PI / 90;
                int x = cx + (int) (Math.cos(ang) * r * 1.6), y = cy + (int) (Math.sin(ang) * r * 0.32);
                if (y < horizon || y >= height) continue;
                g.fill(x, y, x + 2, y + 1, color);
            }
        }
    }

    void silhouette(GuiGraphicsExtractor g, int cx, int horizon) {
        int base = horizon + 4, c = 0xe0181b20;
        for (int y = -6; y <= 6; y++) { int w = (int) Math.sqrt(36 - y * y); g.fill(cx - w, base - 64 + y, cx + w, base - 63 + y, c); } // head
        for (int y = 0; y < 30; y++) { int w = 9 + y / 6; g.fill(cx - w, base - 56 + y, cx + w, base - 55 + y, c); }                  // body
        g.fill(cx - 8, base - 26, cx - 2, base, c); g.fill(cx + 2, base - 26, cx + 8, base, c);                                      // legs
        g.fill(cx - 7, base, cx + 7, base + 1, 0x60181b20);                                                                          // reflection
    }

    int panelW() { return Math.min(480, width - 16); }
    int left() { return (width - panelW()) / 2; }
    int top() { return Math.max(8, (height - 248) / 2); }
    int bottom() { return height - top(); }
    int split() { return left() + Math.min(174, panelW() * 42 / 100); }
    FirstBreath.Kind kind() { return FirstBreath.KINDS.get(lineage); }
    int count() { return stage == REROLL ? PLANS.length - firstPlan() : stage == BODY ? FirstBreath.KINDS.size() : stage == GIFT ? data.names().size() : Creation.BACKGROUNDS.size(); }
    int rowH() { return Math.min(36, (bottom() - top() - 68) / Math.max(1, count())); }
    int rowY(int i) { return top() + 35 + i * rowH(); }
    int selected() { return stage == REROLL ? plan - firstPlan() : stage == BODY ? lineage : stage == GIFT ? power : past; }
    boolean choosing() { return stage == REROLL || stage >= BODY && stage <= PAST; }
    boolean ready() { return !waiting && !turning() && (!choosing() || selected() >= 0); }

    static boolean inside(double x, double y, int l, int t, int w, int h) {
        return x >= l && x < l + w && y >= t && y < t + h;
    }

    /** Gear is bold, supplies have their amount in front. */
    String kit(Creation.Background bg) {
        var items = new java.util.ArrayList<String>();
        for (String spec : bg.items()) {
            var stack = Creation.stack(spec);
            String name = stack.getHoverName().getString();
            items.add(stack.getMaxStackSize() == 1 ? "**" + name + "**" : stack.getCount() > 1 ? stack.getCount() + "x " + name : name);
        }
        var skill = eternia.progress.Abilities.ALL.get(bg.book());
        return "{+" + bg.good() + ":} {+" + bg.bonus() + "}\nScroll: **" + skill.name() + "**\n\n**You start with**\n" + String.join("\n", items)
            + "\n\n**" + skill.name() + "**\n" + skill.description();
    }

    String technique(String id) {
        var skill = eternia.progress.Abilities.ALL.get(id);
        if (skill == null) return "Unavailable";
        return "**" + skill.name() + "**\n" + skill.cost() + " Stamina, " + skill.cooldownTicks()/20 + "s cooldown\n" + skill.description();
    }

    /** Every rarity from lowest to highest with the rolled one marked, so a soul can see how high it landed. */
    static String ladder(String offer) {
        var out = new java.util.ArrayList<String>();
        boolean found = false;
        for (var r : eternia.progress.PowerRarity.values()) {
            boolean here = offer.endsWith("•  " + r.label());
            found |= here;
            out.add(here ? "**[ " + r.label().toUpperCase(java.util.Locale.ROOT) + " ]**" : r.label());
        }
        return found ? String.join(" < ", out) + "\n\n" : "";
    }

    /** What the wheel gave them, with what sets it apart. */
    String born() {
        String race = data.birth();
        if (demon()) {
            var demon = eternia.race.DemonKind.of(race.substring(race.lastIndexOf(':') + 1));
            return "**YOU ARE " + (demon == eternia.race.DemonKind.PLAIN ? "a Cambion" : demon.named()).toUpperCase(java.util.Locale.ROOT) + "**\n" + eternia.race.Lineage.demon(race);
        }
        if (dragon()) return "**YOU ARE A " + eternia.race.Lineage.subrace(race).toUpperCase(java.util.Locale.ROOT) + "**\n" + eternia.race.Lineage.dragon(race);
        if (beast()) { var beast = eternia.race.BeastKind.of(race.substring(race.lastIndexOf(':') + 1)); return "**YOU ARE " + beast.named().toUpperCase(java.util.Locale.ROOT) + "**\n" + beast.traits(); }
        return race.equals("human") ? "**YOU ARE A HUMAN**\n" : "**YOU ARE " + eternia.race.Birth.name(race).toUpperCase(java.util.Locale.ROOT) + "**\n" + eternia.race.Birth.traits(race) + "\n";
    }

    /** The question before the wheel, above everything there is to know about the body. */
    String confirm() {
        return "**ARE YOU SURE YOU WANT " + kind().name().toUpperCase(java.util.Locale.ROOT) + "?**\n"
            + (eternia.race.Lineage.wheel(kind().id()).size() > 1 ? "Press **Confirm** and a **wheel** picks your race." : "Press **Confirm** to become a **" + eternia.race.Lineage.subrace(kind().id()) + "**.")
            + " {-You can't pick another one after.}\n\n";
    }

    String race() { return born() + kind().passive() + "\n\n" + technique(kind().innate()) + "\n\n" + kind().story(); }

    /** What the three choices have in common. */
    String theme() { return data.theme().isEmpty() ? "" : data.theme() + "\n\n"; }

    /** The chosen gift's text. Mythic abilities mark their first skill here; the others arrive marked up. */
    String gift() { return data.descriptions().get(power).replaceAll("(?m)^At birth  /  (.+)$", "Your first skill: **$1**"); }

    String details() {
        if (stage == REROLL) {
            String message = data.notice().isEmpty() ? "" : data.notice() + "\n\n";
            String odds = switch (plan) {
                case 0 -> "Standard odds. Your race stays.";
                case 1 -> "Standard odds. Keeps your free rerolls.";
                case 2 -> "Each card takes the better of two rarity rolls.";
                case 3 -> "Ultimate+ gives three Mythic or Transcendent choices. With both tiers available, each has a 15% chance of Transcendent.";
                case RACE -> canReroll() ? "**Spins the race wheel again.** " + (demon() ? eternia.race.DemonKind.odds() : dragon() ? eternia.race.DragonKind.odds() : beast() ? eternia.race.BeastKind.odds() : eternia.race.Birth.odds()) + ".\n\nYou are **"
                    + (demon() || dragon() ? (eternia.race.Lineage.subrace(data.birth()).startsWith("A") ? "an " : "a ") + eternia.race.Lineage.subrace(data.birth()).replace("Half-d", "half-d") : beast() ? eternia.race.BeastKind.of(data.birth().substring(data.birth().lastIndexOf(':') + 1)).named() : data.birth().equals("human") ? "a human" : eternia.race.Birth.name(data.birth())) + "** now. The result **replaces your race at once**, and it can be the same again. "
                    + (!data.exchange() ? "Your three abilities stay." : "You keep your ability, levels and background" + (demon() ? ", and your **tier**." : "."))
                    : "{-You are no longer what you were born as, so there is nothing to spin for.}";
                default -> "Select a roll to see its odds and price.";
            };
            return message + "**God Coins    " + data.coins() + "**\n\n" + odds
                + (plan == RACE ? "" : "\n\nAll three abilities share **one theme**. Choose one of three new gifts. Rolling replaces your current offers immediately."
                + (data.exchange() ? " Your equipped gift stays until you confirm a replacement. Reopen with /gifts." : ""))
                + (plan >= 0 && data.coins() < PRICES[plan] ? "\n\n{-Not enough God Coins.}" : "");
        }
        if (stage == GIFT && data.exchange()) {
            if (power < 0) return theme() + "Choose a replacement to inspect it, or close to keep your ability. Your offers are saved.";
            if (replacing) return "**Replace your current ability with " + data.names().get(power)
                + "?**\n\n{-Your old ability, its evolution and package mastery will be lost.} Your race and background stay the same. A revealed Word stays fixed. A hidden Word may change.";
            return "**" + data.names().get(power) + "**\n" + ladder(data.names().get(power)) + gift();
        }
        return switch (stage) {
            case INTRO -> "The water remembers many faces.\n\n"
                + "The figure holds a finger to the surface. Three ripples travel toward you.\n\n"
                + "“The first is the body that carries you. The second is the gift you will practice. The third is a life you almost remember.”\n\n"
                + "Your Word is hidden. Your body does not decide your gift. **A wheel picks your race, and it spins only once.** You can change your gift and background before sealing. {-A reroll is spent immediately.}";
            case BODY -> lineage < 0 ? "Choose a reflection.\n\nEach body brings a **permanent trait** and **one active technique**. All of them can choose any background."
                : spun() >= 0 ? race()
                : confirm() + kind().passive() + "\n\n" + eternia.race.Lineage.about(kind().id()) + "\n\n" + technique(kind().innate()) + "\n\n" + kind().story();
            case WHEEL -> race();
            case GIFT -> power < 0 ? theme() + "Choose a gift.\n\nCompare your starting technique, cost and cooldown. Later techniques open as the ability levels up. {-Rerolling replaces every offer.} Your choice determines your hidden Word."
                : "**" + data.names().get(power) + "**\n" + ladder(data.names().get(power)) + gift();
            case PAST -> past < 0 ? "What did you do before this?\n\nYour background picks your **starting items**, one **small bonus** and one **skill scroll**.\n\n**Use the scroll** to learn its skill."
                : "**" + Creation.BACKGROUNDS.get(past).name().toUpperCase(java.util.Locale.ROOT) + "**\n" + kit(Creation.BACKGROUNDS.get(past)) + "\n\n" + Creation.BACKGROUNDS.get(past).story();
            default -> born().replaceFirst("\\*\\*\\n", "  /  " + Creation.BACKGROUNDS.get(past).name().toUpperCase(java.util.Locale.ROOT) + "**\n")
                + kind().passive() + "\n" + technique(kind().innate()) + "\n\n"
                + "**" + data.names().get(power) + "**\n" + gift().split("\n\n", 2)[0]
                + "\n\n" + kit(Creation.BACKGROUNDS.get(past))
                + "\n\nSeal once to enter Eternia. Your gift and innate technique take the first free keys. Learn your scroll and **cast all three skills** to {+earn another scroll}.";
        };
    }

    // A hand, horns, a pair of wings and a paw. Rendered in logical pixels at any GUI scale.
    private static final int[][] SIGILS = {
        {16,84,85,341,341,343,254,124,56},
        {257,387,198,108,254,186,124,40,16},
        {257,387,455,511,186,124,84,16,16},
        {108,108,325,325,56,124,254,254,108}
    };
    void sigil(GuiGraphicsExtractor g,int id,int x,int y,boolean selected){
        int color = selected ? GOLD : id==0 ? 0xff815324 : id==1 ? 0xff893851 : id==2 ? SEA : 0xff5d6b2c;
        for (int j=0;j<9;j++) for (int i=0;i<9;i++)
            if ((SIGILS[id][j] & (1<<i))!=0) g.fill(x+i*2,y+j*2,x+i*2+2,y+j*2+2,color);
    }

    void stages(GuiGraphicsExtractor g, int mx, int my) {
        int l = left(), r = l + panelW(), t = top(), b = bottom();
        int head = t + 28;
        String title = switch (stage) {
            case INTRO -> "T H E   W H I T E   R O O M";
            case BODY -> "I    /    A body for your soul";
            case WHEEL -> turning() ? "The wheel is turning" : "Your race";
            case GIFT -> data.exchange() ? "Gift exchange" : "II    /    A gift from Systemus";
            case REROLL -> "Choose a reroll";
            case PAST -> "III    /    Your background";
            default -> "Seal your three wishes";
        };
        g.fill(l + 3, t + 4, r + 3, b + 4, 0x40223648);
        eternia.client.PaintedChoices.frame(g,l,t,r-l,b-t,true);
        eternia.client.PaintedChoices.rail(g,l+2,t+2,r-l-4,head-t-1);
        g.text(font, title, l + 30, t + 10, GOLD, false);
        // Three points for the wishes, with a teal jewel below each completed wish.
        for (int i = 0; i < 3; i++) {
            int cx = l + 9 + 5 * i;
            g.fill(cx, t + (i == 1 ? 6 : 9), cx + 3, t + 16, GOLD);
            if (stage != WHEEL && stage > i + 1 || stage == WHEEL && i == 0 && !turning()) g.fill(cx, t + 18, cx + 3, t + 21, 0xff7de1cd);
        }
        g.fill(l + 9, t + 13, l + 22, t + 16, GOLD);
        if (panelW() > 360) g.text(font, "E T E R N I A", r - 76, t + 10, 0xffb1d7d1, false);
        int x = l + 13;
        if (choosing()) {
            x = split() + 10;
            eternia.client.PaintedChoices.rail(g,l+2,head+2,split()-l-2,b-32-head);
            for (int i = 0; i < count(); i++) {
                int y = rowY(i), w = split() - l - 10, h = rowH() - 2;
                boolean active = selected() == i, shut = shut(i);
                boolean hover = !shut && inside(mx, my, l + 5, y, w, h);
                eternia.client.PaintedChoices.card(g,l+5,y,w,h,true,shut?3:active?2:hover?1:0);
                String name = stage == REROLL ? PLANS[i + firstPlan()] + (i + firstPlan() == 0 ? " (" + data.rerollsLeft() + ")" : "  /  " + PRICES[i + firstPlan()] + " GC")
                    : stage == BODY ? FirstBreath.KINDS.get(i).name() + "\n" + some(eternia.race.Lineage.births(FirstBreath.KINDS.get(i).id()).stream().map(eternia.race.Lineage::subrace).toList())
                    : stage == GIFT ? data.names().get(i) : Creation.BACKGROUNDS.get(i).name() + "\n" + Creation.BACKGROUNDS.get(i).good();
                int indent = stage == BODY && h >= 20 ? 24 : 0;
                if (indent>0) sigil(g,i,l+11,y+(h-18)/2,active);
                if (stage == PAST) {   // no room for two lines: what it is good at goes to the right
                    String[] both = name.split("\n");
                    g.text(font, both[0], l + 11, y + (h - 7) / 2, active ? GOLD : INK, false);
                    if (font.width(both[0]) + font.width(both[1]) < w - 18) g.text(font, both[1], l + 5 + w - 6 - font.width(both[1]), y + (h - 7) / 2, active ? GOLD : SEA, false);
                    continue;
                }
                var rows = font.split(Component.literal(name), w - 12 - indent);
                int lineH = rows.size() * 9 > h - 2 ? 8 : 9, yy = y + (h - rows.size() * lineH + 1) / 2;
                for (var row : rows) {
                    g.text(font, row, l + 11 + indent, yy, active ? GOLD : INK, false);
                    yy += lineH;
                }
            }
        }
        if (stage == WHEEL) {
            x = split() + 10;
            eternia.client.PaintedChoices.rail(g,l+2,head+2,split()-l-2,b-32-head);
            int wide = split() - l - 2, high = b - 32 - head, size = (Math.min(wide, high - 8) / 2 - 8) / 2 * 2;
            wheel(g, l + 2 + wide / 2, head + 6 + high / 2, size);
        }
        int y = head + 10, room = (b - 34 - y) / 11;
        var lines = font.split(eternia.text.Emphasis.PAPER.of(turning() ? "" : details()), r - x - 15);
        if (turning()) legend(g, x, y, r - x - 15);
        limit = Math.max(0, lines.size() - room);
        scroll = Math.clamp(scroll, 0, limit);
        for (int i = scroll; i < Math.min(lines.size(), scroll + room); i++) {
            g.text(font, lines.get(i), x, y, INK, false);
            y += 11;
        }
        if (limit > 0) {
            int track = room * 11, thumb = Math.max(8, track * room / lines.size());
            int start = head + 9 + scroll * (track - thumb) / limit;
            g.fill(r - 7, head + 9, r - 5, head + 9 + track, 0xffc1d5d5);
            g.fill(r - 7, start, r - 5, start + thumb, SEA);
        }
        eternia.client.PaintedChoices.rail(g,l+2,b-30,r-l-4,28);
        if (stage > 0 && stage != WHEEL) button(g, mx, my, l + 5, 52, data.exchange() && !replacing && (stage == GIFT || data.names().isEmpty()) ? "Close" : "Back", !waiting);
        if (stage == GIFT && !preview && !replacing)
            button(g, mx, my, l + 61, 104, "Reroll options", !waiting);
        String next = stage == WHEEL ? turning() ? "Spinning..." : "Continue" : stage == REROLL ? (plan < 1 ? "Roll" : "Pay " + PRICES[plan] + " GC")
            : data.exchange() ? (replacing ? "Confirm" : "Replace...") : stage == SEAL ? "Enter Eternia" : stage == INTRO ? "Listen" : stage == BODY && lineage >= 0 && spun() < 0 ? "Confirm" : "Continue";
        button(g, mx, my, r - 112, 107, next, stage == REROLL ? canBuy() : ready());
    }

    /** As many names as two short lines hold, and how many more there are. */
    private static String some(java.util.List<String> names) { return names.size() <= 4 ? String.join(", ", names) : String.join(", ", names.subList(0, 3)) + " and " + (names.size() - 3) + " more"; }

    /** The bodies that were not chosen, once the wheel has spun. */
    private boolean shut(int row) { return stage == BODY && spun() >= 0 && spun() != row; }

    void button(GuiGraphicsExtractor g, int mx, int my, int x, int w, String label, boolean enabled) {
        int y = bottom() - 24;
        boolean hover = enabled && inside(mx, my, x, y, w, 18);
        eternia.client.PaintedChoices.card(g,x,y,w,18,true,!enabled?3:hover?1:2);
        g.text(font, label, x + (w - font.width(label)) / 2, y + 5, enabled&&!hover?GOLD:INK, false);
    }

    @Override public boolean mouseScrolled(double x, double y, double dx, double dy) {
        scroll = Math.clamp(scroll - (int)Math.signum(dy) * 3, 0, limit);
        return true;
    }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        if (e.button() != InputConstants.MOUSE_BUTTON_LEFT) return super.mouseClicked(e, doubleClick);
        if (waiting || turning() || doubleClick) return true;
        double x = e.x(), y = e.y();
        int l = left(), by = bottom() - 24;
        if (choosing()) for (int i = 0; i < count(); i++) {
            if (inside(x, y, l + 5, rowY(i), split() - l - 10, rowH() - 2)) {
                if (shut(i)) return true;
                if (stage == REROLL) plan = i + firstPlan();
                else if (stage == BODY) lineage = i;
                else if (stage == GIFT) { power = i; replacing = false; }
                else past = i;
                scroll = 0;
                return true;
            }
        }
        if (stage > 0 && stage != WHEEL && inside(x, y, l + 5, by, 52, 18)) {
            if (replacing) replacing = false;
            else if (stage == REROLL && (!data.exchange() || !data.names().isEmpty())) stage = GIFT;
            else if (data.exchange()) Minecraft.getInstance().gui.setScreen(null);
            else stage--;
        } else if (stage == GIFT && !preview && !replacing && inside(x, y, l + 61, by, 104, 18)) {
            stage = REROLL; plan = -1;
        } else if (ready() && inside(x, y, l + panelW() - 112, by, 107, 18)) {
            if (stage == WHEEL) stage = data.names().isEmpty() ? REROLL : GIFT;
            else if (stage == BODY && spun() < 0) {
                if (preview) return true;
                waiting = spinning = true;
                ClientPacketDistributor.sendToServer(new CreationChoice(CreationChoice.SPIN, 0, kind().id(), data.ticket()));
            } else if (stage == REROLL) {
                if (!canBuy()) return true;
                waiting = true;
                spinning = plan == RACE;
                ClientPacketDistributor.sendToServer(new CreationChoice(plan == 0 ? CreationChoice.REROLL : plan == RACE ? CreationChoice.RACE : CreationChoice.BUY,
                    PRICES[plan], "", data.ticket()));
            } else if (data.exchange()) {
                if (replacing) {
                    ClientPacketDistributor.sendToServer(new CreationChoice(CreationChoice.REPLACE, power, data.names().get(power), data.ticket()));
                    Minecraft.getInstance().gui.setScreen(null);
                } else replacing = true;
            } else if (stage < SEAL) stage++;
            else {
                if (!preview) {
                    ClientPacketDistributor.sendToServer(new CreationChoice(CreationChoice.CONFIRM, power,
                        FirstBreath.encode(kind(), Creation.BACKGROUNDS.get(past).id(), data.rerollsLeft()), data.ticket()));
                    confirmedAt = System.currentTimeMillis();
                }
                Minecraft.getInstance().gui.setScreen(null);
            }
        }
        scroll = 0;
        return true;
    }
    static long confirmedAt;

    /** Client entry: open the wishes, or refresh them after a reroll. Ignores a stray open just after confirming. */
    static void receive(CreationOpen o) {
        var mc = Minecraft.getInstance();
        if (!o.exchange() && System.currentTimeMillis() - confirmedAt < 15000) return;
        if (mc.gui.screen() instanceof WhiteRoomScreen w && !w.preview) { w.update(o); return; }
        if (!o.exchange() && eternia.compat.Compat.dreamsMenu() && pending == null) { pending = o; waited = 0; calm = 0; return; }
        mc.gui.setScreen(new WhiteRoomScreen(o, false, 0));
    }

    // With Dreams Menu, joining plays its arrival cutscene first: the wishes open once the screen has been clear
    // for a second with the camera back on the player (the cutscene is over or skipped), and at the latest after 40 seconds.
    private static CreationOpen pending;
    private static int waited, calm;
    // Tells the server once per join that the player is in control, so the White Room never interrupts a cutscene.
    private static boolean told; private static int settle;
    public static void pendingTick() {
        var mc0 = Minecraft.getInstance();
        if (mc0.player == null) { told = false; settle = 0; }
        else if (!told) {
            boolean calm = mc0.gui.screen() == null && mc0.getCameraEntity() == mc0.player && !mc0.gui.hud.isHidden()
                && !mc0.player.isInvisible();
            settle = calm ? settle + 1 : 0;
            if (settle >= (eternia.compat.Compat.dreamsMenu() ? 30 : 5) && mc0.player.tickCount > 20) {
                told = true;
                net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new ClientReady(0));
            }
        }
        if (pending == null) return;
        var mc = Minecraft.getInstance();
        if (mc.player == null) { pending = null; return; }
        waited++;
        calm = mc.gui.screen() == null && mc.player.tickCount > 60 && mc.getCameraEntity() == mc.player && !mc.gui.hud.isHidden() ? calm + 1 : 0;
        if (calm >= 20 || waited > 800) { var o = pending; pending = null; mc.gui.setScreen(new WhiteRoomScreen(o, false, 0)); }
    }

    /** Test picture: the page of a species, 0 to 2, before the wheel. */
    public static void previewKind(int lineage) { preview(1, -1, -1); if (net.minecraft.client.Minecraft.getInstance().gui.screen() instanceof WhiteRoomScreen s) s.lineage = lineage; }

    /** Launch-test preview (no messages to the server). */
    public static void preview(int stage, int power, int past) {
        var gifts = java.util.stream.Stream.of("path_kindle_unique", "power_heat_generation", "path_temper_legendary")
            .map(id -> new eternia.progress.Packages.Offer(eternia.progress.Packages.ALL.get(id), null)).toList();
        var s = new WhiteRoomScreen(new CreationOpen(gifts.stream().map(g -> g.name() + "  •  " + g.rarity()).toList(),
            gifts.stream().map(eternia.progress.Packages.Offer::preview).toList(), 2, stage <= BODY ? "" : eternia.race.Birth.ELF, 12, 0, false, "", eternia.progress.GiftTheme.line(gifts)), true, stage);
        if (stage == REROLL) s.plan = RACE;
        if (stage == WHEEL) s.turn();
        s.power = power; s.past = past; if (stage == BODY) s.lineage = 0;
        Minecraft.getInstance().gui.setScreen(s);
    }
}
