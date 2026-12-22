package com.illia.bellwardens.expanse;

import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/** «Остання Перерва»: ряди парт, на які можна вилізти, велика дошка й уламки шкільних стін у порожнечі. */
final class ClassroomTerrain extends ExpanseTerrain {
    private static final double FLOOR = 24.4;
    private static final int STEP = 6;

    @Override
    protected void compose() {
        for (int x = -VISIBLE_RADIUS; x <= VISIBLE_RADIUS; x++) {
            for (int z = -VISIBLE_RADIUS; z <= VISIBLE_RADIUS; z++) {
                double distance = Math.sqrt(x * x + z * z);
                if (distance <= FLOOR) {
                    set(x, -1, z, Blocks.SPRUCE_PLANKS);
                    set(x, 0, z, distance > FLOOR - 1.3 ? Blocks.DARK_OAK_PLANKS
                            : Math.floorMod(Math.floorDiv(x, 2) + Math.floorDiv(z, 2), 2) == 0 ? Blocks.OAK_PLANKS : Blocks.STRIPPED_OAK_WOOD);
                } else if (distance <= VISIBLE_RADIUS && hash(x / 3, z / 3) % 5 == 0) {
                    // Острівці підлоги, що пливуть далі в порожнечу.
                    set(x, -2 - hash(x / 3, z / 3) % 5, z, Blocks.OAK_PLANKS);
                }
                boundary(x, z, 0);
                if (distance < 30 && Math.floorMod(x, 7) == 0 && Math.floorMod(z, 7) == 0) {
                    light(x, 9, z, 14);
                }
            }
        }
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                double distance = Math.hypot(x * STEP, z * STEP);
                if (distance > 7 && distance < 21) {
                    desk(x * STEP, z * STEP);
                }
            }
        }
        board();
        for (int i = 0; i < 7; i++) {
            double angle = Mth.TWO_PI * (i + 1) / 9 - Mth.HALF_PI + 0.35;
            wall((int) Math.round(Math.cos(angle) * 31), (int) Math.round(Math.sin(angle) * 31), i % 2 == 0);
        }
    }

    /** Парта на двох: стільниця з верхніх плит і два стільці. */
    private void desk(int x, int z) {
        BlockState top = Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        BlockState chair = Blocks.BIRCH_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH);
        for (int dx = 0; dx < 2; dx++) {
            set(x + dx, 1, z, top);
            set(x + dx, 1, z + 1, chair);
        }
    }

    private void board() {
        for (int x = -12; x <= 12; x++) {
            for (int y = 3; y <= 14; y++) {
                boolean edge = Math.abs(x) == 12 || y == 3 || y == 14;
                set(x, y, -28, edge ? Blocks.STRIPPED_SPRUCE_WOOD : Blocks.GREEN_TERRACOTTA);
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int y = -3; y < 3; y++) {
                set(side * 9, y, -28, Blocks.STRIPPED_SPRUCE_WOOD);
            }
        }
        // Кілька слів крейдою, які вже не прочитати.
        for (int row = 0; row < 3; row++) {
            for (int x = -9; x < 10 - row * 4; x++) {
                if (hash(x, row * 7) % 4 != 0) {
                    set(x, 11 - row * 3, -28, Blocks.LIGHT_GRAY_TERRACOTTA);
                }
            }
        }
    }

    /** Уламок стіни: книжкова шафа або вікно з підвіконням. */
    private void wall(int cx, int cz, boolean books) {
        boolean alongX = Math.abs(cz) > Math.abs(cx);
        for (int step = -4; step <= 4; step++) {
            int ragged = 8 - hash(cx + step, cz) % 4;
            for (int y = -2; y <= ragged; y++) {
                Block block = books ? y % 3 == 0 ? Blocks.SPRUCE_PLANKS : Blocks.BOOKSHELF
                        : Math.abs(step) < 3 && y > 1 && y < 7 ? step == 0 || y == 4 ? Blocks.BIRCH_PLANKS : Blocks.LIGHT_BLUE_STAINED_GLASS
                        : y < 2 ? Blocks.GREEN_CONCRETE : Blocks.WHITE_TERRACOTTA;
                set(alongX ? cx + step : cx, y, alongX ? cz : cz + step, block);
            }
        }
    }
}
