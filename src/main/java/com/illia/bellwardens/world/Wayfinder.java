package com.illia.bellwardens.world;

import com.illia.bellwardens.Bellwardens;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;

/** Підказує дорогу до найближчого місця з історією: словами, без мапи й точних чисел. */
public final class Wayfinder {
    public static final List<String> PLACES = List.of("foundry", "bell_wagon", "waiting_house", "word_well", "salt_echo");
    private static final int CHUNKS = 48;
    private static final int NEAR = 100;
    private static final String[] SIDES = {"south", "south_west", "west", "north_west", "north", "north_east", "east", "south_east"};

    private Wayfinder() {}

    /** Щодня радять інше місце, але лише таке, що далі за сто блоків. */
    public static boolean tell(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos from = player.blockPosition();
        int day = (int) (level.getDayTime() / 24000 % PLACES.size());
        for (int i = 0; i < PLACES.size(); i++) {
            String place = PLACES.get((day + i) % PLACES.size());
            BlockPos found = level.findNearestMapStructure(TagKey.create(Registries.STRUCTURE, Bellwardens.id(place)), from, CHUNKS, false);
            if (found != null && flat(from, found) > NEAR) {
                player.sendSystemMessage(describe(from, found, place));
                return true;
            }
        }
        player.sendSystemMessage(Component.translatable("message.bellwardens.way_none"));
        return false;
    }

    public static double flat(BlockPos from, BlockPos to) {
        return Math.hypot(to.getX() - from.getX(), to.getZ() - from.getZ());
    }

    public static Component describe(BlockPos from, BlockPos to, String place) {
        int steps = Math.max(1, (int) Math.round(flat(from, to) / 50)) * 50;
        return Component.translatable("message.bellwardens.way", Component.translatable("place.bellwardens." + place), side(from, to), steps);
    }

    /** Сторона світу словами. */
    public static Component side(BlockPos from, BlockPos to) {
        double angle = Mth.atan2(-(to.getX() - from.getX()), to.getZ() - from.getZ());
        return Component.translatable("side.bellwardens." + SIDES[Math.floorMod((int) Math.round(angle / Mth.HALF_PI * 2), 8)]);
    }
}
