package com.illia.bellwardens.technique.rime;

import com.illia.bellwardens.expanse.ExpanseTerrain;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Будує «Довгу ніч»: темний лід озера, протоптаний сніг біля ліхтарів, а на березі кучугури, ялини й далека хата. */
final class LakeTerrain extends ExpanseTerrain {
    private static final double LAKE = 24.4;

    @Override
    protected void compose() {
        for (int x = -VISIBLE_RADIUS; x <= VISIBLE_RADIUS; x++) {
            for (int z = -VISIBLE_RADIUS; z <= VISIBLE_RADIUS; z++) {
                double distance = Math.sqrt(x * x + z * z);
                if (distance > VISIBLE_RADIUS) {
                    continue;
                }
                int top = distance <= LAKE ? 0 : shore(x, z, distance);
                if (distance <= LAKE) {
                    lake(x, z, distance);
                }
                boundary(x, z, top);
                if (Math.floorMod(x, 7) == 0 && Math.floorMod(z, 7) == 0) {
                    light(x, Math.max(4, top + 3), z, 7);
                }
            }
        }
        for (int i = 0; i < LanternRhythm.LANTERNS; i++) {
            post((int) Math.round(LanternRhythm.x(i)), (int) Math.round(LanternRhythm.z(i)));
        }
        for (int i = 0; i < 26; i++) {
            double angle = i * Math.PI * 2 / 26 + hash(i, 5) % 10 * 0.02;
            double reach = 29 + hash(i, 9) % 11;
            int x = (int) Math.round(Math.cos(angle) * reach);
            int z = (int) Math.round(Math.sin(angle) * reach);
            // На півночі лишається місце для хати.
            if (z > -24 || Math.abs(x) > 9) {
                spruce(x, height(x, z, reach) + 1, z, 7 + hash(i, 2) % 6);
            }
        }
        cottage();
    }

    /** Лід із білими тріщинами, крізь який де-не-де видно темну воду. */
    private void lake(int x, int z, double distance) {
        set(x, -1, z, Blocks.PACKED_ICE);
        double nearest = Double.MAX_VALUE;
        for (int i = 0; i < LanternRhythm.LANTERNS; i++) {
            nearest = Math.min(nearest, Math.hypot(x - LanternRhythm.x(i), z - LanternRhythm.z(i)));
        }
        double crack = Math.abs(Math.sin(x * 0.31 + Math.sin(z * 0.23) * 2.1)) + Math.abs(Math.sin(z * 0.19 + 1)) * 0.25;
        Block block;
        if (distance > LAKE - 1.5 || nearest < 2.2 || nearest < LanternRhythm.WARMTH && hash(x, z) % 3 == 0) {
            block = Blocks.SNOW_BLOCK;
        } else if (crack < 0.13) {
            block = Blocks.WHITE_CONCRETE;
        } else {
            block = hash(x / 3, z / 3) % 7 == 0 ? Blocks.BLUE_ICE : Blocks.PACKED_ICE;
        }
        set(x, 0, z, block);
    }

    private static int height(int x, int z, double distance) {
        double hill = (distance - LAKE) * 0.28 + 1.4 * Math.sin(x * 0.17) * Math.cos(z * 0.21);
        return Math.max(1, (int) Math.round(hill));
    }

    private int shore(int x, int z, double distance) {
        int top = height(x, z, distance);
        for (int y = -1; y <= top; y++) {
            set(x, y, z, Blocks.SNOW_BLOCK);
        }
        return top;
    }

    /** Стовп із перекладиною. Сам ліхтар малює клієнт, бо він то горить, то гасне. */
    private void post(int x, int z) {
        for (int y = 1; y <= 4; y++) {
            set(x, y, z, Blocks.STRIPPED_SPRUCE_LOG);
        }
    }

    private void spruce(int x, int y, int z, int tall) {
        for (int i = 0; i < tall; i++) {
            set(x, y + i, z, Blocks.SPRUCE_LOG);
        }
        for (int i = 2; i <= tall + 1; i++) {
            double reach = (tall + 1.5 - i) * 0.42 * (i % 2 == 0 ? 1 : 0.65);
            int box = (int) Math.ceil(reach);
            for (int dx = -box; dx <= box; dx++) {
                for (int dz = -box; dz <= box; dz++) {
                    boolean trunk = dx == 0 && dz == 0 && i < tall;
                    if (!trunk && dx * dx + dz * dz <= reach * reach + 0.3) {
                        set(x + dx, y + i, z + dz, hash(x + dx, z + dz + i) % 4 == 0 ? Blocks.SNOW_BLOCK : Blocks.GREEN_TERRACOTTA);
                    }
                }
            }
        }
    }

    /** Хата з одним теплим вікном: далеко, за межею, туди не дійти. */
    private void cottage() {
        int base = height(0, -32, 32) + 1;
        for (int x = -5; x <= 5; x++) {
            for (int z = -35; z <= -29; z++) {
                for (int y = 0; y < 5; y++) {
                    boolean window = z == -29 && y >= 2 && y <= 3 && (x == -2 || x == -3 || x == 2 || x == 3);
                    boolean door = z == -29 && x == 0 && y < 3;
                    set(x, base + y, z, window ? Blocks.OCHRE_FROGLIGHT : door ? Blocks.DARK_OAK_PLANKS : Blocks.WHITE_TERRACOTTA);
                }
            }
        }
        for (int step = 0; step <= 5; step++) {
            for (int x = -6; x <= 6; x++) {
                for (int z : new int[] {-37 + step, -27 - step}) {
                    set(x, base + 4 + step, z, Blocks.BROWN_TERRACOTTA);
                    set(x, base + 5 + step, z, Blocks.SNOW_BLOCK);
                }
            }
        }
    }
}
