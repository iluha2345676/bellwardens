package com.illia.bellwardens.technique.tide;

import com.illia.bellwardens.expanse.ExpanseDimension;
import com.illia.bellwardens.expanse.ExpanseTerrain;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BaseCoralFanBlock;
import net.minecraft.world.level.block.BaseCoralPlantBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Будує «Дно без моря»: піщані хвилі, мертвий корал, розбитий дзвін і чотири кораблі на якірних ланцюгах. */
final class SeabedTerrain extends ExpanseTerrain {
    /** Де ланцюги торкаються дна, відносно центру. */
    static final List<BlockPos> CHAINS = List.of(new BlockPos(11, 0, -7), new BlockPos(-13, 0, -4),
            new BlockPos(6, 0, 14), new BlockPos(-8, 0, 12));

    private static final int HULL = 17;

    @Override
    protected void compose() {
        floor();
        bell(0, -17);
        for (int i = 0; i < CHAINS.size(); i++) {
            ship(CHAINS.get(i), i % 2 == 0, HULL + i % 3 * 2);
        }
        ribs(15, 6);
        ribs(-16, 3);
    }

    private static int height(int x, int z) {
        double dunes = 1.3 * Math.sin(x * 0.21 + 1) * Math.cos(z * 0.17) + 0.8 * Math.sin(x * 0.09 - z * 0.13);
        double edge = Math.max(0, Math.sqrt(x * x + z * z) - ExpanseDimension.RADIUS);
        return (int) Math.round(dunes + edge * 0.45 * (0.6 + 0.4 * Math.sin(Math.atan2(z, x) * 5)));
    }

    private void floor() {
        for (int x = -VISIBLE_RADIUS; x <= VISIBLE_RADIUS; x++) {
            for (int z = -VISIBLE_RADIUS; z <= VISIBLE_RADIUS; z++) {
                double distance = Math.sqrt(x * x + z * z);
                if (distance > VISIBLE_RADIUS) {
                    continue;
                }
                int top = height(x, z);
                for (int y = top - 4; y < top; y++) {
                    set(x, y, z, y == top - 1 ? Blocks.SANDSTONE.defaultBlockState() : Blocks.DEEPSLATE.defaultBlockState());
                }
                set(x, top, z, ground(x, z));
                decorate(x, top + 1, z);
                boundary(x, z, top);
            }
        }
    }

    private static BlockState ground(int x, int z) {
        double patch = Math.sin(x * 0.33 + z * 0.12) + Math.sin(z * 0.29 - x * 0.08 + 2);
        int roll = hash(x, z) % 100;
        if (roll < 1) {
            return Blocks.SEA_LANTERN.defaultBlockState();
        }
        if (patch > 1.1) {
            return (roll < 45 ? Blocks.DEAD_BRAIN_CORAL_BLOCK : roll < 75 ? Blocks.DEAD_BUBBLE_CORAL_BLOCK : Blocks.MUD).defaultBlockState();
        }
        if (patch < -1.0) {
            return (roll < 60 ? Blocks.GRAVEL : roll < 80 ? Blocks.PRISMARINE : Blocks.MUD).defaultBlockState();
        }
        return (roll < 88 ? Blocks.SAND : Blocks.GRAVEL).defaultBlockState();
    }

    private void decorate(int x, int y, int z) {
        int roll = hash(x + 500, z - 300) % 1000;
        if (x % 7 == 0 && z % 7 == 0) {
            light(x, y + 2, z, 9);
        }
        if (roll < 22) {
            set(x, y, z, Blocks.DEAD_FIRE_CORAL.defaultBlockState().setValue(BaseCoralPlantBlock.WATERLOGGED, false));
        } else if (roll < 48) {
            set(x, y, z, Blocks.DEAD_HORN_CORAL_FAN.defaultBlockState().setValue(BaseCoralFanBlock.WATERLOGGED, false));
        }
    }

