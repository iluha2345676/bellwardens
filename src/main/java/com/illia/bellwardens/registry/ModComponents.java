package com.illia.bellwardens.registry;

import com.illia.bellwardens.Bellwardens;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Дані, які зберігає сам предмет. */
public final class ModComponents {
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Bellwardens.MOD_ID);

    /** Голос виливка: 0 глухий, 1 рівний, 2 чистий. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> VOICE = integer("voice");
    /** Скільки води назбирало коромисло. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> WATER = integer("water");
    /** Кого коромисло вдарило востаннє. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> LAST_TARGET = integer("last_target");
    /** Куди гравець сам повернув вітер, у градусах. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> WIND = integer("wind");
    /** До якого ігрового часу тримається повернутий вітер або відпочиває прикраса. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Long>> UNTIL =
            COMPONENTS.registerComponentType("until", builder -> builder.persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG));

    private ModComponents() {}

    private static DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> integer(String name) {
        return COMPONENTS.registerComponentType(name, builder -> builder.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));
    }
}
