package com.illia.bellwardens.technique.clock;

import net.minecraft.util.Mth;

/**
 * Ритм «Тринадцятої години». Обидві стрілки рушають з однієї години в різні боки й сходяться на наступній:
 * довга мете зовнішнє коло, а коротка середину. Сервер і клієнт рахують їх однаково.
 */
public final class DialRhythm {
    public static final int PERIOD = 120;
    /** З цієї миті видно, куди підуть стрілки. */
    public static final int WARN = 50;
    /** За стільки тіків після удару стрілки доходять до місця. */
    public static final int SWEEP = 16;
    /** Межа між колом довгої стрілки та серединою короткої. */
    public static final double INNER = 11;
    private static final int HOURS = 12;

    private DialRhythm() {}

    public static int phase(int age) {
        return age % PERIOD;
    }

    public static int ticksToStrike(int age) {
        return PERIOD - phase(age);
    }

    /** На скільки годин переведе стрілки бій із цим номером. Стільки ж проходить довга, а решту кола коротка. */
    public static int arc(int beat) {
        return 5 + (Mth.murmurHash3Mixer(beat * 31 + 13) & 3);
    }

    /** Година, на якій стоять стрілки перед боєм із цим номером. */
    public static int hour(int beat) {
        int hour = 0;
        for (int i = 0; i < beat; i++) {
            hour += arc(i);
        }
        return hour % HOURS;
    }

    /** Година точки на циферблаті від 0 до 12. Дванадцята дивиться на північ. */
    public static double hourOf(double x, double z) {
        double turn = Math.atan2(x, -z) / (Math.PI * 2);
        return (turn < 0 ? turn + 1 : turn) * HOURS;
    }

    /** Скільки годин від початку руху треба пройти стрілці, щоб дістати точку. Довга йде вперед, коротка назад. */
    public static double distance(int beat, double x, double z) {
        double ahead = Mth.positiveModulo(hourOf(x, z) - hour(beat), HOURS);
        return isInner(x, z) ? HOURS - ahead : ahead;
    }

    public static boolean isInner(double x, double z) {
        return x * x + z * z < INNER * INNER;
    }

    /** Скільки годин стрілка пройде за весь бій. */
    public static int path(int beat, boolean inner) {
        return inner ? HOURS - arc(beat) : arc(beat);
    }

    /** Попередження від 0 до 1. */
    public static float warning(float age) {
        return Mth.clamp((age % PERIOD - WARN) / (PERIOD - WARN), 0, 1);
    }

    /** Частка пройденого шляху через стільки тіків після бою. */
    public static float swept(float ticks) {
        float t = Mth.clamp(ticks / SWEEP, 0, 1);
        return t * t * (3 - 2 * t);
    }
}