    /** Напівзанурений у пісок мідний дзвін із тріщиною, крізь яку видно світло. */
    private void bell(int cx, int cz) {
        int[] radii = {5, 5, 4, 4, 4, 3, 2};
        int base = height(cx, cz);
        for (int y = 0; y < radii.length; y++) {
            int r = radii[y];
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    double d = Math.sqrt(x * x + z * z);
                    boolean wall = y == radii.length - 1 ? d < r + 0.4 : d < r + 0.4 && d > r - 0.7;
                    boolean crack = z > 0 && Math.abs(x - (y % 3 - 1)) < 1 && y < 6;
                    if (wall && !crack) {
                        int roll = hash(cx + x + y * 31, cz + z) % 10;
                        set(cx + x, base + y, cz + z, (roll < 5 ? Blocks.OXIDIZED_COPPER : roll < 8
                                ? Blocks.WEATHERED_COPPER : Blocks.OXIDIZED_CUT_COPPER).defaultBlockState());
                    }
                }
            }
        }
        set(cx, base + 7, cz, Blocks.OXIDIZED_CUT_COPPER.defaultBlockState());
        set(cx, base + 1, cz, Blocks.OCHRE_FROGLIGHT.defaultBlockState());
        set(cx, base + 2, cz, Blocks.OCHRE_FROGLIGHT.defaultBlockState());
    }

    /** Корабель кілем донизу. Ланцюг іде від кіля до якоря на дні. */
    private void ship(BlockPos chain, boolean alongX, int keel) {
        int[] lengths = {5, 7, 8, 8};
        int[] widths = {0, 1, 2, 3};
        for (int layer = 0; layer < lengths.length; layer++) {
            for (int along = -lengths[layer]; along <= lengths[layer]; along++) {
                // Ніс і корма звужуються.
                int width = Math.min(widths[layer], lengths[layer] - Math.abs(along) + (layer > 1 ? 1 : 0));
                for (int across = -width; across <= width; across++) {
                    boolean shell = layer < 3 || Math.abs(across) == width || Math.abs(along) == lengths[layer];
                    if (!shell) {
                        continue;
                    }
                    BlockState wood = layer == 3 ? Blocks.OXIDIZED_CUT_COPPER.defaultBlockState()
                            : hash(along * 3 + layer, across + keel) % 6 == 0 ? Blocks.SPRUCE_PLANKS.defaultBlockState()
                            : Blocks.DARK_OAK_PLANKS.defaultBlockState();
                    set(chain.getX() + (alongX ? along : across), keel + layer, chain.getZ() + (alongX ? across : along), wood);
                }
            }
        }
        int bottom = height(chain.getX(), chain.getZ()) + 1;
        for (int y = bottom + 1; y < keel; y++) {
            set(chain.getX(), y, chain.getZ(), Blocks.CHAIN.defaultBlockState());
        }
        // Якір: веретено й дві лапи.
        set(chain.getX(), bottom, chain.getZ(), Blocks.OXIDIZED_COPPER.defaultBlockState());
        for (Direction side : alongX ? new Direction[] {Direction.EAST, Direction.WEST} : new Direction[] {Direction.NORTH, Direction.SOUTH}) {
            int x = chain.getX() + side.getStepX();
            int z = chain.getZ() + side.getStepZ();
            set(x, height(x, z) + 1, z, Blocks.OXIDIZED_CUT_COPPER_SLAB.defaultBlockState());
        }
        for (int side = -1; side <= 1; side += 2) {
            int x = chain.getX() + (alongX ? side * 5 : 0);
            int z = chain.getZ() + (alongX ? 0 : side * 5);
            set(x, keel - 1, z, Blocks.CHAIN.defaultBlockState());
            set(x, keel - 2, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }
    }

    /** Ребра давно розбитого судна. */
    private void ribs(int cx, int cz) {
        BlockState beam = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState();
        for (int i = 0; i < 4; i++) {
            int z = cz + i * 2 - 3;
            int ground = height(cx, z);
            set(cx, ground + 1, z, beam.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
            for (int side = -1; side <= 1; side += 2) {
                int tall = 3 + hash(i, side + cx) % 2;
                set(cx + side, ground + 1, z, beam.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
                for (int y = 1; y <= tall; y++) {
                    set(cx + side * 2, ground + y, z, beam);
                }
            }
        }
    }
}
