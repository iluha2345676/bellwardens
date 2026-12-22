package com.illia.bellwardens.quest;

import com.illia.bellwardens.registry.ModAttachments;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.world.entity.player.Player;

/** Прохання дзвонаря: яке взято, скільки виконано й що вже взято сьогодні. Зберігається окремо від основного прогресу. */
public final class QuestLog {
    public static final Codec<QuestLog> CODEC = RecordCodecBuilder.create(i -> i.group(
            Request.CODEC.optionalFieldOf("active").forGetter(log -> Optional.ofNullable(log.active)),
            Codec.INT.optionalFieldOf("done", 0).forGetter(log -> log.done),
            Codec.LONG.optionalFieldOf("day", -1L).forGetter(log -> log.day),
            Codec.LONG.listOf().optionalFieldOf("taken", List.of()).forGetter(log -> List.copyOf(log.taken)),
            Codec.LONG.optionalFieldOf("well_day", -1L).forGetter(log -> log.wellDay)
    ).apply(i, QuestLog::new));

    private Request active;
    private int done;
    private long day;
    private final Set<Long> taken;
    private long wellDay;
    /** Коли Мокрина знову зможе допомогти. Живе лише в пам'яті. */
    private long restAt;

    public QuestLog() {
        this(Optional.empty(), 0, -1L, List.of(), -1L);
    }

    private QuestLog(Optional<Request> active, int done, long day, List<Long> taken, long wellDay) {
        this.active = active.orElse(null);
        this.done = done;
        this.day = day;
        this.taken = new HashSet<>(taken);
        this.wellDay = wellDay;
    }

    public static QuestLog get(Player player) {
        return player.getData(ModAttachments.QUESTS);
    }

    /** Взяте прохання або null. */
    public Request active() {
        return active;
    }

    void setActive(Request request) {
        active = request;
    }

    /** Скільки прохань виконано за весь час. */
    public int done() {
        return done;
    }

    int addDone() {
        return ++done;
    }

    boolean isTaken(long today, long offer) {
        return day == today && taken.contains(offer);
    }

    void take(long today, long offer) {
        if (day != today) {
            day = today;
            taken.clear();
        }
        taken.add(offer);
    }

    /** Криниця відповідає раз на день. */
    public boolean askWell(long today) {
        if (wellDay == today) {
            return false;
        }
        wellDay = today;
        return true;
    }

    /** Чи минуло досить часу від останнього перепочинку. */
    public boolean rest(long now, int pause) {
        if (now < restAt) {
            return false;
        }
        restAt = now + pause;
        return true;
    }
}
