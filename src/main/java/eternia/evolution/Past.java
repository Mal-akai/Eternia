package eternia.evolution;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.nbt.CompoundTag;

/**
 * What an undead creature was in life, kept through every change of form.
 *
 * @param was      entity id it had when alive; empty for undead that were never people
 * @param villager its trades, job and reputation while it has a body that can't hold them (a skeleton)
 */
public record Past(String was, CompoundTag villager) {
    public static final Past NONE = new Past("", new CompoundTag());
    public boolean person() { return !was.isEmpty(); }
    public Past remembering(CompoundTag data) { return new Past(was, data); }

    public static final MapCodec<Past> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        Codec.STRING.fieldOf("was").forGetter(Past::was),
        CompoundTag.CODEC.optionalFieldOf("villager", new CompoundTag()).forGetter(Past::villager)
    ).apply(i, Past::new));
}
