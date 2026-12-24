package eternia.progress;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/**
 * The skill loadout (Noxys, 20 Dec 2026; in the spirit of Tensura's skill menu, our own layout): every ability the
 * player has, grouped by where it came from, its details, and the keys it sits on. Select a skill, then click a key
 * slot to put it there; right-click a slot to clear it. Keys themselves are changed in Options > Controls (Eternia).
 */
final class SkillsPanel extends Screen {
    static final int CREAM = 0xffeee6cd, GOLD = 0xffeac27c, MUTED = 0xff978a78, SKY = 0xff9fd0ff, PANEL = 0xff201914, LINE = 0xff47392c;
    String selected;
    /** The list's scroll, and the details' scroll with its limit (long details do not fit a small window). */
    int scroll, detailScroll, detailMax;

    SkillsPanel() { super(Component.literal("Skills")); }
    @Override public boolean isPauseScreen() { return false; }

    record Row(String group, String id, String name) {}

    /**
     * Every skill the player has, grouped by what it runs on (Noxys: physical skills use Stamina, magical and
     * elemental skills use Mana, soul skills use Tao). Word powers are listed apart (used with the Word key).
     */
    static List<Row> rows() {
        var s = ProgressClient.state;
        var ids = new ArrayList<String>(s.skills());
        for (String n : s.nodes()) { var node = TreeData.NODES.get(n); if (node != null && node.ability() != null && !ids.contains(node.ability())) ids.add(node.ability()); }
        var out = new ArrayList<Row>();
        // The player's Ability package first (#55): its skills, unlocked or still locked.
        var pack = Packages.ALL.get(s.pack());
        if (pack != null) {
            String group = "Ability: " + pack.name() + "  (mastery " + s.mastery() + ")";
            int tier = Packages.tierAt(s.mastery());
            for (int i = 0; i < pack.skills().size(); i++) {
                var sk = pack.skills().get(i);
                if (!Abilities.ALL.containsKey(sk.cast())) continue;
                if (sk.tier() <= tier) add(out, group, sk.cast());
                else out.add(new Row(group, "locked:" + i, sk.name() + "  (locked)"));
            }
        }
        for (var fuel : Ability.Fuel.values()) {
            String group = switch (fuel) { case STAMINA -> "Physical (Stamina)"; case MANA -> "Magical (Mana)"; case TAO -> "Soul (Tao)"; };
            for (String id : ids) { var a = Abilities.ALL.get(id); if (a != null && a.fuel() == fuel) add(out, group, id); }
        }
        var kit = eternia.word.WordPowers.ALL.get(s.word());
        if (kit != null && s.wordStage() > 0)
            for (var x : kit.usable(s.wordStage())) out.add(new Row("Word: " + s.word(), "word:" + x.name(), x.name()));
        return out;
    }

    static int points(String id) { return ProgressClient.state.skillMastery().getOrDefault(id, 0); }

    /** A thin mastery bar; gold once the skill is mastered. */
    static void bar(GuiGraphicsExtractor g, int x, int y, int w, int points) {
        g.fill(x, y, x + w, y + 2, 0xff120d0a);
        g.fill(x, y, x + w * points / MasteryRules.MAX, y + 2, points >= MasteryRules.MAX ? GOLD : 0xff4cbcb0);
    }

    /** Where a skill came from, for its details. */
    static String source(String id) {
        if (id.startsWith("birth_")) return "Innate technique of your chosen body";
        if (id.startsWith("gift_")) return "Systemus gift from the White Room";
        if (id.startsWith("wish_")) return "Humanity's Wish";
        if (eternia.race.Physiology.intrinsic(id)) return "Your race";
        if (id.equals("tao_sight")) return "Your soul (100 Tao)";
        for (var n : TreeData.NODES.values()) if (id.equals(n.ability())) return "Soul Tree: " + n.name();
        return "Learned from a skill scroll (Universal Skill)";
    }

    static void add(List<Row> out, String group, String id) {
        var a = Abilities.ALL.get(id);
        if (a != null && out.stream().noneMatch(r -> r.id().equals(id))) out.add(new Row(group, id, Mastery.name(a, MasteryRules.level(points(id)))));
    }

