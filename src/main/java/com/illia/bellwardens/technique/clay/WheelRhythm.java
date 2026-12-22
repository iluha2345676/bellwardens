package com.illia.bellwardens.technique.clay;

import net.minecraft.util.Mth;

/** Ритм «Гончарні велетнів»: круг стоїть, крутиться, а тоді з печі дихає жар. Сервер і клієнт рахують його однаково. */
public final class WheelRhythm {
    public static final int PERIOD = 200;
    public static final int SPIN = 60;
    public static final int HEAT = 145;
    /** У цьому радіусі від середини круга стояти безпечно. */
    public static final double CALM = 3.5;

    private WheelRhythm() {}

    public static int phase(int age) {
        return age % PERIOD;
    }

    public static boolean isSpinning(int age) {
        return phase(age) >= SPIN && phase(age) < HEAT;
    }

    public static int ticksToBreath(int age) {
        return PERIOD - phase(age);
    }

    /** Швидкість круга від 0 до 1: розгін і гальмування по секунді. */
    public static float speed(float age) {
        float phase = age % PERIOD;
        return Mth.clamp(Math.min(phase - SPIN, HEAT + 20 - phase) / 20, 0, 1);
    }

    /** Жар печі від 0 до 1: наростає перед подихом і швидко спадає після нього. */
    public static float heat(float age) {
        float phase = age % PERIOD;
        if (phase < 16 && age >= PERIOD) {
            return 1 - phase / 16;
        }
        return Mth.clamp((phase - HEAT) / (PERIOD - HEAT), 0, 1);
    }
}
