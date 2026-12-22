package com.illia.bellwardens.technique.glass;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;

/** Світло навколо гравця: з ним скло сильнішає. Сервер і клієнт рахують його однаково. */
public final class LightSense {
    private static final float DARK_POWER = 0.85f;
    private static final float BRIGHT_POWER = 1.25f;

    private LightSense() {}

    /** Яскравість від 0 до 1: небо вдень або найближче джерело світла. */
    public static float brightness(Player player) {
        Level level = player.level();
        BlockPos pos = BlockPos.containing(player.getEyePosition());
        float block = level.getBrightness(LightLayer.BLOCK, pos);
        float sky = 0;
        if (level.dimensionType().hasSkyLight()) {
            float day = Mth.clamp(Mth.cos(level.getTimeOfDay(1) * Mth.TWO_PI) * 2 + 0.5f, 0, 1);
            float clouds = level.isThundering() ? 0.4f : level.isRaining() ? 0.7f : 1;
            sky = level.getBrightness(LightLayer.SKY, pos) * Mth.lerp(day * clouds, 0.25f, 1);
        }
        return Mth.clamp(Math.max(block, sky) / 15, 0, 1);
    }

    public static float power(Player player) {
        return Mth.lerp(brightness(player), DARK_POWER, BRIGHT_POWER);
    }
}
