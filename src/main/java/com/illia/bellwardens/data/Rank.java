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

    public Component displayName() {
        return Component.translatable("rank.bellwardens." + name().toLowerCase(Locale.ROOT));
    }
}
