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
    private net.minecraft.client.gui.components.EditBox search;
    private String query = "";
    @Override protected void init() {
        search = addRenderableWidget(new net.minecraft.client.gui.components.EditBox(font, 10, 3, listW(), 15, Component.literal("Find skills")));
        search.setHint(Component.literal("Find skills…"));
        search.setMaxLength(48);
        search.setValue(query);
        search.setResponder(q -> {
            query = q;
            scroll = detailScroll = 0;
            selected = null;
            evolveY = -1;
        });
    }

    private List<Row> matches() {
        var all = rows();
        String text = query.strip().toLowerCase(java.util.Locale.ROOT);
        if (text.isEmpty()) return all;
        return all.stream().filter(r -> {
            var a = Abilities.ALL.get(r.id());
            String fuel = a == null ? "" : switch (a.fuel()) {
                case STAMINA -> "physical stamina"; case MANA -> "magical mana"; case TAO -> "soul tao";
            };
            return (r.name() + " " + r.group() + " " + fuel).toLowerCase(java.util.Locale.ROOT).contains(text);
        }).toList();
    }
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
        var pack = Packages.byId(s.pack());
        if (pack != null) {
            String group = "Lv " + AbilityLevel.of(s.mastery()) + "  " + pack.name();
            int tier = AbilityLevel.tier(s.mastery());
            if (Packages.next(pack) != null) out.add(new Row(group, "evolve:", AbilityLevel.of(s.mastery()) >= AbilityLevel.MAX ? "Evolve now" : "Evolution"));
            for (int i = 0; i < pack.skills().size(); i++) {
                var sk = pack.skills().get(i);
                if (!Abilities.ALL.containsKey(sk.cast())) continue;
                if (sk.tier() <= tier || ids.contains(sk.cast())) add(out, group, sk.cast());
                else out.add(new Row(group, "locked:" + i, sk.name()));
            }
        }
        // The Mythic ability, if one was granted: unlocked skills, then the ones a higher rank opens.
        var mythic = eternia.mythic.Mythic.ALL.get(eternia.mythic.MythicClient.state.ability());
        if (mythic != null) {
            int rank = eternia.mythic.Strain.rank(eternia.mythic.MythicClient.state.uses());
            String group = "Mythic  (Rank " + eternia.mythic.Strain.roman(rank) + ")";
            for (var sk : mythic.skills()) {
                if (sk.rank() <= rank) add(out, group, sk.id());
                else out.add(new Row(group, "sealed:" + sk.id(), sk.name() + "  (Rank " + eternia.mythic.Strain.roman(sk.rank()) + ")"));
            }
        }
        for (var magic : eternia.magic.Magic.values())
            for (String id : ids) if (eternia.magic.Magic.of(id) == magic) add(out, magic.title + "  (" + magic.people + ")", id);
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
        if (eternia.mythic.Mythic.is(id)) return "Mythic ability: " + eternia.mythic.Mythic.powerOf(id).name() + ", Authority of " + eternia.mythic.Mythic.powerOf(id).authority();
        if (id.startsWith("birth_")) return "Innate technique of your chosen body";
        var pack = Packages.byId(ProgressClient.state.pack());
        if (pack != null && pack.skills().stream().anyMatch(x -> x.cast().equals(id))) return "Your ability: " + pack.name();
        if (id.startsWith("gift_")) return "Systemus gift from the White Room";
        if (id.startsWith("wish_")) return "Humanity's Wish";
        if (eternia.race.Physiology.intrinsic(id)) return "Your race";
        if (Mastery.previous(id) != null) return "Evolved from " + Mastery.previous(id).name();
        if (id.equals("tao_sight")) return "Your soul (100 Tao)";
        for (var n : TreeData.NODES.values()) if (id.equals(n.ability())) return "Soul Tree: " + n.name();
        var magic = eternia.magic.Magic.of(id);
        if (magic != null) return "Learned from a spell scroll (" + magic.title + ", " + magic.description(id) + ")";
        return "Learned from a skill scroll (Universal Skill)";
    }

    static void add(List<Row> out, String group, String id) {
        var a = Abilities.ALL.get(id);
        if (a != null && out.stream().noneMatch(r -> r.id().equals(id))) out.add(new Row(group, id, a.name()));
    }

    /** Where the Evolve button is drawn, or -1. */
    private int evolveY = -1;
    int listW() { return Math.min(170, width / 2 - 8); }
    static final int ROW = 18, TOP = 22;
    int slotsY() { return height - 34; }
    int slotW() { return Math.min(110, (width - 20 - 8 * (Progress.SLOTS - 1)) / Progress.SLOTS); }
    int slotX(int i) { return 10 + i * (slotW() + 8); }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
        var s = ProgressClient.state;
        var rows = matches();
        super.extractRenderState(g, mx, my, dt);
        String hint = "Select a skill, then click a key slot. Right-click a slot to clear it.";
        if (font.width(hint) + listW() + 30 < width) g.text(font, hint, width - 10 - font.width(hint), 6, MUTED, false);
        // Skill list, grouped.
        int lw = listW(), y = TOP - scroll, bottom = slotsY() - 16;
        g.fill(8, TOP - 2, 8 + lw + 4, bottom + 2, PANEL);
        g.enableScissor(8, TOP - 2, 8 + lw + 4, bottom + 2);
        String group = "";
        if (rows.isEmpty()) g.textWithWordWrap(font, Component.literal(!query.isBlank() ? "No matching skills." : "No skills yet. Your Systemus gift, skill scrolls and the Soul Tree give them."), 12, TOP + 2, lw - 4, MUTED, false);
        for (var r : rows) {
            if (!r.group().equals(group)) { group = r.group(); g.text(font, group, 12, y + 4, SKY, false); y += 14; }
            boolean on = r.id().equals(selected), hover = mx >= 10 && mx < 10 + lw && my >= y && my < y + ROW && my < bottom;
            if (on || hover) g.fill(10, y, 10 + lw, y + ROW - 1, on ? 0xff3b2f17 : 0xff2b2119);
            if (!r.id().startsWith("word:") && !AbilityIcons.draw(g, r.id(), 12, y + 1, 16)) g.text(font, "✦", 16, y + 5, GOLD, false);
            int key = s.slots().indexOf(r.id());
            int fuelColor = r.id().startsWith("word:") ? GOLD : r.id().equals("evolve:") ? GOLD : r.id().startsWith("locked:") || r.id().startsWith("sealed:") ? MUTED : eternia.mythic.Mythic.is(r.id()) ? 0xff000000 | eternia.mythic.Mythic.powerOf(r.id()).color() : switch (Abilities.ALL.get(r.id()).fuel()) { case STAMINA -> 0xffddae59; case MANA -> 0xff8aa6ff; case TAO -> 0xff4cbcb0; };
            g.fill(10, y + 2, 11, y + ROW - 3, fuelColor);
            g.text(font, r.name(), 32, y + 5, on ? GOLD : r.id().startsWith("locked:") ? MUTED : CREAM, false);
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
            g.text(font, a.name(), dx, ty, GOLD, true); ty += 12;
            ty = g.textWithWordWrap(font, eternia.text.Emphasis.CHAT.of(a.description()), dx, ty, dw, CREAM, false) + 6;
            if (!eternia.mythic.Mythic.is(a.id())) {   // Mythic skills grow by rank instead
                g.text(font, "Level " + level + " / " + MasteryRules.CAP + (s.human() ? "  x" + MasteryRules.HUMAN : ""), dx, ty, GOLD, false); ty += 11;
                bar(g, dx, ty, Math.min(dw, 140), points); ty += 6;
                ty = g.textWithWordWrap(font, Component.literal((level == 0 ? "Use it to level it up." : "Now: +" + Math.round(MasteryRules.power(level)) + "% damage, healing and duration.")
                    + (next == 0 ? " Mastered." : " At level " + next + ": " + MasteryRules.buff(next) + (next == MasteryRules.CAP && Mastery.next(a.id()) != null ? ", and it evolves into " + Mastery.next(a.id()).name() : "") + ".")), dx, ty, dw, MUTED, false) + 4;
            }
            String fuel = a.fuel().name().charAt(0) + a.fuel().name().substring(1).toLowerCase();
            String cost = eternia.mythic.Mythic.is(a.id()) ? eternia.mythic.Mythic.cost(a.id()) : MasteryRules.cost(a.cost(), level) + " " + fuel;
            ty = g.textWithWordWrap(font, Component.literal("Cost: " + cost), dx, ty, dw, SKY, false) + 2;
            g.text(font, "Recharge: " + Math.round(MasteryRules.cooldown(a.cooldownTicks(), level) / 2f) / 10f + " s", dx, ty, SKY, false); ty += 11;
            ty = g.textWithWordWrap(font, Component.literal("From: " + source(a.id())), dx, ty, dw, MUTED, false) + 2;
            var mine = Packages.byId(s.pack());
            if (mine != null && !mine.rules().text().isEmpty() && mine.skills().stream().anyMatch(x -> x.cast().equals(a.id())))
                ty = g.textWithWordWrap(font, Component.literal(mine.rules().text() + (BuildClient.state.takes().isEmpty() ? "" : "\nYour energies: " + BuildClient.state.takes() + (BuildClient.state.kinds().size() > 1 ? ", each in its own tank." : ", mixed in one tank."))), dx, ty, dw, MUTED, false) + 2;
            if (mine != null && mine.passive() != null && mine.skills().stream().anyMatch(x -> x.cast().equals(a.id()))) ty = g.textWithWordWrap(font, Component.literal("Always: " + mine.passive().text), dx, ty, dw, MUTED, false) + 2;
            int key = s.slots().indexOf(a.id());
            g.text(font, key >= 0 ? "On key: " + TreeScreen.keyName(key) : "Not on a key yet", dx, ty, key >= 0 ? GOLD : MUTED, false); ty += 11;
            g.disableScissor();
            detailMax = Math.max(0, ty + detailScroll - bottom);
            detailScroll = Math.min(detailScroll, detailMax);
            if (detailScroll < detailMax) g.text(font, "▼", width - 18, bottom - 8, GOLD, false);   // more below: scroll
        } else if (selected != null && selected.startsWith("locked:")) {
            var pack = Packages.byId(s.pack());
            int i = Integer.parseInt(selected.substring(7));
            if (pack != null && i < pack.skills().size()) {
                var sk = pack.skills().get(i); var la = Abilities.ALL.get(sk.cast());
                int need = AbilityLevel.MILESTONES[Math.min(sk.tier(), AbilityLevel.LAST_TIER)];
                int ty = TOP + 2;
                g.text(font, sk.name() + " (locked)", dx, ty, MUTED, true); ty += 12;
                if (la != null) ty = g.textWithWordWrap(font, Component.literal(la.description()), dx, ty, dw, CREAM, false) + 6;
                g.textWithWordWrap(font, Component.literal("Unlocks when " + pack.name() + " reaches level " + need + " (now " + AbilityLevel.of(s.mastery()) + "). Use its skills to level it" + (s.human() ? "; humans do so twice as fast." : ".")), dx, ty, dw, SKY, false);
            }
        } else if ("evolve:".equals(selected)) {
            var pack = Packages.byId(s.pack());
            var next = pack == null ? null : Packages.next(pack);
            if (next != null) {
                boolean ready = AbilityLevel.of(s.mastery()) >= AbilityLevel.MAX;
                int ty = TOP + 2;
                g.text(font, next.name(), dx, ty, GOLD, true); ty += 12;
                var added = next.skills().subList(pack.skills().size(), next.skills().size()).stream().map(x -> "Level " + AbilityLevel.MILESTONES[x.tier()] + ": " + x.name()).toList();
                ty = g.textWithWordWrap(font, Component.literal((next.passive() == null ? "" : next.passive().text + "\n") + "Every skill is a quarter stronger.\n" + String.join("\n", added)
                    + "\nYou keep all your skills. The level starts again at 1."), dx, ty, dw, CREAM, false) + 6;
                evolveY = ready ? Math.min(ty, bottom - 16) : -1;
                if (ready) { g.fill(dx, evolveY, dx + dw, evolveY + 16, 0xff3b2f17); g.outline(dx, evolveY, dw, 16, GOLD); g.centeredText(font, "Evolve", dx + dw / 2, evolveY + 4, GOLD); }
                else g.textWithWordWrap(font, Component.literal("Ready at level 100 (now " + AbilityLevel.of(s.mastery()) + ")."), dx, ty, dw, SKY, false);
            }
        } else if (selected != null && selected.startsWith("sealed:")) {
            var sk = eternia.mythic.Mythic.skill(selected.substring(7));
            int ty = TOP + 2;
            g.text(font, sk.name() + " (locked)", dx, ty, MUTED, true); ty += 12;
            ty = g.textWithWordWrap(font, Component.literal(sk.description()), dx, ty, dw, CREAM, false) + 6;
            ty = g.textWithWordWrap(font, Component.literal("Cost: " + eternia.mythic.Mythic.cost(sk.id())), dx, ty, dw, SKY, false) + 2;
            g.textWithWordWrap(font, Component.literal("Unlocks at Rank " + eternia.mythic.Strain.roman(sk.rank()) + ": " + eternia.mythic.Strain.usesFor(sk.rank()) + " uses (now " + eternia.mythic.MythicClient.state.uses() + ")."), dx, ty, dw, SKY, false);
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
        if (super.mouseClicked(e, doubleClick)) return true;
        setFocused(null);
        double x = e.x(), y = e.y();
        if (y < TOP) return false;
        int dx = 8 + listW() + 14;
        if ("evolve:".equals(selected) && evolveY >= 0 && x >= dx && x < width - 10 && y >= evolveY && y < evolveY + 16) {
            ClientPacketDistributor.sendToServer(new ProgressAction(ProgressAction.EVOLVE, "", 0));
            selected = null; evolveY = -1;
            return true;
        }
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
        for (var r : matches()) {
            if (!r.group().equals(group)) { group = r.group(); yy += 14; }
            if (x >= 10 && x < 10 + lw && y >= yy && y < yy + ROW && y < slotsY() - 16) { selected = r.id(); detailScroll = 0; return true; }
            yy += ROW;
        }
        return true;
    }
}
