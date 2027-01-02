package eternia.progress;

import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** Client only: the last state the server sent, the keys, and the ability bar on the HUD. */
public final class ProgressClient {
    private ProgressClient() {}
    static volatile ProgressSync state = new ProgressSync(0, List.of(), List.of("", "", "", "", ""), List.of(0, 0, 0, 0, 0), List.of(0, 0, 0, 0, 0), 0, 0, 0, false, "", 0, 0, 0, -1, List.of(), true, 0, false, 0, "", 0, java.util.Map.of(), false, "", List.of(0, 0, 0, 0));
    static long receivedAt;

    private static final KeyMapping.Category CATEGORY = eternia.codex.Keys.CATEGORY;
    static final KeyMapping TREE = new KeyMapping("key.eternia.skill_tree", com.mojang.blaze3d.platform.InputConstants.KEY_K, CATEGORY);
    static final KeyMapping[] CAST = {
        new KeyMapping("key.eternia.ability_1", com.mojang.blaze3d.platform.InputConstants.KEY_R, CATEGORY),
        new KeyMapping("key.eternia.ability_2", com.mojang.blaze3d.platform.InputConstants.KEY_G, CATEGORY),
        new KeyMapping("key.eternia.ability_3", com.mojang.blaze3d.platform.InputConstants.KEY_V, CATEGORY),
        new KeyMapping("key.eternia.ability_4", com.mojang.blaze3d.platform.InputConstants.KEY_H, CATEGORY),
        new KeyMapping("key.eternia.ability_5", com.mojang.blaze3d.platform.InputConstants.KEY_N, CATEGORY)};
    static final KeyMapping PRESET = new KeyMapping("key.eternia.loadout_next", com.mojang.blaze3d.platform.InputConstants.KEY_Y, CATEGORY);
    static final KeyMapping WORD = new KeyMapping("key.eternia.word", com.mojang.blaze3d.platform.InputConstants.KEY_Z, CATEGORY);
    static final KeyMapping WORD_NEXT = new KeyMapping("key.eternia.word_next", com.mojang.blaze3d.platform.InputConstants.KEY_B, CATEGORY);

    static void install(IEventBus bus) {
        bus.addListener((RegisterKeyMappingsEvent e) -> { e.register(TREE); for (var k : CAST) e.register(k); e.register(WORD); e.register(WORD_NEXT); e.register(PRESET); });
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(ProgressClient::keys);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(ProgressClient::hud);
        eternia.mythic.MythicClient.install();
        BuildClient.install();
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(HealthBar::draw);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(eternia.text.Notices::draw);
        if (Boolean.getBoolean("eternia.smoke")) net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(eternia.dev.SmokeClient::tick);
    }

    /** Latest state the server sent (for Codex sections). */
    public static ProgressSync snapshot() { return state; }

    /** The arts tree as a Codex section. */
    public static net.minecraft.client.gui.screens.Screen treePanel() { return new TreeScreen(); }

    /** Launch-test view of the skills page rows. */
    public static java.util.List<String> skillRowsForTest() { return SkillsPanel.rows().stream().map(r -> r.group() + "/" + r.name()).toList(); }

    /** The skill loadout as a Codex section. */
    public static net.minecraft.client.gui.screens.Screen skillsPanel() { return new SkillsPanel(false); }
    public static net.minecraft.client.gui.screens.Screen spellsPanel() { return new SkillsPanel(true); }

    /** Launch-test helper: middle of a perk's card on the first tree tab, in the panel's own coordinates for a panel w wide. */
    public static int[] nodeCentre(String id, int w) {
        return TreeScreen.centre(id, w);
    }

    /** Launch-test check: every perk sits on exactly one card, in the order it can be learned. */
    public static String skillGlyphsForTest(){return SkillGlyphs.test()+", "+SkillIcons.test();}
    public static String treeCardsForTest() { return TreeScreen.check(); }

    /** Launch-test view of what the client was told it owns. */
    public static java.util.List<String> ownedForTest() { return state.nodes(); }

    static void receive(ProgressSync s) {
        eternia.dev.LegendaryProfiles.registerKeyable(); state = s; receivedAt = System.currentTimeMillis(); }

    private static void keys(ClientTickEvent.Post e) {
        var mc = Minecraft.getInstance();
        eternia.creation.WhiteRoomScreen.pendingTick();
        if (mc.player == null) return;
        while (TREE.consumeClick()) if (mc.gui.screen() == null) eternia.codex.Codex.open(eternia.codex.Codex.ARTS);
        while (WORD.consumeClick()) if (mc.gui.screen() == null) ClientPacketDistributor.sendToServer(new ProgressAction(ProgressAction.WORD, "", 0));
        while (WORD_NEXT.consumeClick()) if (mc.gui.screen() == null) ClientPacketDistributor.sendToServer(new ProgressAction(ProgressAction.WORD_NEXT, "", 0));
        while (PRESET.consumeClick()) if (mc.gui.screen() == null) ClientPacketDistributor.sendToServer(new ProgressAction(ProgressAction.PRESET, "", -1));
        for (int i = 0; i < CAST.length; i++)
            while (CAST[i].consumeClick()) if (mc.gui.screen() == null) ClientPacketDistributor.sendToServer(new ProgressAction(ProgressAction.CAST, "", i));
    }

