package com.eternia.glory.shop;

import net.minecraft.client.Minecraft;

/** Client-side entry for shop messages (kept separate so the server never loads screen classes). */
final class ShopClient {
    private ShopClient() {}

    static void open(ShopOpen o) {
        var mc = Minecraft.getInstance();
        if (mc.gui.screen() instanceof ShopScreen shop) shop.update(o);
        else if (o.open()) mc.gui.setScreen(new ShopScreen(o));
    }

    static void play(ShopPlay p) {
        if (Minecraft.getInstance().gui.screen() instanceof ShopScreen shop) shop.den.play(p);
    }

    static void spin(ShopSpin s) {
        if (Minecraft.getInstance().gui.screen() instanceof ShopScreen shop) shop.wheel.spin(s);
    }
}
