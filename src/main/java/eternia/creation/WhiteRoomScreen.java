package eternia.creation;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** White Room wishes. Only the final seal commits a character. */
public final class WhiteRoomScreen extends Screen {
    static final int INK = 0xff152737, SOFT = 0xff486071, GOLD = 0xffffda8b, SEA = 0xff146664;
    int scroll, limit;
    boolean waiting;
    int plan = -1;
    boolean replacing;
    private static final int[] PRICES = {0, 2, 6, 10, Creation.RACE_PRICE};
    private static final String[] PLANS = {"Free reroll", "Standard", "Fortune", "Ultimate+", "Race reroll"};
    private static final int RACE = 4;
    private int firstPlan() { return data.rerollsLeft() > 0 ? 0 : 1; }
    private boolean canBuy() { return plan >= firstPlan() && PRICES[plan] <= data.coins() && !waiting && (plan != RACE || canReroll()); }
    /** Only humankind is born with a sub-race. Nobody in the White Room has a race yet. */
    private boolean canReroll() { return !data.exchange() || eternia.race.Birth.humankind(data.birth()) || demon(); }
    /** Someone in the exchange who already lives as a demon. */
    private boolean demon() { return eternia.race.Lineage.base(data.birth()).equals("demon"); }
    CreationOpen data;
    final boolean preview;
    int stage, power = -1, past = -1, lineage = -1, answer = -1;
    final long born = System.currentTimeMillis();

    public WhiteRoomScreen(CreationOpen data, boolean preview, int stage) {
        super(Component.literal("The White Room"));
        this.data = data; this.preview = preview; this.stage = data.exchange() ? (data.names().isEmpty() ? 6 : 2) : stage;
    }

