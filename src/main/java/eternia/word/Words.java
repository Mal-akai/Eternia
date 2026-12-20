package eternia.word;

import eternia.artisans.PlayerWord;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * The Word system (Noxys, 20 Dec 2026): every soul gets a random common verb at creation, unique within the world.
 * It stays hidden (latent) until the soul's maximum Tao reaches {@link #TRUE_SOUL}; then it is revealed and its
 * direct power can be used. At {@link #ENLIGHTENED} the power grows. Powers are paid in Tao.
 */
public final class Words {
    private Words() {}
    /** Maximum Tao needed to awaken each stage. PROVISIONAL BALANCE (souls start at 200). */
    public static final int TRUE_SOUL = 350, ENLIGHTENED = 1500;
    public static final String[] STAGES = {"Latent", "True Soul", "Enlightened"};

    private static final Map<UUID, long[]> COOLDOWN = new HashMap<>();

    public static void register() {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(WordPowers::reflect);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) -> {
            COOLDOWN.remove(e.getEntity().getUUID()); WordPowers.REFLECTING.remove(e.getEntity().getUUID());
        });
    }

    /** Called about once a second per player: awakens the Word when the soul has grown enough. */
    public static void check(ServerPlayer p) {
        int cap = PlayerWord.capacity(p), stage = PlayerWord.stage(p);
        int earned = cap >= ENLIGHTENED ? 2 : cap >= TRUE_SOUL ? 1 : 0;
        if (earned > stage && PlayerWord.raise(p, earned)) {
            String word = PlayerWord.key(p);
            var power = WordPowers.ALL.get(word);
            p.sendSystemMessage(Component.literal(earned == 1
                ? "Your Word awakens: " + word + ". " + (power == null ? "" : power.trueSoul())
                : "Your Word is enlightened: " + word + ". " + (power == null ? "" : power.enlightened())).withColor(0xffeac27c));
            p.sendSystemMessage(Component.literal("Speak it with your Word key; read it in the Codex under Soul.").withColor(0xff8a9aa6));
            p.level().playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1f, earned == 1 ? 1.2f : 0.8f);
        }
    }

    /** Speaks the Word: uses its direct power if awakened, affordable and recharged. */
    public static void speak(ServerPlayer p) {
        if (p.isSpectator() || !p.isAlive()) return;
        int stage = PlayerWord.stage(p);
        if (stage == 0) { p.sendOverlayMessage(Component.literal("Your Word has not awakened yet (" + PlayerWord.capacity(p) + " / " + TRUE_SOUL + " Tao)")); return; }
        var power = WordPowers.ALL.get(PlayerWord.key(p));
        if (power == null) { p.sendOverlayMessage(Component.literal("Your Word has no power yet")); return; }
        long now = p.level().getGameTime();
        long[] cd = COOLDOWN.get(p.getUUID());
        if (cd != null && cd[0] > now) return;
        boolean enlightened = stage >= 2;
        int cost = enlightened ? power.cost() * 3 / 2 : power.cost();
        var soul = eternia.life.Souls.of(p);
        if (!p.isCreative() && soul.current() < cost) { p.sendOverlayMessage(Component.literal("Not enough Tao (" + cost + " needed)")); return; }
        if (!power.cast().apply(p, enlightened)) { p.sendOverlayMessage(Component.literal("Nothing answers your Word")); return; }
        if (!p.isCreative()) soul.drain(cost);
        COOLDOWN.put(p.getUUID(), new long[]{now + power.cooldownTicks(), power.cooldownTicks()});
    }

    /** For the client: word ("" while latent), stage, recharge left and total (ticks). */
    public static String revealed(ServerPlayer p) { return PlayerWord.stage(p) > 0 ? PlayerWord.key(p) : ""; }
    public static int[] cooldown(ServerPlayer p) {
        long[] cd = COOLDOWN.get(p.getUUID());
        if (cd == null) return new int[]{0, 0};
        return new int[]{(int) Math.max(0, cd[0] - p.level().getGameTime()), (int) cd[1]};
    }
}
