package com.illia.bellwardens.technique.hive;

import com.illia.bellwardens.expanse.ExpanseTerrain;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Будує «Вулик літа»: підлога зі стільників, воскові стінки між чарунками, а довкола велетенські рамки сот. */
final class CombTerrain extends ExpanseTerrain {
    private static final double FLOOR = 24.4;
    private static final int GROUND = -4;

    @Override
    protected void compose() {
        for (int x = -VISIBLE_RADIUS; x <= VISIBLE_RADIUS; x++) {
            for (int z = -VISIBLE_RADIUS; z <= VISIBLE_RADIUS; z++) {
                double distance = Math.sqrt(x * x + z * z);
                if (distance > VISIBLE_RADIUS) {
                    continue;
                }
                if (distance <= FLOOR) {
                    comb(x, z, distance);
                } else {
                    meadow(x, z);
                }
                boundary(x, z, distance <= FLOOR ? 0 : GROUND);
                if (Math.floorMod(x, 7) == 0 && Math.floorMod(z, 7) == 0) {
                    light(x, 4, z, 13);
                }
            }
        }
        // Рамки стоять довкола, мов у справжньому вулику, трохи врізнобій.
        for (int i = 0; i < 8; i++) {
            double angle = (i + 0.5) * Math.PI / 4;
            frame(angle, 32 + i % 3, 13 + i * 5 % 7);
        }
    }

    private void comb(int x, int z, double distance) {
        set(x, -1, z, Blocks.HONEYCOMB_BLOCK);
        if (distance > FLOOR - 1.4) {
            set(x, 0, z, Blocks.STRIPPED_BIRCH_WOOD);
            return;
        }
        int cell = CombRhythm.cell(x, z);
        double own = Math.hypot(x - CombRhythm.x(cell), z - CombRhythm.z(cell));
        Block block;
        if (isWall(x, z, cell)) {
            block = Blocks.HONEYCOMB_BLOCK;
        } else if (own < 1.2) {
            block = Blocks.OCHRE_FROGLIGHT;
        } else {
            // Мед у кожній чарунці трохи іншого кольору.
            int shade = hash(cell * 7 + 3, cell) % 3;
            Block honey = shade == 0 ? Blocks.YELLOW_TERRACOTTA : shade == 1 ? Blocks.ORANGE_TERRACOTTA : Blocks.STRIPPED_BAMBOO_BLOCK;
            block = hash(x, z) % 9 == 0 ? Blocks.HONEYCOMB_BLOCK : honey;
        }
        set(x, 0, z, block);
    }

    /** Клітинка лежить на межі, якщо сусідня належить іншій чарунці. */
    private static boolean isWall(int x, int z, int cell) {
        return CombRhythm.cell(x + 1, z) != cell || CombRhythm.cell(x, z + 1) != cell;
    }

    /** Лука під вуликом: трава й квіти. */
    private void meadow(int x, int z) {
        set(x, GROUND, z, Blocks.GRASS_BLOCK);
        int roll = hash(x, z) % 14;
        if (roll < 5) {
            set(x, GROUND + 1, z, switch (roll) {
                case 0 -> Blocks.DANDELION;
                case 1 -> Blocks.OXEYE_DAISY;
                case 2 -> Blocks.CORNFLOWER;
                case 3 -> Blocks.ALLIUM;
                default -> Blocks.SHORT_GRASS;
            });
        }
    }

    /** Рамка: дерев'яна оправа й стільники, повернуті до середини. Частина чарунок світиться, частина порожня. */
    private void frame(double angle, int reach, int half) {
        double cx = Math.cos(angle) * reach;
        double cz = Math.sin(angle) * reach;
        for (double a = -half; a <= half; a += 0.5) {
            for (int y = 0; y <= 22; y++) {
                int x = (int) Math.round(cx - Math.sin(angle) * a);
                int z = (int) Math.round(cz + Math.cos(angle) * a);
                // Рамка не заходить на підлогу, хоч би як її повернуло.
                if (Math.hypot(x, z) < FLOOR + 2) {
                    continue;
                }
                boolean wood = Math.abs(a) > half - 1.2 || y < 2 || y > 20;
                set(x, GROUND + 1 + y, z, wood ? Blocks.STRIPPED_BIRCH_WOOD : cellBlock(a, y));
            }
        }
    }

    private static Block cellBlock(double a, int y) {
        int row = Math.floorDiv(y, 4);
        double shifted = a + (row & 1) * 2.5;
        int column = (int) Math.floor(shifted / 5);
        double inside = Math.abs(shifted - column * 5 - 2.5);
        int height = Math.floorMod(y, 4);
        if (inside > 1.9 || height == 0) {
            return Blocks.HONEYCOMB_BLOCK;
        }
        int roll = hash(column + 40, row) % 5;
        return roll < 2 ? Blocks.OCHRE_FROGLIGHT : roll == 2 ? Blocks.BLACK_TERRACOTTA : Blocks.ORANGE_TERRACOTTA;
    }
}
