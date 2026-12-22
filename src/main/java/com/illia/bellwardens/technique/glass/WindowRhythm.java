package com.illia.bellwardens.technique.glass;

/** Ритм «Тисячі вікон»: кожні шість секунд промінь вибирає шлях між вікнами, а тоді спалахує. */
public final class WindowRhythm {
    public static final int PERIOD = 120;
    /** З цієї миті шлях променя видно на підлозі. */
    public static final int AIM = 65;

    private WindowRhythm() {}

    public static int phase(int age) {
        return age % PERIOD;
    }

    public static int ticksToFlash(int age) {
        return PERIOD - phase(age);
    }

    /** Наскільки промінь набрав сили: 0 темно, 1 от-от спалахне. */
    public static float charge(float age) {
        return Math.clamp((age % PERIOD - AIM) / (PERIOD - AIM), 0, 1);
    }
}
