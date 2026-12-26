package eternia.mimic;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DecoratedPotBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;

/** The mimics, and what each one pretends to be. PROVISIONAL BALANCE: every number is a first playtest value. */
public enum Kind {
    LOCKJAW(Blocks.CHEST, "chest", .95f, 1.35f, 44, 6, 5, .30),
    CRACKPOT(Blocks.DECORATED_POT, "pot", .95f, 1.3f, 26, 4, 3, .36),
    EARWORM(Blocks.JUKEBOX, "jukebox", .95f, 1.9f, 38, 5, 4, .24);

    public final Block block;
    /** What players call the thing it copies. */
    public final String box;
    public final float width, height;
    public final double health, damage, armor, speed;

    Kind(Block block, String box, float width, float height, double health, double damage, double armor, double speed) {
        this.block = block; this.box = box; this.width = width; this.height = height;
        this.health = health; this.damage = damage; this.armor = armor; this.speed = speed;
    }

    public String id() { return name().toLowerCase(java.util.Locale.ROOT); }

    /** The mimic that could be hiding as this block, or null. Double and waterlogged ones are always honest. */
    public static Kind of(BlockState s) {
        if (s.is(Blocks.CHEST)) return s.getValue(ChestBlock.WATERLOGGED) ? null : LOCKJAW;
        if (s.is(Blocks.DECORATED_POT)) return s.getValue(DecoratedPotBlock.WATERLOGGED) ? null : CRACKPOT;
        return s.is(Blocks.JUKEBOX) ? EARWORM : null;
    }

    static boolean single(BlockState s) { return !s.is(Blocks.CHEST) || s.getValue(ChestBlock.TYPE) == ChestType.SINGLE; }

    BlockState state(Direction facing) {
        return switch (this) {
            case LOCKJAW -> block.defaultBlockState().setValue(ChestBlock.FACING, facing);
            case CRACKPOT -> block.defaultBlockState().setValue(DecoratedPotBlock.HORIZONTAL_FACING, facing);
            case EARWORM -> block.defaultBlockState();
        };
    }

    /** The way the creature must face to line up with its block. Jukeboxes always point north. */
    Direction facing(BlockState s) {
        return switch (this) {
            case LOCKJAW -> s.getValue(ChestBlock.FACING);
            case CRACKPOT -> s.getValue(DecoratedPotBlock.HORIZONTAL_FACING);
            case EARWORM -> Direction.NORTH;
        };
    }
}
