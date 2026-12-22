package com.illia.bellwardens.registry;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.boss.PromiseKind;
import com.illia.bellwardens.entity.folk.FolkKind;
import com.illia.bellwardens.entity.unheard.UnheardKind;
import com.illia.bellwardens.item.ChalkRodItem;
import com.illia.bellwardens.item.FerryOarItem;
import com.illia.bellwardens.item.GuideLanternItem;
import com.illia.bellwardens.item.KeepsakeItem;
import com.illia.bellwardens.item.QuietYarnItem;
import com.illia.bellwardens.item.ReminderItem;
import com.illia.bellwardens.item.TrinketItem;
import com.illia.bellwardens.item.WardenArmorItem;
import com.illia.bellwardens.item.WeathervaneItem;
import com.illia.bellwardens.item.YokeItem;
import com.illia.bellwardens.shard.BellShard;
import com.illia.bellwardens.shard.ShardItem;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Реєстр предметів і вкладка творчого режиму. */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Bellwardens.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Bellwardens.MOD_ID);

    public static final DeferredItem<BlockItem> CHIME_ORE = ITEMS.registerSimpleBlockItem(ModBlocks.CHIME_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_CHIME_ORE = ITEMS.registerSimpleBlockItem(ModBlocks.DEEPSLATE_CHIME_ORE);
    public static final DeferredItem<Item> RAW_CHIME = ITEMS.registerSimpleItem("raw_chime");
    public static final DeferredItem<Item> BELL_BRONZE_INGOT = ITEMS.registerSimpleItem("bell_bronze_ingot");
    public static final DeferredItem<BlockItem> BELL_BRONZE_BLOCK = ITEMS.registerSimpleBlockItem(ModBlocks.BELL_BRONZE_BLOCK);
    public static final DeferredItem<BlockItem> CASTING_TABLE = ITEMS.registerSimpleBlockItem(ModBlocks.CASTING_TABLE);

    public static final DeferredItem<YokeItem> YOKE = ITEMS.registerItem("yoke", YokeItem::new);
    public static final DeferredItem<GuideLanternItem> GUIDE_LANTERN = ITEMS.registerItem("guide_lantern", GuideLanternItem::new);
    public static final DeferredItem<WeathervaneItem> WEATHERVANE = ITEMS.registerItem("weathervane", WeathervaneItem::new);
    public static final DeferredItem<FerryOarItem> FERRY_OAR = ITEMS.registerItem("ferry_oar", FerryOarItem::new);
    public static final DeferredItem<ChalkRodItem> CHALK_ROD = ITEMS.registerItem("chalk_rod", ChalkRodItem::new);

    public static final DeferredItem<WardenArmorItem> RINGER_HOOD = armor("ringer_hood", ModArmorMaterials.RINGER, ArmorItem.Type.HELMET, 20);
    public static final DeferredItem<WardenArmorItem> RINGER_COAT = armor("ringer_coat", ModArmorMaterials.RINGER, ArmorItem.Type.CHESTPLATE, 20);
    public static final DeferredItem<WardenArmorItem> RINGER_TROUSERS = armor("ringer_trousers", ModArmorMaterials.RINGER, ArmorItem.Type.LEGGINGS, 20);
    public static final DeferredItem<WardenArmorItem> RINGER_BOOTS = armor("ringer_boots", ModArmorMaterials.RINGER, ArmorItem.Type.BOOTS, 20);
    public static final DeferredItem<WardenArmorItem> FOUNDER_HELM = armor("founder_helm", ModArmorMaterials.FOUNDER, ArmorItem.Type.HELMET, 28);
    public static final DeferredItem<WardenArmorItem> FOUNDER_APRON = armor("founder_apron", ModArmorMaterials.FOUNDER, ArmorItem.Type.CHESTPLATE, 28);
    public static final DeferredItem<WardenArmorItem> FOUNDER_TROUSERS = armor("founder_trousers", ModArmorMaterials.FOUNDER, ArmorItem.Type.LEGGINGS, 28);
    public static final DeferredItem<WardenArmorItem> FOUNDER_BOOTS = armor("founder_boots", ModArmorMaterials.FOUNDER, ArmorItem.Type.BOOTS, 28);

    public static final DeferredItem<TrinketItem> MEMORY_KNOT = ITEMS.registerItem("memory_knot", TrinketItem::new);
    public static final DeferredItem<TrinketItem> CLAPPER_PENDANT = ITEMS.registerItem("clapper_pendant", TrinketItem::new);
    public static final DeferredItem<TrinketItem> STRAY_BUTTON = ITEMS.registerItem("stray_button", TrinketItem::new);
    public static final DeferredItem<TrinketItem> SHARD_BELT = ITEMS.registerItem("shard_belt", TrinketItem::new);

    /** Трофеї босів: прикраси, яких не можна відлити. */
    public static final DeferredItem<TrinketItem> CROW_FEATHER = ITEMS.registerItem("crow_feather", TrinketItem::new);
    public static final DeferredItem<TrinketItem> FAIR_TICKET = ITEMS.registerItem("fair_ticket", TrinketItem::new);
    public static final DeferredItem<TrinketItem> CHALK_STUB = ITEMS.registerItem("chalk_stub", TrinketItem::new);
    public static final DeferredItem<TrinketItem> SIGNAL_LENS = ITEMS.registerItem("signal_lens", TrinketItem::new);
    public static final DeferredItem<TrinketItem> TORN_ROPE = ITEMS.registerItem("torn_rope", TrinketItem::new);
    /** Нагадування кличуть босів. */
    public static final Map<PromiseKind, DeferredItem<ReminderItem>> REMINDERS = reminders();

    public static final Map<BellShard, DeferredItem<ShardItem>> SHARDS = shards();

    // --- Світ ---
    public static final DeferredItem<BlockItem> REQUEST_BOARD = ITEMS.registerSimpleBlockItem(ModBlocks.REQUEST_BOARD);
    public static final DeferredItem<BlockItem> BELL_MOULD = ITEMS.registerSimpleBlockItem(ModBlocks.BELL_MOULD);
    public static final DeferredItem<BlockItem> SALT_BLOCK = ITEMS.registerSimpleBlockItem(ModBlocks.SALT_BLOCK);
    public static final DeferredItem<BlockItem> SALT_BRICKS = ITEMS.registerSimpleBlockItem(ModBlocks.SALT_BRICKS);
    public static final DeferredItem<BlockItem> SALT_LAMP = ITEMS.registerSimpleBlockItem(ModBlocks.SALT_LAMP);
    public static final DeferredItem<BlockItem> SALT_SEAL = ITEMS.registerSimpleBlockItem(ModBlocks.SALT_SEAL);
    public static final DeferredItem<BlockItem> ECHO_STONE = ITEMS.registerSimpleBlockItem(ModBlocks.ECHO_STONE);
    public static final DeferredItem<BlockItem> WINDOW_CANDLE = ITEMS.registerSimpleBlockItem(ModBlocks.WINDOW_CANDLE);
    public static final DeferredItem<BlockItem> WORD_BUCKET = ITEMS.registerSimpleBlockItem(ModBlocks.WORD_BUCKET);
    public static final DeferredItem<QuietYarnItem> QUIET_YARN = ITEMS.registerItem("quiet_yarn", QuietYarnItem::new);
    /** Загублені речі за номером історії в проханні «Знайти». */
    public static final List<DeferredItem<KeepsakeItem>> KEEPSAKES = Stream.of("small_boot", "named_spoon", "wooden_comb", "recipe_scrap")
            .map(name -> ITEMS.registerItem(name, properties -> new KeepsakeItem(name, properties))).toList();
    public static final Map<FolkKind, DeferredItem<DeferredSpawnEggItem>> FOLK_EGGS = folkEggs();

    /** Яйця призову. Колір пояснює ранг: тло спільне, цятки кольору рангу. */
    public static final Map<UnheardKind, DeferredItem<DeferredSpawnEggItem>> SPAWN_EGGS = spawnEggs();

    public static final Map<PromiseKind, DeferredItem<DeferredSpawnEggItem>> PROMISE_EGGS = promiseEggs();

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("artifacts", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.bellwardens.artifacts"))
            .icon(() -> new ItemStack(CASTING_TABLE.get()))
            .displayItems((parameters, output) -> ITEMS.getEntries().stream().filter(entry -> !(entry.get() instanceof SpawnEggItem))
                    .forEach(entry -> output.accept(entry.get())))
            .build());
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> UNHEARD_TAB = TABS.register("unheard", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.bellwardens.unheard"))
            .icon(() -> new ItemStack(SPAWN_EGGS.get(UnheardKind.KETTLE).get()))
            .displayItems((parameters, output) -> {
                SPAWN_EGGS.values().forEach(output::accept);
                PROMISE_EGGS.values().forEach(output::accept);
                FOLK_EGGS.values().forEach(output::accept);
            })
            .build());

    private ModItems() {}

    private static DeferredItem<WardenArmorItem> armor(String name, Holder<ArmorMaterial> material, ArmorItem.Type type, int durability) {
        return ITEMS.registerItem(name, properties -> new WardenArmorItem(material, type, properties.durability(type.getDurability(durability))));
    }

    private static Map<UnheardKind, DeferredItem<DeferredSpawnEggItem>> spawnEggs() {
        Map<UnheardKind, DeferredItem<DeferredSpawnEggItem>> result = new EnumMap<>(UnheardKind.class);
        for (UnheardKind kind : UnheardKind.values()) {
            result.put(kind, ITEMS.registerItem(kind.getSerializedName() + "_spawn_egg",
                    properties -> new DeferredSpawnEggItem(ModEntities.UNHEARD.get(kind), 0x3A4A44, kind.rank().color(), properties)));
        }
        return Collections.unmodifiableMap(result);
    }

    private static Map<PromiseKind, DeferredItem<ReminderItem>> reminders() {
        Map<PromiseKind, DeferredItem<ReminderItem>> result = new EnumMap<>(PromiseKind.class);
        for (PromiseKind kind : PromiseKind.values()) {
            result.put(kind, ITEMS.registerItem("reminder_" + kind.getSerializedName(), properties -> new ReminderItem(kind, properties)));
        }
        return Collections.unmodifiableMap(result);
    }

    private static Map<PromiseKind, DeferredItem<DeferredSpawnEggItem>> promiseEggs() {
        Map<PromiseKind, DeferredItem<DeferredSpawnEggItem>> result = new EnumMap<>(PromiseKind.class);
        for (PromiseKind kind : PromiseKind.values()) {
            result.put(kind, ITEMS.registerItem(kind.getSerializedName() + "_spawn_egg",
                    properties -> new DeferredSpawnEggItem(ModEntities.PROMISES.get(kind), 0x2A2420, kind.color(), properties)));
        }
        return Collections.unmodifiableMap(result);
    }

    private static Map<FolkKind, DeferredItem<DeferredSpawnEggItem>> folkEggs() {
        Map<FolkKind, DeferredItem<DeferredSpawnEggItem>> result = new EnumMap<>(FolkKind.class);
        for (FolkKind kind : FolkKind.values()) {
            result.put(kind, ITEMS.registerItem(kind.getSerializedName() + "_spawn_egg",
                    properties -> new DeferredSpawnEggItem(ModEntities.FOLK.get(kind), 0xE8DCC0, kind.color(), properties)));
        }
        return Collections.unmodifiableMap(result);
    }

    private static Map<BellShard, DeferredItem<ShardItem>> shards() {
        Map<BellShard, DeferredItem<ShardItem>> result = new EnumMap<>(BellShard.class);
        for (BellShard shard : BellShard.values()) {
            result.put(shard, ITEMS.registerItem("shard_" + shard.getSerializedName(), properties -> new ShardItem(shard, properties)));
        }
        return Collections.unmodifiableMap(result);
    }
}
