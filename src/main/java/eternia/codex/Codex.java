package eternia.codex;

import eternia.artisans.CharacterPanel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * The Eternia Codex: one menu for everything Eternia. A frame with a section list on the left; each section is a
 * panel drawn in the content area. Existing views (character, arts tree) are hosted as panels unchanged, so they
 * keep working while their visual redesign happens section by section.
 */
public final class Codex extends Screen implements CharacterPanel.Host {
    public static final int CHARACTER = 0, SKILLS = 1, ARTS = 2, SOUL = 3, BESTIARY = 4, GUIDE = 5, WORLD = 6, SPELLS = 7, RACIAL = 8, SCIENCE = 9;
    static final String[] NAMES = {"Character", "Skills", "Soul Tree", "Soul", "Bestiary", "Guide", "World", "Spells", "Racial", "Science"};
    /** The sidebar from top to bottom. */
    private static final int[] ORDER = {CHARACTER, RACIAL, SKILLS, SPELLS, ARTS, SOUL, SCIENCE, BESTIARY, GUIDE, WORLD};
    static final String[] GLYPHS = {"♙", "⚔", "✦", "☯", "❦", "✎", "◎", "✧", "♢", "⚙"};
    static final String[] HINTS = {"Body, stats and resistances", "Your skills and your loadout", "Soul perks and Tao techniques", "Tao, Word and path",
        "Every creature, by species or health", "How Eternia works", "Seasons, realms, places and dungeons", "Spells and your loadout", "Racial progression", "The technology tree"};
    static final int GOLD = 0xffeac27c, CREAM = 0xffeee6cd, MUTED = 0xffa39684, EDGE = 0xffbb986c, NIGHT = 0xf2120d0a, PANEL = 0xff1c1511;
    static final int SIDEBAR = 104, MARGIN = 10, HEADER = 24;
    /** Room at the foot of the sidebar for the species and subrace. */
    static final int PLATE = 26;

    /** Where the active panel is drawn: panels add this to tooltip positions (tooltips draw in screen space). */
    public static int originX, originY;

    static final String VERSION = "V" + net.neoforged.fml.ModList.get().getModContainerById("eternia")
        .map(c -> c.getModInfo().getVersion().toString()).orElse("?");

    private int section;
    private final eternia.client.Transition motion = new eternia.client.Transition();
    private long switched = System.currentTimeMillis();
    private final Screen[] panels = new Screen[NAMES.length];

    private Codex(int section, Screen character) {
        super(Component.literal("Eternia Codex"));
        this.section = section;
        panels[CHARACTER] = character;
    }

    public static void open(int section) { open(section, null); }

    /** The Character section belongs to Systemus: hidden until Systemus returns (Noxys, 20 Dec 2026). */
    public static boolean shown(int i) { return i != CHARACTER || eternia.progress.ProgressClient.snapshot().systemus(); }
    /** Position of a section in the sidebar (hidden sections take no space). */
    static int slot(int i) {
        int slot = 0;
        for (int other : ORDER) {
            if (other == i) break;
            if (shown(other)) slot++;
        }
        return slot;
    }

    public static void open(int section, Screen character) {
        SciencePanel.away();
        if (!shown(section)) section = SOUL;
        var mc = Minecraft.getInstance();
        var codex = new Codex(section, character);
        mc.gui.setScreen(codex);
        if (character == null) CharacterPanel.request(0);
    }

    // Layout (GUI units). Static so the launch test can click the same places a player would.
    public static int contentX() { return MARGIN + SIDEBAR + 6; }
    public static int contentY() { return MARGIN + HEADER; }
    public static int contentW(int width) { return width - contentX() - MARGIN; }
    public static int contentH(int height) { return height - contentY() - MARGIN; }
    public static int sectionX() { return MARGIN + 4; }
    private static int rowStep(int height) {
        int count = NAMES.length - (shown(CHARACTER) ? 0 : 1);
        return Math.min(30, (height - 48 - PLATE) / count);
    }
    public static int sectionY(int i) {
        var screen = Minecraft.getInstance().gui.screen();
        int step = screen instanceof Codex c ? rowStep(c.height) : 30;
        return MARGIN + HEADER + 4 + slot(i) * step;
    }
    private int rowHeight() { return Math.min(SECTION_H, rowStep(height) - 2); }
    public static final int SECTION_W = SIDEBAR - 8, SECTION_H = 26;

