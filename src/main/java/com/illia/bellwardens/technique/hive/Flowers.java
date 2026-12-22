package com.illia.bellwardens.technique.hive;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Пошук квітів навколо пасічника. */
public final class Flowers {
    private static final int HEIGHT = 2;

    private Flowers() {}

    /** Не більше за limit квітів у квадраті з такою половиною сторони. */
    public static List<Vec3> near(Level level, BlockPos center, int radius, int limit) {
        List<Vec3> found = new ArrayList<>();
        for (BlockPos pos : BlockPos.withinManhattan(center, radius, HEIGHT, radius)) {
            if (level.getBlockState(pos).is(BlockTags.FLOWERS)) {
                found.add(Vec3.atCenterOf(pos));
                if (found.size() >= limit) {
                    break;
                }
            }
        }
        return found;
    }
}
