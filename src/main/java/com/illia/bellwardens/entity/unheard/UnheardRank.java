package com.illia.bellwardens.entity.unheard;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/** П'ять рангів Нечутих: що довше мовчали про обіцянку, то важче вона звучить. */
public enum UnheardRank {
    WHISPER(10, 60, 0xCFC6AE), MURMUR(16, 80, 0x9CCBB4), CALL(24, 100, 0xE8B45C), ROAR(40, 140, 0xD9804A), DEEP(96, 180, 0x7FA8D8);

    private final int sight;
    private final int story;
    private final int color;

    UnheardRank(int sight, int story, int color) {
        this.sight = sight;
        this.story = story;
        this.color = color;
    }

    /** З якої відстані дзвонар чітко бачить таку істоту. */
    public int sight() {
        return sight;
    }

    /** Скільки тіків треба слухати її історію. */
    public int story() {
        return story;
    }

    public int color() {
        return color;
    }

    public Component displayName() {
        return Component.translatable("unheard.bellwardens.rank." + name().toLowerCase(Locale.ROOT));
    }
}
