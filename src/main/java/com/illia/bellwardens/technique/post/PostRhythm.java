package com.illia.bellwardens.technique.post;

import net.minecraft.util.Mth;

/** Ритм «Останньої адреси»: зі стін вилітають листи, і до кінця кола кожен має дійти до адресата або до скриньки. */
public final class PostRhythm {
    public static final int PERIOD = 200;
    /** Цієї миті листи вилітають. */
    public static final int DISPATCH = 50;

    private PostRhythm() {}

    public static int phase(int age) {
        return age % PERIOD;
    }

    public static int ticksToDelivery(int age) {
        return PERIOD - phase(age);
    }

    /** Скільки часу листи вже в дорозі: від 0 до 1. */
    public static float journey(float age) {
        return Mth.clamp((age % PERIOD - DISPATCH) / (PERIOD - DISPATCH), 0, 1);
    }
}
