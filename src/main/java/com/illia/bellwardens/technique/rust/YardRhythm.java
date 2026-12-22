package com.illia.bellwardens.technique.rust;

import net.minecraft.util.Mth;

/**
 * Розклад «Цвинтаря машин». Машини працюють по черзі: преси б'ють у шахи, вантаж крана описує коло,
 * а конвеєр тягне всіх до подрібнювача. Табло показує, хто наступний.
 */
public final class YardRhythm {
    public static final int PERIOD = 110;
    /** З цієї миті табло засвічує наступну машину. */
    public static final int WARN = 40;
    /** Бік однієї плити преса. */
    public static final int PLATE = 8;
    /** Кільце, яким іде вантаж крана. */
    public static final double RING_INNER = 8;
    public static final double RING_OUTER = 17;
    /** За цією лінією починається подрібнювач. */
    public static final double SHREDDER = 2;

    /** Машини в порядку розкладу. */
    public enum Machine { PRESS, CRANE, SHREDDER }

    private YardRhythm() {}

    public static int phase(int age) {
        return age % PERIOD;
    }

    public static int ticksToStrike(int age) {
        return PERIOD - phase(age);
    }

    public static Machine machine(int beat) {
        return Machine.values()[beat % 3];
    }

    /** Куди їде конвеєр: 1 на схід, -1 на захід. */
    public static int direction(int beat) {
        return beat / 3 % 2 == 0 ? 1 : -1;
    }

    /** Чи впаде плита з такими номерами. Щокола плити міняються місцями. */
    public static boolean isPressed(int beat, int column, int row) {
        return Math.floorMod(column + row + beat / 3, 2) == 0;
    }

    public static int plate(double at) {
        return (int) Math.floor((at + PLATE / 2.0) / PLATE);
    }

    public static boolean isStruck(int beat, double x, double z) {
        return switch (machine(beat)) {
            case PRESS -> isPressed(beat, plate(x), plate(z));
            case CRANE -> {
                double distance = Math.sqrt(x * x + z * z);
                yield distance > RING_INNER && distance < RING_OUTER;
            }
            case SHREDDER -> x * direction(beat) > SHREDDER;
        };
    }

    /** Попередження від 0 до 1. */
    public static float warning(float age) {
        return Mth.clamp((age % PERIOD - WARN) / (PERIOD - WARN), 0, 1);
    }
}
