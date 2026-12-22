package com.illia.bellwardens.technique.clay;

import com.illia.bellwardens.expanse.ExpanseTerrain;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Будує «Гончарню велетнів»: гончарний круг замість підлоги, стільниця, велетенські глеки й устя печі. */
final class WorkshopTerrain extends ExpanseTerrain {
    private static final double WHEEL = 24.4;
    private static final int TABLE = -3;

    @Override
    protected void compose() {
        for (int x = -VISIBLE_RADIUS; x <= VISIBLE_RADIUS; x++) {
            for (int z = -VISIBLE_RADIUS; z <= VISIBLE_RADIUS; z++) {
                double distance = Math.sqrt(x * x + z * z);
                if (distance > VISIBLE_RADIUS) {
                    continue;
                }
                if (distance <= WHEEL) {
                    wheel(x, z, distance);
                } else {
                    table(x, z);
                }
                boundary(x, z, distance <= WHEEL ? 0 : TABLE);
                if (Math.floorMod(x, 7) == 0 && Math.floorMod(z, 7) == 0) {
                    light(x, 4, z, 11);
                }
            }
        }
        // Невеликі глеки на самому крузі: за ними можна перечекати поштовх.
        jar(11, 1, -8, new double[] {1.4, 2.2, 2.6, 2.4, 1.5, 1.8}, 1);
        jar(-12, 1, 6, new double[] {1.5, 2.4, 2.2, 1.3, 1.6}, 2);
        jar(4, 1, 15, new double[] {1.8, 2.4, 2.4, 2.4, 1.9}, 3);
        jar(31, TABLE + 1, 13, new double[] {4, 5.5, 6.6, 7.3, 7.7, 7.9, 7.9, 7.7, 7.3, 6.7, 5.9, 4.9, 4, 3.4, 3.1, 3.1, 3.4, 4, 4.4}, 4);
        jar(-30, TABLE + 1, -14, new double[] {3.5, 4.4, 5.2, 5.9, 6.4, 6.8, 7, 7.1, 7.1, 7, 6.8, 6.4, 5.9, 5.2, 4.4, 3.6, 2.9, 2.5, 2.3, 2.3, 2.5, 3.1}, 5);
        jar(-22, TABLE + 1, 26, new double[] {5, 6.4, 7.2, 7.6, 7.8, 7.8, 7.9, 8.2, 8.6}, 6);
        jar(27, TABLE + 1, -20, new double[] {3, 3.8, 4.4, 4.8, 5, 5, 4.7, 4.1, 3.3, 2.6, 2.2, 2.2, 2.7}, 7);
        jar(8, TABLE + 1, 35, new double[] {3.4, 4.2, 4.6, 4.8, 4.8, 4.8, 4.9, 5.2}, 8);
        kiln();
    }

    /** Круг: борозни від пальців закручені спіраллю, посередині сира глина. */
    private void wheel(int x, int z, double distance) {
        for (int y = TABLE; y < 0; y++) {
            set(x, y, z, distance > WHEEL - 1.6 ? Blocks.STRIPPED_SPRUCE_WOOD : Blocks.PACKED_MUD);
        }
        if (distance < WheelRhythm.CALM) {
            set(x, 0, z, Blocks.CLAY);
            return;
        }
        if (distance > WHEEL - 1.6) {
            set(x, 0, z, Blocks.STRIPPED_SPRUCE_WOOD);
            return;
        }
        double groove = distance / 4 - Math.atan2(z, x) / (Math.PI * 2);
        double part = groove - Math.floor(groove);
        Block block = part < 0.22 ? Blocks.BROWN_TERRACOTTA : part < 0.5 ? Blocks.TERRACOTTA
                : part < 0.62 ? Blocks.ORANGE_TERRACOTTA : hash(x, z) % 5 == 0 ? Blocks.PACKED_MUD : Blocks.TERRACOTTA;
        set(x, 0, z, block);
    }

