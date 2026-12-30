package eternia.progress;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/**
 * The soul tree (Noxys, 20 Dec 2026): one perk tree for the soul, paid with soul points from maximum-Tao milestones.
 * Each branch is a tab. The ranks of one perk ("Sturdy Vessel I" to "XL") share a card; clicking it learns the next rank.
 */
final class TreeScreen extends Screen {
    static final int CREAM = 0xffeee6cd, GOLD = 0xffeac27c, MUTED = 0xff978a78, GREEN = 0xff7fd48a, RED = 0xffd47f7f, EDGE = 0xffbb986c;
    private static final int TABS = 36, TAB_H = 15, CARD_W = 136, CARD_H = 54, GAP = 4, LEFT = 8;

    /** One perk with all its ranks, lowest first. */
    record Card(String name, List<TreeData.Node> ranks) {
        int learned(List<String> owned) { int n = 0; for (var r : ranks) if (owned.contains(r.id())) n++; return n; }
        /** The rank a click would learn, or null once all are learned. */
        TreeData.Node next(List<String> owned) { for (var r : ranks) if (!owned.contains(r.id())) return r; return null; }
    }
    private static final Map<String, List<Card>> CARDS = cards();

    private String branch = TreeData.BRANCHES.keySet().iterator().next();
    private int scroll;

    TreeScreen() { super(Component.literal("Soul Tree")); }

    @Override public boolean isPauseScreen() { return false; }

    private static Map<String, List<Card>> cards() {
        var out = new LinkedHashMap<String, List<Card>>();
        for (String b : TreeData.BRANCHES.keySet()) {
            var byName = new LinkedHashMap<String, List<TreeData.Node>>();
            TreeData.NODES.values().stream().filter(n -> n.branch().equals(b))
                .sorted(java.util.Comparator.comparingInt(TreeData.Node::x).thenComparingInt(TreeData.Node::y))
                .forEach(n -> byName.computeIfAbsent(n.name().replaceFirst(" [IVXLC]+$", ""), k -> new ArrayList<>()).add(n));
            var list = new ArrayList<Card>();
            byName.forEach((name, ranks) -> list.add(new Card(name, List.copyOf(ranks))));
            out.put(b, list);
        }
        return out;
    }

    // Layout, in the panel's own coordinates.
    private record Box(int x, int y, int w, int h) {
        boolean has(double mx, double my) { return mx >= x && my >= y && mx < x + w && my < y + h; }
    }
    /** The branch tabs, wrapped onto as many rows as the width needs. */
    private static Map<String, Box> tabs(Font font, int width) {
        var out = new LinkedHashMap<String, Box>();
        int x = LEFT, y = TABS;
        for (var b : TreeData.BRANCHES.values()) {
            int w = font.width(b.name()) + 12;
            if (x > LEFT && x + w > width - 12) { x = LEFT; y += TAB_H + 2; }
            out.put(b.id(), new Box(x, y, w, TAB_H));
            x += w + 3;
        }
        return out;
    }
    private static int top(Font font, int width) { return tabs(font, width).values().stream().mapToInt(Box::y).max().orElse(TABS) + TAB_H + 6; }
    private static int columns(int width) { return Math.max(1, (width - LEFT - 12 + GAP) / (CARD_W + GAP)); }
    private static Box card(int i, int top, int width) {
        int cols = columns(width), w = (width - LEFT - 12 - (cols - 1) * GAP) / cols;
        return new Box(LEFT + i % cols * (w + GAP), top + i / cols * (CARD_H + GAP), w, CARD_H);
    }
    private int bottom() { return height - 4; }
    private int maxScroll() {
        int rows = (CARDS.get(branch).size() + columns(width) - 1) / columns(width);
        return Math.max(0, top(font, width) + rows * (CARD_H + GAP) - GAP - bottom());
    }

    @Override public boolean mouseScrolled(double x, double y, double sx, double sy) {
        scroll = Math.clamp(scroll - (int) Math.signum(sy) * (CARD_H + GAP) / 2, 0, maxScroll());
        return true;
    }

