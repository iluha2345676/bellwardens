package com.illia.bellwardens.data;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/** Ранги дзвонаря. Ранг визначає рівень, тому окремо не зберігається. */
public enum Rank {
    APPRENTICE(1),
    HERALD(10),
    RINGER(25),
    ELDER(45),
    VOICE(70);

    private final int minLevel;

    Rank(int minLevel) {
        this.minLevel = minLevel;
    }

    /** Найвищий ранг, доступний на цьому рівні. */
    public static Rank forLevel(int level) {
        Rank result = APPRENTICE;
        for (Rank rank : values()) {
            if (level >= rank.minLevel) {
                result = rank;
            }
        }
        return result;
    }

    /** Наскільки пройдено шлях від цього рангу до наступного: від 0 до 1. Останній ранг росте до сотого рівня. */
    public float progress(int level) {
        int next = ordinal() + 1 < values().length ? values()[ordinal() + 1].minLevel : 100;
        return Math.clamp((float) (level - minLevel) / (next - minLevel), 0f, 1f);
    }

    public Component displayName() {
        return Component.translatable("rank.bellwardens." + name().toLowerCase(Locale.ROOT));
    }
}
