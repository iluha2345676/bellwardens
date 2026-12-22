package com.illia.bellwardens.expanse;

import com.illia.bellwardens.Bellwardens;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Порожній вимір для обширів. Кожен обшир займає власну ділянку, далеко від сусідніх. */
public final class ExpanseDimension {
    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, Bellwardens.id("expanse"));
    /** Радіус, у межах якого можна ходити. Далі стоїть невидима стіна. */
    public static final int RADIUS = 24;
    public static final int FLOOR = 64;
    public static final int CEILING = 104;

    private static final int SPACING = 512;
    private static final TicketType<ChunkPos> TICKET =
            TicketType.create("bellwardens_expanse", Comparator.comparingLong(ChunkPos::toLong));

    private ExpanseDimension() {}

    public static boolean is(Level level) {
        return level.dimension() == KEY;
    }

    /** Вимір або null, якщо датапак його прибрав. */
    public static ServerLevel level(MinecraftServer server) {
        return server.getLevel(KEY);
    }

    public static BlockPos center(int plot) {
        return new BlockPos(plot * SPACING + 8, FLOOR, 8);
    }

    /** Увесь об'єм ділянки, в якому можуть бути учасники та їхні речі. */
    public static AABB bounds(BlockPos center) {
        return new AABB(center.getX() - RADIUS - 8, FLOOR - 40, center.getZ() - RADIUS - 8,
                center.getX() + RADIUS + 8, CEILING + 20, center.getZ() + RADIUS + 8);
    }

    public static boolean isInside(BlockPos center, Vec3 position) {
        double dx = position.x - center.getX() - 0.5;
        double dz = position.z - center.getZ() - 0.5;
        return dx * dx + dz * dz < (RADIUS + 0.8) * (RADIUS + 0.8) && position.y > FLOOR - 8 && position.y < CEILING;
    }

    /** Тримає чанки завантаженими, поки обшир відкритий. У збереження світу такі квитки не потрапляють. */
    static void hold(ServerLevel level, ChunkPos chunk, int distance) {
        level.getChunkSource().addRegionTicket(TICKET, chunk, distance, chunk);
    }

    static void release(ServerLevel level, ChunkPos chunk, int distance) {
        level.getChunkSource().removeRegionTicket(TICKET, chunk, distance, chunk);
    }
}
