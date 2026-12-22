package com.illia.bellwardens.gametest;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.block.OreEcho;
import com.illia.bellwardens.casting.Casting;
import com.illia.bellwardens.casting.CastingRecipe;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.entity.projectile.HungLanternEntity;
import com.illia.bellwardens.entity.projectile.PlotEntity;
import com.illia.bellwardens.item.Trinkets;
import com.illia.bellwardens.item.WardenWeapon;
import com.illia.bellwardens.item.WeathervaneItem;
import com.illia.bellwardens.item.Wind;
import com.illia.bellwardens.item.YokeItem;
import com.illia.bellwardens.registry.ModBlocks;
import com.illia.bellwardens.registry.ModComponents;
import com.illia.bellwardens.registry.ModItems;
import com.illia.bellwardens.registry.ModRecipes;
import com.illia.bellwardens.shard.BellShard;
import com.illia.bellwardens.shard.ShardBook;
import com.illia.bellwardens.shard.ShardManager;
import com.illia.bellwardens.technique.Attunement;
import com.illia.bellwardens.vow.Vow;
import com.illia.bellwardens.vow.VowBook;
import com.illia.bellwardens.vow.VowManager;
import com.illia.bellwardens.vow.VowTestAccess;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;

/** Автоматичні перевірки артефактів: руда, лиття, зброя, строї, прикраси й уламки. */
@GameTestHolder(Bellwardens.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ArtifactTests {
    private static final int FLOOR = 2;

    private ArtifactTests() {}

    private static ServerPlayer warden(GameTestHelper helper) {
        ServerPlayer player = CoreTests.player(helper);
        Vec3 spot = helper.absoluteVec(new Vec3(8.5, FLOOR, 3.5));
        player.moveTo(spot.x, spot.y, spot.z, 0, 0);
        player.setYHeadRot(0);
        WardenData data = WardenData.get(player);
        data.setAttunement(Attunement.TIDE);
        data.setLevel(20);
        data.setEnergy(data.maxEnergy());
        return player;
    }

    private static Husk target(GameTestHelper helper, double x, double z) {
        Husk husk = helper.spawn(EntityType.HUSK, new Vec3(x, FLOOR, z));
        husk.targetSelector.removeAllGoals(goal -> true);
        husk.goalSelector.removeAllGoals(goal -> true);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
        husk.getAttribute(Attributes.ARMOR).setBaseValue(0);
        husk.setHealth(200);
        return husk;
    }

    private static ItemStack hold(ServerPlayer player, ItemLike item) {
        ItemStack stack = new ItemStack(item);
        player.setItemSlot(EquipmentSlot.MAINHAND, stack);
        return player.getMainHandItem();
    }

    /** Скільки здоров'я забирає десять одиниць удару гравця. */
    private static float wound(ServerPlayer player, LivingEntity target) {
        float before = target.getHealth();
        target.invulnerableTime = 0;
        target.hurt(player.damageSources().playerAttack(player), 10);
        return before - target.getHealth();
    }

    private static void near(GameTestHelper helper, double value, double expected, String what) {
        helper.assertTrue(Math.abs(value - expected) < 0.02 * Math.max(1, Math.abs(expected)), what + ": " + value + ", expected " + expected);
    }

    private static void wear(ServerPlayer player, String slot, ItemLike trinket) {
        CuriosApi.getCuriosInventory(player).orElseThrow().setEquippedCurio(slot, 0, new ItemStack(trinket));
    }

    private static void suit(ServerPlayer player, ItemLike head, ItemLike chest, ItemLike legs, ItemLike feet) {
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(head));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(chest));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(legs));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(feet));
    }

    private static void bell(GameTestHelper helper) {
        helper.setBlock(new BlockPos(10, FLOOR, 4), Blocks.BELL);
    }

    private static void perform(GameTestHelper helper, ServerPlayer player, ItemStack stack) {
        helper.assertTrue(((WardenWeapon) stack.getItem()).perform(player, stack), "the move must work: " + stack);
    }

    // --- Руда й лиття ---

    @GameTest(template = "arena")
    public static void oreAnswersTheBell(GameTestHelper helper) {
        ServerPlayer player = warden(helper);
        bell(helper);
        helper.setBlock(new BlockPos(4, FLOOR, 4), ModBlocks.CHIME_ORE.get());
        helper.setBlock(new BlockPos(5, FLOOR, 12), ModBlocks.DEEPSLATE_CHIME_ORE.get());
        BlockPos bell = helper.absolutePos(new BlockPos(10, FLOOR, 4));
        helper.assertTrue(OreEcho.answer(player, bell) >= 2, "both ores answer");
        helper.assertValueEqual(OreEcho.answer(player, bell), 0, "ores rest");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void oreDropsRawChime(GameTestHelper helper) {
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        LootParams.Builder params = new LootParams.Builder(helper.getLevel()).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).withParameter(LootContextParams.TOOL, pick);
        List<ItemStack> drops = ModBlocks.CHIME_ORE.get().defaultBlockState().getDrops(params);
        helper.assertTrue(drops.size() == 1 && drops.getFirst().is(ModItems.RAW_CHIME), "drops " + drops);
        helper.assertTrue(pick.isCorrectToolForDrops(ModBlocks.CHIME_ORE.get().defaultBlockState()), "iron pickaxe is enough");
        helper.assertFalse(new ItemStack(Items.STONE_PICKAXE).isCorrectToolForDrops(ModBlocks.CHIME_ORE.get().defaultBlockState()), "stone is not");
        helper.assertTrue(helper.getLevel().registryAccess().registryOrThrow(Registries.PLACED_FEATURE).containsKey(Bellwardens.id("chime_ore")), "ore generates");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void allCastingRecipesLoad(GameTestHelper helper) {
        List<CastingRecipe> recipes = helper.getLevel().getRecipeManager().getAllRecipesFor(ModRecipes.CASTING.get()).stream().map(holder -> holder.value()).toList();
        helper.assertValueEqual(recipes.size(), 17, "recipes");
        helper.assertValueEqual(recipes.stream().filter(CastingRecipe::hasVoice).count(), 13L, "voiced recipes");
        recipes.forEach(recipe -> recipe.ingredients().forEach(needed -> helper.assertFalse(needed.ingredient().hasNoItems(), "ingredient of " + recipe.result())));
        for (String id : List.of("casting_table", "bell_bronze_smelting", "bell_bronze_blasting", "bell_bronze_block", "bell_bronze_ingot")) {
            helper.assertTrue(helper.getLevel().getRecipeManager().byKey(Bellwardens.id(id)).isPresent(), "recipe " + id);
        }
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void castingTakesItemsAndGivesVoice(GameTestHelper helper) {
        ServerPlayer player = warden(helper);
        BlockPos spot = new BlockPos(8, FLOOR, 5);
        helper.setBlock(spot, ModBlocks.CASTING_TABLE.get());
        BlockPos table = helper.absolutePos(spot);
        ResourceLocation recipe = Bellwardens.id("casting/chalk_rod");
        Casting.begin(player, table, recipe);
        Casting.stop(player, Casting.MARK);
        helper.assertValueEqual(player.getInventory().countItem(ModItems.CHALK_ROD.get()), 0, "nothing without bronze");
        player.getInventory().add(new ItemStack(ModItems.BELL_BRONZE_INGOT.get(), 5));
        player.getInventory().add(new ItemStack(Items.CALCITE, 4));
        player.getInventory().add(new ItemStack(Items.STRING, 3));
        Casting.begin(player, table, recipe);
        // Форма цього рецепта наповнюється за 36 тактів, тож позначка припадає на 28-й.
        helper.runAtTickTime(28, () -> {
            Casting.stop(player, Casting.MARK);
            ItemStack rod = player.getInventory().items.stream().filter(stack -> stack.is(ModItems.CHALK_ROD)).findFirst().orElse(ItemStack.EMPTY);
            helper.assertTrue(rod.getOrDefault(ModComponents.VOICE, -1) == 2, "clear voice, " + rod);
            helper.assertValueEqual(player.getInventory().countItem(ModItems.BELL_BRONZE_INGOT.get()), 2, "bronze left");
            helper.assertValueEqual(player.getInventory().countItem(Items.CALCITE), 0, "calcite left");
            helper.succeed();
        });
    }

    @GameTest(template = "arena")
    public static void castingDoesNotTrustTheClient(GameTestHelper helper) {
        ServerPlayer player = warden(helper);
        BlockPos spot = new BlockPos(8, FLOOR, 5);
        helper.setBlock(spot, ModBlocks.CASTING_TABLE.get());
        player.getInventory().add(new ItemStack(ModItems.BELL_BRONZE_INGOT.get(), 3));
        player.getInventory().add(new ItemStack(Items.CALCITE, 4));
        player.getInventory().add(new ItemStack(Items.STRING, 3));
        Casting.begin(player, helper.absolutePos(spot), Bellwardens.id("casting/chalk_rod"));
        Casting.stop(player, Casting.MARK);
        ItemStack rod = player.getInventory().items.stream().filter(stack -> stack.is(ModItems.CHALK_ROD)).findFirst().orElse(ItemStack.EMPTY);
        helper.assertTrue(rod.getOrDefault(ModComponents.VOICE, -1) == 0, "stopping at once gives a dull voice, " + rod);
        helper.assertValueEqual(Casting.voice(Casting.MARK + 0.1f), 1, "near the mark");
        helper.succeed();
    }

    // --- Зброя ---

    @GameTest(template = "arena")
    public static void voiceMakesWeaponsStronger(GameTestHelper helper) {
        ServerPlayer player = warden(helper);
        ItemStack stack = hold(player, ModItems.YOKE);
        float dull = wound(player, target(helper, 8.5, 5));
        stack.set(ModComponents.VOICE, 2);
        near(helper, wound(player, target(helper, 9.5, 5)) / dull, 1.1, "clear voice");
        helper.succeed();
    }

    @GameTest(template = "arena")
    public static void yokeFillsOnNewFoesAndSpills(GameTestHelper helper) {
        ServerPlayer player = warden(helper);
        ItemStack yoke = hold(player, ModItems.YOKE);
        Husk first = target(helper, 7.5, 5);
        Husk second = target(helper, 9.5, 5);
        helper.assertFalse(((WardenWeapon) yoke.getItem()).perform(player, yoke), "empty buckets do nothing");
        wound(player, first);
        wound(player, first);
        helper.assertValueEqual(YokeItem.water(yoke), 1, "the same foe adds nothing");
        wound(player, second);
        wound(player, first);
        helper.assertValueEqual(YokeItem.water(yoke), 3, "changing foes fills the buckets");
        float before = first.getHealth();
        first.invulnerableTime = 0;
        perform(helper, player, yoke);
        helper.assertTrue(first.getHealth() < before && YokeItem.water(yoke) == 0, "water spills");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void hungLanternWeakensFoesInItsCircle(GameTestHelper helper) {
        ServerPlayer player = warden(helper);
        Husk near = target(helper, 8.5, 6);
        Husk far = target(helper, 8.5, 14.5);
        player.setXRot(40);
        perform(helper, player, hold(player, ModItems.GUIDE_LANTERN));
        helper.runAtTickTime(12, () -> {
            helper.assertTrue(HungLanternEntity.lights(player, near) && !HungLanternEntity.lights(player, far), "circle of light");
            player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            near(helper, wound(player, near) / wound(player, far), HungLanternEntity.WEAKNESS, "weakness");
            helper.assertTrue(near.isCurrentlyGlowing(), "foe glows");
            helper.succeed();
        });
    }

    @GameTest(template = "arena")
    public static void weathervaneFollowsTheWind(GameTestHelper helper) {
        ServerPlayer player = warden(helper);
        Husk husk = target(helper, 8.5, 5);
        float plain = wound(player, husk);
        ItemStack vane = hold(player, ModItems.WEATHERVANE);
        perform(helper, player, vane);
        helper.assertTrue(Wind.along(player.getYRot(), Wind.yaw(player.level(), vane)) > WeathervaneItem.ANGLE, "wind turns where the player looks");
        near(helper, wound(player, husk) / plain, 1.35, "with the wind");
        player.setYRot(180);
        near(helper, wound(player, husk) / plain, 0.9, "against the wind");
        helper.succeed();
    }

    @GameTest(template = "arena")
    public static void oarReachesAndPushesOff(GameTestHelper helper) {
        ServerPlayer player = warden(helper);
        double reach = player.entityInteractionRange();
        ItemStack oar = hold(player, ModItems.FERRY_OAR);
        oar.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> player.getAttribute(attribute).addOrUpdateTransientModifier(modifier));
        near(helper, player.entityInteractionRange() - reach, 1.25, "reach");
        player.setYRot(0);
        player.setXRot(0);
        perform(helper, player, oar);
        helper.assertTrue(player.getDeltaMovement().z < -0.5, "pushed back, " + player.getDeltaMovement());
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void chalkPlotHoldsFoes(GameTestHelper helper) {
        ServerPlayer player = warden(helper);
        Husk husk = target(helper, 8.5, 7);
        PlotEntity plot = PlotEntity.create(player, helper.absoluteVec(new Vec3(6, FLOOR, 5)), 1);
        helper.getLevel().addFreshEntity(plot);
        plot.mark(helper.absoluteVec(new Vec3(11, FLOOR, 5)));
        helper.assertFalse(plot.isClosed(), "two marks are not enough");
        plot.mark(helper.absoluteVec(new Vec3(8.5, FLOOR, 10)));
        helper.assertTrue(plot.isClosed() && PlotEntity.holds(player, husk), "foe is held");
        helper.assertTrue(PlotEntity.unfinished(player) == null, "plot is finished");
        helper.runAtTickTime(10, () -> {
            Vec3 out = helper.absoluteVec(new Vec3(3, FLOOR, 7));
            husk.teleportTo(out.x, out.y, out.z);
        });
        helper.runAtTickTime(14, () -> {
            helper.assertTrue(husk.getHealth() < 198, "the border bites, " + husk.getHealth());
            helper.succeed();
        });
    }

    // --- Строї й прикраси ---

    @GameTest(template = "arena")
    public static void ringerBellsPushAttackers(GameTestHelper helper) {
        ServerPlayer player = warden(helper);
        suit(player, ModItems.RINGER_HOOD, ModItems.RINGER_COAT, ModItems.RINGER_TROUSERS, ModItems.RINGER_BOOTS);
        Husk husk = target(helper, 8.5, 5);
        // Новий гравець три секунди захищений від шкоди.
        for (int i = 0; i < 61; i++) {
            player.tick();
        }
        player.hurt(player.damageSources().mobAttack(husk), 12);
        helper.assertTrue(husk.getDeltaMovement().z > 0.3, "attacker is thrown back, " + husk.getDeltaMovement());
        husk.setDeltaMovement(Vec3.ZERO);
        player.invulnerableTime = 0;
        player.hurt(player.damageSources().mobAttack(husk), 12);
        helper.assertTrue(husk.getDeltaMovement().z < 0.1, "bells rest");
        helper.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void founderSuitDrinksHeat(GameTestHelper helper) {
        ServerPlayer player = warden(helper);
        Husk husk = target(helper, 8.5, 6);
        float cold = wound(player, husk);
        suit(player, ModItems.FOUNDER_HELM, ModItems.FOUNDER_APRON, ModItems.FOUNDER_TROUSERS, ModItems.FOUNDER_BOOTS);
        near(helper, wound(player, husk) / cold, 1, "cold suit");
        helper.setBlock(new BlockPos(9, FLOOR, 2), Blocks.MAGMA_BLOCK);
        helper.onEachTick(player::doTick);
        helper.runAtTickTime(45, () -> {
            near(helper, wound(player, husk) / cold, 1.2, "hot suit");
            helper.succeed();
        });
    }

    @GameTest(template = "arena")
    public static void trinketsWork(GameTestHelper helper) {
        ServerPlayer player = warden(helper);
        for (String slot : List.of("bracelet", "necklace", "charm", "belt")) {
            helper.assertTrue(CuriosApi.getCuriosInventory(player).orElseThrow().getStacksHandler(slot).isPresent(), "slot " + slot);
        }
        helper.assertTrue(CuriosApi.isStackValid(new SlotContext("belt", player, 0, false, true), new ItemStack(ModItems.SHARD_BELT.get())), "belt fits its slot");
        wear(player, "charm", ModItems.STRAY_BUTTON);
        helper.assertTrue(Trinkets.has(player, ModItems.STRAY_BUTTON), "button is worn");
        player.hurt(player.damageSources().fellOutOfWorld(), 10);
        near(helper, player.getMaxHealth() - player.getHealth(), 5, "button halves a heavy hit");
        player.setHealth(player.getMaxHealth());
        player.invulnerableTime = 0;
        player.hurt(player.damageSources().fellOutOfWorld(), 10);
        near(helper, player.getMaxHealth() - player.getHealth(), 10, "button rests");
        helper.succeed();
    }

    @GameTest(template = "arena")
    public static void memoryKnotSavesOneStrand(GameTestHelper helper) {
        ServerPlayer player = warden(helper);
        VowManager.bind(player, Vow.BREAD, helper.absolutePos(new BlockPos(10, FLOOR, 4)));
        wear(player, "bracelet", ModItems.MEMORY_KNOT);
        VowManager.tear(player, Vow.BREAD);
        VowBook book = WardenData.get(player).vows();
        helper.assertValueEqual(book.get(Vow.BREAD).strands(), VowBook.STRANDS, "the knot reminds in time");
        VowTestAccess.clearGrace(book, Vow.BREAD);
        VowManager.tear(player, Vow.BREAD);
        helper.assertValueEqual(book.get(Vow.BREAD).strands(), VowBook.STRANDS - 1, "only once a day");
        helper.succeed();
    }

    // --- Уламки ---

    /** Curios пам'ятає відповідь до кінця такту, тож зміни на поясі перевіряємо в наступному. */
    @GameTest(template = "arena")
    public static void shardsAreWornNearTheBell(GameTestHelper helper) {
        ServerPlayer player = warden(helper);
        ShardBook book = WardenData.get(player).shards();
        ShardManager.find(player, BellShard.FENCE);
        helper.assertFalse(ShardManager.change(player, BellShard.FENCE, true), "no bell");
        bell(helper);
        helper.assertFalse(ShardManager.change(player, BellShard.COAT, true), "not found yet");
        for (BellShard shard : List.of(BellShard.SONG, BellShard.COAT)) {
            ShardManager.find(player, shard);
        }
        int armor = player.getArmorValue();
        helper.assertTrue(ShardManager.change(player, BellShard.FENCE, true), "first shard");
        helper.assertValueEqual(player.getArmorValue() - armor, 4, "fence armour");
        helper.assertTrue(ShardManager.change(player, BellShard.SONG, true), "second shard");
        helper.assertValueEqual(player.getArmorValue() - armor, 6, "neighbour makes the gift stronger");
        helper.assertFalse(ShardManager.change(player, BellShard.COAT, true), "no third place");
        wear(player, "belt", ModItems.SHARD_BELT);
        helper.runAtTickTime(4, () -> {
            helper.assertTrue(ShardManager.change(player, BellShard.COAT, true), "belt gives a place");
            near(helper, player.getMaxHealth(), 16, "coat takes two hearts");
            CuriosApi.getCuriosInventory(player).orElseThrow().setEquippedCurio("belt", 0, ItemStack.EMPTY);
        });
        helper.runAtTickTime(8, () -> {
            ShardManager.refresh(player);
            helper.assertValueEqual(book.worn().size(), 2, "without the belt one shard goes back");
            helper.succeed();
        });
    }

    @GameTest(template = "arena")
    public static void shardsAreSavedAndTheWholeBellGivesAPlace(GameTestHelper helper) {
        ServerPlayer player = warden(helper);
        bell(helper);
        int before = ShardManager.slots(player);
        for (BellShard shard : BellShard.values()) {
            ShardManager.find(player, shard);
        }
        helper.assertValueEqual(ShardManager.slots(player), before + 1, "whole bell gives a place");
        ShardManager.change(player, BellShard.NAME, true);
        ShardBook copy = ShardBook.CODEC.parse(NbtOps.INSTANCE, ShardBook.CODEC.encodeStart(NbtOps.INSTANCE, WardenData.get(player).shards()).getOrThrow()).getOrThrow();
        helper.assertTrue(copy.isWhole() && copy.wears(BellShard.NAME), "saved");
        Husk husk = target(helper, 8.5, 5);
        float gifted = wound(player, husk);
        ShardManager.change(player, BellShard.NAME, false);
        near(helper, gifted / wound(player, husk), 1.1, "name gift");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everyShardHasItsChest(GameTestHelper helper) {
        for (BellShard shard : BellShard.values()) {
            LootTable table = helper.getLevel().getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Bellwardens.id("shards/" + shard.getSerializedName())));
            helper.assertTrue(table != LootTable.EMPTY, "loot of " + shard);
        }
        // Скриня іглу дає уламок пальта з імовірністю 80%: за сорок спроб він має трапитися.
        LootTable igloo = helper.getLevel().getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.withDefaultNamespace("chests/igloo_chest")));
        LootParams params = new LootParams.Builder(helper.getLevel()).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST);
        Item coat = ModItems.SHARDS.get(BellShard.COAT).get();
        int found = 0;
        for (int i = 0; i < 40; i++) {
            found += (int) igloo.getRandomItems(params).stream().filter(stack -> stack.is(coat)).count();
        }
        helper.assertTrue(found > 15 && found <= 40, "coats in forty igloos: " + found);
        helper.succeed();
    }
}
