package eternia.admin;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;

/** Helps {@link eternia.admin.mixin.LandUpdateMixin}. */
public final class LandUpdates {
    private LandUpdates() {}
    private static boolean told;

    public static <T> Iterator<T> copy(Collection<T> all) { return new ArrayList<>(all).iterator(); }

    /** Called when land is waited for while the game is letting go of other land. Without the mixin the server would crash here. */
    public static void nested() {
        if (told) return;
        told = true;
        LogUtils.getLogger().warn("Eternia: something waits for land while other land is let go. That would have crashed the server. Please send this to Claude:", new Throwable("who asked"));
    }
}
