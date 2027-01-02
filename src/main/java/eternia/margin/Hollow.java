package eternia.margin;

import com.google.gson.JsonObject;
import eternia.city.Builders;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;

/** Places the notes make: dug when they are first needed, with a way in that closes again behind everyone. */
final class Hollow extends SavedData {
    /** How long a way stays open (ticks). It waits for whoever stands in it. */
    static final int OPEN = 400;
    private static final SavedDataType<Hollow> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath("eternia", "margin"), Hollow::new, CompoundTag.CODEC.xmap(Hollow::load, h -> h.all.copy()), null);
    private CompoundTag all = new CompoundTag();
    private final List<int[]> boxes = new ArrayList<>();

    private static Hollow load(CompoundTag t) { var h = new Hollow(); h.all = t.copy(); h.index(); return h; }
    private void index() { boxes.clear(); for (String id : all.keySet()) all.getCompoundOrEmpty(id).getIntArray("box").ifPresent(boxes::add); }
    private static Hollow of(ServerLevel l) { return l.getServer().overworld().getDataStorage().computeIfAbsent(TYPE); }

    static boolean in(ServerLevel l, BlockPos p) {
        if (l.dimension() != Level.OVERWORLD) return false;
        for (int[] b : of(l).boxes) if (p.getX() >= b[0] && p.getY() >= b[1] && p.getZ() >= b[2] && p.getX() <= b[3] && p.getY() <= b[4] && p.getZ() <= b[5]) return true;
        return false;
    }

    static boolean in(ServerLevel l, BlockPos p, String id) {
        return of(l).all.getCompoundOrEmpty(id).getIntArray("box").map(b -> l.dimension() == Level.OVERWORLD && p.getX() >= b[0] && p.getY() >= b[1] && p.getZ() >= b[2] && p.getX() <= b[3] && p.getY() <= b[4] && p.getZ() <= b[5]).orElse(false);
    }

    static void open(ServerLevel l, JsonObject o) {
        var h = of(l); String id = o.get("id").getAsString(); var room = h.all.getCompoundOrEmpty(id).copy();
        var from = Margin.pos(l, o.getAsJsonArray("at"));
        if (!room.contains("box")) {
            var key = o.getAsJsonObject("key"); var layers = o.getAsJsonArray("plan"); int x = 0, z = 0;
            for (int y = 0; y < layers.size(); y++) { var rows = layers.get(y).getAsJsonArray(); z = rows.size();
                for (int j = 0; j < z; j++) { String row = rows.get(j).getAsString(); x = row.length();
                    for (int i = 0; i < x; i++) { if (row.charAt(i) == '?') continue;   // left as it is
                        var what = key.get(String.valueOf(row.charAt(i))); var at = from.offset(i, y, j);
                        if (what == null) Builders.lay(l, at, Blocks.AIR.defaultBlockState());
                        else if (what.isJsonPrimitive()) Builders.lay(l, at, Margin.block(what.getAsString()));
                    } } }
            // What hangs on a wall comes after the walls.
            for (int y = 0; y < layers.size(); y++) for (int j = 0; j < z; j++) for (int i = 0; i < x; i++) {
                var what = key.get(String.valueOf(layers.get(y).getAsJsonArray().get(j).getAsString().charAt(i)));
                if (what != null && what.isJsonObject()) sign(l, from.offset(i, y, j), what.getAsJsonObject());
            }
            room.putIntArray("box", new int[] {from.getX(), from.getY(), from.getZ(), from.getX() + x - 1, from.getY() + layers.size() - 1, from.getZ() + z - 1});
        }
        if (!room.contains("shut")) {
            var was = new ListTag();
            for (var d : o.getAsJsonArray("door")) { var at = Margin.pos(l, d.getAsJsonArray()); var t = new CompoundTag(); t.putLong("at", at.asLong()); t.put("is", NbtUtils.writeBlockState(l.getBlockState(at))); was.add(t); }
            for (var d : o.getAsJsonArray("door")) { var at = Margin.pos(l, d.getAsJsonArray());
                l.levelEvent(2001, at, net.minecraft.world.level.block.Block.getId(l.getBlockState(at))); Builders.lay(l, at, Blocks.AIR.defaultBlockState()); }
            room.put("door", was);
            l.playSound(null, Margin.pos(l, o.getAsJsonArray("door").get(0).getAsJsonArray()), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.BLOCKS, 1, .6f);
        }
        room.putLong("shut", l.getGameTime() + OPEN);
        h.all.put(id, room); h.index(); h.setDirty();
    }
    private static void sign(ServerLevel l, BlockPos at, JsonObject o) {
        Builders.lay(l, at, Margin.block(o.get("block").getAsString()));
        if (!(l.getBlockEntity(at) instanceof SignBlockEntity s)) return;
        var lines = new ArrayList<Component>(); for (int i = 0; i < 4; i++) lines.add(Component.literal(i < o.getAsJsonArray("text").size() ? o.getAsJsonArray("text").get(i).getAsString() : ""));
        s.setText(new SignText(lines, lines, DyeColor.BLACK, false), SignTextSlot.FRONT); s.setWaxed(true); s.setChanged();
    }

    static void tick(ServerLevel l) {
        if (l.getGameTime() % 20 != 0) return;
        var h = of(l);
        for (String id : List.copyOf(h.all.keySet())) {
            var room = h.all.getCompoundOrEmpty(id);
            if (!room.contains("shut") || room.getLongOr("shut", 0) > l.getGameTime()) continue;
            var door = room.getListOrEmpty("door"); boolean free = true;
            for (int i = 0; i < door.size() && free; i++) { var at = BlockPos.of(door.getCompoundOrEmpty(i).getLongOr("at", 0)); free = eternia.world.Loaded.at(l, at) && l.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new AABB(at).inflate(.3)).isEmpty(); }
            if (!free) continue;
            var blocks = l.holderLookup(Registries.BLOCK);
            for (int i = 0; i < door.size(); i++) { var t = door.getCompoundOrEmpty(i); Builders.lay(l, BlockPos.of(t.getLongOr("at", 0)), NbtUtils.readBlockState(blocks, t.getCompoundOrEmpty("is"))); }
            var left = room.copy(); left.remove("shut"); left.remove("door"); h.all.put(id, left); h.setDirty();
        }
    }
}
