package eternia.settle;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** All settlements of a world. They stand in the overworld. */
final class Settlements extends SavedData {
    private static final SavedDataType<Settlements> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath("eternia", "settlements"), Settlements::new, CompoundTag.CODEC.xmap(Settlements::load, Settlements::save), null);
    final List<Settlement> all = new ArrayList<>();
    int next = 1;

    static Settlements of(ServerLevel l) { return l.getServer().overworld().getDataStorage().computeIfAbsent(TYPE); }
    private static Settlements load(CompoundTag t) {
        var out = new Settlements(); out.next = t.getIntOr("next", 1);
        for (var x : t.getListOrEmpty("all")) out.all.add(Settlement.load((CompoundTag) x));
        return out;
    }
    private CompoundTag save() { var t = new CompoundTag(); t.putInt("next", next); var a = new ListTag(); all.forEach(s -> a.add(s.save())); t.put("all", a); return t; }

    static Settlement byId(ServerLevel l, int id) { for (var s : of(l).all) if (s.id == id) return s; return null; }
    /** The one this player founded or took over, or null. */
    static Settlement owned(ServerLevel l, UUID player) { for (var s : of(l).all) if (player.equals(s.owner)) return s; return null; }
    /** The one that a player can give orders in: their own, or a friend's if they stand in it. */
    static Settlement mine(ServerLevel l, UUID player, BlockPos at) { var here = at(l, at, 16); return here != null && !here.ruined && here.friend(player) ? here : owned(l, player); }
    static Settlement at(ServerLevel l, BlockPos p, int more) { if (l.dimension() != Level.OVERWORLD) return null; for (var s : of(l).all) if (s.near(p, more)) return s; return null; }
}
