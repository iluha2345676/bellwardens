package com.illia.bellwardens.expanse;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.ability.AbilityStats;
import com.illia.bellwardens.ability.AbilityStatsLoader;
import com.illia.bellwardens.technique.Attunement;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Вид обширу: як виглядає місцевість і що в ній діє. Числа лежать у ability_stats/expanse_&lt;лад&gt;.json. */
public abstract class ExpanseType {
    private final Attunement attunement;

    protected ExpanseType(Attunement attunement) {
        this.attunement = attunement;
    }

    public final Attunement attunement() {
        return attunement;
    }

    /** Витрата, вигорання (cooldown), тривалість жесту, шкода, радіус захоплення й тривалість. */
    public final AbilityStats stats() {
        return AbilityStatsLoader.get(Bellwardens.id("expanse_" + attunement.getSerializedName()));
    }

    /** Будує місцевість і прибирає сліди попереднього бою. */
    public abstract void build(ServerLevel level, BlockPos center);

    /** Обшир щойно відкрився або перейшов до цього господаря: час поставити його сутності. */
    public void begin(Expanse expanse) {}

    /** Правила обширу. Під час зіткнення не викликається. */
    public abstract void tick(Expanse expanse);

    /** Скільки тіків лишилося до гарантованого удару. */
    public abstract int ticksToStrike(int age);
}
