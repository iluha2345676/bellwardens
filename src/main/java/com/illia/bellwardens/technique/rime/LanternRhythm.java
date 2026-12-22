package com.illia.bellwardens.technique.rime;

import net.minecraft.util.Mth;

/**
 * Ритм «Довгої ночі». Довкола озера стоять п'ять ліхтарів, і в кожну хвилю темряви горять лише два.
 * Один із них горітиме й наступного разу, тож зволікати можна тільки там, де вгадаєш.
 */
public final class LanternRhythm {
    public static final int PERIOD = 130;
    /** З цієї миті зайві ліхтарі починають блимати. */
    public static final int WARN = 45;
    public static final int LANTERNS = 5;
    /** Доки сягає тепло ліхтаря. */
    public static final double WARMTH = 6;
    /** Як далеко ліхтарі стоять від середини. */
    private static final double RING = 14;

    private LanternRhythm() {}

    public static int phase(int age) {
        return age % PERIOD;
    }

    public static int ticksToStrike(int age) {
        return PERIOD - phase(age);
    }

    public static double x(int lantern) {
        return Math.sin(lantern * Math.PI * 2 / LANTERNS) * RING;
    }

    public static double z(int lantern) {
        return -Math.cos(lantern * Math.PI * 2 / LANTERNS) * RING;
    }

    /** Чи горить ліхтар у цю хвилю. */
    public static boolean isLit(int beat, int lantern) {
        int first = beat * 2 % LANTERNS;
        return lantern == first || lantern == (first + 2) % LANTERNS;
    }

    /** Чи гріє точку хоч один ліхтар, що горить. */
    public static boolean isWarm(int beat, double x, double z) {
        for (int i = 0; i < LANTERNS; i++) {
            if (isLit(beat, i) && Mth.square(x - x(i)) + Mth.square(z - z(i)) < WARMTH * WARMTH) {
                return true;
            }
        }
        return false;
    }

    /** Попередження від 0 до 1. */
    public static float warning(float age) {
        return Mth.clamp((age % PERIOD - WARN) / (PERIOD - WARN), 0, 1);
    }
}
