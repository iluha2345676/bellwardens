package com.illia.bellwardens.technique.knot;

import com.illia.bellwardens.expanse.ExpanseTerrain;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Будує «Ткацький стан»: ткана підлога, велетенська рама довкола, основа з ниток і шпулі. */
final class LoomTerrain extends ExpanseTerrain {
    private static final double CLOTH = 24.4;
    private static final int GROUND = -4;
    private static final int TOP = 26;

    @Override
    protected void compose() {
        for (int x = -VISIBLE_RADIUS; x <= VISIBLE_RADIUS; x++) {
            for (int z = -VISIBLE_RADIUS; z <= VISIBLE_RADIUS; z++) {
                double distance = Math.sqrt(x * x + z * z);
                if (distance > VISIBLE_RADIUS) {
                    continue;
                }
                if (distance <= CLOTH) {
                    cloth(x, z, distance);
                } else {
                    set(x, GROUND, z, (x + z * 3) % 11 == 0 ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS);
                }
                boundary(x, z, distance <= CLOTH ? 0 : GROUND);
                if (Math.floorMod(x, 7) == 0 && Math.floorMod(z, 7) == 0) {
                    light(x, 4, z, 12);
                }
            }
        }
        warp();
        frame();
        spool(33, 6, 9, true);
        spool(-34, -10, 7, false);
        spool(30, -17, 6, false);
        spool(-29, 20, 8, true);
    }

    /** Полотно: смуга світла, смуга червона, у кожній свій ромбічний візерунок. */
    private void cloth(int x, int z, double distance) {
        set(x, -1, z, Blocks.SPRUCE_PLANKS);
        if (distance > CLOTH - 1.3) {
            set(x, 0, z, Blocks.STRIPPED_DARK_OAK_WOOD);
            return;
        }
        boolean red = LoomRhythm.strip(z) == 1;
        int across = Math.floorMod(z + LoomRhythm.STRIP / 2, LoomRhythm.STRIP);
        int along = Math.floorMod(x, 6);
        // Зубці візерунка ростуть від країв смуги до середини.
        boolean motif = across == 0 || across == LoomRhythm.STRIP - 1 ? along == 0 : along == 2 || along == 4;
        set(x, 0, z, red ? motif ? Blocks.BLACK_WOOL : Blocks.RED_WOOL : motif ? Blocks.RED_TERRACOTTA : Blocks.WHITE_WOOL);
    }

    /** Нитки основи: з двох боків полотна вони круто йдуть угору до навою. */
    private void warp() {
        for (int z = -26; z <= 26; z += 2) {
            int edge = (int) Math.sqrt(Math.max(0, 27.5 * 27.5 - z * z));
            Block thread = LoomRhythm.strip(z) == 1 ? Blocks.RED_WOOL : Blocks.WHITE_WOOL;
            for (int y = GROUND + 1; y <= TOP; y++) {
                int lean = (y - GROUND) / 5;
                set(edge + lean, y, z, thread);
                set(-edge - lean, y, z, thread);
            }
        }
    }

    /** Рама: чотири стовпи й бруси, між якими натягнуто основу. */
    private void frame() {
        for (int side = -1; side <= 1; side += 2) {
            for (int end = -1; end <= 1; end += 2) {
                for (int y = GROUND; y <= TOP + 4; y++) {
                    for (int dx = 0; dx < 3; dx++) {
                        for (int dz = 0; dz < 3; dz++) {
                            set(side * (24 + dx), y, end * (28 + dz), y % 9 == 0 ? Blocks.OXIDIZED_COPPER : Blocks.STRIPPED_DARK_OAK_WOOD);
                        }
                    }
                }
            }
            for (int z = -30; z <= 30; z++) {
                for (int dy = 0; dy < 3; dy++) {
                    for (int dx = 0; dx < 3; dx++) {
                        set(side * (32 + dx), TOP + dy, z, (z & 7) == 0 ? Blocks.OXIDIZED_CUT_COPPER : Blocks.DARK_OAK_WOOD);
                    }
                }
            }
        }
        for (int x = -34; x <= 34; x++) {
            for (int dy = 0; dy < 2; dy++) {
                set(x, TOP + 3 + dy, 29, Blocks.STRIPPED_DARK_OAK_WOOD);
                set(x, TOP + 3 + dy, -29, Blocks.STRIPPED_DARK_OAK_WOOD);
            }
        }
    }

    /** Шпуля: дерев'яні кружала й намотана між ними нитка. */
    private void spool(int cx, int cz, int height, boolean red) {
        for (int y = 0; y <= height; y++) {
            boolean rim = y == 0 || y == height;
            double radius = rim ? 4.4 : 3 + 0.6 * Math.sin(Math.PI * y / height);
            for (int x = -5; x <= 5; x++) {
                for (int z = -5; z <= 5; z++) {
                    if (Math.hypot(x, z) <= radius) {
                        Block thread = red ? (y % 3 == 0 ? Blocks.RED_TERRACOTTA : Blocks.RED_WOOL)
                                : y % 3 == 0 ? Blocks.WHITE_TERRACOTTA : Blocks.WHITE_WOOL;
                        set(cx + x, GROUND + 1 + y, cz + z, rim ? Blocks.STRIPPED_OAK_WOOD : thread);
                    }
                }
            }
        }
    }
}
