package com.illia.bellwardens.quest;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/** Чого просять люди. Кожне прохання веде в тиху зону, але діло там щоразу інше. */
public enum QuestKind implements StringRepresentable {
    /** Вгамувати кількох Нечутих: здолати або вислухати. */
    HUSH(0xE0705A),
    /** Знайти людину, що заблукала в тиші, і довести її назад. */
    GUIDE(0x86BEA8),
    /** Відшукати загублену річ серед клунків. */
    FIND(0xE8B45C),
    /** Розмотати всі дзвони, обмотані вовною. */
    UNWRAP(0x9FC0E0);

    public static final Codec<QuestKind> CODEC = StringRepresentable.fromEnum(QuestKind::values);
    /** Скільки різних історій має кожен вид прохання. */
    public static final int STORIES = 4;

    private final int color;

    QuestKind(int color) {
        this.color = color;
    }

    public int color() {
        return color;
    }

    /** Скільки разів треба зробити справу. */
    public int goal(int tier) {
        return switch (this) {
            case HUSH -> 2 + (tier + 1) / 2;
            case UNWRAP -> 3;
            default -> 1;
        };
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component displayName() {
        return Component.translatable("quest.bellwardens." + getSerializedName());
    }

    /** Що саме робити, одним реченням. */
    public Component task() {
        return Component.translatable("quest.bellwardens." + getSerializedName() + ".task");
    }

    /** Слова того, хто просить. */
    public Component story(int story) {
        return Component.translatable("quest.bellwardens." + getSerializedName() + "." + story);
    }
}
