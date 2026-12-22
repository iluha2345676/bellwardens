package com.illia.bellwardens.vow;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/** Шість обітниць. Кожна є обіцянкою комусь, має умову й додає сили, що росте з кожним дотриманим днем. */
public enum Vow implements StringRepresentable {
    /** Світло у вікні: не стояти довго в темряві. Швидше повертається відгін. */
    LANTERN(0xF0B04E, 0.15f, 0.25f, 0.35f),
    /** В очі: не бити зброєю того, хто не дивиться на тебе. Сильніші удари. */
    EYES(0x8FD6D2, 0.08f, 0.14f, 0.20f),
    /** Хліб на двох: не їсти наодинці. Більше здоров'я. */
    BREAD(0xD8A25E, 4, 6, 8),
    /** Додому до смерку: щовечора бути біля дзвона, при якому дано слово. Більший запас відгону. */
    HOME(0xB8693C, 0.10f, 0.15f, 0.20f),
    /** Не першим: не нападати на того, хто не нападав. Менша отримана шкода. */
    PATIENCE(0x7FB4D9, 0.06f, 0.10f, 0.14f),
    /** Дерево щодня: до смерку посадити саджанець. Коротші перезарядки. */
    TREE(0x7FAE5A, 0.06f, 0.10f, 0.14f);

    public static final Codec<Vow> CODEC = StringRepresentable.fromEnum(Vow::values);
    public static final int TIERS = 3;

    private final int color;
    private final float[] boons;

    Vow(int color, float... boons) {
        this.color = color;
        this.boons = boons;
    }

    public int color() {
        return color;
    }

    /** Винагорода на вказаному щаблі, від 1 до 3. */
    public float boon(int tier) {
        return boons[tier - 1];
    }

    /** Чи перевіряють цю обітницю щовечора, а не щомиті. */
    public boolean isDaily() {
        return this == HOME || this == TREE;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component displayName() {
        return Component.translatable("vow.bellwardens." + getSerializedName());
    }

    /** Кому дано слово й що саме обіцяно. */
    public Component promise() {
        return Component.translatable("vow.bellwardens." + getSerializedName() + ".promise");
    }

    /** Коли рветься пасмо. */
    public Component condition() {
        return Component.translatable("vow.bellwardens." + getSerializedName() + ".condition");
    }

    public Component reward(int tier) {
        return Component.translatable("vow.bellwardens." + getSerializedName() + ".reward", amount(tier));
    }

    /** Найкоротший підпис винагороди першого дня, щоб умістився на бирці. */
    public Component brief() {
        return Component.translatable("vow.bellwardens." + getSerializedName() + ".brief", amount(1));
    }

    private String amount(int tier) {
        float value = boon(tier);
        return this == BREAD ? String.valueOf(Math.round(value / 2)) : Math.round(value * 100) + "%";
    }
}
