package com.illia.bellwardens.shard;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/**
 * Дванадцять уламків Першого Дзвона. У кожному застрягла одна недотримана обіцянка: вона дає дар і бере за нього ціну.
 * Сусідні за номером уламки колись були одним куском, тому разом звучать сильніше.
 */
public enum BellShard implements StringRepresentable {
    DAWN(0xF2C46A), BREAD(0xD99A5C), ROAD(0xB8A27A), WELL(0x6FB6C8), LAMP(0xF0E08A), LETTER(0xE8E0CC),
    FENCE(0x9A7A58), SONG(0xC48AC0), COAT(0x8A6A9A), GAME(0x86BEA8), TOOTH(0xDCD6CC), NAME(0xE0705A);

    public static final Codec<BellShard> CODEC = StringRepresentable.fromEnum(BellShard::values);

    private final int color;

    BellShard(int color) {
        this.color = color;
    }

    public int color() {
        return color;
    }

    public boolean isNextTo(BellShard other) {
        int gap = Math.abs(ordinal() - other.ordinal());
        return gap == 1 || gap == values().length - 1;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    private Component text(String part) {
        return Component.translatable("shard.bellwardens." + getSerializedName() + part);
    }

    /** Обіцянка, яку не дотримали. */
    public Component promise() {
        return text("");
    }

    public Component gift() {
        return text(".gift");
    }

    public Component price() {
        return text(".price");
    }

    /** Де цей уламок востаннє бачили. */
    public Component place() {
        return text(".place");
    }
}
