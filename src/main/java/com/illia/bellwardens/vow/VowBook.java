package com.illia.bellwardens.vow;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.GlobalPos;

/** Усі обітниці гравця: дані, додержані й порушені. Зберігається разом із даними дзвонаря. */
public final class VowBook {
    public static final int DAY = 24000;
    public static final int STRANDS = 3;
    /** Скільки зарубок лишає одна обітниця, якщо додержати її кілька разів. */
    public static final int MAX_NOTCHES = 3;

    /** Обітниця, яку гравець зараз тримає. Мотузка має три пасма, strain показує, як довго триває спокуса. */
    public record Held(int ticks, int strands, GlobalPos bell, boolean done, int strain, boolean danger) {
        static final Codec<Held> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.fieldOf("ticks").forGetter(Held::ticks),
                Codec.INT.fieldOf("strands").forGetter(Held::strands),
                GlobalPos.CODEC.fieldOf("bell").forGetter(Held::bell),
                Codec.BOOL.optionalFieldOf("done", false).forGetter(Held::done),
                Codec.INT.optionalFieldOf("strain", 0).forGetter(Held::strain),
                Codec.BOOL.optionalFieldOf("danger", false).forGetter(Held::danger)
        ).apply(i, Held::new));

        public static Held fresh(GlobalPos bell) {
            return new Held(0, STRANDS, bell, false, 0, false);
        }

        /** Щабель винагороди: по одному за кожен дотриманий день. */
        public int tier() {
            return Math.min(Vow.TIERS, 1 + ticks / DAY);
        }

        Held aged(int by) {
            // Кожен дотриманий день сплітає одне порване пасмо.
            int healed = ticks / DAY < (ticks + by) / DAY ? Math.min(STRANDS, strands + 1) : strands;
            return new Held(ticks + by, healed, bell, done, strain, danger);
        }

        Held torn() {
            return new Held(ticks, strands - 1, bell, done, 0, danger);
        }

        Held withDone(boolean value) {
            return new Held(ticks, strands, bell, value, strain, danger);
        }

        Held strained(int value) {
            return new Held(ticks, strands, bell, done, value, danger);
        }

        Held endangered(boolean value) {
            return new Held(ticks, strands, bell, done, strain, value);
        }
    }

    public static final Codec<VowBook> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.unboundedMap(Vow.CODEC, Held.CODEC).optionalFieldOf("held", Map.of()).forGetter(b -> b.held),
            Codec.unboundedMap(Vow.CODEC, Codec.INT).optionalFieldOf("notches", Map.of()).forGetter(b -> b.notches),
            Codec.unboundedMap(Vow.CODEC, Codec.INT).optionalFieldOf("rest", Map.of()).forGetter(b -> b.rest),
            Vow.CODEC.listOf().optionalFieldOf("broken", List.of()).forGetter(b -> b.broken)
    ).apply(i, VowBook::new));

    private final Map<Vow, Held> held = new EnumMap<>(Vow.class);
    private final Map<Vow, Integer> notches = new EnumMap<>(Vow.class);
    /** Скільки тіків таку саму обітницю ще не можна дати знову. */
    private final Map<Vow, Integer> rest = new EnumMap<>(Vow.class);
    /** Порушені слова, які ще ходять за гравцем. */
    private final List<Vow> broken = new ArrayList<>();

    // Тимчасове: у файл не пишеться.
    private final Map<Vow, Long> graceUntil = new EnumMap<>(Vow.class);
    private long lastDusk = Long.MIN_VALUE;
    private int wordDelay = 100;

    public VowBook() {}

    private VowBook(Map<Vow, Held> held, Map<Vow, Integer> notches, Map<Vow, Integer> rest, List<Vow> broken) {
        this.held.putAll(held);
        this.notches.putAll(notches);
        this.rest.putAll(rest);
        this.broken.addAll(broken);
    }

    public Map<Vow, Held> held() {
        return Collections.unmodifiableMap(held);
    }

    public Held get(Vow vow) {
        return held.get(vow);
    }

    public List<Vow> broken() {
        return Collections.unmodifiableList(broken);
    }

    public int notches(Vow vow) {
        return notches.getOrDefault(vow, 0);
    }

    public int notches() {
        return notches.values().stream().mapToInt(Integer::intValue).sum();
    }

    public int rest(Vow vow) {
        return rest.getOrDefault(vow, 0);
    }

    /** Винагорода, яка діє зараз. Поки порушене слово ходить поруч, мовчать усі. */
    public float boon(Vow vow) {
        Held own = held.get(vow);
        return own == null || !broken.isEmpty() ? 0 : vow.boon(own.tier());
    }

    // Зміни роблять лише VowManager і WardenData на сервері.

    void put(Vow vow, Held value) {
        held.put(vow, value);
    }

    void remove(Vow vow, int restTicks) {
        held.remove(vow);
        if (restTicks > 0) {
            rest.put(vow, restTicks);
        }
    }

    void addNotch(Vow vow, int by) {
        notches.put(vow, Math.clamp(notches(vow) + by, 0, MAX_NOTCHES));
    }

    void addBroken(Vow vow) {
        broken.add(vow);
        wordDelay = 100;
    }

    boolean settle(Vow vow) {
        return broken.remove(vow);
    }

    void tickRest(int by) {
        rest.replaceAll((vow, ticks) -> ticks - by);
        rest.values().removeIf(ticks -> ticks <= 0);
    }

    boolean hasGrace(Vow vow, long now) {
        return now < graceUntil.getOrDefault(vow, 0L);
    }

    void grantGrace(Vow vow, long until) {
        graceUntil.put(vow, until);
    }

    /** Повертає true, якщо від минулої перевірки настав новий вечір. */
    boolean passDusk(long dusk) {
        boolean passed = lastDusk != Long.MIN_VALUE && dusk > lastDusk;
        lastDusk = dusk;
        return passed;
    }

    /** Відлік до появи порушеного слова. */
    boolean tickWord(int by, int next) {
        wordDelay -= by;
        if (wordDelay > 0) {
            return false;
        }
        wordDelay = next;
        return true;
    }

    /** Безголосий більше не має голосу, щоб тримати слово. */
    public void clearHeld() {
        held.clear();
    }
}
