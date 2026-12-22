package com.illia.bellwardens.ability;

import com.illia.bellwardens.config.ServerConfig;
import com.illia.bellwardens.data.WardenData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Усе, що здібності треба знати в мить спрацювання. Power враховує стан ладу, наприклад висоту припливу. */
public record AbilityContext(ServerPlayer player, ServerLevel level, AbilityStats stats, float power) {
    /** Готова шкода з урахуванням виходу гравця й конфігу. */
    public float damage() {
        return stats.damage() * power * WardenData.get(player).output()
                * ServerConfig.DAMAGE_MULTIPLIER.get().floatValue();
    }

    public float radius() {
        return stats.radius() * power;
    }
}
