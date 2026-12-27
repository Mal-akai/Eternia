package eternia.compat;

/** Other mods Eternia adapts to. Detection only: Eternia contains no part of them. */
public final class Compat {
    private Compat() {}
    private static Boolean dreams;

    /** Dreams Menu by MrDmCreeepeR: animated main menu and join/leave cutscenes. */
    public static boolean dreamsMenu() {
        if (dreams == null) dreams = present("dreamsmenu", "dreamsmenu/DreamsMenu.class");
        return dreams;
    }

    private static Boolean betterCombat;

    public static boolean betterCombat() {
        if (betterCombat == null) betterCombat = present("bettercombat", "net/bettercombat/BetterCombat.class");
        return betterCombat;
    }

    private static boolean present(String modId, String classFile) {
        try {
            // Looked up by name so this compiles whatever FML's loading API looks like in a given version.
            Object loader = Class.forName("net.neoforged.fml.loading.FMLLoader").getMethod("getCurrent").invoke(null);
            Object list = loader.getClass().getMethod("getLoadingModList").invoke(loader);
            if (list != null && list.getClass().getMethod("getModFileById", String.class).invoke(list, modId) != null) return true;
        } catch (Throwable ignored) { }
        try { return Compat.class.getClassLoader().getResource(classFile) != null; } catch (Throwable ignored) { return false; }
    }
}
