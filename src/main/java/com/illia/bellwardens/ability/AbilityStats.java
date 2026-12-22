package com.illia.bellwardens.ability;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** Числа балансу однієї здібності. Час у тіках, радіус у блоках. */
public record AbilityStats(float cost, int cooldown, int castTime, float damage, float radius, int duration) {
    public static final AbilityStats EMPTY = new AbilityStats(0, 0, 0, 0, 0, 0);

    public static final Codec<AbilityStats> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.floatRange(0, 100000).fieldOf("cost").forGetter(AbilityStats::cost),
            Codec.intRange(0, 1728000).fieldOf("cooldown").forGetter(AbilityStats::cooldown),
            Codec.intRange(0, 1200).optionalFieldOf("cast_time", 0).forGetter(AbilityStats::castTime),
            Codec.floatRange(0, 100000).optionalFieldOf("damage", 0f).forGetter(AbilityStats::damage),
            Codec.floatRange(0, 64).optionalFieldOf("radius", 0f).forGetter(AbilityStats::radius),
            Codec.intRange(0, 72000).optionalFieldOf("duration", 0).forGetter(AbilityStats::duration)
    ).apply(i, AbilityStats::new));
}
