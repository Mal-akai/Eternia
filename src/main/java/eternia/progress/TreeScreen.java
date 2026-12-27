package eternia.progress;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/**
 * The soul tree (Noxys, 20 Dec 2026): one perk tree for the soul, paid with soul points from maximum-Tao milestones.
 * Click a green node to learn it. Click a learned ability, or a skill in the Skills row, to put it on the selected key.
 */
final class TreeScreen extends Screen {
    static final int CREAM = 0xffeee6cd, GOLD = 0xffeac27c, MUTED = 0xff978a78, GREEN = 0xff7fd48a, PANEL = 0xf01c1611, EDGE = 0xffbb986c;
    static final int NODE = 22;
    int slot = 0, scroll = 0, panX = 0;
    double pressX, pressY; boolean dragging;
    String hovered;

    TreeScreen() { super(Component.literal("Soul Tree")); }

    @Override public boolean isPauseScreen() { return false; }

    // Layout: the tree fills the screen with margins; cell size follows the number of columns and rows.
    int left() { return 30; }
    int top() { return 44; }
    // Fixed cells (the tree is far bigger than the screen): drag to move sideways, scroll or drag to move down.
    int cellW() { return NODE + 8; }
    int cellH() { return NODE + 8; }
    int nx(TreeData.Node n) { return left() + n.x() * cellW() + (cellW() - NODE) / 2 - panX; }
    int maxPanX() { return Math.max(0, left() + TreeData.columns * cellW() - (width - 12)); }
    int ny(TreeData.Node n) { return top() + n.y() * cellH() + (cellH() - NODE) / 2 - scroll; }
    int bottom() { return height - 6; }
    int maxScroll() { return Math.max(0, top() + (TreeData.rows - 1) * cellH() + (cellH() + NODE) / 2 - bottom()); }
    boolean visible(int y) { return y >= top() && y + NODE <= bottom(); }
    boolean visibleX(int x) { return x >= 0 && x + NODE <= width; }
    int clipY(int y) { return Math.max(top(), Math.min(bottom(), y)); }

    @Override public boolean mouseScrolled(double x, double y, double sx, double sy) {
        if (y < top() || y > bottom() || maxScroll() == 0 || sy == 0) return false;
        scroll = Math.max(0, Math.min(maxScroll(), scroll + (sy > 0 ? -cellH() * 2 : cellH() * 2)));
        hovered = null;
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
        
        scroll = Math.max(0, Math.min(scroll, maxScroll()));
        var s = ProgressClient.state;
        var owned = s.nodes();
        g.text(font, "S O U L   T R E E", 12, 10, GOLD, true);
        String pts = s.free() + " soul points";
        g.text(font, pts, width - 12 - font.width(pts), 10, GREEN, true);
        int next = 100; while (next <= s.soulPeak()) next += next < 1000 ? 100 : 250;
        g.text(font, s.sealed() ? "Your soul is sealed by Systemus at 10 Tao. This tree opens when the seal lifts."
            : "Next soul points at " + next + " max Tao. Green: available. Gold: learned. Drag or scroll to explore.", 12, 22, s.sealed() ? 0xffd4a05f : MUTED, false);

        // Branch titles.
        for (var b : TreeData.BRANCHES.values()) {
            int minX = Integer.MAX_VALUE, maxX = 0;
            for (var n : TreeData.NODES.values()) if (n.branch().equals(b.id())) { minX = Math.min(minX, nx(n)); maxX = Math.max(maxX, nx(n) + NODE); }
            if (minX != Integer.MAX_VALUE) g.centeredText(font, b.name(), (minX + maxX) / 2, top() - 10, b.color());
        }
        // Connections first, under the nodes.
        for (var n : TreeData.NODES.values()) for (String r : n.requires()) {
            var p = TreeData.NODES.get(r);
            if (p == null) continue;
            int color = owned.contains(n.id()) ? GOLD : owned.contains(r) ? GREEN : 0xff4f4033;
            int x1 = nx(p) + NODE / 2, y1 = ny(p) + NODE, x2 = nx(n) + NODE / 2, y2 = ny(n);
            int mid = (y1 + y2) / 2;
            if (Math.max(y1, y2) < top() || Math.min(y1, y2) > bottom()) continue;
            g.verticalLine(x1, clipY(Math.min(y1, mid)), clipY(Math.max(y1, mid)), color);
            if (mid >= top() && mid <= bottom()) g.horizontalLine(Math.min(x1, x2), Math.max(x1, x2), mid, color);
            g.verticalLine(x2, clipY(Math.min(mid, y2)), clipY(Math.max(mid, y2)), color);
        }
        hovered = null;
        for (var n : TreeData.NODES.values()) {
            int x = nx(n), y = ny(n);
            if (!visible(y) || !visibleX(x)) continue;
            boolean have = owned.contains(n.id()), ready = !have && TreeData.available(n, owned) && s.soulPeak() >= n.minTao();
            g.fill(x, y, x + NODE, y + NODE, have ? 0xff3b2f17 : ready ? 0xff17331d : 0xff221a14);
            g.outline(x, y, NODE, NODE, have ? GOLD : ready ? (s.free() >= n.cost() ? GREEN : 0xff4f7a55) : 0xff4f4033);
            if (n.ability() == null || !AbilityIcons.draw(g, n.ability(), x + 3, y + 3, 16))
                AbilityIcons.draw(g, perkIcon(n.id()), x + 3, y + 3, 16);
            if (!have && !ready) g.fill(x + 2, y + 2, x + NODE - 2, y + NODE - 2, 0x8816120e);
            int slotted = s.slots().indexOf(n.ability() == null ? "\u0000" : n.ability());
            if (slotted >= 0) { String k = keyName(slotted).substring(0, 1); g.text(font, k, x + NODE - 2 - font.width(k), y + 2, CREAM, true); }
            if (mx >= x && mx < x + NODE && my >= y && my < y + NODE) hovered = n.id();
        }
        if (maxScroll() > 0) {
            int h = Math.max(12, (bottom() - top()) / 4), track = Math.max(0, bottom() - top() - h);
            int y = top() + (int)((long)track * scroll / maxScroll());
            g.fill(width - 10, top(), width - 6, bottom(), 0xff342a21);
            g.fill(width - 10, y, width - 6, y + h, EDGE);
        }
        super.extractRenderState(g, mx, my, dt);
        if (hovered != null) g.setComponentTooltipForNextFrame(font, tooltip(TreeData.NODES.get(hovered), owned, s.free()), mx + eternia.codex.Codex.originX, my + eternia.codex.Codex.originY);
    }

