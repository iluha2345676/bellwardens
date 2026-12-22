package com.illia.bellwardens.expanse;

import com.illia.bellwardens.entity.boss.SwitchmanEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.RailShape;

/** «Станція, де не спиняються»: п'ять колій крізь один перон і важелі, що переводять стрілки. */
public final class StationTerrain extends ExpanseTerrain {
    /** Важелі кожної колії стоять у двох місцях, збоку від рейок. */
    private static final int LEVER_X = 9;
    private static final int LEVER_SIDE = 3;

    /** Номер колії, до якої належить важіль, або -1. Координати рахуються від середини станції. */
    public static int trackOf(BlockPos offset) {
        for (int i = 0; i < SwitchmanEntity.TRACKS.length; i++) {
            if (Math.abs(offset.getZ() - SwitchmanEntity.TRACKS[i]) <= LEVER_SIDE) {
                return i;
            }
        }
        return -1;
    }

    /** Де стоїть важіль колії: side дорівнює -1 або 1. */
    public static BlockPos lever(int track, int side) {
        int z = SwitchmanEntity.TRACKS[track];
        return new BlockPos(side * LEVER_X, 2, z + (z > 0 ? -LEVER_SIDE : LEVER_SIDE));
    }

    @Override
    protected void compose() {
        BlockState rail = Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.EAST_WEST);
        for (int x = -VISIBLE_RADIUS; x <= VISIBLE_RADIUS; x++) {
            for (int z = -VISIBLE_RADIUS; z <= VISIBLE_RADIUS; z++) {
                double distance = Math.sqrt(x * x + z * z);
                if (distance > VISIBLE_RADIUS) {
                    continue;
                }
                int away = away(z);
                set(x, -1, z, Blocks.DEEPSLATE);
                if (away <= 2) {
                    boolean sleeper = away <= 1 && Math.floorMod(x, 2) == 0;
                    set(x, 0, z, sleeper ? Blocks.STRIPPED_DARK_OAK_WOOD : hash(x, z) % 3 == 0 ? Blocks.TUFF : Blocks.GRAVEL);
                    if (away == 0) {
                        set(x, 1, z, rail);
                    }
                } else {
                    set(x, 0, z, away == 3 ? Blocks.YELLOW_TERRACOTTA : hash(x / 2, z) % 5 == 0 ? Blocks.CRACKED_STONE_BRICKS : Blocks.STONE_BRICKS);
                }
                boundary(x, z, 0);
                if (Math.floorMod(x, 7) == 0 && Math.floorMod(z, 7) == 0) {
                    light(x, 9, z, 12);
                }
            }
        }
        for (int track = 0; track < SwitchmanEntity.TRACKS.length; track++) {
            for (int side = -1; side <= 1; side += 2) {
                BlockPos at = lever(track, side);
                set(at.getX(), 1, at.getZ(), Blocks.POLISHED_BLACKSTONE);
                set(at.getX(), 2, at.getZ(), Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR));
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int i = -1; i <= 1; i++) {
                lamp(i * 14, side * 28);
            }
            canopy(side * 32);
        }
        clock();
    }

    private static int away(int z) {
        int best = 99;
        for (int track : SwitchmanEntity.TRACKS) {
            best = Math.min(best, Math.abs(z - track));
        }
        return best;
    }

    private void lamp(int x, int z) {
        for (int y = 1; y <= 7; y++) {
            set(x, y, z, Blocks.POLISHED_BLACKSTONE_WALL);
        }
        set(x, 8, z, Blocks.OCHRE_FROGLIGHT);
        set(x, 9, z, Blocks.DARK_OAK_SLAB);
    }

    /** Навіс перону з лавами під ним. */
    private void canopy(int z) {
        for (int x = -22; x <= 22; x++) {
            for (int dz = -3; dz <= 3; dz++) {
                set(x, 9 + (Math.abs(dz) < 2 ? 1 : 0), z + dz, Math.floorMod(x, 5) == 0 ? Blocks.DARK_OAK_PLANKS : Blocks.OXIDIZED_CUT_COPPER);
            }
            if (Math.floorMod(x, 11) == 0) {
                for (int y = 1; y < 10; y++) {
                    set(x, y, z, Blocks.STRIPPED_DARK_OAK_WOOD);
                }
            }
            if (Math.floorMod(x, 11) > 3 && Math.floorMod(x, 11) < 8) {
                set(x, 1, z, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, z > 0 ? Direction.SOUTH : Direction.NORTH));
            }
        }
    }

    /** Годинник без стрілок над колійним містком. */
    private void clock() {
        for (int z = -26; z <= 26; z++) {
            set(-31, 12, z, Blocks.DARK_OAK_PLANKS);
            if (Math.abs(z) == 26) {
                for (int y = 1; y < 12; y++) {
                    set(-31, y, z, Blocks.STRIPPED_DARK_OAK_WOOD);
                }
            }
        }
        for (int dy = -5; dy <= 5; dy++) {
            for (int dz = -5; dz <= 5; dz++) {
                double distance = Math.hypot(dy, dz);
                if (distance < 5.4) {
                    set(-30, 14 + dy, dz, distance > 4.3 ? Blocks.WAXED_WEATHERED_COPPER : Blocks.WHITE_CONCRETE);
                }
            }
        }
    }
}
