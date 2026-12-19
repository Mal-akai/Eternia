package eternia.port;
import net.minecraft.nbt.*;
public final class NbtCompat {
 public static boolean contains(CompoundTag tag,String key,int type) {
  Tag value=tag.get(key);
  return value!=null && (type==99 ? value instanceof NumericTag : value.getId()==type);
 }
}
