package com.illia.bellwardens.expanse;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Основа для місцевості обширу: збирає блоки в пам'яті, а тоді ставить їх на ділянку й стирає все попереднє. */
public abstract class ExpanseTerrain {
    /** Далі за цей радіус усе ховає туман. */
    protected static final int VISIBLE_RADIUS = 42;
    private static final int CLEARED_RADIUS = VISIBLE_RADIUS + 2;
    private static final int DEPTH = 8;
    private static final int UPDATE = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private final Map<BlockPos, BlockState> blocks = new HashMap<>();

    /** Складає місцевість. Координати рахуються від центру, висота 0 означає рівень підлоги. */
    protected abstract void compose();

    public final void build(ServerLevel level, BlockPos center) {
        compose();
        place(level, center);
    }

    /** Стале «випадкове» число для клітинки: обшир щоразу однаковий. */
    protected static int hash(int x, int z) {
        return Mth.murmurHash3Mixer(x * 73856093 ^ z * 19349663) & 0x7FFFFFFF;
    }

    protected final void set(int x, int y, int z, BlockState state) {
        blocks.put(new BlockPos(x, y, z), state);
    }

    protected final void set(int x, int y, int z, Block block) {
        set(x, y, z, block.defaultBlockState());
    }

    protected final void light(int x, int y, int z, int level) {
        set(x, y, z, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, level));
    }

    /** Невидима стіна на межі, якщо клітинка на ній лежить. */
    protected final void boundary(int x, int z, int floor) {
        double distance = Math.sqrt(x * x + z * z);
        if (distance > ExpanseDimension.RADIUS && distance < ExpanseDimension.RADIUS + 1.6) {
            for (int y = floor + 1; y < ExpanseDimension.CEILING - ExpanseDimension.FLOOR; y++) {
                set(x, y, z, Blocks.BARRIER);
            }
        }
    }

    private void place(ServerLevel level, BlockPos center) {
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = -CLEARED_RADIUS; x <= CLEARED_RADIUS; x++) {
            for (int z = -CLEARED_RADIUS; z <= CLEARED_RADIUS; z++) {
                for (int y = -DEPTH; y < ExpanseDimension.CEILING - ExpanseDimension.FLOOR; y++) {
                    if (!blocks.containsKey(cursor.set(x, y, z))) {
                        put(level, center.offset(x, y, z), air);
                    }
                }
            }
        }
        blocks.forEach((offset, state) -> put(level, center.offset(offset), state));
    }

    private static void put(ServerLevel level, BlockPos pos, BlockState state) {
        if (level.getBlockState(pos) != state) {
            level.setBlock(pos, state.trySetValue(BlockStateProperties.WATERLOGGED, false), UPDATE);
        }
    }
}
