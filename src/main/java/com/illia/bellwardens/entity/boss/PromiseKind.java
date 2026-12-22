package com.illia.bellwardens.entity.boss;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;

/**
 * П'ять великих обіцянок. Їх дала не одна людина, а ціла громада, і забула теж разом. Тому кожна виросла
 * у вартового свого місця й несе це місце в собі як обшир.
 */
public enum PromiseKind implements StringRepresentable {
    FIELD_WATCH(420, 10, 0.25, 1.4f, 4.2f, 0xE8B45C),
    FAIR(460, 10, 0.23, 2.6f, 3.6f, 0xE0705A),
    CLASSROOM(500, 11, 0.22, 2.2f, 3.6f, 0x86BEA8),
    SWITCHMAN(540, 12, 0.25, 1.8f, 4.6f, 0xD9803A),
    SILENT(760, 13, 0.21, 2.6f, 6.4f, 0x9FC0E0);

    public static final Codec<PromiseKind> CODEC = StringRepresentable.fromEnum(PromiseKind::values);

    private final double health;
    private final double damage;
    private final double speed;
    private final float width;
    private final float height;
    private final int color;

    PromiseKind(double health, double damage, double speed, float width, float height, int color) {
        this.health = health;
        this.damage = damage;
        this.speed = speed;
        this.width = width;
        this.height = height;
        this.color = color;
    }

    public float width() {
        return width;
    }

    public float height() {
        return height;
    }

    public int color() {
        return color;
    }

    public AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, health).add(Attributes.ATTACK_DAMAGE, damage)
                .add(Attributes.MOVEMENT_SPEED, speed).add(Attributes.FOLLOW_RANGE, 64).add(Attributes.ARMOR, 6)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.STEP_HEIGHT, 1.6);
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component displayName() {
        return Component.translatable("entity.bellwardens." + getSerializedName());
    }

    private Component text(String part) {
        return Component.translatable("promise.bellwardens." + getSerializedName() + "." + part);
    }

    /** Обіцянка, яку забула громада. */
    public Component promise() {
        return text("promise");
    }

    /** Назва обширу, який бос носить у собі. */
    public Component expanseName() {
        return text("expanse");
    }

    /** Як із ним битися. */
    public Component habit() {
        return text("habit");
    }
}
