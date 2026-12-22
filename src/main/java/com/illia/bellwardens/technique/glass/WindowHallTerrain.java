package com.illia.bellwardens.technique.glass;

import com.illia.bellwardens.expanse.ExpanseTerrain;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Будує «Тисячу вікон»: вітражна розетка замість підлоги, а за межею в темряві висять мідні рами. */
final class WindowHallTerrain extends ExpanseTerrain {
    private static final double[] RINGS = {3.5, 9.5, 16.5, 23.5};
    private static final Block[] GLASS = {Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.CYAN_STAINED_GLASS,
            Blocks.WHITE_STAINED_GLASS, Blocks.YELLOW_STAINED_GLASS, Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.ORANGE_STAINED_GLASS};
    private static final int FRAMES = 30;

    @Override
    protected void compose() {
        for (int x = -VISIBLE_RADIUS; x <= VISIBLE_RADIUS; x++) {
            for (int z = -VISIBLE_RADIUS; z <= VISIBLE_RADIUS; z++) {
                double distance = Math.sqrt(x * x + z * z);
                if (distance <= VISIBLE_RADIUS) {
                    floor(x, z, distance);
                    boundary(x, z, 0);
                }
            }
        }
        for (int i = 0; i < FRAMES; i++) {
            double angle = i * 2.399963;
            double radius = 29 + hash(i, 7) % 11;
            int half = 1 + hash(i, 3) % 2;
            frame((int) (Math.cos(angle) * radius), 2 + hash(i, 5) % 24, (int) (Math.sin(angle) * radius),
                    Math.abs(Math.sin(angle)) > 0.7, half, 4 + hash(i, 9) % 4 + half, hash(i, 11));
        }
    }

    /** Свинцеві перетинки ділять коло на пелюстки, а під кольоровим склом горить світло. */
    private void floor(int x, int z, double distance) {
        set(x, -2, z, Blocks.POLISHED_DEEPSLATE);
        set(x, -1, z, Blocks.DEEPSLATE_TILES);
        if (distance > RINGS[RINGS.length - 1]) {
            set(x, 0, z, hash(x, z) % 9 == 0 ? Blocks.CRACKED_DEEPSLATE_TILES : Blocks.DEEPSLATE_TILES);
            return;
        }
        int ring = 0;
        boolean lead = false;
        for (double edge : RINGS) {
            lead |= Math.abs(distance - edge) < 0.55;
            ring += distance > edge ? 1 : 0;
        }
        int petals = new int[] {1, 8, 12, 24}[ring];
        // Кожне друге коло пелюсток зсунуте на пів кроку.
        double turn = (Math.atan2(z, x) / (Math.PI * 2) + 1) * petals + ring * 0.5;
        double fromEdge = Math.abs(turn - Math.round(turn)) * Math.PI * 2 * distance / petals;
        lead |= ring > 0 && fromEdge < 0.55;
        if (lead) {
            set(x, 0, z, Blocks.POLISHED_BLACKSTONE);
            return;
        }
        int petal = (int) Math.floor(turn);
        set(x, 0, z, ring == 0 ? Blocks.ORANGE_STAINED_GLASS : GLASS[Math.floorMod(petal * 5 + ring * 2, GLASS.length)]);
        boolean lamp = (x + 2 * z) % 5 == 0;
        set(x, -1, z, lamp ? Blocks.PEARLESCENT_FROGLIGHT : Blocks.SMOOTH_QUARTZ);
    }

    private void frame(int cx, int bottom, int cz, boolean alongX, int half, int tall, int seed) {
        Block pane = GLASS[seed % GLASS.length];
        for (int side = -half - 1; side <= half + 1; side++) {
            for (int up = 0; up <= tall + 1; up++) {
                boolean edge = Math.abs(side) == half + 1 || up == 0 || up == tall + 1;
                boolean bar = up == tall / 2 + 1 && tall > 4;
                Block block = edge ? (hash(side + seed, up) % 3 == 0 ? Blocks.OXIDIZED_COPPER : Blocks.OXIDIZED_CUT_COPPER)
                        : bar ? Blocks.OXIDIZED_CUT_COPPER : pane;
                set(cx + (alongX ? side : 0), bottom + up, cz + (alongX ? 0 : side), block);
                // Кожне третє вікно ще хтось освітлює з того боку.
                if (!edge && !bar && seed % 3 == 0) {
                    set(cx + (alongX ? side : Integer.signum(cx)), bottom + up, cz + (alongX ? Integer.signum(cz) : side),
                            Blocks.OCHRE_FROGLIGHT);
                }
            }
        }
    }
}
