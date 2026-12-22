package com.illia.bellwardens.expanse;

import com.illia.bellwardens.entity.boss.SilentEntity;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** «Недзвін»: сонна площа, чотири дзвони на стовпах і темні хати, яких ніхто не розбудив. */
final class SilentTerrain extends ExpanseTerrain {
    private static final double FLOOR = 24.4;

    @Override
    protected void compose() {
        for (int x = -VISIBLE_RADIUS; x <= VISIBLE_RADIUS; x++) {
            for (int z = -VISIBLE_RADIUS; z <= VISIBLE_RADIUS; z++) {
                double distance = Math.sqrt(x * x + z * z);
                if (distance > VISIBLE_RADIUS) {
                    continue;
                }
                set(x, -1, z, Blocks.DEEPSLATE);
                set(x, 0, z, distance > FLOOR ? hash(x, z) % 3 == 0 ? Blocks.GRAY_CONCRETE_POWDER : Blocks.LIGHT_GRAY_CONCRETE_POWDER : floor(x, z, distance));
                boundary(x, z, 0);
                if (Math.floorMod(x, 7) == 0 && Math.floorMod(z, 7) == 0) {
                    light(x, 9, z, 11);
                }
            }
        }
        int far = (int) SilentEntity.BELL_DISTANCE;
        for (int i = 0; i < SilentEntity.BELLS; i++) {
            int x = i == 1 ? far : i == 3 ? -far : 0;
            int z = i == 0 ? -far : i == 2 ? far : 0;
            set(x, 1, z, Blocks.CHISELED_DEEPSLATE);
            set(x, 2, z, Blocks.BELL.defaultBlockState().setValue(BellBlock.FACING, i % 2 == 0 ? Direction.NORTH : Direction.EAST));
        }
        for (int i = 0; i < 10; i++) {
            double angle = Mth.TWO_PI * i / 10 + 0.31;
            house((int) Math.round(Math.cos(angle) * 34), (int) Math.round(Math.sin(angle) * 34), 4 + hash(i, 5) % 3);
        }
    }

    /** Кола на бруківці схожі на звук, що застиг, не долетівши. Плитки кожного дзвона мають свій колір. */
    private static Block floor(int x, int z, double distance) {
        int far = (int) SilentEntity.BELL_DISTANCE;
        Block[] colors = {Blocks.CYAN_TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.LIME_TERRACOTTA, Blocks.PURPLE_TERRACOTTA};
        for (int i = 0; i < 4; i++) {
            double from = Math.hypot(x - (i == 1 ? far : i == 3 ? -far : 0), z - (i == 0 ? -far : i == 2 ? far : 0));
            if (from < 2.6) {
                return colors[i];
            }
            if (Math.abs(from - 5) < 0.5) {
                return Blocks.POLISHED_ANDESITE;
            }
        }
        if (distance > FLOOR - 1.3) {
            return Blocks.POLISHED_BLACKSTONE_BRICKS;
        }
        return Math.floorMod((int) Math.round(distance), 4) == 0 ? Blocks.POLISHED_DEEPSLATE : hash(x, z) % 6 == 0 ? Blocks.COBBLED_DEEPSLATE : Blocks.DEEPSLATE_TILES;
    }

    /** Хата з високою стріхою й темними вікнами. */
    private void house(int cx, int cz, int wall) {
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                boolean side = Math.abs(dx) == 4 || Math.abs(dz) == 4;
                for (int y = 1; side && y <= wall; y++) {
                    boolean window = (Math.abs(dx) == 2 || Math.abs(dz) == 2) && y == 2 + wall % 2;
                    boolean beam = Math.abs(dx) == 4 && Math.abs(dz) == 4 || y == wall;
                    set(cx + dx, y, cz + dz, beam ? Blocks.STRIPPED_DARK_OAK_WOOD : window ? Blocks.BLACK_CONCRETE : Blocks.LIGHT_GRAY_TERRACOTTA);
                }
            }
        }
        for (int step = 0; step <= 5; step++) {
            for (int dz = -5; dz <= 5; dz++) {
                for (int side = -1; side <= 1; side += 2) {
                    set(cx + side * (5 - step), wall + 1 + step, cz + dz, Blocks.GRAY_WOOL);
                    set(cx + side * (5 - step), wall + step, cz + dz, Blocks.GRAY_WOOL);
                }
            }
        }
    }
}
