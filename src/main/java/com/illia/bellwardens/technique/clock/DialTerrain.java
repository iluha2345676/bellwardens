package com.illia.bellwardens.technique.clock;

import com.illia.bellwardens.expanse.ExpanseTerrain;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Будує «Тринадцяту годину»: циферблат замість підлоги, довкола велетенські шестерні й корпус годинника. */
final class DialTerrain extends ExpanseTerrain {
    private static final double DIAL = 24.4;
    private static final int GROUND = -5;

    @Override
    protected void compose() {
        for (int x = -VISIBLE_RADIUS; x <= VISIBLE_RADIUS; x++) {
            for (int z = -VISIBLE_RADIUS; z <= VISIBLE_RADIUS; z++) {
                double distance = Math.sqrt(x * x + z * z);
                if (distance > VISIBLE_RADIUS) {
                    continue;
                }
                if (distance <= DIAL) {
                    dial(x, z, distance);
                } else {
                    set(x, GROUND, z, hash(x, z) % 9 == 0 ? Blocks.CUT_COPPER : Blocks.DARK_OAK_PLANKS);
                }
                boundary(x, z, distance <= DIAL ? 0 : GROUND);
                if (Math.floorMod(x, 7) == 0 && Math.floorMod(z, 7) == 0) {
                    light(x, 5, z, 12);
                }
            }
        }
        // Шестерні стоять ребром довкола циферблата й зачіпаються зубцями.
        gear(33, 5, 0, 10, true, Blocks.WAXED_CUT_COPPER, Blocks.WAXED_COPPER_BLOCK);
        gear(33, 14, 15, 7, true, Blocks.WAXED_OXIDIZED_CUT_COPPER, Blocks.WAXED_OXIDIZED_COPPER);
        gear(-33, 8, -7, 13, true, Blocks.WAXED_EXPOSED_CUT_COPPER, Blocks.WAXED_EXPOSED_COPPER);
        gear(-33, 3, 13, 7, true, Blocks.WAXED_CUT_COPPER, Blocks.WAXED_COPPER_BLOCK);
        gear(4, 7, 33, 12, false, Blocks.WAXED_OXIDIZED_CUT_COPPER, Blocks.WAXED_OXIDIZED_COPPER);
        gear(-13, 16, 33, 6, false, Blocks.WAXED_CUT_COPPER, Blocks.WAXED_COPPER_BLOCK);
        gear(18, 3, 33, 6, false, Blocks.WAXED_EXPOSED_CUT_COPPER, Blocks.WAXED_EXPOSED_COPPER);
        window();
        pillars();
    }

    /** Циферблат: світле поле, мідні кола й дванадцять позначок. Тринадцята, зайва, стоїть між першою та дванадцятою. */
    private void dial(int x, int z, double distance) {
        set(x, -1, z, Blocks.DARK_OAK_PLANKS);
        double hour = DialRhythm.hourOf(x, z);
        double nearest = Math.round(hour);
        double off = Math.abs(hour - nearest) * Math.PI / 6 * distance;
        boolean quarter = (int) nearest % 3 == 0;
        Block block;
        if (distance > DIAL - 1.4) {
            block = Blocks.WAXED_OXIDIZED_CUT_COPPER;
        } else if (Math.abs(distance - DialRhythm.INNER) < 0.6) {
            block = Blocks.WAXED_CUT_COPPER;
        } else if (distance < 2.4) {
            block = Blocks.WAXED_COPPER_BLOCK;
        } else if (distance > 17 && distance < 22 && off < (quarter ? 1.6 : 0.8)) {
            block = Blocks.DARK_OAK_PLANKS;
        } else if (distance > 17.5 && distance < 21.5 && Math.abs(hour - 0.5) * Math.PI / 6 * distance < 0.9) {
            block = Blocks.RED_TERRACOTTA;
        } else if (Math.abs(distance - 14.5) < 0.5 && Math.floorMod((int) Math.floor(hour * 5), 2) == 0) {
            block = Blocks.BROWN_TERRACOTTA;
        } else {
            int roll = hash(x, z) % 12;
            block = roll == 0 ? Blocks.BONE_BLOCK : roll < 4 ? Blocks.SMOOTH_SANDSTONE : Blocks.BIRCH_PLANKS;
        }
        set(x, 0, z, block);
    }

    /** Шестерня ребром: along показує, чи дивиться вона вздовж осі X. */
    private void gear(int cx, int cy, int cz, int radius, boolean along, Block body, Block teeth) {
        int reach = radius + 2;
        int count = radius * 2;
        for (int a = -reach; a <= reach; a++) {
            for (int b = -reach; b <= reach; b++) {
                double distance = Math.hypot(a, b);
                double angle = Math.atan2(b, a) / (Math.PI * 2) * count;
                boolean tooth = distance > radius - 0.5 && distance <= radius + 1.6 && Mth.positiveModulo(angle, 1) < 0.5;
                boolean rim = distance <= radius && distance > radius - 2.4;
                boolean hub = distance <= Math.max(2, radius * 0.28) && distance > 1;
                boolean spoke = distance <= radius && Mth.positiveModulo(angle, count / 6.0) * distance * Math.PI * 2 / count < 1.7;
                if (cy + b <= GROUND || !tooth && !rim && !hub && !spoke) {
                    continue;
                }
                for (int depth = 0; depth < 2; depth++) {
                    int x = along ? cx + depth * Integer.signum(cx) : cx + a;
                    int z = along ? cz + a : cz + depth;
                    set(x, cy + b, z, tooth ? teeth : body);
                }
            }
        }
    }

    /** Кругле вікно корпуса з північного боку: зсередини видно зворотний бік іншого циферблата. */
    private void window() {
        int cz = -34;
        for (int x = -17; x <= 17; x++) {
            for (int y = -14; y <= 14; y++) {
                double distance = Math.hypot(x, y);
                int top = 11 + y;
                if (distance > 15.6 || top <= GROUND) {
                    continue;
                }
                double hour = DialRhythm.hourOf(x, -y);
                boolean mark = distance > 10 && distance < 13 && Math.abs(hour - Math.round(hour)) * Math.PI / 6 * distance < 0.8;
                boolean hand = Math.abs(x) < 1 && y >= 0 && y < 9 || y == x / 2 && x > 0 && x < 7;
                Block block = distance > 13.8 ? Blocks.WAXED_CUT_COPPER : mark || hand || distance < 1.5 ? Blocks.DARK_OAK_PLANKS
                        : hash(x, y) % 6 == 0 ? Blocks.SHROOMLIGHT : Blocks.OCHRE_FROGLIGHT;
                set(x, top, cz, block);
            }
        }
    }

    private void pillars() {
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                for (int y = GROUND + 1; y < 30; y++) {
                    for (int dx = 0; dx < 3; dx++) {
                        for (int dz = 0; dz < 3; dz++) {
                            Block block = y % 10 == 0 ? Blocks.WAXED_COPPER_BLOCK : dx == 1 || dz == 1 ? Blocks.STRIPPED_DARK_OAK_WOOD : Blocks.DARK_OAK_WOOD;
                            set(sx * (23 + dx), y, sz * (23 + dz), block);
                        }
                    }
                }
            }
        }
    }
}
