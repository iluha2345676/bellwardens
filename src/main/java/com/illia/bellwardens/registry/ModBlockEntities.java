package com.illia.bellwardens.registry;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.block.EchoStoneBlockEntity;
import com.illia.bellwardens.block.WindowCandleBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Реєстр блоків із пам'яттю: відлунник і свічка на вікні. */
public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Bellwardens.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EchoStoneBlockEntity>> ECHO_STONE = TYPES.register("echo_stone",
            () -> BlockEntityType.Builder.of(EchoStoneBlockEntity::new, ModBlocks.ECHO_STONE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WindowCandleBlockEntity>> WINDOW_CANDLE = TYPES.register("window_candle",
            () -> BlockEntityType.Builder.of(WindowCandleBlockEntity::new, ModBlocks.WINDOW_CANDLE.get()).build(null));

    private ModBlockEntities() {}
}