    private void table(int x, int z) {
        set(x, TABLE - 1, z, Blocks.DARK_OAK_PLANKS);
        int board = Math.floorDiv(z, 5);
        boolean seam = Math.floorMod(z, 5) == 0 || Math.floorMod(x + board * 11, 23) == 0;
        set(x, TABLE, z, seam ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS);
        if (!seam && hash(x, z) % 60 == 0) {
            // Засохлі краплі глини.
            set(x, TABLE, z, Blocks.WHITE_TERRACOTTA);
        }
    }

    /** Глек як тіло обертання: радіус для кожного шару знизу вгору. Стінки порожнисті, згори видно отвір. */
    private void jar(int cx, int bottom, int cz, double[] radii, int seed) {
        for (int y = 0; y < radii.length; y++) {
            double radius = radii[y];
            int reach = (int) Math.ceil(radius);
            for (int x = -reach; x <= reach; x++) {
                for (int z = -reach; z <= reach; z++) {
                    double distance = Math.sqrt(x * x + z * z);
                    if (distance <= radius && (y == 0 || distance > radius - 1.5)) {
                        set(cx + x, bottom + y, cz + z, glaze(y, radii.length, x, z, seed));
                    }
                }
            }
        }
    }

    private static Block glaze(int y, int height, int x, int z, int seed) {
        if (seed == 6) {
            // Цей глек іще не випалили.
            return hash(x + y, z) % 5 == 0 ? Blocks.LIGHT_GRAY_TERRACOTTA : Blocks.WHITE_TERRACOTTA;
        }
        int band = (y + seed) % 6;
        if (y > height * 0.35 && y < height * 0.65 && band == 2) {
            return (x + z + 64) % 2 == 0 ? Blocks.WHITE_TERRACOTTA : Blocks.BROWN_TERRACOTTA;
        }
        return band == 0 ? Blocks.BROWN_TERRACOTTA : band == 3 ? Blocks.ORANGE_TERRACOTTA
                : seed % 3 == 0 ? Blocks.RED_TERRACOTTA : Blocks.TERRACOTTA;
    }

    /** Устя печі: цегляна арка, всередині жар, під нею черінь. */
    private void kiln() {
        int cz = -34;
        for (int x = -13; x <= 13; x++) {
            for (int y = 0; y <= 19; y++) {
                double outer = Math.hypot(x, Math.max(0, y - 6));
                if (outer > 12.6) {
                    continue;
                }
                boolean mouth = Math.hypot(x, Math.max(0, y - 5)) < 8.2;
                int top = TABLE + 1 + y;
                if (mouth) {
                    int roll = hash(x, y * 3) % 10;
                    set(x, top, cz - 4, y < 3 ? Blocks.MAGMA_BLOCK : roll < 5 ? Blocks.SHROOMLIGHT : roll < 8
                            ? Blocks.ORANGE_TERRACOTTA : Blocks.OCHRE_FROGLIGHT);
                    if (y == 0) {
                        for (int depth = 0; depth < 4; depth++) {
                            set(x, top, cz - depth, hash(x, depth) % 4 == 0 ? Blocks.MAGMA_BLOCK : Blocks.BLACKSTONE);
                        }
                    }
                } else {
                    boolean arch = Math.hypot(x, Math.max(0, y - 5)) < 9.6;
                    for (int depth = arch ? 0 : 1; depth < 5; depth++) {
                        set(x, top, cz - depth, arch ? Blocks.MUD_BRICKS : hash(x + depth, y) % 7 == 0 ? Blocks.GRANITE : Blocks.BRICKS);
                    }
                }
            }
        }
        BlockState log = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        for (int i = 0; i < 3; i++) {
            for (int x = -6 + i; x <= 6 - i; x++) {
                set(x, TABLE + 1 + i, cz + 3 - i % 2, log);
            }
        }
    }
}
