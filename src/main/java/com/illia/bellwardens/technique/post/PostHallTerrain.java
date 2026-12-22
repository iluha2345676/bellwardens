package com.illia.bellwardens.technique.post;

import com.illia.bellwardens.expanse.ExpanseTerrain;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Будує «Останню адресу»: мощена зала, стіни з комірок, конторки й гори непрочитаних листів. */
final class PostHallTerrain extends ExpanseTerrain {
    private static final int WALL = 31;
    private static final int HEIGHT = 34;

    @Override
    protected void compose() {
        for (int x = -VISIBLE_RADIUS; x <= VISIBLE_RADIUS; x++) {
            for (int z = -VISIBLE_RADIUS; z <= VISIBLE_RADIUS; z++) {
                double distance = Math.sqrt(x * x + z * z);
                if (distance > WALL + 4) {
                    continue;
                }
                set(x, -1, z, Blocks.DEEPSLATE_BRICKS);
                floor(x, z, distance);
                boundary(x, z, 0);
                if (distance >= WALL) {
                    pigeonholes(x, z, distance);
                }
                if (Math.floorMod(x, 7) == 0 && Math.floorMod(z, 7) == 0 && distance < WALL) {
                    light(x, 5, z, 12);
                }
            }
        }
        for (int i = 0; i < 14; i++) {
            double angle = i * Math.PI * 2 / 14 + 0.2;
            letters((int) Math.round(Math.cos(angle) * 27.5), (int) Math.round(Math.sin(angle) * 27.5), 2 + hash(i, 4) % 3, i);
        }
    }

    /** Підлога: поштовий штемпель завбільшки із залу. Кола, хвилясті лінії й мідні риски. */
    private void floor(int x, int z, double distance) {
        Block block;
        if (Math.abs(distance - 23.6) < 0.8 || Math.abs(distance - 9.5) < 0.6) {
            block = Blocks.WAXED_OXIDIZED_CUT_COPPER;
        } else if (distance < 9) {
            // Хвилі погашення в середині штемпеля.
            block = Math.floorMod((int) Math.round(z + Math.sin(x * 0.7) * 1.2), 4) == 0 ? Blocks.BLUE_TERRACOTTA : Blocks.POLISHED_DIORITE;
        } else if (distance < 23) {
            double turn = (Math.atan2(z, x) / (Math.PI * 2) + 1) * 24;
            boolean mark = turn - Math.floor(turn) < 0.16 && distance > 18;
            block = mark ? Blocks.BLUE_TERRACOTTA : (x + z & 1) == 0 ? Blocks.POLISHED_ANDESITE : Blocks.STONE_BRICKS;
        } else {
            block = (x + z & 1) == 0 ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS;
        }
        set(x, 0, z, block);
    }

    /** Стіна з комірок: полиця, перегородка, скринька або порожня темна щілина, з якої світить лампа. */
    private void pigeonholes(int x, int z, double distance) {
        int along = (int) Math.floor((Math.atan2(z, x) + Math.PI) * WALL);
        Direction inward = Math.abs(x) > Math.abs(z) ? (x > 0 ? Direction.WEST : Direction.EAST) : z > 0 ? Direction.NORTH : Direction.SOUTH;
        boolean back = distance >= WALL + 1.5;
        for (int y = 1; y <= HEIGHT; y++) {
            boolean shelf = y % 4 == 0;
            boolean post = Math.floorMod(along, 9) == 0;
            if (shelf || post) {
                set(x, y, z, shelf && y % 12 == 0 ? Blocks.WAXED_OXIDIZED_COPPER : Blocks.STRIPPED_DARK_OAK_WOOD);
                continue;
            }
            int cell = hash(along / 3, y / 4);
            if (cell % 7 == 0) {
                // Відчинена комірка: в глибині жевріє світло.
                if (back) {
                    set(x, y, z, Blocks.OCHRE_FROGLIGHT);
                }
            } else if (cell % 7 == 1) {
                set(x, y, z, Blocks.WHITE_WOOL);
            } else {
                set(x, y, z, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, inward));
            }
        }
    }

    /** Гора листів. */
    private void letters(int cx, int cz, int radius, int seed) {
        for (int y = 0; y <= radius; y++) {
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    if (Math.hypot(x, z) + hash(x + seed, z + y * 7) % 2 * 0.6 <= radius - y + 0.4) {
                        int kind = hash(cx + x, cz + z + y * 31) % 6;
                        set(cx + x, 1 + y, cz + z, kind == 0 ? Blocks.BLUE_WOOL : kind < 3 ? Blocks.BIRCH_PLANKS : Blocks.WHITE_WOOL);
                    }
                }
            }
        }
    }
}
