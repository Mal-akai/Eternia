package com.eternia.glory.shop;

import net.minecraft.client.Minecraft;

/** Launch test only: turns the shop's pages and starts a real spin for the screenshots. */
public final class ShopShots {
    private ShopShots() {}

    public static void page(Minecraft mc, int section) {
        if (!(mc.gui.screen() instanceof ShopScreen shop)) return;
        shop.show(section);
        if (section == 2) shop.wheel.demo(shop);
    }

    public static void den(Minecraft mc, int game) { if (mc.gui.screen() instanceof ShopScreen shop) { shop.show(4); shop.den.demo(shop, game); } }

    public static void spin(Minecraft mc) { if (mc.gui.screen() instanceof ShopScreen shop) shop.wheel.start(shop); }
}