    void update(CreationOpen next) {
        waiting = false;
        if (data.equals(next)) return;
        data = next;
        power = -1;
        scroll = 0;
        stage = data.notice().isEmpty() ? 2 : 6;
        plan = -1; replacing = false;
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
    FirstBreath.Answer decision() { return kind().answers().get(answer); }
    int count() { return stage == 6 ? PLANS.length - firstPlan() : stage == 1 ? FirstBreath.KINDS.size() : stage == 4 ? kind().answers().size() : stage == 2 ? data.names().size() : Creation.BACKGROUNDS.size(); }
    int rowH() { return Math.min(36, (bottom() - top() - 68) / Math.max(1, count())); }
    int rowY(int i) { return top() + 35 + i * rowH(); }
    int selected() { return stage == 6 ? plan - firstPlan() : stage == 1 ? lineage : stage == 4 ? answer : stage == 2 ? power : past; }
    boolean choosing() { return stage == 6 || (stage >= 1 && stage <= 4); }
    boolean ready() { return !waiting && (!choosing() || selected() >= 0); }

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

    /** Whether choosing Humankind would make an elf or a halfling. */
    boolean bornOther() { return kind().id().equals("human") && !data.birth().equals("human"); }

    /** What choosing Demonkind would make them, or a plain Cambion. */
    private eternia.race.DemonKind bornDemon() { return kind().id().equals("demon") ? eternia.race.DemonKind.of(data.demon().substring("demon:1:".length())) : eternia.race.DemonKind.PLAIN; }

    String body() {
        var demon = bornDemon();
        if (demon != eternia.race.DemonKind.PLAIN) return "**YOU ARE BORN " + demon.named().toUpperCase(java.util.Locale.ROOT) + "**\n" + eternia.race.Lineage.demon(data.demon());
        if (!bornOther()) return "**" + kind().name().toUpperCase(java.util.Locale.ROOT) + "**\n";
        return "**YOU ARE BORN " + eternia.race.Birth.name(data.birth()).toUpperCase(java.util.Locale.ROOT) + "**\n" + eternia.race.Birth.traits(data.birth()) + "\n";
    }

    /** What the three choices have in common. */
    String theme() { return data.theme().isEmpty() ? "" : data.theme() + "\n\n"; }

    /** The chosen gift's text. Mythic abilities mark their first skill here; the others arrive marked up. */
    String gift() { return data.descriptions().get(power).replaceAll("(?m)^At birth  /  (.+)$", "Your first skill: **$1**"); }

    String details() {
        if (stage == 6) {
            String message = data.notice().isEmpty() ? "" : data.notice() + "\n\n";
            String odds = switch (plan) {
                case 0 -> "Standard odds. What you are born as is rolled again too.";
                case 1 -> "Standard odds. Keeps your birth and free rerolls.";
                case 2 -> "Each card takes the better of two rarity rolls.";
                case 3 -> "Ultimate+ gives three Mythic or Transcendent choices. With both tiers available, each has a 15% chance of Transcendent.";
                case RACE -> "**Rolls your race again.** " + (demon() ? eternia.race.DemonKind.odds() : data.exchange() ? eternia.race.Birth.odds() : eternia.race.Birth.odds() + ".\n**As a demon:** " + eternia.race.DemonKind.odds()) + ".\n\n" + (!data.exchange()
                    ? "Your three abilities stay. This matters if you choose **Humankind** or **Demonkind**."
                    : canReroll() ? "You are **" + (demon() ? eternia.race.Lineage.subrace(data.birth()) : data.birth().equals("human") ? "a human" : eternia.race.Birth.name(data.birth())) + "** now. The result **replaces your race at once**, and it can be the same again. You keep your ability, levels and background" + (demon() ? ", and your **tier**." : ".")
                    : "{-Only humankind and demonkind can do this.}");
                default -> "Select a roll to see its odds and price.";
            };
            return message + "**God Coins    " + data.coins() + "**\n\n" + odds
                + (plan == RACE ? "" : "\n\nAll three abilities share **one theme**. Choose one of three new gifts. Rolling replaces your current offers immediately."
                + (data.exchange() ? " Your equipped gift stays until you confirm a replacement. Reopen with /gifts." : ""))
                + (plan >= 0 && data.coins() < PRICES[plan] ? "\n\n{-Not enough God Coins.}" : "");
        }
        if (stage == 2 && data.exchange()) {
            if (power < 0) return theme() + "Choose a replacement to inspect it, or close to keep your ability. Your offers are saved.";
            if (replacing) return "**Replace your current ability with " + data.names().get(power)
                + "?**\n\n{-Your old ability, its evolution and package mastery will be lost.} Your race and background stay the same. A revealed Word stays fixed. A hidden Word may change.";
            return "**" + data.names().get(power) + "**\n" + ladder(data.names().get(power)) + gift();
        }
        return switch (stage) {
            case 0 -> "The water remembers three faces.\n\n"
                + "The figure holds a finger to the surface. Three ripples travel toward you.\n\n"
                + "“The first is the body that carries you. The second is the gift you will practice. The third is a life you almost remember.”\n\n"
                + "Your Word is hidden. Your body does not decide your gift. You can **change your choices** before sealing. {-A reroll is spent immediately.}";
            case 1 -> lineage < 0 ? "Choose a reflection.\n\nEach body brings a **permanent trait** and **one active technique**. All three can choose any background."
                : body() + kind().passive() + "\n\n" + eternia.race.Lineage.about(kind().id()) + "\n\n" + technique(kind().innate()) + "\n\n" + kind().story();
            case 2 -> power < 0 ? theme() + "Choose a gift.\n\nCompare your starting technique, cost and cooldown. Later techniques open as the ability levels up. {-Rerolling replaces every offer.} Your choice determines your hidden Word."
                : "**" + data.names().get(power) + "**\n" + ladder(data.names().get(power)) + gift();
            case 3 -> past < 0 ? "What did you do before this?\n\nYour background picks your **starting items**, one **small bonus** and one **skill scroll**.\n\n**Use the scroll** to learn its skill."
                : "**" + Creation.BACKGROUNDS.get(past).name().toUpperCase(java.util.Locale.ROOT) + "**\n" + kit(Creation.BACKGROUNDS.get(past)) + "\n\n" + Creation.BACKGROUNDS.get(past).story();
            case 4 -> answer < 0 ? kind().scene() + "\n\nChoose an action. Your answer gives you **one scroll**. You can preview all three."
                : decision().outcome() + "\n\nYou get this scroll:\n" + technique(decision().scroll()) + "\n\n" + decision().lesson();
            default -> "**" + (bornOther() ? eternia.race.Birth.title(data.birth()) : bornDemon() != eternia.race.DemonKind.PLAIN ? bornDemon().full() : kind().name()) + "  /  " + Creation.BACKGROUNDS.get(past).name() + "**\n"
                + (bornOther() ? eternia.race.Birth.traits(data.birth()) + "\n" : bornDemon() != eternia.race.DemonKind.PLAIN ? eternia.race.Lineage.demon(data.demon()) : "") + kind().passive() + "\n" + technique(kind().innate()) + "\n\n"
                + "**" + data.names().get(power) + "**\n" + gift().split("\n\n", 2)[0]
                + "\n\n" + kit(Creation.BACKGROUNDS.get(past)) + "\n\nFirst lesson: " + technique(decision().scroll())
                + "\n\nSeal once to enter Eternia. Your gift and innate technique take the first free keys. Learn your scroll and **cast all three techniques** to {+earn another scroll}.";
        };
    }

    // A hand, horns and a pair of wings. Rendered in logical pixels at any GUI scale.
    private static final int[][] SIGILS = {
        {16,84,85,341,341,343,254,124,56},
        {257,387,198,108,254,186,124,40,16},
        {257,387,455,511,186,124,84,16,16}
    };
    void sigil(GuiGraphicsExtractor g,int id,int x,int y,boolean selected){
        int color = selected ? GOLD : id==0 ? 0xff815324 : id==1 ? 0xff893851 : SEA;
        for (int j=0;j<9;j++) for (int i=0;i<9;i++)
            if ((SIGILS[id][j] & (1<<i))!=0) g.fill(x+i*2,y+j*2,x+i*2+2,y+j*2+2,color);
    }

    void stages(GuiGraphicsExtractor g, int mx, int my) {
        int l = left(), r = l + panelW(), t = top(), b = bottom();
        int head = t + 28;
        String title = switch (stage) {
            case 0 -> "T H E   W H I T E   R O O M";
            case 1 -> "I    /    A body for your soul";
            case 2 -> data.exchange() ? "Gift exchange" : "II    /    A gift from Systemus";
            case 6 -> "Choose a reroll";
            case 3 -> "III    /    Your background";
            case 4 -> "The first lesson";
            default -> "Seal your three wishes";
        };
        g.fill(l + 3, t + 4, r + 3, b + 4, 0x40223648);
        boolean painted = stage==2 || stage==6;
        if (painted) {
            eternia.client.PaintedChoices.frame(g,l,t,r-l,b-t,true);
            eternia.client.PaintedChoices.rail(g,l+2,t+2,r-l-4,head-t-1);
        } else {
            g.fill(l, t, r, b, 0xf7f3f8f8);
            g.fill(l, t, r, head, INK);
            g.fill(l, head, r, head + 1, 0xffbf9550);
        }
        g.text(font, title, l + 30, t + 10, GOLD, false);
        // Three points for the wishes, with a teal jewel below each completed wish.
        for (int i = 0; i < 3; i++) {
            int cx = l + 9 + 5 * i;
            g.fill(cx, t + (i == 1 ? 6 : 9), cx + 3, t + 16, GOLD);
            if (stage > i + 1) g.fill(cx, t + 18, cx + 3, t + 21, 0xff7de1cd);
        }
        g.fill(l + 9, t + 13, l + 22, t + 16, GOLD);
        if (panelW() > 360) g.text(font, "E T E R N I A", r - 76, t + 10, 0xffb1d7d1, false);
        int x = l + 13;
        if (choosing()) {
            x = split() + 10;
            if (painted) eternia.client.PaintedChoices.rail(g,l+2,head+2,split()-l-2,b-32-head);
            else g.fill(l, head + 1, split(), b - 30, 0xffdae8e9);
            for (int i = 0; i < count(); i++) {
                int y = rowY(i), w = split() - l - 10, h = rowH() - 2;
                boolean active = selected() == i;
                boolean hover = inside(mx, my, l + 5, y, w, h);
                if (painted) eternia.client.PaintedChoices.card(g,l+5,y,w,h,true,active?2:hover?1:0);
                else {
                    g.fill(l + 5, y, l + 5 + w, y + h, active ? INK : hover ? 0xffffffff : 0xffedf5f5);
                    if (active) g.fill(l + 5, y, l + 8, y + h, GOLD);
                }
                String name = stage == 6 ? PLANS[i + firstPlan()] + (i + firstPlan() == 0 ? " (" + data.rerollsLeft() + ")" : "  /  " + PRICES[i + firstPlan()] + " GC")
                    : stage == 1 ? FirstBreath.KINDS.get(i).name() + "\n" + String.join(", ", eternia.race.Lineage.births(FirstBreath.KINDS.get(i).id()).stream().map(eternia.race.Lineage::subrace).toList())
                    : stage == 4 ? kind().answers().get(i).label()
                    : stage == 2 ? data.names().get(i) : Creation.BACKGROUNDS.get(i).name() + "\n" + Creation.BACKGROUNDS.get(i).good();
                int indent = stage == 1 && h >= 20 ? 24 : 0;
                if (indent>0) sigil(g,i,l+11,y+(h-18)/2,active);
                var rows = font.split(Component.literal(name), w - 12 - indent);
                int lineH = rows.size() * 9 > h - 2 ? 8 : 9, yy = y + (h - rows.size() * lineH + 1) / 2, top = yy;
                for (var row : rows) {
                    g.text(font, row, l + 11 + indent, yy, active ? GOLD : stage == 3 && yy > top ? SEA : INK, false);
                    yy += lineH;
                }
            }
        }
        int y = head + 10, room = (b - 34 - y) / 11;
        var lines = font.split(eternia.text.Emphasis.PAPER.of(details()), r - x - 15);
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
        if (painted) eternia.client.PaintedChoices.rail(g,l+2,b-30,r-l-4,28);
        else g.fill(l, b - 30, r, b, 0xffe1ebef);
        if (stage > 0) button(g, mx, my, l + 5, 52, data.exchange() && !replacing && (stage == 2 || data.names().isEmpty()) ? "Close" : "Back", !waiting);
        if (stage == 2 && !preview && !replacing)
            button(g, mx, my, l + 61, 104, "Reroll options", !waiting);
        String next = stage == 6 ? (plan < 1 ? "Roll" : "Pay " + PRICES[plan] + " GC")
            : data.exchange() ? (replacing ? "Confirm" : "Replace...") : stage == 5 ? "Enter Eternia" : stage == 0 ? "Listen" : "Continue";
        button(g, mx, my, r - 112, 107, next, stage == 6 ? canBuy() : ready());
    }

    void button(GuiGraphicsExtractor g, int mx, int my, int x, int w, String label, boolean enabled) {
        int y = bottom() - 24;
        boolean hover = enabled && inside(mx, my, x, y, w, 18);
        boolean painted = stage==2 || stage==6;
        if (painted) eternia.client.PaintedChoices.card(g,x,y,w,18,true,!enabled?3:hover?1:2);
        else g.fill(x, y, x + w, y + 18, !enabled ? 0xffcddbdd : hover ? SEA : INK);
        g.text(font, label, x + (w - font.width(label)) / 2, y + 5, painted?(enabled&&!hover?GOLD:INK):enabled?GOLD:SOFT, false);
    }

    @Override public boolean mouseScrolled(double x, double y, double dx, double dy) {
        scroll = Math.clamp(scroll - (int)Math.signum(dy) * 3, 0, limit);
        return true;
    }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        if (e.button() != InputConstants.MOUSE_BUTTON_LEFT) return super.mouseClicked(e, doubleClick);
        if (waiting || doubleClick) return true;
        double x = e.x(), y = e.y();
        int l = left(), by = bottom() - 24;
        if (choosing()) for (int i = 0; i < count(); i++) {
            if (inside(x, y, l + 5, rowY(i), split() - l - 10, rowH() - 2)) {
                if (stage == 6) plan = i + firstPlan();
                else if (stage == 1) {
                    if (lineage != i) answer = -1;
                    lineage = i;
                } else if (stage == 2) { power = i; replacing = false; }
                else if (stage == 3) past = i;
                else answer = i;
                scroll = 0;
                return true;
            }
        }
        if (stage > 0 && inside(x, y, l + 5, by, 52, 18)) {
            if (replacing) replacing = false;
            else if (stage == 6 && (!data.exchange() || !data.names().isEmpty())) stage = 2;
            else if (data.exchange()) Minecraft.getInstance().gui.setScreen(null);
            else stage--;
        } else if (stage == 2 && !preview && !replacing && inside(x, y, l + 61, by, 104, 18)) {
            stage = 6; plan = -1;
        } else if (ready() && inside(x, y, l + panelW() - 112, by, 107, 18)) {
            if (stage == 6) {
                if (!canBuy()) return true;
                waiting = true;
                ClientPacketDistributor.sendToServer(new CreationChoice(plan == 0 ? CreationChoice.REROLL : plan == RACE ? CreationChoice.RACE : CreationChoice.BUY,
                    PRICES[plan], "", data.ticket()));
            } else if (data.exchange()) {
                if (replacing) {
                    ClientPacketDistributor.sendToServer(new CreationChoice(CreationChoice.REPLACE, power, data.names().get(power), data.ticket()));
                    Minecraft.getInstance().gui.setScreen(null);
                } else replacing = true;
            } else if (stage < 5) stage++;
            else {
                if (!preview) {
                    ClientPacketDistributor.sendToServer(new CreationChoice(CreationChoice.CONFIRM, power,
                        FirstBreath.encode(kind(), answer, Creation.BACKGROUNDS.get(past).id(), data.rerollsLeft()), data.ticket()));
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

    /** Test picture: the page of a species, 0 to 2. */
    public static void previewKind(int lineage) { preview(1, -1, -1); if (net.minecraft.client.Minecraft.getInstance().gui.screen() instanceof WhiteRoomScreen s) s.lineage = lineage; }

    /** Launch-test preview (no messages to the server). */
    public static void preview(int stage, int power, int past) {
        var gifts = java.util.stream.Stream.of("path_kindle_unique", "power_heat_generation", "path_temper_legendary")
            .map(id -> new eternia.progress.Packages.Offer(eternia.progress.Packages.ALL.get(id), null)).toList();
        var s = new WhiteRoomScreen(new CreationOpen(gifts.stream().map(g -> g.name() + "  •  " + g.rarity()).toList(),
            gifts.stream().map(eternia.progress.Packages.Offer::preview).toList(), 2, eternia.race.Birth.ELF, 12, 0, false, "", eternia.progress.GiftTheme.line(gifts), "demon:1:patience"), true, stage);
        if (stage == 6) s.plan = RACE;
        s.power = power; s.past = past; s.lineage = stage >= 1 ? 0 : -1; s.answer = stage >= 5 ? 0 : -1;
        Minecraft.getInstance().gui.setScreen(s);
    }
}