    private Screen panel(int i) {
        if (panels[i] == null) panels[i] = switch (i) {
            case ARTS -> eternia.progress.ProgressClient.treePanel();
            case SPELLS -> eternia.progress.ProgressClient.spellsPanel();
            case SKILLS -> eternia.progress.ProgressClient.skillsPanel();
            case SOUL -> new SoulPanel();
            case BESTIARY -> new BestiaryPanel();
            case GUIDE -> new GuidePanel();
            case RACIAL -> new RacialPanel();
            case WORLD -> new WorldPanel();
            case SCIENCE -> new SciencePanel();
            default -> new NoticePanel("Character", "Gathering your soul's record…");
        };
        return panels[i];
    }

    @Override public Screen character() { return panels[CHARACTER]; }
    @Override public void character(Screen screen) {
        panels[CHARACTER] = screen;
        layout(screen);
    }

    private void layout(Screen p) { if (p != null && width > 0) p.init(contentW(width), contentH(height)); }

    @Override protected void init() { for (var p : panels) layout(p); }

    @Override public boolean isPauseScreen() { return false; }

    @Override public void onClose() { motion.close(); }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        if (motion.closed()) { super.onClose(); return; }
        g.fill(0, 0, width, height, motion.shade(0xc0030609));
        motion.push(g, width, height);
        try { frame(g, mx, my, dt); } finally { g.pose().popMatrix(); }
    }

    private void frame(GuiGraphicsExtractor g, int mx, int my, float dt) {
        // Frame.
        g.fill(MARGIN - 2, MARGIN - 2, width - MARGIN + 2, height - MARGIN + 2, EDGE);
        g.fill(MARGIN - 1, MARGIN - 1, width - MARGIN + 1, height - MARGIN + 1, NIGHT);
        stars(g);
        g.text(font, "E T E R N I A   ·   C O D E X", MARGIN + 8, MARGIN + 8, GOLD, true);
        String sub = "✦ Appearance";
        // In the header, where no page's text can run into it.
        int version = width - MARGIN - 18 - font.width(sub) - font.width(VERSION);
        g.text(font, VERSION, version, MARGIN + 8, 0xff5e5143, false);
        if (MARGIN + 170 + font.width(HINTS[section]) + 8 < version) g.text(font, HINTS[section], MARGIN + 170, MARGIN + 8, MUTED, false);
        g.text(font, sub, width - MARGIN - 8 - font.width(sub), MARGIN + 8, GOLD, false);
        g.horizontalLine(MARGIN + 4, width - MARGIN - 5, MARGIN + HEADER - 4, 0xff3d3424);
        // Sections.
        if (!shown(section)) section = SOUL;
        for (int i = 0; i < NAMES.length; i++) {
            if (!shown(i)) continue;
            int x = sectionX(), y = sectionY(i);
            boolean on = i == section, hover = inside(mx, my, x, y, SECTION_W, rowHeight());
            g.fill(x, y, x + SECTION_W, y + rowHeight(), on ? 0xff2a2215 : hover ? 0xff2b2119 : 0xff1e1712);
            if (on) g.fill(x, y, x + 2, y + rowHeight(), GOLD);
            g.text(font, GLYPHS[i], x + 7, y + (rowHeight() - 8) / 2, on ? GOLD : CREAM, false);
            g.text(font, NAMES[i], x + 20, y + (rowHeight() - 8) / 2, on ? GOLD : CREAM, false);
        }
        String race = eternia.progress.ProgressClient.snapshot().race();
        int plate = height - MARGIN - PLATE;
        g.horizontalLine(sectionX(), sectionX() + SECTION_W - 1, plate, 0xff3d3424);
        g.text(font, eternia.race.Lineage.species(race), sectionX() + 4, plate + 4, GOLD, false);
        g.text(font, eternia.race.Lineage.brief(race), sectionX() + 4, plate + 14, CREAM, false);
        g.verticalLine(contentX() - 4, contentY(), height - MARGIN - 2, 0xff3d3424);
        // Active section.
        Screen p = panel(section);
        if (p.width != contentW(width)) layout(p);
        int cx = contentX(), cy = contentY();
        originX = cx; originY = cy;
        g.enableScissor(cx, cy, cx + contentW(width), cy + contentH(height));
        g.pose().pushMatrix();
        // A new section slides in from the right.
        float slide = Math.min(1f, (System.currentTimeMillis() - switched) / 180f);
        g.pose().translate((float) cx + (1f - slide) * (1f - slide) * 18f, (float) cy);
        p.extractRenderState(g, mx - cx, my - cy, dt);
        g.pose().popMatrix();
        g.disableScissor();
    }

    /** A faint fixed starfield behind the frame. */
    private void stars(GuiGraphicsExtractor g) {
        long seed = 0x5eed;
        for (int i = 0; i < 90; i++) {
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            int x = MARGIN + (int) ((seed >>> 33) % Math.max(1, width - 2 * MARGIN));
            int y = MARGIN + (int) ((seed >>> 13) % Math.max(1, height - 2 * MARGIN));
            int a = 0x30 + (int) ((seed >>> 50) & 0x3f);
            g.fill(x, y, x + 1, y + 1, (a << 24) | 0xdfe8ff);
        }
    }

    static boolean inside(double mx, double my, int x, int y, int w, int h) { return mx >= x && my >= y && mx < x + w && my < y + h; }

    private MouseButtonEvent local(MouseButtonEvent e) {
        return new MouseButtonEvent(e.x() - contentX(), e.y() - contentY(), e.buttonInfo());
    }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        if (motion.closing()) return true;
        if (inside(e.x(), e.y(), width - MARGIN - 92, MARGIN, 92, HEADER - 4)) {
            Minecraft.getInstance().gui.setScreen(new AppearancePanel(this));
            return true;
        }
        for (int i = 0; i < NAMES.length; i++)
            if (shown(i) && inside(e.x(), e.y(), sectionX(), sectionY(i), SECTION_W, rowHeight())) { select(i); return true; }
        if (inside(e.x(), e.y(), contentX(), contentY(), contentW(width), contentH(height)))
            return panel(section).mouseClicked(local(e), doubleClick);
        return super.mouseClicked(e, doubleClick);
    }

    @Override public boolean mouseReleased(MouseButtonEvent e) { return panel(section).mouseReleased(local(e)) || super.mouseReleased(e); }

    @Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) { return panel(section).mouseDragged(local(e), dx, dy); }

    @Override public boolean mouseScrolled(double x, double y, double sx, double sy) {
        return panel(section).mouseScrolled(x - contentX(), y - contentY(), sx, sy);
    }

    @Override public boolean charTyped(net.minecraft.client.input.CharacterEvent e) {
        return panel(section).charTyped(e) || super.charTyped(e);
    }
    @Override public boolean keyPressed(KeyEvent e) {
        if (panel(section).keyPressed(e)) return true;
        return super.keyPressed(e);
    }

    void select(int i) {
        if (i != section) switched = System.currentTimeMillis();
        section = i;
        if (i == CHARACTER && panels[CHARACTER] == null) CharacterPanel.request(0);
    }

    /** For the launch test. */
    public int section() { return section; }
    public int[] soulButtonForTest() { return ((SoulPanel) panels[SOUL]).buttonForTest(); }
    public String openPanel() { return String.valueOf(panels[section]); }
}
