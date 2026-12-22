package com.illia.bellwardens.technique.rust;

import com.illia.bellwardens.expanse.ExpanseTerrain;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Будує «Цвинтар машин»: сталева підлога з плит, довкола гори брухту, іржаві крани й труби. */
final class YardTerrain extends ExpanseTerrain {
    private static final double FLOOR = 24.4;
    private static final int GROUND = -3;

    @Override
    protected void compose() {
        for (int x = -VISIBLE_RADIUS; x <= VISIBLE_RADIUS; x++) {
            for (int z = -VISIBLE_RADIUS; z <= VISIBLE_RADIUS; z++) {
                double distance = Math.sqrt(x * x + z * z);
                if (distance > VISIBLE_RADIUS) {
                    continue;
                }
                if (distance <= FLOOR) {
                    floor(x, z, distance);
                } else {
                    heap(x, z, distance);
                }
                boundary(x, z, distance <= FLOOR ? 0 : GROUND);
                if (Math.floorMod(x, 7) == 0 && Math.floorMod(z, 7) == 0) {
                    light(x, 9, z, 13);
                }
            }
        }
        crane(29, 12, 26, -1);
        crane(-30, -10, 22, 1);
        crane(-12, 31, 28, 1);
        chimney(20, -31, 24);
        chimney(27, -24, 18);
        board();
    }

    /** Плити преса видно на підлозі завжди, а коло крана й лінію подрібнювача позначено фарбою. */
    private void floor(int x, int z, double distance) {
        set(x, -1, z, Blocks.POLISHED_DEEPSLATE);
        boolean seam = Math.floorMod(x + YardRhythm.PLATE / 2, YardRhythm.PLATE) == 0 || Math.floorMod(z + YardRhythm.PLATE / 2, YardRhythm.PLATE) == 0;
        Block block;
        if (distance > FLOOR - 1.4) {
            block = Blocks.BROWN_CONCRETE;
        } else if (Math.abs(distance - YardRhythm.RING_INNER) < 0.5 || Math.abs(distance - YardRhythm.RING_OUTER) < 0.5) {
            block = Blocks.YELLOW_TERRACOTTA;
        } else if (seam) {
            block = Blocks.DEEPSLATE_TILES;
        } else {
            int wear = hash(x / 2, z / 2) % 9;
            block = wear < 3 ? Blocks.BROWN_TERRACOTTA : wear == 3 ? Blocks.ORANGE_TERRACOTTA : wear < 7 ? Blocks.LIGHT_GRAY_TERRACOTTA : Blocks.CYAN_TERRACOTTA;
        }
        set(x, 0, z, block);
    }

    private void heap(int x, int z, double distance) {
        double hill = (distance - FLOOR - 2) * 0.45 + 3 * Math.sin(x * 0.23 + 1) * Math.sin(z * 0.27) + hash(x, z) % 3 - 1;
        int top = GROUND + Math.max(0, (int) Math.round(hill));
        for (int y = GROUND; y <= top; y++) {
            set(x, y, z, junk(hash(x / 2 + y * 5, z / 2)));
        }
    }

    private static Block junk(int roll) {
        return switch (roll % 9) {
            case 0, 1 -> Blocks.BROWN_TERRACOTTA;
            case 2 -> Blocks.ORANGE_TERRACOTTA;
            case 3 -> Blocks.RAW_IRON_BLOCK;
            case 4 -> Blocks.GRAY_TERRACOTTA;
            case 5 -> Blocks.IRON_BLOCK;
            case 6 -> Blocks.WAXED_WEATHERED_CUT_COPPER;
            case 7 -> Blocks.RED_TERRACOTTA;
            default -> Blocks.DEEPSLATE_TILES;
        };
    }

    /** Кран: ґратчаста щогла, стріла до середини двору й гак на ланцюгу. Toward показує, у який бік по X тягнеться стріла. */
    private void crane(int cx, int cz, int tall, int toward) {
        for (int y = GROUND; y <= tall; y++) {
            for (int dx = 0; dx < 3; dx++) {
                for (int dz = 0; dz < 3; dz++) {
                    boolean corner = dx != 1 && dz != 1;
                    boolean brace = !(dx == 1 && dz == 1) && Math.floorMod(y + dx + dz, 4) == 0;
                    if (corner || brace) {
                        set(cx + dx, y, cz + dz, corner ? Blocks.BROWN_CONCRETE : Blocks.ORANGE_TERRACOTTA);
                    }
                }
            }
        }
        for (int step = -7; step <= 17; step++) {
            int x = cx + 1 + toward * step;
            set(x, tall + 1, cz + 1, Blocks.BROWN_CONCRETE);
            if (Math.floorMod(step, 2) == 0) {
                set(x, tall + 2, cz + 1, Blocks.ORANGE_TERRACOTTA);
            }
            set(x, tall + 3, cz + 1, Blocks.BROWN_CONCRETE);
        }
        // Противага.
        for (int dy = -2; dy <= 0; dy++) {
            for (int dz = 0; dz < 3; dz++) {
                set(cx + 1 - toward * 6, tall + dy, cz + dz, Blocks.GRAY_CONCRETE);
                set(cx + 1 - toward * 7, tall + dy, cz + dz, Blocks.GRAY_CONCRETE);
            }
        }
        int hook = cx + 1 + toward * 15;
        for (int y = tall - 7; y <= tall; y++) {
            set(hook, y, cz + 1, Blocks.CHAIN);
        }
        set(hook, tall - 8, cz + 1, Blocks.IRON_BLOCK);
    }

    private void chimney(int cx, int cz, int tall) {
        for (int y = GROUND; y <= tall; y++) {
            double radius = 2.6 - 0.9 * (y - GROUND) / (tall - GROUND);
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    double distance = Math.hypot(dx, dz);
                    if (distance <= radius && distance > radius - 1.3) {
                        set(cx + dx, y, cz + dz, y % 7 == 0 ? Blocks.BROWN_CONCRETE : Blocks.BRICKS);
                    }
                }
            }
        }
    }

    /** Опора табло на півночі. Самі вогні на ньому малює клієнт. */
    private void board() {
        for (int x = -9; x <= 9; x++) {
            for (int y = 6; y <= 13; y++) {
                boolean edge = Math.abs(x) == 9 || y == 6 || y == 13;
                set(x, y, -30, edge ? Blocks.BROWN_CONCRETE : Blocks.BLACK_CONCRETE);
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            for (int y = GROUND; y < 6; y++) {
                set(side * 7, y, -30, Blocks.BROWN_CONCRETE);
            }
        }
    }
}
