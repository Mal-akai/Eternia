package eternia.fun;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/** Monsters beaten in quick succession are cheered, louder each time. The fifth pays a Lucky Token now and then. */
final class Streak {
    private Streak() {}
    /** Ticks to find the next monster, and between two paid streaks. */
    static final int WINDOW = 160, PAY_EVERY = 20 * 60 * 5;
    private record Run(int until, int count) {}
    private static final Map<ServerPlayer, Run> RUNS = new WeakHashMap<>();

    static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (LivingDeathEvent e) -> {
            if (e.getSource().getEntity() instanceof ServerPlayer p && e.getEntity() instanceof Enemy && e.getEntity() instanceof Mob m
                && m.getSpawnType() != EntitySpawnReason.SPAWNER && m.getSpawnType() != EntitySpawnReason.TRIAL_SPAWNER) beaten(p, p.level().getGameTime());
        });
    }

    static String title(int n) { return switch (n) { case 2 -> "DOUBLE!"; case 3 -> "TRIPLE!"; case 4 -> "RAMPAGE!"; case 5 -> "UNSTOPPABLE!"; case 7 -> "MONSTER MASHER!"; case 10 -> "ETERNAL!!!"; default -> n > 10 && n % 5 == 0 ? "x" + n + "!!!" : ""; }; }

    /** Returns how many in a row this makes. */
    static int beaten(ServerPlayer p, long now) {
        var old = RUNS.get(p);
        int n = old == null || old.until < (int) now ? 1 : old.count + 1;
        RUNS.put(p, new Run((int) now + WINDOW, n));
        var d = Fun.data(p);
        var l = (ServerLevel) p.level();
        if (!d.getBooleanOr("won", false)) {
            d.putBoolean("won", true);
            Fun.give(p, new ItemStack(Fun.TOKEN.get()));
            Fun.confetti(l, p.position().add(0, 1.5, 0), 80);
            Fun.cheer(p, "FIRST WIN!", "You beat a monster! {+1 Lucky Token}", 0x88c65a);
            return n;
        }
        String title = title(n);
        if (title.isEmpty()) return n;
        String line = "";
        if (n >= 3) { p.addEffect(new MobEffectInstance(MobEffects.SPEED, 100, n >= 5 ? 1 : 0, false, false, true)); p.heal(2); line = "**Speed** and {+1 heart}"; }
        if (n >= 5 && now >= d.getLongOr("streak_paid", 0L)) {
            d.putLong("streak_paid", now + PAY_EVERY);
            Fun.give(p, new ItemStack(Fun.TOKEN.get()));
            line = "{+1 Lucky Token!}";
        }
        Fun.sound(l, p.position(), SoundEvents.NOTE_BLOCK_PLING.value(), 1f, (float) Math.pow(2, (Math.min(n, 12) - 6) / 12.0));
        if (n >= 4) Fun.confetti(l, p.position().add(0, 2, 0), 30 + 6 * Math.min(n, 15));
        Fun.cheer(p, title, line, n >= 10 ? 0xb684de : n >= 5 ? 0xec6e57 : n >= 3 ? 0xffb347 : 0xffdd63);
        return n;
    }
}