    // Ranks share artwork. Early named ranks predate the numbered node IDs.
    private static String perkIcon(String id) {
        int i = id.length();
        while (i > 0 && Character.isDigit(id.charAt(i - 1))) i--;
        String key = i > 0 && i < id.length() && id.charAt(i - 1) == '_' ? id.substring(0, i - 1) : id;
        return switch (key) {
            case "vessel_health", "sturdy_vessel", "hale_vessel" -> "MEND";
            case "vessel_armor" -> "iron_skin";
            case "vessel_toughness" -> "FORTIFY";
            case "vessel_stability" -> "spell_stone_brace";
            case "spirit_tao" -> "GROW";
            case "spirit_regen", "deep_breath" -> "RESTORE";
            case "spirit_deep" -> "GATHER";
            case "spirit_absorb" -> "ABSORB";
            case "flow_damage", "keen_edge" -> "technique_edge_alignment";
            case "flow_speed", "light_step", "fleet" -> "universal_quickfoot";
            case "flow_haste" -> "HASTEN";
            case "flow_crit" -> "REVEAL";
            case "flow_dodge" -> "technique_backstep";
            case "flow_critdmg" -> "SEVER";
            case "vessel_vigor" -> "ENDURE";
            case "vessel_stamina" -> "universal_stone_breath";
            case "vessel_mana" -> "tao_pulse";
            case "vessel_breath" -> "PURIFY";
            case "vessel_fireproof" -> "KINDLE";
            case "flow_knock" -> "universal_hammer_palm";
            case "flow_sweep" -> "universal_broad_sweep";
            case "flow_accuracy" -> "MARK";
            case "craft_reach" -> "LIFT";
            case "craft_swim" -> "spell_current_step";
            case "craft_luck" -> "GUIDE";
            case "spirit_tao2" -> "RESONATE";
            case "spirit_regen2" -> "ECHO";
            case "fmi_tanden" -> "SEAL";
            case "fmi_mind" -> "SENSE";
            case "fmi_circulation" -> "DISPERSE";
            case "fmi_body" -> "TEMPER";
            case "fmi_soul" -> "SHAPE";
            case "vessel_landing" -> "spell_soft_landing";
            case "vessel_leap" -> "universal_leaping_step";
            case "vessel_labor" -> "universal_patient_hands";
            case "flow_reach" -> "universal_lunge";
            case "sense_range" -> "tao_sight";
            case "sense_duration" -> "spell_lumen_mark";
            case "armor_strength" -> "GUARD";
            case "armor_duration" -> "WARD";
            case "emission_range" -> "EMIT";
            case "emission_power" -> "spell_arc_needle";
            case "imbuement_duration" -> "technique_driving_blow";
            case "pressure_range" -> "PUSH";
            case "affinity_strength" -> "HEAT";
            case "affinity_economy" -> "COOL";
            case "open_nth" -> "RELEASE";
            default -> "tao_enhancement";
        };
    }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        scroll = Math.clamp(scroll, 0, maxScroll());
        var s = ProgressClient.state;
        var owned = s.nodes();
        g.text(font, "S O U L   T R E E", LEFT, 8, GOLD, true);
        String pts = s.free() + " soul points";
        g.text(font, pts, width - 12 - font.width(pts), 8, GREEN, true);
        int next = 100; while (next <= s.soulPeak()) next += next < 1000 ? 100 : 250;
        g.text(font, s.sealed() ? "Sealed by Systemus. Opens when the seal lifts." : "Click a perk to raise it. More points at " + next + " max Tao. Your soul: skills hit x" + Might.times(s.might().get(4) / 100.0) + ".",
            LEFT, 21, s.sealed() ? 0xffd4a05f : MUTED, false);

