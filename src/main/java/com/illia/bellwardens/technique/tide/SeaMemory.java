package com.illia.bellwardens.technique.tide;

import net.minecraft.util.Mth;

/** Ритм «Дна без моря»: море зникло, але кожні вісім секунд згадує себе. Сервер і клієнт рахують його однаково. */
public final class SeaMemory {
    public static final int PERIOD = 160;
    /** Чути наближення води. */
    public static final int WARNING = 96;
    /** Вода накриває дно й несе вгору. */
    public static final int SURGE = 120;

    private SeaMemory() {}

    public static int phase(int age) {
        return age % PERIOD;
    }

    public static boolean isFlooded(int age) {
        return phase(age) >= SURGE;
    }

    public static int ticksToEbb(int age) {
        return PERIOD - phase(age);
    }

    /** Скільки води видно: 0 сухо, 1 море повернулося повністю. */
    public static float level(float age) {
        float phase = age % PERIOD;
        if (phase < 10 && age >= PERIOD) {
            return 1 - phase / 10;
        }
        float rise = Mth.clamp((phase - WARNING) / (SURGE - WARNING), 0, 1);
        return rise * rise;
    }
}
