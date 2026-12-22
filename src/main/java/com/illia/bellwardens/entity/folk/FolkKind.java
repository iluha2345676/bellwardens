package com.illia.bellwardens.entity.folk;

import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/** Люди, з якими можна поговорити. Ніхто з них не вчитель: кожен робить своє ремесло й має свою причину чекати. */
public enum FolkKind implements StringRepresentable {
    /** Ливарниця. Сорок років ллє дзвони, а в один так і не наважилася вдарити. */
    ODARKA(0xE0A05A),
    /** Лічильник. Карбує на паличках прохання, щоб жодне не загубилося. */
    YUKHYM(0x86BEA8),
    /** Мотальниця. Обмотує дзвони вовною в дорогу й знає, як відпочити від шуму. */
    MOKRYNA(0xC8889A),
    /** Мандрівник із дзвоном на возі. Везе його в село, назву якого забув. */
    SAVA(0xD9B25A),
    /** Соляр. Замовк у копальні й відтоді говорить стуком. */
    HNAT(0xB8C8D0);

    /** Що ця людина може зробити для гравця. */
    public enum Service { REQUESTS, REST, WAY }

    /** Про скільки речей кожного можна розпитати. */
    public static final int TOPICS = 3;

    private final int color;

    FolkKind(int color) {
        this.color = color;
    }

    public int color() {
        return color;
    }

    public boolean offers(Service service) {
        return switch (service) {
            case REQUESTS -> this == YUKHYM || this == SAVA;
            case REST -> this == MOKRYNA;
            case WAY -> this == SAVA;
        };
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component displayName() {
        return Component.translatable("entity.bellwardens." + getSerializedName());
    }

    /** Репліка цієї людини. */
    public Component line(String key) {
        return Component.translatable("folk.bellwardens." + getSerializedName() + "." + key);
    }
}