        tabs(font, width).forEach((id, t) -> {
            var b = TreeData.BRANCHES.get(id);
            boolean on = id.equals(branch);
            g.fill(t.x, t.y, t.x + t.w, t.y + t.h, on ? 0xff3b3020 : t.has(mx, my) ? 0xff2b2119 : 0xff1e1712);
            g.fill(t.x, t.y + t.h - 1, t.x + t.w, t.y + t.h, on ? b.color() : 0xff3d3424);
            g.text(font, b.name(), t.x + 6, t.y + 3, on ? b.color() : CREAM, false);
        });

        int top = top(font, width);
        TreeData.Node hovered = null;
        g.enableScissor(0, top, width, bottom());
        var cards = CARDS.get(branch);
        for (int i = 0; i < cards.size(); i++) {
            var c = card(i, top - scroll, width);
            if (c.y + c.h <= top || c.y >= bottom()) continue;
            boolean hover = my >= top && my < bottom() && c.has(mx, my);
            draw(g, cards.get(i), c, owned, hover);
            if (hover) { hovered = cards.get(i).next(owned); if (hovered == null) hovered = cards.get(i).ranks().getLast(); }
        }
        g.disableScissor();
        if (maxScroll() > 0) {
            int track = bottom() - top, h = Math.max(12, track * track / (track + maxScroll())), y = top + (track - h) * scroll / maxScroll();
            g.fill(width - 7, top, width - 4, bottom(), 0xff342a21);
            g.fill(width - 7, y, width - 4, y + h, EDGE);
        }
        super.extractRenderState(g, mx, my, dt);
        if (hovered != null) g.setComponentTooltipForNextFrame(font, tooltip(hovered, owned, s.free()), mx + eternia.codex.Codex.originX, my + eternia.codex.Codex.originY);
    }

    private void draw(GuiGraphicsExtractor g, Card card, Box c, List<String> owned, boolean hover) {
        var s = ProgressClient.state;
        int learned = card.learned(owned), all = card.ranks().size();
        var next = card.next(owned);
        var shown = next == null ? card.ranks().getLast() : next;
        boolean open = next != null && !s.sealed() && TreeData.available(next, owned) && s.soulPeak() >= next.minTao(), afford = open && s.free() >= next.cost();
        g.fill(c.x, c.y, c.x + c.w, c.y + c.h, afford ? (hover ? 0xff1f4427 : 0xff17331d) : hover ? 0xff2b2119 : 0xff1e1712);
        g.outline(c.x, c.y, c.w, c.h, next == null ? GOLD : afford ? GREEN : 0xff4f4033);
        if (shown.ability() == null || !AbilityIcons.draw(g, shown.ability(), c.x + 5, c.y + 5, 16))
            AbilityIcons.draw(g, perkIcon(shown.id()), c.x + 5, c.y + 5, 16);
        int x = c.x + 26, w = c.w - 31;
        g.text(font, fit(card.name(), w), x, c.y + 5, learned > 0 ? GOLD : CREAM, false);
        var lines = font.split(Component.literal(shown.description()), w);
        for (int i = 0; i < Math.min(2, lines.size()); i++) g.text(font, lines.get(i), x, c.y + 16 + i * 9, MUTED, false);
        String rank = learned + " / " + all;
        g.text(font, rank, c.x + 5, c.y + 38, learned > 0 ? GOLD : CREAM, false);
        int slot = shown.ability() == null ? -1 : s.slots().indexOf(shown.ability());
        String state = next == null ? (slot >= 0 ? "On key " + keyName(slot) : all > 1 ? "Max" : "Learned")
            : !s.sealed() && s.soulPeak() < next.minTao() ? "Needs " + next.minTao() + " Tao" : !open ? "Locked"
            : next.cost() + (next.cost() == 1 ? " point" : " points");
        g.text(font, state, c.x + c.w - 5 - font.width(state), c.y + 38, next == null ? GOLD : afford ? GREEN : open ? RED : MUTED, false);
        g.fill(c.x + 5, c.y + 49, c.x + c.w - 5, c.y + 51, 0xff342a21);
        g.fill(c.x + 5, c.y + 49, c.x + 5 + (c.w - 10) * learned / all, c.y + 51, GOLD);
    }

    private String fit(String text, int w) { return font.width(text) <= w ? text : font.plainSubstrByWidth(text, w - font.width("...")) + "..."; }

    static String keyName(int i) {
        String k = ProgressClient.CAST[i].getTranslatedKeyMessage().getString();
        return k.length() > 3 ? k.substring(0, 3) : k;
    }

    List<Component> tooltip(TreeData.Node n, List<String> owned, int free) {
        var out = new ArrayList<Component>();
        out.add(Component.literal(n.name()).withColor(GOLD));
        if (!n.description().isEmpty()) out.add(Component.literal(n.description()).withColor(CREAM));
        var a = n.ability() == null ? null : Abilities.ALL.get(n.ability());
        if (a != null) {
            out.add(Component.literal("Ability: " + a.description()).withColor(0xff9fd0ff));
            out.add(Component.literal("Costs " + a.cost() + " " + a.fuel().name().charAt(0) + a.fuel().name().substring(1).toLowerCase() + "  •  recharge " + a.cooldownTicks() / 20 + "s").withColor(MUTED));
        }
        if (owned.contains(n.id())) out.add(Component.literal(a != null ? "Learned  •  put it on a key in Skills" : "Learned").withColor(GOLD));
        else {
            out.add(Component.literal("Cost: " + n.cost() + (n.cost() == 1 ? " soul point" : " soul points")).withColor(free >= n.cost() ? GREEN : 0xffd47f7f));
            var missing = new ArrayList<String>();
            for (String r : n.requires()) if (!owned.contains(r) && TreeData.NODES.containsKey(r)) missing.add(TreeData.NODES.get(r).name());
            if (!missing.isEmpty()) out.add(Component.literal("Needs: " + String.join(", ", missing)).withColor(0xffd47f7f));
            if (n.minTao() > 0) out.add(Component.literal("Your soul must hold " + n.minTao() + " Tao").withColor(ProgressClient.state.soulPeak() >= n.minTao() ? GREEN : 0xffd47f7f));
        }
        return out;
    }

    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) return super.mouseClicked(event, doubleClick);
        double x = event.x(), y = event.y();
        for (var t : tabs(font, width).entrySet()) if (t.getValue().has(x, y)) { branch = t.getKey(); scroll = 0; return true; }
        int top = top(font, width);
        if (y < top || y >= bottom()) return true;
        var cards = CARDS.get(branch);
        for (int i = 0; i < cards.size(); i++) if (card(i, top - scroll, width).has(x, y)) {
            var next = cards.get(i).next(ProgressClient.state.nodes());
            if (next != null) ClientPacketDistributor.sendToServer(new ProgressAction(ProgressAction.BUY, next.id(), 0));
            return true;
        }
        return true;
    }

    /** Launch-test helper: the middle of the card holding a perk on the first tab, before scrolling, for a panel w wide. */
    static int[] centre(String id, int w) {
        var cards = CARDS.values().iterator().next();
        for (int i = 0; i < cards.size(); i++) if (cards.get(i).ranks().stream().anyMatch(n -> n.id().equals(id))) {
            var c = card(i, top(Minecraft.getInstance().font, w), w);
            return new int[]{c.x + c.w / 2, c.y + c.h / 2};
        }
        throw new IllegalArgumentException(id + " is not on the first tab");
    }

    static String check() {
        int perks = 0;
        for (var list : CARDS.values()) for (var card : list) for (int i = 0; i < card.ranks().size(); i++) {
            perks++;
            if (i > 0 && !card.ranks().get(i).requires().contains(card.ranks().get(i - 1).id())) return "FAILED: " + card.ranks().get(i).id() + " does not follow the rank before it";
        }
        return perks == TreeData.NODES.size() ? "OK" : "FAILED: " + perks + " of " + TreeData.NODES.size() + " perks shown";
    }
}
