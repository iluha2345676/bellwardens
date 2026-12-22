package com.illia.bellwardens.expanse;

import com.illia.bellwardens.entity.boss.PromiseKind;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Яку місцевість будує кожен бос. */
final class BossTerrains {
    private BossTerrains() {}

    static void build(PromiseKind kind, ServerLevel level, BlockPos center) {
        ExpanseTerrain terrain = switch (kind) {
            case FIELD_WATCH -> new FieldTerrain();
            case FAIR -> new FairTerrain();
            case CLASSROOM -> new ClassroomTerrain();
            case SWITCHMAN -> new StationTerrain();
            case SILENT -> new SilentTerrain();
        };
        terrain.build(level, center);
    }
}
