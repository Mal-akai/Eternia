package eternia.statue;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Who stands on this plinth. */
public final class StatueEntity extends BlockEntity {
    private Hero hero; private String keeper = ""; private boolean city;
    /** Counts up with every change, so that the renderer knows when to look again. */
    public int version;
    StatueEntity(BlockPos at, BlockState s) { super(Statues.ENTITY.get(), at, s); }
    public Hero hero() { return hero; }
    /** Put up by a city of the world, not by a player. */
    boolean city() { return city; }
    boolean keeper(UUID p) { return keeper.equals(p.toString()) || hero != null && p.equals(hero.id); }
    void placed(UUID by) { keeper = by.toString(); city = false; changed(); }
    void show(Hero h, boolean city) { hero = h; this.city = city; changed(); }
    void changed() { version++; setChanged(); if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS); }

    @Override protected void saveAdditional(ValueOutput out) { super.saveAdditional(out); if (hero != null) out.store("hero", CompoundTag.CODEC, hero.save()); out.putString("keeper", keeper); out.putBoolean("city", city); }
    @Override protected void loadAdditional(ValueInput in) { super.loadAdditional(in); hero = in.read("hero", CompoundTag.CODEC).map(Hero::load).orElse(null); keeper = in.getStringOr("keeper", ""); city = in.getBooleanOr("city", false); version++; }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { return saveCustomOnly(r); }
    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
