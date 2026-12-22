package com.illia.bellwardens.data;

import com.illia.bellwardens.entity.boss.PromiseKind;
import com.illia.bellwardens.entity.unheard.UnheardKind;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Що дзвонар знає про Нечутих: кого зустрів, скількох здолав і скількох вислухав. */
public final class Bestiary {
    /** Кожен вислуханий уперше вид додає стільки до запасу відгону. */
    public static final float KINDNESS = 0.01f;
    private static final Codec<Map<UnheardKind, Integer>> COUNTS = Codec.unboundedMap(UnheardKind.CODEC, Codec.INT);
    public static final Codec<Bestiary> CODEC = RecordCodecBuilder.create(i -> i.group(
            UnheardKind.CODEC.listOf().optionalFieldOf("met", List.of()).forGetter(b -> List.copyOf(b.met)),
            COUNTS.optionalFieldOf("silenced", Map.of()).forGetter(b -> b.silenced),
            COUNTS.optionalFieldOf("heard", Map.of()).forGetter(b -> b.heard),
            Codec.unboundedMap(PromiseKind.CODEC, Codec.INT).optionalFieldOf("fulfilled", Map.of()).forGetter(b -> b.fulfilled)
    ).apply(i, Bestiary::new));

    private final Set<UnheardKind> met = EnumSet.noneOf(UnheardKind.class);
    private final Map<UnheardKind, Integer> silenced = new EnumMap<>(UnheardKind.class);
    private final Map<UnheardKind, Integer> heard = new EnumMap<>(UnheardKind.class);

    /** Скільки разів відпустили кожну велику обіцянку. */
    private final Map<PromiseKind, Integer> fulfilled = new EnumMap<>(PromiseKind.class);

    public Bestiary() {}

    private Bestiary(List<UnheardKind> met, Map<UnheardKind, Integer> silenced, Map<UnheardKind, Integer> heard, Map<PromiseKind, Integer> fulfilled) {
        this.met.addAll(met);
        this.silenced.putAll(silenced);
        this.heard.putAll(heard);
        this.fulfilled.putAll(fulfilled);
    }

    /** Повертає true, якщо це перша зустріч. */
    public boolean meet(UnheardKind kind) {
        return met.add(kind);
    }

    public boolean hasMet(UnheardKind kind) {
        return met.contains(kind);
    }

    public int metCount() {
        return met.size();
    }

    public int silenced(UnheardKind kind) {
        return silenced.getOrDefault(kind, 0);
    }

    public int heard(UnheardKind kind) {
        return heard.getOrDefault(kind, 0);
    }

    /** Скільки різних видів уже вислухано. */
    public int heardKinds() {
        return heard.size();
    }

    public int fulfilled(PromiseKind kind) {
        return fulfilled.getOrDefault(kind, 0);
    }

    public void addFulfilled(PromiseKind kind) {
        fulfilled.merge(kind, 1, Integer::sum);
    }

    public void addSilenced(UnheardKind kind) {
        meet(kind);
        silenced.merge(kind, 1, Integer::sum);
    }

    public void addHeard(UnheardKind kind) {
        meet(kind);
        heard.merge(kind, 1, Integer::sum);
    }
}
