package com.illia.bellwardens.item;

import com.illia.bellwardens.registry.ModComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Вітер для флюгера. Напрям однаковий для всіх гравців світу й повільно мандрує, тож клієнт рахує його сам. */
public final class Wind {
    private static final int SHIFT = 240;
    private static final int TURN = 40;

    private Wind() {}

    /** Напрям вітру в градусах, як поворот гравця. Повернутий гравцем вітер важливіший. */
    public static float yaw(Level level, ItemStack vane) {
        long time = level.getGameTime();
        if (vane.has(ModComponents.WIND) && time < vane.getOrDefault(ModComponents.UNTIL, 0L)) {
            return vane.get(ModComponents.WIND);
        }
        long step = time / SHIFT;
        float turn = Math.min(1, (float) (time % SHIFT) / TURN);
        return Mth.rotLerp(turn, direction(step - 1), direction(step));
    }

    /** Наскільки погляд збігається з вітром: 1 за вітром, -1 проти вітру. */
    public static float along(float look, float wind) {
        return Mth.cos((look - wind) * Mth.DEG_TO_RAD);
    }

    private static float direction(long step) {
        return Mth.wrapDegrees((step * 2654435761L >>> 7) % 360);
    }
}