    int listW() { return Math.min(170, width / 2 - 8); }
    static final int ROW = 18, TOP = 22;
    int slotsY() { return height - 34; }
    int slotW() { return Math.min(110, (width - 20 - 8 * (Progress.SLOTS - 1)) / Progress.SLOTS); }
    int slotX(int i) { return 10 + i * (slotW() + 8); }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        var s = ProgressClient.state;
        var rows = rows();
        g.text(font, "S K I L L S", 10, 6, GOLD, true);
        String hint = "Select a skill, then click a key slot. Right-click a slot to clear it.";
        if (font.width(hint) + font.width("S K I L L S") + 30 < width) g.text(font, hint, width - 10 - font.width(hint), 6, MUTED, false);
        // Skill list, grouped.
        int lw = listW(), y = TOP - scroll, bottom = slotsY() - 16;
        g.fill(8, TOP - 2, 8 + lw + 4, bottom + 2, PANEL);
        g.enableScissor(8, TOP - 2, 8 + lw + 4, bottom + 2);
        String group = "";
        if (rows.isEmpty()) g.textWithWordWrap(font, Component.literal("No skills yet. Your Systemus gift, skill scrolls and the Soul Tree give them."), 12, TOP + 2, lw - 4, MUTED, false);
        for (var r : rows) {
            if (!r.group().equals(group)) { group = r.group(); g.text(font, group, 12, y + 4, SKY, false); y += 14; }
            boolean on = r.id().equals(selected), hover = mx >= 10 && mx < 10 + lw && my >= y && my < y + ROW && my < bottom;
            if (on || hover) g.fill(10, y, 10 + lw, y + ROW - 1, on ? 0xff3b2f17 : 0xff2b2119);
            if (!r.id().startsWith("word:") && !AbilityIcons.draw(g, r.id(), 12, y + 1, 16)) g.text(font, "✦", 16, y + 5, GOLD, false);
            int key = s.slots().indexOf(r.id());
            int fuelColor = r.id().startsWith("word:") ? GOLD : r.id().startsWith("locked:") ? MUTED : switch (Abilities.ALL.get(r.id()).fuel()) { case STAMINA -> 0xffddae59; case MANA -> 0xff8aa6ff; case TAO -> 0xff4cbcb0; };
            g.fill(10, y + 2, 11, y + ROW - 3, fuelColor);
            g.text(font, r.name(), 32, y + 5, on ? GOLD : CREAM, false);
            if (points(r.id()) > 0) bar(g, 32, y + ROW - 4, lw - 28, points(r.id()));
            if (key >= 0) { String k = TreeScreen.keyName(key); g.text(font, k, 10 + lw - 4 - font.width(k), y + 5, GOLD, false); }
            if (r.id().startsWith("word:")) { String k = "Word"; g.text(font, k, 10 + lw - 4 - font.width(k), y + 5, 0xff8a7a50, false); }
            y += ROW;
        }
        g.disableScissor();
        // Details of the selected skill.
        int dx = 8 + lw + 14, dw = width - dx - 10;
        g.fill(dx - 4, TOP - 2, width - 8, bottom + 2, PANEL);
        var a = selected == null ? null : Abilities.ALL.get(selected);
        if (a != null) {
            g.enableScissor(dx - 4, TOP - 2, width - 8, bottom + 2);
            int ty = TOP + 2 - detailScroll;
            if (AbilityIcons.draw(g, a.id(), dx, ty, 24)) ty += 28;
            int points = points(a.id()), level = MasteryRules.level(points), next = MasteryRules.next(level);
            g.text(font, Mastery.name(a, level), dx, ty, GOLD, true); ty += 12;
            ty = g.textWithWordWrap(font, Component.literal(a.description()), dx, ty, dw, CREAM, false) + 6;
            g.text(font, "Level " + level + " / " + MasteryRules.CAP + (s.human() ? "  x" + MasteryRules.HUMAN : ""), dx, ty, GOLD, false); ty += 11;
            bar(g, dx, ty, Math.min(dw, 140), points); ty += 6;
            ty = g.textWithWordWrap(font, Component.literal((level == 0 ? "Use it to level it up." : "Now: +" + Math.round(MasteryRules.power(level)) + "% damage, healing and duration.")
                + (next == 0 ? (Mastery.gift(a).isEmpty() ? " Mastered." : " Evolved from " + a.name() + ". " + Mastery.gift(a)) : " At level " + next + ": " + MasteryRules.buff(next) + (next == MasteryRules.CAP && !Mastery.gift(a).isEmpty() ? ", and it evolves" : "") + ".")), dx, ty, dw, MUTED, false) + 4;
            String fuel = a.fuel().name().charAt(0) + a.fuel().name().substring(1).toLowerCase();
            g.text(font, "Cost: " + MasteryRules.cost(a.cost(), level) + " " + fuel, dx, ty, SKY, false); ty += 11;
            g.text(font, "Recharge: " + Math.round(MasteryRules.cooldown(a.cooldownTicks(), level) / 2f) / 10f + " s", dx, ty, SKY, false); ty += 11;
            ty = g.textWithWordWrap(font, Component.literal("From: " + source(a.id())), dx, ty, dw, MUTED, false) + 2;
            int key = s.slots().indexOf(a.id());
            g.text(font, key >= 0 ? "On key: " + TreeScreen.keyName(key) : "Not on a key yet", dx, ty, key >= 0 ? GOLD : MUTED, false); ty += 11;
            g.disableScissor();
            detailMax = Math.max(0, ty + detailScroll - bottom);
            detailScroll = Math.min(detailScroll, detailMax);
            if (detailScroll < detailMax) g.text(font, "▼", width - 18, bottom - 8, GOLD, false);   // more below: scroll
        } else if (selected != null && selected.startsWith("locked:")) {
            var pack = Packages.ALL.get(s.pack());
            int i = Integer.parseInt(selected.substring(7));
            if (pack != null && i < pack.skills().size()) {
                var sk = pack.skills().get(i); var la = Abilities.ALL.get(sk.cast());
                int need = Packages.TIER_AT[Math.min(sk.tier(), Packages.TIER_AT.length - 1)];
                int ty = TOP + 2;
                g.text(font, sk.name() + " (locked)", dx, ty, MUTED, true); ty += 12;
                if (la != null) ty = g.textWithWordWrap(font, Component.literal(la.description()), dx, ty, dw, CREAM, false) + 6;
                g.textWithWordWrap(font, Component.literal("Unlocks at " + need + " mastery of " + pack.name() + " (now " + s.mastery() + "). Each use of its skills adds " + (s.human() ? MasteryRules.HUMAN : 1) + "."), dx, ty, dw, SKY, false);
            }
        } else if (selected != null && selected.startsWith("word:")) {
            g.textWithWordWrap(font, Component.literal(selected.substring(5) + ": a power of your Word. Use it with the Word key and switch with Next Word ability; read it in Soul."), dx, TOP + 2, dw, CREAM, false);
        } else g.textWithWordWrap(font, Component.literal("Choose a skill on the left to see what it does, then click a key slot below to put it there. Right-click a slot to clear it. Keys are changed in Options > Controls > Key Binds > Eternia."), dx, TOP + 2, dw, MUTED, false);
        // Key slots.
        g.text(font, "Loadout", 10, slotsY() - 11, GOLD, false);
        for (int i = 0; i < Progress.PRESETS; i++) {
            int px = presetX(i), py = slotsY() - 13;
            boolean on = i == s.preset();
            g.fill(px, py, px + 12, py + 11, on ? 0xff3b2f17 : 0xff221a14);
            g.outline(px, py, 12, 11, on ? GOLD : LINE);
            g.centeredText(font, "" + (i + 1), px + 6, py + 2, on ? GOLD : MUTED);
        }
        for (int i = 0; i < Progress.SLOTS; i++) {
            int x = slotX(i), w = slotW(), sy = slotsY();
            boolean hover = mx >= x && mx < x + w && my >= sy && my < sy + 22;
            g.fill(x, sy, x + w, sy + 22, hover ? 0xff342920 : 0xff221a14);
            g.outline(x, sy, w, 22, selected != null && !selected.startsWith("word:") ? GOLD : LINE);
            String id = i < s.slots().size() ? s.slots().get(i) : "";
            var slotted = Abilities.ALL.get(id);
            if (slotted != null) AbilityIcons.draw(g, id, x + 3, sy + 3, 16);
            String label = TreeScreen.keyName(i) + ": " + (slotted == null ? "empty" : slotted.name());
            if (font.width(label) > w - 24) label = TreeScreen.keyName(i) + (slotted == null ? ": -" : "");
            g.text(font, label, x + 22, sy + 7, slotted == null ? MUTED : CREAM, false);
        }
        String keys = "Change keys: Options > Controls > Key Binds > Eternia";
        if (font.width(keys) + font.width("Loadout") + 80 < width) g.text(font, keys, width - 10 - font.width(keys), slotsY() - 11, MUTED, false);
        super.extractRenderState(g, mx, my, dt);
    }

    int presetX(int i) { return 10 + font.width("Loadout") + 6 + i * 15; }

    @Override public boolean mouseScrolled(double x, double y, double sx, double sy) {
        if (x > 8 + listW() + 6) detailScroll = Math.clamp(detailScroll - (int) Math.signum(sy) * 10, 0, detailMax);
        else scroll = Math.max(0, scroll - (int) Math.signum(sy) * ROW);
        return true;
    }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        double x = e.x(), y = e.y();
        for (int i = 0; i < Progress.SLOTS; i++) {
            int sx = slotX(i), sy = slotsY();
            if (x >= sx && x < sx + slotW() && y >= sy && y < sy + 22) {
                if (e.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT)
                    ClientPacketDistributor.sendToServer(new ProgressAction(ProgressAction.ASSIGN, "", i));
                else if (selected != null && !selected.startsWith("word:"))
                    ClientPacketDistributor.sendToServer(new ProgressAction(ProgressAction.ASSIGN, selected, i));
                return true;
            }
        }
        for (int i = 0; i < Progress.PRESETS; i++) {
            int px = presetX(i), py = slotsY() - 13;
            if (x >= px && x < px + 12 && y >= py && y < py + 11) { ClientPacketDistributor.sendToServer(new ProgressAction(ProgressAction.PRESET, "", i)); return true; }
        }
        if (e.button() != com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) return true;
        int lw = listW(), yy = TOP - scroll; String group = "";
        for (var r : rows()) {
            if (!r.group().equals(group)) { group = r.group(); yy += 14; }
            if (x >= 10 && x < 10 + lw && y >= yy && y < yy + ROW && y < slotsY() - 16) { selected = r.id(); detailScroll = 0; return true; }
            yy += ROW;
        }
        return true;
    }
}
