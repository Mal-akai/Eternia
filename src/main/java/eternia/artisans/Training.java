package eternia.artisans;

import eternia.text.Voice;
import eternia.text.Emphasis;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * How players earn points (GOD/Noxys, 27 Dec 2026: "how do players actually gain more physical and magika points").
 * What you use is what grows: fighting, mining and Stamina skills train the body into Physical Points, while Mana
 * skills, spells and runes train the Monarch into Magika Points (its workers). A struggle against a strong foe doubles
 * both. Fifty points are one rank.
 *
 * PROVISIONAL BALANCE: every number is a first playtest value.
 */
final class Training {
    private Training() {}
    /** Each kind of training counts once in this many ticks, so quick hits or cheap spells gain nothing extra. */
    static final int PAUSE = 100;
    /** A foe with this much maximum health is strong, and its fight counts this long after the last blow. */
    static final int STRONG = 100, STRUGGLE = 200;
    static final int STRONG_BONUS = 2;

    enum Kind {
        BODY("nextWorkout", "taughtBody", "Body", 0xff9fe3a8), MAGIKA("nextChannel", "taughtMagika", "Magika", 0xff8ab8ff);
        final String next, taught, title;
        final int color;
        Kind(String next, String taught, String title, int color) { this.next = next; this.taught = taught; this.title = title; this.color = color; }
        int gain(CompoundTag d) { return this == BODY ? Cultivation.workoutGain(d) : Cultivation.channelGain(d); }
        int cost() { return this == BODY ? Cultivation.RANK_COST : Cultivation.CIRCUIT_COST; }
        int free(CompoundTag d) { return this == BODY ? Cultivation.naturalFree(d) : Cultivation.workers(d); }
        void add(CompoundTag d, int n) {
            if (this == BODY) d.putInt("naturalPP", Math.min(Cultivation.POINT_CAP, Cultivation.natural(d) + n));
            else d.putInt("workers", Math.min(Cultivation.POINT_CAP, Cultivation.workers(d) + n));
        }
    }

    static boolean struggling(CompoundTag d, long now) { return now < d.getLongOr("struggleUntil", 0L); }

    /** Pure rule: adds what one exercise is worth now and returns it, or 0 if it is too soon or the soul cannot hold it. */
    static int practise(CompoundTag d, Kind kind, long now) {
        if (now < d.getLongOr(kind.next, 0L) || kind == Kind.MAGIKA && !Cultivation.monarch(d)) return 0;
        int gain = kind.gain(d) * (struggling(d, now) ? STRONG_BONUS : 1) * eternia.admin.Party.points();
        if (Tao.ascended(d)) Tao.exercise(d, gain * eternia.power.Scaling.POINT_ENERGY);   // no more points: the same training feeds the soul
        else kind.add(d, gain);
        d.putLong(kind.next, now + PAUSE);
        return gain;
    }

    /** One exercise by this player. Whatever it cost has been paid already. */
    static void exercise(ServerPlayer p, Kind kind) {
        if (!Energy.survival(p)) return;
        var d = Meditation.journal(p);
        int before = kind.free(d), gained = practise(d, kind, Meditation.clock(p));
        if (gained > 0 && Tao.ascended(d)) {
            if (!d.getBooleanOr("taughtSoul", false)) {
                d.putBoolean("taughtSoul", true);
                Voice.SOUL.say("Something in you got wider", "**Fighting, mining and casting** now make your soul {+hold more Tao}. More Tao makes {+everything about you} stronger.").to(p);
            }
        } else if (gained > 0) tell(p, d, kind, before, gained);
        else if (kind == Kind.MAGIKA && !Cultivation.monarch(d) && PlayerPoints.systemus(p) && !d.getBooleanOr(kind.taught, false)) {
            d.putBoolean(kind.taught, true);
            Voice.SOUL.say("The spell leaves no mark on you", "Your soul has {-no Monarch}, so casting earns {-no Magika Points}. Your body still trains.").to(p);
        }
        Meditation.get(p).setDirty();
        Energy.sync(p);
    }

    /** See {@link PlayerPoints#award}. */
    static String award(ServerPlayer p, int each) {
        if (!Energy.survival(p) || each <= 0) return "";
        var d = Meditation.journal(p); int n = each * eternia.admin.Party.points(); String got;
        if (Tao.ascended(d)) {
            Tao.exercise(d, 2 * n * eternia.power.Scaling.POINT_ENERGY); got = "{+" + n + " maximum Tao}";   // 20 energy each
        } else {
            boolean magika = Cultivation.monarch(d); int body = magika ? n : n + n / 2, before = Kind.BODY.free(d), circuits = Kind.MAGIKA.free(d);
            Kind.BODY.add(d, body); if (magika) Kind.MAGIKA.add(d, n);
            tell(p, d, Kind.BODY, before, body); if (magika) tell(p, d, Kind.MAGIKA, circuits, n);
            got = "{+" + body + " Physical Points}" + (magika ? ", {+" + n + " Magika Points}" : "");
        }
        Meditation.get(p).setDirty(); Energy.sync(p); return got;
    }

