package eternia.statue;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.component.ResolvableProfile;

/** Who a statue shows, what they hold, and what their name plate tells. The same for a statue in a city, on a player's land and in a bag. */
public final class Hero {
    /** What a hero holds, after what they did. */
    public enum Pose { SWORD, STAFF, BOOK, BANNER, SHIELD, LANTERN, SAPLING;
        static Pose of(String s) { for (var p : values()) if (p.name().equalsIgnoreCase(s)) return p; return null; } }
    /** What a city carves its heroes from. */
    public enum Material implements StringRepresentable { MARBLE, BRONZE, SANDSTONE, IRON, OAK, SLATE, STONE;
        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); } }
    /** Parts of a body that no skin shows. */
    public static final int EARS = 1, WINGS = 2, HORNS = 4;
    static final int FLOWERS = 4, MORE = 5;

    public UUID id; public String name = "", brief = ""; public ResolvableProfile profile; public Pose pose = Pose.SWORD;
    public int body, rank; public long day;
    /** A whole sentence, and what the same hero did later. */
    String text = ""; final List<String> more = new ArrayList<>();
    /** Names of the flowers at their feet, the newest last. */
    public final List<String> flowers = new ArrayList<>();

    Hero() {}
    Hero(ServerPlayer online, UUID id, String name, Pose pose, int rank, String text, String brief, long day) {
        this.id = id; this.name = name; this.pose = pose; this.rank = rank; this.text = text; this.brief = brief; this.day = day;
        look(online);
    }
    /** Their skin and body as they are now, if they are here. */
    void look(ServerPlayer p) {
        if (p == null) { if (profile == null) profile = ResolvableProfile.createUnresolved(id); return; }
        profile = ResolvableProfile.createResolved(p.getGameProfile());
        String race = p.getData(eternia.race.RaceLook.TYPE); int style = p.getData(eternia.race.RaceLook.STYLE);
        body = (race.equals("elf") || race.equals("vampire") ? EARS : 0) | ((style & eternia.race.Coat.DEMON) != 0 && (style & 12) != 0 ? HORNS : 0) | (p.getData(eternia.race.DragonLook.TYPE).stage() >= eternia.race.DragonLook.FULL ? WINGS : 0);
    }
    /** Another great deed of the same hero: the greatest decides the pose, the others stand below it. False if the plate tells it already. */
    boolean also(Pose pose, int rank, String text, String brief, long day) {
        if (this.text.equals(text) || more.contains(text)) return false;
        if (rank > this.rank) { more.addFirst(this.text); this.pose = pose; this.rank = rank; this.text = text; this.brief = brief; this.day = day; } else more.addFirst(text);
        while (more.size() > MORE) more.removeLast();
        return true;
    }
    void flower(String item) { flowers.add(item); while (flowers.size() > FLOWERS) flowers.removeFirst(); }
    /** The plate, short enough for one message. */
    String story() { String s = text + " That was on day **" + day + "**."; for (var x : more) { String y = s + (s.contains("\n") ? " " : "\n**Also:** ") + x.replaceAll("[*{}]|(?<=\\{)[-+]", ""); if (y.length() > 380) break; s = y; } return s; }

    CompoundTag save() {
        var t = new CompoundTag(); t.putString("id", id == null ? "" : id.toString()); t.putString("name", name); t.putString("text", text); t.putString("brief", brief); t.putString("pose", pose.name()); t.putInt("body", body); t.putInt("rank", rank); t.putLong("day", day);
        var a = new ListTag(); more.forEach(s -> a.add(StringTag.valueOf(s))); t.put("more", a); var b = new ListTag(); flowers.forEach(s -> b.add(StringTag.valueOf(s))); t.put("flowers", b);
        if (profile != null) ResolvableProfile.CODEC.encodeStart(NbtOps.INSTANCE, profile).result().ifPresent(x -> t.put("profile", x));
        return t;
    }
    static Hero load(CompoundTag t) {
        var h = new Hero(); String id = t.getStringOr("id", ""); try { h.id = id.isEmpty() ? null : UUID.fromString(id); } catch (IllegalArgumentException e) { h.id = null; }
        h.name = t.getStringOr("name", ""); h.text = t.getStringOr("text", ""); h.brief = t.getStringOr("brief", ""); h.pose = java.util.Objects.requireNonNullElse(Pose.of(t.getStringOr("pose", "")), Pose.SWORD); h.body = t.getIntOr("body", 0); h.rank = t.getIntOr("rank", 0); h.day = t.getLongOr("day", 0);
        for (var x : t.getListOrEmpty("more")) x.asString().ifPresent(h.more::add); for (var x : t.getListOrEmpty("flowers")) x.asString().ifPresent(h.flowers::add);
        var p = t.get("profile"); if (p != null) h.profile = ResolvableProfile.CODEC.parse(NbtOps.INSTANCE, p).result().orElse(null);
        if (h.profile == null && h.id != null) h.profile = ResolvableProfile.createUnresolved(h.id);
        return h;
    }
}
