package com.illia.bellwardens.entity.unheard;

import com.mojang.serialization.Codec;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

/** П'ятнадцять Нечутих. Кожен є чиєюсь забутою обіцянкою, що сховалася в побутовій речі, і кожен просить своє. */
public enum UnheardKind implements StringRepresentable {
    MATCH(UnheardRank.WHISPER, 10, 2, 0.31, 0.5f, 1.1f, 1, () -> Ingredient.of(ItemTags.COALS)),
    MITTEN(UnheardRank.WHISPER, 14, 2, 0.3, 0.7f, 0.8f, 1, () -> Ingredient.of(ItemTags.WOOL)),
    KEY(UnheardRank.WHISPER, 10, 3, 0.3, 0.6f, 0.7f, 1, () -> Ingredient.of(ItemTags.WOODEN_DOORS)),
    INKWELL(UnheardRank.MURMUR, 24, 3, 0.25, 0.9f, 1.2f, 2, () -> Ingredient.of(Items.PAPER)),
    ROCKING_CHAIR(UnheardRank.MURMUR, 30, 5, 0.25, 1, 1.7f, 1, () -> Ingredient.of(ItemTags.WOOL_CARPETS)),
    KITE(UnheardRank.MURMUR, 20, 4, 0.3, 1.1f, 1, 2, () -> Ingredient.of(Items.STRING)),
    CAROUSEL_HORSE(UnheardRank.CALL, 50, 6, 0.36, 1.1f, 2, 3, () -> Ingredient.of(Items.SUGAR)),
    KETTLE(UnheardRank.CALL, 55, 5, 0.22, 1.2f, 1.6f, 3, () -> Ingredient.of(Items.SWEET_BERRIES)),
    WARDROBE(UnheardRank.CALL, 70, 6, 0.24, 1.3f, 2.4f, 2, () -> Ingredient.of(Items.TORCH)),
    LIGHTHOUSE(UnheardRank.ROAR, 120, 8, 0.21, 1.7f, 3.2f, 2, () -> Ingredient.of(Items.LANTERN)),
    ACCORDION(UnheardRank.ROAR, 110, 8, 0.27, 1.9f, 1.7f, 1, () -> Ingredient.of(Items.NOTE_BLOCK)),
    WINDMILL(UnheardRank.ROAR, 130, 8, 0.21, 1.9f, 3.6f, 8, () -> Ingredient.of(Items.WHEAT)),
    BRIDGE(UnheardRank.DEEP, 260, 12, 0.25, 2.8f, 2.6f, 16, () -> Ingredient.of(ItemTags.PLANKS)),
    CHOIR(UnheardRank.DEEP, 220, 10, 0.2, 2.6f, 2.8f, 4, () -> Ingredient.of(ItemTags.CANDLES)),
    LONG_TABLE(UnheardRank.DEEP, 280, 11, 0.24, 2.8f, 1.9f, 6, () -> Ingredient.of(Items.BREAD));

    public static final Codec<UnheardKind> CODEC = StringRepresentable.fromEnum(UnheardKind::values);

    private final UnheardRank rank;
    private final double health;
    private final double damage;
    private final double speed;
    private final float width;
    private final float height;
    private final int giftCount;
    private final Supplier<Ingredient> gift;

    UnheardKind(UnheardRank rank, double health, double damage, double speed, float width, float height, int giftCount, Supplier<Ingredient> gift) {
        this.rank = rank;
        this.health = health;
        this.damage = damage;
        this.speed = speed;
        this.width = width;
        this.height = height;
        this.giftCount = giftCount;
        this.gift = gift;
    }

    public UnheardRank rank() {
        return rank;
    }

    public double health() {
        return health;
    }

    public double damage() {
        return damage;
    }

    public float width() {
        return width;
    }

    public float height() {
        return height;
    }

    /** Скільки подарунків треба, щоб істота заспокоїлася. */
    public int giftCount() {
        return giftCount;
    }

    /** Чого істота просить. Теги доступні лише після завантаження світу, тому щоразу питаємо наново. */
    public Ingredient gift() {
        return gift.get();
    }

    public AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, health).add(Attributes.ATTACK_DAMAGE, damage)
                .add(Attributes.MOVEMENT_SPEED, speed).add(Attributes.FOLLOW_RANGE, rank == UnheardRank.DEEP ? 48 : 28)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.25 * rank.ordinal()).add(Attributes.STEP_HEIGHT, rank.ordinal() >= 2 ? 1.1 : 0.6);
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component displayName() {
        return Component.translatable("entity.bellwardens." + getSerializedName());
    }

    private Component text(String part) {
        return Component.translatable("unheard.bellwardens." + getSerializedName() + "." + part);
    }

    /** Обіцянка, яку забули. */
    public Component promise() {
        return text("promise");
    }

    /** Чого істота просить, словами. */
    public Component request() {
        return text("request");
    }

    /** Як вона б'ється і як від цього вберегтися. */
    public Component habit() {
        return text("habit");
    }
}