    private static void tell(ServerPlayer p, CompoundTag d, Kind kind, int before, int gained) {
        if (!PlayerPoints.systemus(p)) return;
        if (!d.getBooleanOr(kind.taught, false)) {
            d.putBoolean(kind.taught, true);
            Voice.SYSTEMUS.say(kind == Kind.BODY ? "Your body remembers" : "Your circuits remember", kind == Kind.BODY
                ? "{++" + gained + " Physical Points} from **fighting, mining and Stamina skills**. **50 points = 1 rank.** Press <key.eternia.character> and open **Character**."
                : "{++" + gained + " Magika Points} from **Mana skills and spells**. **50 points = 1 circuit rank.** Press <key.eternia.character> and open **Character > Circuits**.").to(p);
        }
        int cost = kind.cost(), now = before + gained;
        if (now / cost > before / cost) {
            p.sendOverlayMessage(Emphasis.CHAT.of("{+" + kind.title + " rank ready!} Spend it: ").append(Component.keybind("key.eternia.character")));
            p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.2f);
            eternia.fun.Fun.cheer(p, "LEVEL UP!", "{+" + kind.title + " rank ready!}", 0x88c65a);
            eternia.fun.Fun.confetti(p.level(), p.position().add(0, 1.8, 0), 60);
        } else if (now % cost >= cost / 2 && before % cost < cost / 2 && !eternia.combat.Clash.fighting(p)) {   // the words of a fight stand in the same place
            p.sendOverlayMessage(Component.literal(kind.title + " training " + now % cost + " / " + cost).withColor(kind.color));
        }
    }

    /** Trading blows with something strong, whichever side struck. Your own creatures never count. */
    static void struggle(LivingDamageEvent.Post e) {
        if (e.getInflictedDamage() <= 0) return;
        if (e.getSource().getEntity() instanceof ServerPlayer p) struggle(p, e.getEntity());
        if (e.getEntity() instanceof ServerPlayer p) struggle(p, e.getSource().getEntity());
    }
    private static void struggle(ServerPlayer p, Entity foe) {
        if (!(foe instanceof Mob m) || m.getMaxHealth() < STRONG || m instanceof OwnableEntity o && o.getOwner() == p) return;
        Meditation.journal(p).putLong("struggleUntil", Meditation.clock(p) + STRUGGLE);
        Meditation.get(p).setDirty();
    }

    /** Launch test, on a copy of the player's journal so nothing they own changes. */
    static String test(ServerPlayer p) {
        var was = Meditation.journal(p).copy();
        var mode = p.gameMode.getGameModeForPlayer();
        var failed = new java.util.ArrayList<String>();
        try {
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            var d = Meditation.journal(p);
            d.putBoolean("monarch", true); d.putInt("aptitude", 1); d.putString(eternia.race.Birth.AS, "human");
            d.remove("struggleUntil"); d.remove("nextWorkout"); d.remove("nextChannel");
            PlayerPoints.fill(p);
            int workers = Cultivation.workers(d), body = Cultivation.natural(d), mana = Cultivation.manaMax(d);
            PlayerPoints.payMana(p, 5);
            if (Cultivation.workers(d) != workers + 2) failed.add("a Mana skill trains Magika");
            if (Cultivation.manaMax(d) <= mana) failed.add("Magika Points raise maximum Mana");
            PlayerPoints.payMana(p, 5);
            if (Cultivation.workers(d) != workers + 2) failed.add("only once in five seconds");
            PlayerPoints.payStamina(p, 5);
            if (Cultivation.natural(d) != body + 2) failed.add("a Stamina skill trains the body");
            var golem = net.minecraft.world.entity.EntityTypes.IRON_GOLEM.create(p.level(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            struggle(p, golem);
            d.remove("nextChannel");
            PlayerPoints.payMana(p, 5);
            if (Cultivation.workers(d) != workers + 6) failed.add("a strong foe doubles it");
            // After ascending, the same training feeds the soul: 20 energy make 1 maximum Tao.
            d.putBoolean("ascended", true); d.remove("nextChannel"); d.remove("struggleUntil"); d.remove("assimilation");
            PlayerPoints.payMana(p, 5);
            if (Cultivation.workers(d) != workers + 6 || d.getIntOr("assimilation", 0) != 2 * eternia.power.Scaling.POINT_ENERGY) failed.add("a Mana skill feeds a free soul");
            d.remove("ascended"); d.remove("assimilation");
            // Ranks a player is born with are free: the first one they earn costs 50 points like every other.
            var old = new CompoundTag();
            old.putInt("cultivationVersion", 1); old.putString("background", "warrior");
            old.putInt("body", 0x11); old.putInt("naturalBody", 0x11); old.putInt("naturalPP", 49);
            if (Cultivation.freeRanks(old) != 0) failed.add("49 points are no rank yet");
            old.putInt("naturalPP", 50);
            if (Cultivation.freeRanks(old) != 1) failed.add("the first earned rank costs 50 points");
            if (!Cultivation.invest(old, 0x12, 0, 0) || Cultivation.freeRanks(old) != 0) failed.add("a bought rank costs 50 points");
            old.putInt("naturalPP", 100);
            if (Cultivation.freeRanks(old) != 1) failed.add("the second earned rank costs 50 points");
            int free = Cultivation.naturalFree(d);
            PlayerPoints.grantRank(p, 0);
            if (Cultivation.naturalFree(d) != free) failed.add("a granted rank costs nothing");
            p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            d.remove("nextChannel");
            PlayerPoints.payMana(p, 5);
            if (Cultivation.workers(d) != workers + 6) failed.add("creative never trains");
        } finally {
            p.setGameMode(mode);
            Meditation.replaceJournal(p, was);
            Energy.sync(p);
        }
        return "earning points " + (failed.isEmpty() ? "OK" : "FAILED: " + failed);
    }
}