    /** Ability slots to the right of the hotbar: name initial, key, and a recharge shade. */
    private static void hud(RenderGuiLayerEvent.Pre e) {
        if (!e.getName().equals(VanillaGuiLayers.SELECTED_ITEM_NAME)) return;   // hearts, armour and food are drawn by now, so their height is known
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.isSpectator() || mc.gui.hud.isHidden()) return;
        if (mc.getCameraEntity() != mc.player) return;   // a cutscene owns the camera (Dreams Menu arrival): no HUD
        var s = state;
        boolean any = !s.word().isEmpty();
        for (String id : s.slots()) any |= !id.isEmpty();
        if (!any) return;
        GuiGraphicsExtractor g = e.getGuiGraphics();
        int x = g.guiWidth() / 2 + 98, y = g.guiHeight() - 22;
        int barW = s.slots().size() * 22 + (s.word().isEmpty() ? 0 : 26);
        if (x + barW > g.guiWidth() - 2) {   // narrow screens: above the hearts, and what Minecraft writes there goes above this
            var hud = mc.gui.hud;
            int up = Math.max(hud.leftHeight, hud.rightHeight);
            x = g.guiWidth() / 2 - barW / 2;
            y = g.guiHeight() - up - 14;
            hud.leftHeight = up + 32;
        }
        g.text(mc.font, "" + (s.preset() + 1), x - 8, y + 6, 0xff7f8f9a, true);
        double elapsed = (System.currentTimeMillis() - receivedAt) / 50.0;
        for (int i = 0; i < s.slots().size(); i++) {
            int bx = x + i * 22;
            var a = Abilities.ALL.get(s.slots().get(i));
            if (a == null) {   // a filled slot is its icon's own plate
                g.fill(bx, y, bx + 20, y + 20, 0xcc0b1722);
                g.outline(bx, y, 20, 20, 0xffbb986c);
            }
            if (a != null) {
                int color = eternia.mythic.Mythic.is(a.id()) ? 0xff000000 | eternia.mythic.Mythic.powerOf(a.id()).color() : switch (a.fuel()) { case STAMINA -> 0xffddae59; case MANA -> 0xff8aa6ff; case TAO -> 0xff4cbcb0; };
                AbilityIcons.drawOr(g, mc.font, a.id(), a.name().substring(0, 1), color, bx + 2, y + 2);
                int total = s.cooldownTotal().get(i), left = (int) Math.max(0, s.cooldownLeft().get(i) - elapsed);
                if (total > 0 && left > 0) {
                    int h = (int) (20L * left / total);
                    g.fill(bx, y + 20 - h, bx + 20, y + 20, 0xaa000000);
                }
            }
            String key = CAST[i].getTranslatedKeyMessage().getString();
            g.text(mc.font, key.length() > 2 ? key.substring(0, 1) : key, bx + 1, y - 8, 0xffeee6cd, true);
        }
        // The Word slot, once awakened: gold edge, the verb's initial.
        if (!s.word().isEmpty()) {
            int bx = x + s.slots().size() * 22 + 4;
            var kit = eternia.word.WordPowers.ALL.get(s.word());
            var sel = kit != null && s.wordSelected() >= 0 && s.wordSelected() < kit.expressions().size() ? kit.expressions().get(s.wordSelected()) : null;
            if (!AbilityIcons.draw(g, s.word(), bx + 2, y + 2, 16)) {
                g.fill(bx, y, bx + 20, y + 20, 0xcc1d1608);
                g.outline(bx, y, 20, 20, 0xffeac27c);
                g.centeredText(mc.font, (sel != null ? sel.name() : s.word()).substring(0, 1), bx + 10, y + 6, 0xffeac27c);
            }
            if (sel != null) g.text(mc.font, sel.name(), bx + 24, y + 6, 0xffeac27c, true);
            int left = (int) Math.max(0, s.wordLeft() - elapsed);
            if (s.wordTotal() > 0 && left > 0) g.fill(bx, y + 20 - (int) (20L * left / s.wordTotal()), bx + 20, y + 20, 0xaa000000);
            String key = WORD.getTranslatedKeyMessage().getString();
            g.text(mc.font, key.length() > 2 ? key.substring(0, 1) : key, bx + 1, y - 8, 0xffeac27c, true);
        }
    }
}
