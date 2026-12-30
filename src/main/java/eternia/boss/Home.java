package eternia.boss;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** What a house hunter can live in. The names are the bones and poses of the models (tools/generate_bosses.py). */
enum Home {
    NONE("none", "Homeless", 0xf0b3ad), COTTAGE("cottage", "Cottage", 0xffa032), BELL("bell", "Bell", 0xefc673), TEAPOT("teapot", "Teapot", 0x86aaee);
    final String id, title; final int rgb;
    Home(String id, String title, int rgb) { this.id = id; this.title = title; this.rgb = rgb; }
    static Home of(int i) { return i < 0 || i >= values().length ? NONE : values()[i]; }

    /** Whether a boss may hit this one. */
    static boolean fair(LivingEntity t) { return t != null && t.isAlive() && !(t instanceof Vacancy) && !(t instanceof Player p && (p.isCreative() || p.isSpectator())); }
}
