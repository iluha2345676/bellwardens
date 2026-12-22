package com.illia.bellwardens.shard;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Знайдені уламки гравця й ті, що зараз на поясі. Зберігається разом із даними дзвонаря. */
public final class ShardBook {
    /** Наскільки дужчий дар, коли поруч на поясі сусідній уламок. */
    public static final float NEIGHBOUR = 1.5f;

    public static final Codec<ShardBook> CODEC = RecordCodecBuilder.create(i -> i.group(
            BellShard.CODEC.listOf().optionalFieldOf("found", List.of()).forGetter(b -> List.copyOf(b.found)),
            BellShard.CODEC.listOf().optionalFieldOf("worn", List.of()).forGetter(b -> List.copyOf(b.worn))
    ).apply(i, ShardBook::new));

    private final Set<BellShard> found = EnumSet.noneOf(BellShard.class);
    private final Set<BellShard> worn = EnumSet.noneOf(BellShard.class);

    public ShardBook() {}

    private ShardBook(List<BellShard> found, List<BellShard> worn) {
        this.found.addAll(found);
        this.worn.addAll(worn);
    }

    public Set<BellShard> found() {
        return Collections.unmodifiableSet(found);
    }

    public Set<BellShard> worn() {
        return Collections.unmodifiableSet(worn);
    }

    public boolean isWhole() {
        return found.size() == BellShard.values().length;
    }

    public boolean wears(BellShard shard) {
        return worn.contains(shard);
    }

    /** Сила дару: 0, якщо уламка на поясі немає, 1 або півтора поруч із сусідом. */
    public float gift(BellShard shard) {
        return !worn.contains(shard) ? 0 : worn.stream().anyMatch(shard::isNextTo) ? NEIGHBOUR : 1;
    }

    // Зміни робить лише ShardManager на сервері.

    boolean find(BellShard shard) {
        return found.add(shard);
    }

    void put(BellShard shard, boolean wear) {
        if (wear) {
            worn.add(shard);
        } else {
            worn.remove(shard);
        }
    }
}
