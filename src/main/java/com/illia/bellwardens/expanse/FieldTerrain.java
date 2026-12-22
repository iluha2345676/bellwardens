package com.illia.bellwardens.expanse;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** «Нескінченна Нива»: стежки між латками пшениці, у якій можна сховатися, а далі поле без краю. */
final class FieldTerrain extends ExpanseTerrain {
    private static final double GLADE = 4.5;

    @Override
    protected void compose() {
        for (int x = -VISIBLE_RADIUS; x <= VISIBLE_RADIUS; x++) {
            for (int z = -VISIBLE_RADIUS; z <= VISIBLE_RADIUS; z++) {
                double distance = Math.sqrt(x * x + z * z);
                if (distance > VISIBLE_RADIUS) {
                    continue;
                }
                int ground = distance < 27 ? 0 : (int) Math.round((distance - 27) * 0.12 + Math.sin(x * 0.17) * Math.cos(z * 0.13));
                for (int y = -2; y < ground; y++) {
                    set(x, y, z, Blocks.DIRT);
                }
                if (isWheat(x, z, distance)) {
                    set(x, ground, z, Blocks.COARSE_DIRT);
                    set(x, ground + 1, z, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, hash(x, z) % 5 == 0 ? 6 : 7));
                } else {
                    set(x, ground, z, hash(x, z) % 4 == 0 ? Blocks.ROOTED_DIRT : hash(x, z) % 4 == 1 ? Blocks.PACKED_MUD : Blocks.DIRT_PATH);
                }
                boundary(x, z, 0);
                if (Math.floorMod(x, 7) == 0 && Math.floorMod(z, 7) == 0) {
                    light(x, 9, z, 13);
                }
            }
        }
        for (int[] at : new int[][] {{13, 7}, {-9, 14}, {-15, -8}, {8, -16}}) {
            hay(at[0], at[1]);
        }
        for (int[] at : new int[][] {{29, 9}, {-28, 14}, {-20, -27}, {14, -31}, {4, 33}}) {
            empty(at[0], at[1]);
        }
    }

    /** Латки пшениці не заходять на галявину посередині й лишають стежки завширшки у два блоки. */
    private static boolean isWheat(int x, int z, double distance) {
        if (distance > 26) {
            return true;
        }
        if (distance < GLADE) {
            return false;
        }
        boolean path = Math.floorMod(x + (int) Math.round(Math.sin(z * 0.3)), 8) < 3 || Math.floorMod(z + (int) Math.round(Math.sin(x * 0.25) * 1.4), 9) < 3;
        return !path;
    }

    private void hay(int x, int z) {
        set(x, 1, z, Blocks.HAY_BLOCK);
        set(x + 1, 1, z, Blocks.HAY_BLOCK);
        set(x, 1, z + 1, Blocks.HAY_BLOCK);
        set(x, 2, z, Blocks.HAY_BLOCK);
    }

    /** Порожні жердини: тут мали стояти ті, хто обіцяв змінити сторожа. */
    private void empty(int x, int z) {
        for (int y = 0; y < 7; y++) {
            set(x, y, z, Blocks.SPRUCE_FENCE);
        }
        for (int dx = -2; dx <= 2; dx++) {
            set(x + dx, 5, z, Blocks.SPRUCE_FENCE.defaultBlockState().setValue(BlockStateProperties.EAST, dx < 2).setValue(BlockStateProperties.WEST, dx > -2));
        }
    }
}
