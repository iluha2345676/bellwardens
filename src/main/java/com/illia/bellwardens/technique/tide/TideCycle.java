package com.illia.bellwardens.technique.tide;

import com.illia.bellwardens.expanse.ExpanseDimension;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

/** Припливний ритм: рівень води у світі ладу піднімається й спадає за 40 секунд. Сервер і клієнт рахують його однаково. */
public final class TideCycle {
    public static final int PERIOD = 800;

    private TideCycle() {}

    /** Рівень від 0 (відплив) до 1 (приплив). */
    public static float height(Level level, float partialTick) {
        if (ExpanseDimension.is(level)) {
            return 1;
        }
        float phase = (level.getGameTime() % PERIOD + partialTick) / PERIOD;
        return 0.5f + 0.5f * Mth.sin(phase * Mth.TWO_PI);
    }

    /** Приплив: здібності сильніші й ширші. Відплив: дешевші та швидше готові. У власному обширі вода завжди висока. */
    public static boolean isHigh(Level level) {
        return ExpanseDimension.is(level) || level.getGameTime() % PERIOD < PERIOD / 2;
    }

    /** Чи діють знижки відпливу. В обширі вони поєднуються із силою припливу. */
    public static boolean isLow(Level level) {
        return ExpanseDimension.is(level) || !isHigh(level);
    }
}
