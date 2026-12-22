package com.illia.bellwardens.data;

import com.illia.bellwardens.Bellwardens;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Вузли загального дерева навичок. Координати x та y від 0 до 100 задають місце у кодексі. */
public enum SkillNode {
    FIRST_TOLL(null, 1, 50, 88, Bonus.MAX_ENERGY, 0.05f),

    DEEP_BREATH(FIRST_TOLL, 1, 22, 68, Bonus.MAX_ENERGY, 0.15f),
    STEADY_FLOW(DEEP_BREATH, 2, 10, 42, Bonus.REGEN, 0.20f),
    STILL_WATER(DEEP_BREATH, 2, 31, 40, Bonus.EXHAUSTION, -0.40f),
    SECOND_WELL(STEADY_FLOW, 4, 18, 14, Bonus.MAX_ENERGY, 0.25f),

    TEMPERED_HANDS(FIRST_TOLL, 1, 50, 62, Bonus.REINFORCE_POWER, 0.25f),
    LIGHT_STEP(TEMPERED_HANDS, 2, 43, 36, Bonus.REINFORCE_COST, -0.25f),
    BRONZE_BONES(TEMPERED_HANDS, 2, 58, 36, Bonus.REINFORCE_POWER, 0.25f),
    BELL_HEART(BRONZE_BONES, 4, 50, 12, Bonus.REINFORCE_POWER, 0.50f),

    QUIET_EAR(FIRST_TOLL, 1, 78, 68, Bonus.MEDITATION_REGEN, 0.50f),
    LONG_MEMORY(QUIET_EAR, 2, 70, 40, Bonus.XP, 0.15f),
    LONG_SILENCE(QUIET_EAR, 2, 90, 42, Bonus.MEDITATION_XP, 0.50f),
    LISTENER(LONG_SILENCE, 4, 82, 14, Bonus.REGEN, 0.30f);

    /** Що саме змінює вузол. Усі надбавки одного виду додаються. */
    public enum Bonus { MAX_ENERGY, REGEN, EXHAUSTION, REINFORCE_POWER, REINFORCE_COST, MEDITATION_REGEN, MEDITATION_XP, XP }

    private final SkillNode parent;
    private final int cost;
    private final int x;
    private final int y;
    private final Bonus bonus;
    private final float value;
    private final ResourceLocation id = Bellwardens.id(name().toLowerCase(Locale.ROOT));

    SkillNode(SkillNode parent, int cost, int x, int y, Bonus bonus, float value) {
        this.parent = parent;
        this.cost = cost;
        this.x = x;
        this.y = y;
        this.bonus = bonus;
        this.value = value;
    }

    public SkillNode parent() {
        return parent;
    }

    public int cost() {
        return cost;
    }

    public int x() {
        return x;
    }

    public int y() {
        return y;
    }

    public Bonus bonus() {
        return bonus;
    }

    public float value() {
        return value;
    }

    public ResourceLocation id() {
        return id;
    }

    public Component displayName() {
        return Component.translatable("skill.bellwardens." + id.getPath());
    }

    /** Опис дії з числом, наприклад «Запас відгону: +15%». */
    public Component effect() {
        String percent = (value > 0 ? "+" : "") + Math.round(value * 100) + "%";
        return Component.translatable("bonus.bellwardens." + bonus.name().toLowerCase(Locale.ROOT), percent);
    }
}
