package eternia.vfx;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;

/** The "Eternia Visuals" page: Options, beside Done, or the Config button in the list of mods. */
public final class VisualScreen extends OptionsSubScreen {
    private static final String KEY = "options.eternia.visuals";

    public VisualScreen(Screen last) { super(last, Minecraft.getInstance().options, Component.translatable(KEY)); }

    static void register(ModContainer mod) {
        mod.registerExtensionPoint(IConfigScreenFactory.class, (container, last) -> new VisualScreen(last));
        NeoForge.EVENT_BUS.addListener(VisualScreen::addButton);
    }

    /** Done gives up half its width, and our button stands in the other half, also after the window changes size. */
    private static void addButton(ScreenEvent.Init.Post e) {
        if (!(e.getScreen() instanceof OptionsScreen options)) return;
        for (var w : e.getListenersList()) if (w instanceof Button done && done.getMessage().equals(CommonComponents.GUI_DONE)) {
            done.setWidth(98);
            var ours = Button.builder(Component.translatable(KEY + ".button"), b -> Minecraft.getInstance().gui.setScreen(new VisualScreen(options)))
                .size(98, 20).tooltip(Tooltip.create(Component.translatable(KEY + ".tip"))).build();
            Runnable place = () -> { done.setX(options.width / 2 - 100); ours.setPosition(options.width / 2 + 2, done.getY()); };
            place.run(); e.addListener(ours);
            NeoForge.EVENT_BUS.addListener(new java.util.function.Consumer<ScreenEvent.Render.Pre>() {
                @Override public void accept(ScreenEvent.Render.Pre r) {
                    if (r.getScreen() == options) place.run();
                    else if (Minecraft.getInstance().gui.screen() == null) NeoForge.EVENT_BUS.unregister(this);
                }
            });
            return;
        }
    }

    @Override protected void addOptions() {
        list.addBig(new OptionInstance<>(KEY + ".quality", OptionInstance.cachedConstantTooltip(Component.translatable(KEY + ".quality.tip")),
            (caption, q) -> Component.translatable(KEY + ".quality." + q.name().toLowerCase(java.util.Locale.ROOT)),
            new OptionInstance.Enum<>(List.of(VisualSettings.Quality.values()), com.mojang.serialization.Codec.STRING.xmap(VisualSettings.Quality::valueOf, Enum::name)),
            VisualSettings.QUALITY.get(), q -> set(VisualSettings.QUALITY, q)));
        list.addSmall(percent("brightness", VisualSettings.BRIGHTNESS, 25, 150), percent("color", VisualSettings.COLOR, 0, 150));
        list.addSmall(percent("flash", VisualSettings.FLASH, 0, 100), percent("shake", VisualSettings.SHAKE, 0, 100));
        list.addSmall(new OptionInstance<>(KEY + ".distance", tip("distance"), (caption, v) -> Component.translatable(KEY + ".distance.value", v * 16),
            new OptionInstance.IntRange(2, 16, false), VisualSettings.DISTANCE.get() / 16, v -> set(VisualSettings.DISTANCE, v * 16)),
            OptionInstance.createBoolean(KEY + ".auto", tip("auto"), VisualSettings.AUTO.get(), v -> set(VisualSettings.AUTO, v)));
        list.addBig(new OptionInstance<>(KEY + ".messages", tip("messages"), (caption, v) -> Component.translatable(KEY + ".messages." + v.name().toLowerCase(java.util.Locale.ROOT)),
            new OptionInstance.Enum<>(List.of(VisualSettings.Size.values()), com.mojang.serialization.Codec.STRING.xmap(VisualSettings.Size::valueOf, Enum::name)),
            VisualSettings.MESSAGES.get(), v -> set(VisualSettings.MESSAGES, v)));
    }

    /** Two buttons for people who do not want to read any of the above. */
    @Override protected void addFooter() {
        var row = layout.addToFooter(LinearLayout.horizontal().spacing(6));
        row.addChild(Button.builder(Component.translatable(KEY + ".slow"), b -> preset(true)).width(100).tooltip(Tooltip.create(Component.translatable(KEY + ".slow.tip"))).build());
        row.addChild(Button.builder(Component.translatable(KEY + ".reset"), b -> preset(false)).width(100).build());
        row.addChild(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).width(100).build());
    }

    private void preset(boolean slow) {
        list.applyUnsavedChanges();
        for (var v : List.of(VisualSettings.BRIGHTNESS, VisualSettings.COLOR, VisualSettings.FLASH, VisualSettings.SHAKE, VisualSettings.DISTANCE)) v.set(v.getDefault());
        VisualSettings.AUTO.set(true);
        VisualSettings.QUALITY.set(slow ? VisualSettings.Quality.LOW : VisualSettings.Quality.HIGH);
        if (slow) VisualSettings.DISTANCE.set(48); else VisualSettings.MESSAGES.set(VisualSettings.Size.SMALL);
        VisualSettings.SPEC.save();
        minecraft.gui.setScreen(new VisualScreen(lastScreen));
    }

    private static <T> OptionInstance.TooltipSupplier<T> tip(String name) { return OptionInstance.cachedConstantTooltip(Component.translatable(KEY + "." + name + ".tip")); }
    private static <T> void set(ModConfigSpec.ConfigValue<T> value, T to) { value.set(to); VisualSettings.SPEC.save(); }
    /** In steps of 5. */
    private static OptionInstance<Integer> percent(String name, ModConfigSpec.IntValue value, int from, int to) {
        return new OptionInstance<>(KEY + "." + name, tip(name), (caption, v) -> v == 0 ? Component.translatable("options.generic_value", caption, CommonComponents.OPTION_OFF) : Component.translatable("options.percent_value", caption, v * 5),
            new OptionInstance.IntRange(from / 5, to / 5, false), value.get() / 5, v -> set(value, v * 5));
    }
}
