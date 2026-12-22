package com.illia.bellwardens.expanse;

import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** «Вічний Ярмарок»: дощатий поміст із клинами, довкола намети, ятки й гірлянди. Три кола посередині чекають на гру. */
final class FairTerrain extends ExpanseTerrain {
    private static final double FLOOR = 24.4;
    private static final Block[] STRIPES = {Blocks.RED_WOOL, Blocks.WHITE_WOOL, Blocks.CYAN_WOOL, Blocks.ORANGE_WOOL};

    @Override
    protected void compose() {
        for (int x = -VISIBLE_RADIUS; x <= VISIBLE_RADIUS; x++) {
            for (int z = -VISIBLE_RADIUS; z <= VISIBLE_RADIUS; z++) {
                double distance = Math.sqrt(x * x + z * z);
                if (distance > VISIBLE_RADIUS) {
                    continue;
                }
                set(x, -1, z, Blocks.DIRT);
                set(x, 0, z, distance <= FLOOR ? floor(x, z, distance) : hash(x, z) % 3 == 0 ? Blocks.COARSE_DIRT : Blocks.GRASS_BLOCK);
                boundary(x, z, 0);
                if (Math.floorMod(x, 7) == 0 && Math.floorMod(z, 7) == 0) {
                    light(x, 9, z, 12);
                }
            }
        }
        for (int i = 0; i < 9; i++) {
            double angle = Mth.TWO_PI * i / 9 + 0.2;
            int x = (int) Math.round(Math.cos(angle) * 34);
            int z = (int) Math.round(Math.sin(angle) * 34);
            tent(x, z, 5 + i % 2, 9 + i % 3 * 2, STRIPES[i % 2 == 0 ? 0 : 2]);
        }
        for (int i = 0; i < 12; i++) {
            garland(Mth.TWO_PI * i / 12, Mth.TWO_PI * (i + 1) / 12);
        }
    }

    private static Block floor(int x, int z, double distance) {
        for (int i = 0; i < 3; i++) {
            double angle = Mth.TWO_PI * i / 3 + 0.5;
            double from = Math.hypot(x - Math.cos(angle) * 9, z - Math.sin(angle) * 9);
            if (from < 2.8) {
                return from > 1.9 ? Blocks.GOLD_BLOCK : Blocks.RED_TERRACOTTA;
            }
        }
        if (distance > FLOOR - 1.3 || distance < 3) {
            return Blocks.STRIPPED_DARK_OAK_WOOD;
        }
        int wedge = Mth.floor((Math.atan2(z, x) + Math.PI) / Mth.TWO_PI * 16);
        return wedge % 2 == 0 ? Blocks.BIRCH_PLANKS : Blocks.STRIPPED_MANGROVE_WOOD;
    }

    /** Круглий намет зі смугастим дахом. */
    private void tent(int cx, int cz, int radius, int tall, Block color) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double distance = Math.hypot(dx, dz);
                Block stripe = Mth.floor((Math.atan2(dz, dx) + Math.PI) / Mth.TWO_PI * 12) % 2 == 0 ? color : Blocks.WHITE_WOOL;
                if (distance <= radius && distance > radius - 1.2) {
                    for (int y = 1; y <= 4; y++) {
                        set(cx + dx, y, cz + dz, stripe);
                    }
                }
                if (distance <= radius + 0.5) {
                    int roof = 5 + (int) Math.round((tall - 5) * Math.pow(1 - distance / (radius + 0.5), 1.3));
                    set(cx + dx, roof, cz + dz, stripe);
                    set(cx + dx, roof - 1, cz + dz, stripe);
                }
            }
        }
        set(cx, tall + 1, cz, Blocks.DARK_OAK_FENCE);
        set(cx, tall + 2, cz, Blocks.LANTERN);
    }

    /** Ліхтарики провисають між стовпами. */
    private void garland(double from, double to) {
        int px = (int) Math.round(Math.cos(from) * 26);
        int pz = (int) Math.round(Math.sin(from) * 26);
        for (int y = 1; y <= 8; y++) {
            set(px, y, pz, Blocks.DARK_OAK_FENCE);
        }
        for (int step = 1; step < 8; step++) {
            double angle = Mth.lerp(step / 8.0, from, to);
            int y = 8 - (int) Math.round(Math.sin(Math.PI * step / 8) * 2.4);
            int x = (int) Math.round(Math.cos(angle) * 26);
            int z = (int) Math.round(Math.sin(angle) * 26);
            set(x, y, z, step % 2 == 0 ? Blocks.SHROOMLIGHT : Blocks.OCHRE_FROGLIGHT);
        }
    }
}
