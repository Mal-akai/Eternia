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
    /** Maximum Tao needed to awaken each stage. PROVISIONAL BALANCE (souls start at 200). Canon #43: these are NOT True Soul or ascension; True Soul is late game. */
    public static final int TRUE_SOUL = 350, ENLIGHTENED = 1500;
    public static final String[] STAGES = {"Hidden", "Awakened", "Attuned"};
    /** Maximum Tao (after the Systemus seal lifts) at which the holder learns their Word (Noxys, 20 Dec 2026). */
    public static final int REVEAL = 100;

    /** True once the soul tree's crown (Open the Nth) is learned: only then does the Word answer. */
    public static boolean nthOpen(ServerPlayer p) { return eternia.progress.TreeData.perk(eternia.artisans.PlayerPoints.soulNodes(p), "open_nth") > 0; }
    /** True once the holder knows what their Word is. */
    public static boolean known(ServerPlayer p) { return !eternia.artisans.PlayerPoints.sealed(p) && eternia.artisans.PlayerPoints.soulPeak(p) >= REVEAL; }
    /** Usable stage: 0 until the Nth opens, then 1 (Awakened), and 2 (Attuned) once the soul holds ENLIGHTENED Tao. */
    public static int stage(ServerPlayer p) { return !nthOpen(p) ? 0 : PlayerWord.capacity(p) >= ENLIGHTENED ? 2 : 1; }

    /** Per player: recharge end and length for each of the Word's abilities, by index. */
    private static final Map<UUID, Map<Integer, long[]>> COOLDOWN = new HashMap<>();
    /** Per player: which of the Word's abilities the Word key uses. */
    private static final Map<UUID, Integer> SELECTED = new HashMap<>();

    public static void register() {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(WordPowers::damage);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) -> {
            COOLDOWN.remove(e.getEntity().getUUID()); SELECTED.remove(e.getEntity().getUUID()); WordPowers.REFLECTING.remove(e.getEntity().getUUID()); WordPowers.LAST_DEALT.remove(e.getEntity().getUUID());
        });
    }

    /** Called about once a second per player: awakens the Word when the soul has grown enough. */
    public static void check(ServerPlayer p) {
        if (known(p) && PlayerWord.markKnown(p)) {
            p.sendSystemMessage(Component.literal("Your soul has grown enough to know itself. Your Word is " + PlayerWord.key(p) + ": "
                + PlayerWord.meaning(PlayerWord.key(p))).withColor(0xffeac27c));
            p.sendSystemMessage(Component.literal("It does not answer you yet. Finish the soul tree to open the Nth.").withColor(0xff8a9aa6));
            p.level().playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1f, 1.4f);
        }
        int earned = stage(p), stored = PlayerWord.stage(p);
        if (earned > stored && PlayerWord.raise(p, earned)) {
            String word = PlayerWord.key(p);
            var power = WordPowers.ALL.get(word);
            String gained = power == null ? "" : String.join(", ", power.expressions().stream().filter(x -> x.stage() == earned).map(WordPower.Expression::name).toList());
            p.sendSystemMessage(Component.literal((earned == 1 ? "Your Word awakens: " : "Your Word is attuned: ") + word
                + (gained.isEmpty() ? "" : ". New: " + gained) + (earned == 2 ? ". All its powers grow stronger." : "")).withColor(0xffeac27c));
            p.sendSystemMessage(Component.literal("Speak it with your Word key, switch ability with Next Word ability; read it all in the Codex under Soul.").withColor(0xff8a9aa6));
            p.level().playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1f, earned == 1 ? 1.2f : 0.8f);
        }
    }

    /** The ability the Word key uses now (null if none). */
    public static WordPower.Expression selected(ServerPlayer p) {
        var power = WordPowers.ALL.get(PlayerWord.key(p));
        if (power == null) return null;
        var list = power.usable(stage(p));
        if (list.isEmpty()) return null;
        int i = Math.floorMod(SELECTED.getOrDefault(p.getUUID(), 0), list.size());
        return list.get(i);
    }

    static int index(ServerPlayer p, WordPower.Expression x) { return WordPowers.ALL.get(PlayerWord.key(p)).expressions().indexOf(x); }

    /** Switches the Word key to the next unlocked ability. */
    public static void next(ServerPlayer p) {
        if (stage(p) == 0) return;
        var power = WordPowers.ALL.get(PlayerWord.key(p));
        if (power == null) return;
        int n = power.usable(stage(p)).size();
        if (n == 0) return;
        SELECTED.put(p.getUUID(), Math.floorMod(SELECTED.getOrDefault(p.getUUID(), 0) + 1, n));
        var x = selected(p);
        p.sendOverlayMessage(Component.literal(PlayerWord.key(p) + ": " + x.name()).withColor(0xffeac27c));
    }

    /** Speaks the Word: uses the selected ability if awakened, affordable and recharged. */
    public static void speak(ServerPlayer p) {
        if (p.isSpectator() || !p.isAlive()) return;
        int stage = stage(p);
        if (stage == 0) {
            p.sendOverlayMessage(Component.literal(known(p) ? "Your Word does not answer yet: finish the soul tree to open the Nth" : "You do not know your Word yet"));
            return;
        }
        var x = selected(p);
        if (x == null) { p.sendOverlayMessage(Component.literal("Your Word has no power yet")); return; }
        int idx = index(p, x);
        long now = p.level().getGameTime();
        var mine = COOLDOWN.computeIfAbsent(p.getUUID(), k -> new HashMap<>());
        long[] cd = mine.get(idx);
        if (cd != null && cd[0] > now) return;
        boolean enlightened = stage >= 2;
        int cost = cost(x, stage);
        var soul = eternia.life.Souls.of(p);
        if (!p.isCreative() && soul.current() < cost) { p.sendOverlayMessage(Component.literal("Not enough Tao (" + cost + " needed)")); return; }
        eternia.vfx.PowerVisuals.consume(p);
        eternia.vfx.CastPose.play(p, eternia.power.Vfx.aimed(p, 24) != null ? eternia.vfx.CastPose.THRUST : eternia.vfx.CastPose.RAISE);
        boolean answered;
        eternia.progress.Might.word(p);
        try { answered = x.cast().apply(p, enlightened); } finally { eternia.progress.Might.end(); }
        if (!answered && eternia.power.Vfx.aimed(p, 24) != null) { p.sendOverlayMessage(Component.literal("Nothing answers your Word")); return; }
        if (!p.isCreative()) soul.drain(cost);
        mine.put(idx, new long[]{now + x.cooldownTicks(), x.cooldownTicks()});
        if (eternia.vfx.PowerVisuals.consume(p)) return;
        String word = PlayerWord.key(p);
        var theme = eternia.word.SpecPowers.PHYSICAL.contains(word) ? eternia.power.Vfx.Theme.PHYSICAL : eternia.power.Vfx.theme(word + " " + x.name(), PlayerWord.affinity(word));
        double power = enlightened ? 2.4 : 1.8; // a Word is the pinnacle: its effects are the biggest
        if (eternia.power.Vfx.aimed(p, 24) != null) eternia.power.Vfx.cast(p, theme, power); else eternia.power.Vfx.self(p, theme, power);
    }

    /** Tao cost at a stage: first-stage abilities cost half again once Enlightened (they are stronger). */
    public static int cost(WordPower.Expression x, int stage) { return stage >= 2 && x.stage() < 2 ? x.cost() * 3 / 2 : x.cost(); }

    /** For the client: word ("" while latent), stage, recharge left and total (ticks) of the selected ability. */
    public static String revealed(ServerPlayer p) { return known(p) ? PlayerWord.key(p) : ""; }
    public static int[] cooldown(ServerPlayer p) {
        var x = selected(p);
        var mine = COOLDOWN.get(p.getUUID());
        if (x == null || mine == null) return new int[]{0, 0};
        long[] cd = mine.get(index(p, x));
        if (cd == null) return new int[]{0, 0};
        return new int[]{(int) Math.max(0, cd[0] - p.level().getGameTime()), (int) cd[1]};
    }
    /** Index (in the Word's full list) of the selected ability, or -1. */
    public static int selectedIndex(ServerPlayer p) { var x = selected(p); return x == null ? -1 : index(p, x); }
}
