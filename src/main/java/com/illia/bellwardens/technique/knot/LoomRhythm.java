package com.illia.bellwardens.technique.knot;

import net.minecraft.util.Mth;

/** Ритм «Ткацького стану»: смуги підлоги двох кольорів по черзі піднімає вгору, а тоді б'є бердо. */
public final class LoomRhythm {
    public static final int PERIOD = 140;
    /** З цієї миті видно, які смуги піднімуться. */
    public static final int LIFT = 65;
    /** Скільки тіків бердо летить над підлогою після удару. */
    public static final int SWEEP = 12;
    /** Ширина смуги в блоках. */
    public static final int STRIP = 4;

    private LoomRhythm() {}

    public static int phase(int age) {
        return age % PERIOD;
    }

    public static int ticksToBeat(int age) {
        return PERIOD - phase(age);
    }

    /** Якого кольору смуги піднімаються цього разу: 0 світлі, 1 червоні. Сервер і клієнт рахують однаково. */
    public static int lifted(int age) {
        return Mth.murmurHash3Mixer(age / PERIOD + 7) & 1;
    }

    /** Колір смуги, на якій лежить точка. Відстань рахується від середини підлоги вздовж осі Z, а межі смуг збігаються з межами блоків. */
    public static int strip(double z) {
        return Math.floorMod(Mth.floor((z + STRIP / 2.0 + 0.5) / STRIP), 2);
    }

    /** Наскільки нитки піднялися: від 0 до 1. */
    public static float lift(float age) {
        return Mth.clamp((age % PERIOD - LIFT) / (PERIOD - LIFT), 0, 1);
    }
}
