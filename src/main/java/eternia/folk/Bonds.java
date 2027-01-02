package eternia.folk;

import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * What a player shares with each person they have met, and the one favour they are doing. Kept through death.
 * Points come from talking (once a day), presents (once a day) and favours, so friends are made over days.
 */
public final class Bonds {
    private Bonds() {}
    static final int CHAT = 2, GIFT_LOVED = 8, GIFT = 3, FAVOUR = 6, MOST = 100;
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, "eternia");
    /** "who": per person their points "n" and the days of the last "chat", "gift" and "favour"; "favour": the one being done; the rest are day marks. */
    static final Supplier<AttachmentType<CompoundTag>> DATA = ATTACHMENTS.register("bonds",
        () -> AttachmentType.builder(() -> new CompoundTag()).serialize(CompoundTag.CODEC.fieldOf("bonds")).copyOnDeath().build());
    static void register(IEventBus bus) { ATTACHMENTS.register(bus); }

    static long today(ServerPlayer p) { return p.level().getServer().overworld().getGameTime() / 24000; }
    static CompoundTag all(ServerPlayer p) { return p.getData(DATA); }
    /** Never kept by looking alone: a bond is saved once something is written with {@link #put}. */
    static CompoundTag with(ServerPlayer p, String key) { return all(p).getCompoundOrEmpty("who").getCompoundOrEmpty(key).copy(); }
    static void put(ServerPlayer p, String key, CompoundTag bond) {
        var d = all(p); var who = d.getCompoundOrEmpty("who");
        who.put(key, bond); d.put("who", who); p.setData(DATA, d);
    }
    static int points(ServerPlayer p, String key) { return all(p).getCompoundOrEmpty("who").getCompoundOrEmpty(key).getIntOr("n", 0); }
    static int level(int points) { int l = 0; while (l + 1 < Lines.LEVELS.size() && points >= Lines.LEVELS.get(l + 1).at()) l++; return l; }
    static int level(ServerPlayer p, String key) { return level(points(p, key)); }

    public static String title(int level) { return Lines.LEVELS.get(Math.clamp(level, 0, Lines.LEVELS.size() - 1)).title(); }
    /** The points this level starts at; the last one stands for every level above. */
    public static int needs(int level) { return Lines.LEVELS.get(Math.clamp(level, 0, Lines.LEVELS.size() - 1)).at(); }

    /** True once a Minecraft day for this person and thing. */
    static boolean first(ServerPlayer p, String key, String what) {
        var b = with(p, key); long day = today(p) + 1;
        if (b.getLongOr(what, 0) == day) return false;
        b.putLong(what, day); put(p, key, b);
        return true;
    }
    static boolean done(ServerPlayer p, String key, String what) { return with(p, key).getLongOr(what, 0) == today(p) + 1; }
    /** Adds points. Returns the level that was just reached, or -1. */
    static int add(ServerPlayer p, String key, int n) {
        var b = with(p, key); int was = b.getIntOr("n", 0), now = Math.clamp(was + n, 0, MOST);
        b.putInt("n", now); put(p, key, b);
        return level(now) > Math.max(level(was), b.getIntOr("told", 0)) ? level(now) : -1;
    }
    static void told(ServerPlayer p, String key, int level) { var b = with(p, key); b.putInt("told", level); put(p, key, b); }
    /** Friends pay 10% less and dear friends 20%, citizens another 5%. */
    static int price(ServerPlayer p, String key, int copper) { int l = level(p, key); return Math.max(1, Math.round(copper * (1 - (l >= 3 ? .2f : l == 2 || eternia.race.Knack.neighbour(p) ? .1f : 0) - (Persona.city(key).equals("veyr") && Civic.citizen(p) ? Civic.CITIZEN_PRICE : 0) - (eternia.look.Trait.has(p, eternia.look.Trait.THRIFTY) ? .05f : 0)))); }

    static CompoundTag favour(ServerPlayer p) { return all(p).getCompoundOrEmpty("favour").copy(); }
    static void favour(ServerPlayer p, CompoundTag f) { var d = all(p); if (f == null) d.remove("favour"); else d.put("favour", f); p.setData(DATA, d); }
    /** Guild points for favours: the first three a day. */
    static boolean counts(ServerPlayer p) {
        var d = all(p); long day = today(p) + 1; int n = d.getLongOr("guildDay", 0) == day ? d.getIntOr("guildCount", 0) : 0;
        if (n >= 3) return false;
        d.putLong("guildDay", day); d.putInt("guildCount", n + 1); p.setData(DATA, d);
        return true;
    }
}
