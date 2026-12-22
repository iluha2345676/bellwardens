package com.illia.bellwardens.combat;

/** Вид бойового руху. Сервер лише називає його, а пози й тряску описує клієнт. */
public enum Strike {
    /** Три легкі удари комбо: справа наліво, зліва направо, випад. */
    LEFT(6), RIGHT(6), THRUST(6),
    /** Завершальні удари. */
    PUSH(9), ROUND(12), HAMMER(14),
    /** Удар у такт: коротке відлуння того самого замаху. */
    BEAT(8),
    PARRY(8),
    DODGE(8);

    /** Тривалість руху в тіках. */
    public final int duration;

    Strike(int duration) {
        this.duration = duration;
    }

    /** Легкий удар за його номером у ланцюжку, від 1. */
    static Strike light(int hit) {
        return switch ((hit - 1) % 3) {
            case 0 -> LEFT;
            case 1 -> RIGHT;
            default -> THRUST;
        };
    }
}