    static final int SLOT_W = 92;
    int slotX(int i) { return 18 + font.width("Put learned abilities on:") + i * (SLOT_W + 4); }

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
            out.add(Component.literal("Cost: " + n.cost() + " soul points").withColor(free >= n.cost() ? GREEN : 0xffd47f7f));
            var missing = new ArrayList<String>();
            for (String r : n.requires()) if (!owned.contains(r) && TreeData.NODES.containsKey(r)) missing.add(TreeData.NODES.get(r).name());
            if (!missing.isEmpty()) out.add(Component.literal("Needs: " + String.join(", ", missing)).withColor(0xffd47f7f));
            if (n.minTao() > 0) out.add(Component.literal("Your soul must hold " + n.minTao() + " Tao").withColor(ProgressClient.state.soulPeak() >= n.minTao() ? GREEN : 0xffd47f7f));
        }
        return out;
    }

    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
        double x = event.x(), y = event.y();
        pressX = x; pressY = y; dragging = false;
        if (event.button() != com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) return super.mouseClicked(event, doubleClick);
        for (var n : TreeData.NODES.values()) {
            int nx = nx(n), ny = ny(n);
            if (!visible(ny) || x < nx || x >= nx + NODE || y < ny || y >= ny + NODE) continue;
            if (!ProgressClient.state.nodes().contains(n.id())) ClientPacketDistributor.sendToServer(new ProgressAction(ProgressAction.BUY, n.id(), 0));
            return true;
        }
        return true;
    }

    @Override public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent e, double dx, double dy) {
        if (Math.abs(e.x() - pressX) + Math.abs(e.y() - pressY) > 3) dragging = true;
        if (dragging) {
            panX = (int) Math.max(0, Math.min(maxPanX(), panX - dx));
            scroll = (int) Math.max(0, Math.min(maxScroll(), scroll - dy));
            hovered = null;
        }
        return true;
    }

    @Override public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent e) { dragging = false; return true; }

    /** Launch-test helper: where a node is drawn at the default view, for a panel of w x h. */
    static int[] centre(String id, int w, int h) {
        var n = TreeData.NODES.get(id);
        return new int[]{30 + n.x() * (NODE + 8) + 4 + NODE / 2, 44 + n.y() * (NODE + 8) + 4 + NODE / 2};
    }
}
