package com.illia.bellwardens.registry;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.block.CastingTableBlock;
import com.illia.bellwardens.block.EchoStoneBlock;
import com.illia.bellwardens.block.RequestBoardBlock;
import com.illia.bellwardens.block.SaltSealBlock;
import com.illia.bellwardens.block.WindowCandleBlock;
import com.illia.bellwardens.block.WordBucketBlock;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Реєстр блоків: руда, бронза, ливарний стіл і блоки, з яких складено споруди світу. */
public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Bellwardens.MOD_ID);

    public static final DeferredBlock<DropExperienceBlock> CHIME_ORE = BLOCKS.register("chime_ore",
            () -> new DropExperienceBlock(UniformInt.of(2, 5), BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_ORE)));
    public static final DeferredBlock<DropExperienceBlock> DEEPSLATE_CHIME_ORE = BLOCKS.register("deepslate_chime_ore",
            () -> new DropExperienceBlock(UniformInt.of(2, 5), BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_IRON_ORE)));
    public static final DeferredBlock<Block> BELL_BRONZE_BLOCK = BLOCKS.register("bell_bronze_block",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).requiresCorrectToolForDrops()
                    .strength(5, 6).sound(SoundType.COPPER)));
    public static final DeferredBlock<CastingTableBlock> CASTING_TABLE = BLOCKS.register("casting_table",
            () -> new CastingTableBlock(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE)
                    .strength(2.5f).sound(SoundType.WOOD).noOcclusion().lightLevel(state -> 7)));

    // --- Світ ---
    public static final DeferredBlock<RequestBoardBlock> REQUEST_BOARD = BLOCKS.register("request_board",
            () -> new RequestBoardBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2).sound(SoundType.WOOD).noOcclusion().ignitedByLava()));
    public static final DeferredBlock<Block> BELL_MOULD = BLOCKS.registerSimpleBlock("bell_mould",
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).strength(1.5f).sound(SoundType.PACKED_MUD).noOcclusion());
    public static final DeferredBlock<Block> SALT_BLOCK = BLOCKS.registerSimpleBlock("salt_block",
            BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(1.2f).requiresCorrectToolForDrops().sound(SoundType.CALCITE));
    public static final DeferredBlock<Block> SALT_BRICKS = BLOCKS.registerSimpleBlock("salt_bricks",
            BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(1.5f, 6).requiresCorrectToolForDrops().sound(SoundType.CALCITE));
    public static final DeferredBlock<Block> SALT_LAMP = BLOCKS.registerSimpleBlock("salt_lamp",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(0.6f).sound(SoundType.GLASS).lightLevel(state -> 14));
    public static final DeferredBlock<SaltSealBlock> SALT_SEAL = BLOCKS.register("salt_seal",
            () -> new SaltSealBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(-1, 3600000).noLootTable().sound(SoundType.GLASS)
                    .noOcclusion().isValidSpawn((state, level, pos, type) -> false).isViewBlocking((state, level, pos) -> false).lightLevel(state -> 4)));
    public static final DeferredBlock<EchoStoneBlock> ECHO_STONE = BLOCKS.register("echo_stone",
            () -> new EchoStoneBlock(BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(-1, 3600000).noLootTable().sound(SoundType.CALCITE)
                    .lightLevel(EchoStoneBlock::light)));
    public static final DeferredBlock<WindowCandleBlock> WINDOW_CANDLE = BLOCKS.register("window_candle",
            () -> new WindowCandleBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(0.4f).sound(SoundType.CANDLE).noOcclusion()
                    .lightLevel(WindowCandleBlock::light)));
    public static final DeferredBlock<WordBucketBlock> WORD_BUCKET = BLOCKS.register("word_bucket",
            () -> new WordBucketBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1).sound(SoundType.WOOD).noOcclusion()));

    private ModBlocks() {}
}
