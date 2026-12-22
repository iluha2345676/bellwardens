package com.illia.bellwardens.gametest;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.block.EchoStoneBlock;
import com.illia.bellwardens.block.EchoStoneBlockEntity;
import com.illia.bellwardens.block.WindowCandleBlock;
import com.illia.bellwardens.block.WindowCandleBlockEntity;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.entity.folk.BundleEntity;
import com.illia.bellwardens.entity.folk.FolkEntity;
import com.illia.bellwardens.entity.folk.FolkKind;
import com.illia.bellwardens.entity.folk.MuffledBellEntity;
import com.illia.bellwardens.entity.folk.StrayEntity;
import com.illia.bellwardens.entity.folk.Talk;
import com.illia.bellwardens.entity.unheard.Unheard;
import com.illia.bellwardens.entity.unheard.UnheardKind;
import com.illia.bellwardens.quest.Offer;
import com.illia.bellwardens.quest.QuestKind;
import com.illia.bellwardens.quest.QuestLog;
import com.illia.bellwardens.quest.QuestManager;
import com.illia.bellwardens.quest.Request;
import com.illia.bellwardens.registry.ModBlocks;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModItems;
import com.illia.bellwardens.technique.Attunement;
import com.illia.bellwardens.world.Wayfinder;
import com.illia.bellwardens.world.zone.BellNight;
import com.illia.bellwardens.world.zone.QuietZone;
import com.illia.bellwardens.world.zone.QuietZones;
import com.illia.bellwardens.world.zone.ZoneSettler;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Автоматичні перевірки світу: прохання, тиха зона, Ніч без дзвонів, місця й люди. */
@GameTestHolder(Bellwardens.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WorldTests {
    private static final int FLOOR = 2;

    private WorldTests() {}

    private static ServerPlayer warden(GameTestHelper helper, double x, double z) {
        ServerPlayer player = CoreTests.player(helper);
        Vec3 spot = helper.absoluteVec(new Vec3(x, FLOOR, z));
        player.moveTo(spot.x, spot.y, spot.z, 0, 0);
        player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(900);
        player.setHealth(900);
        WardenData data = WardenData.get(player);
        data.setAttunement(Attunement.TIDE);
        data.setLevel(12);
        data.setEnergy(data.maxEnergy());
        return player;
    }

    private static BlockPos middle(GameTestHelper helper) {
        return helper.absolutePos(new BlockPos(8, FLOOR, 8));
    }

    /** Тиша, заселена одразу, без чекання на гравця. */
    private static QuietZone zone(GameTestHelper helper, QuestKind kind, int tier) {
        ServerLevel level = helper.getLevel();
        QuietZone zone = QuietZones.of(level).add(QuietZone.request(middle(helper), kind, tier, level.getGameTime() + 4000));
        ZoneSettler.settle(level, zone);
        return zone;
    }

    private static QuietZone night(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        return QuietZones.of(level).add(QuietZone.night(middle(helper), 1, level.getGameTime() + 4000));
    }

    private static <T extends Entity> List<T> mine(GameTestHelper helper, QuietZone zone, Class<T> type) {
        return helper.getLevel().getEntitiesOfClass(type, new AABB(middle(helper)).inflate(80), each -> zone.id().equals(QuietZones.zoneOf(each)));
    }

    /** Прибирає тишу, щоб вона не заважала наступним перевіркам. */
    private static void finish(GameTestHelper helper, QuietZone zone) {
        QuietZones.of(helper.getLevel()).end(helper.getLevel(), zone);
        helper.succeed();
    }

    /** Знімає з дзвона всю вовну. */
    private static void free(ServerPlayer player, MuffledBellEntity bell) {
        while (bell.wool() > 0) {
            bell.unwrap(player);
        }
    }

    private static Request active(ServerPlayer player) {
        return QuestLog.get(player).active();
    }

    /** Прохання, взяте командою просто посеред майданчика. */
    private static QuietZone take(GameTestHelper helper, ServerPlayer player, QuestKind kind, int tier) {
        Component refusal = QuestManager.begin(player, middle(helper), kind, tier, 0);
        helper.assertTrue(refusal == null, "Прохання не взято: " + refusal);
        return QuietZones.of(helper.getLevel()).get(active(player).zone());
    }

    /** На стіні щодня три різні прохання, не важчі за ранг. */
    @GameTest(template = "arena", timeoutTicks = 60, batch = "world1")
    public static void boardOffersFitRank(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 8.5, 8.5);
        List<Offer> offers = QuestManager.offers(player, middle(helper));
        helper.assertTrue(offers.size() == 3 && offers.equals(QuestManager.offers(player, middle(helper))), "Стіна має показувати три сталі прохання на день");
        helper.assertTrue(offers.stream().allMatch(offer -> offer.tier() <= QuestManager.trust(player)), "Прохання важче, ніж дозволяє ранг");
        helper.assertTrue(offers.stream().map(Offer::kind).distinct().count() == 3, "Прохання повторюються");
        WardenData.get(player).setLevel(70);
        helper.assertTrue(QuestManager.offers(player, middle(helper)).get(1).tier() == 5, "Найвищий ранг має бачити найважче прохання");
        helper.succeed();
    }

    /** Одне прохання водночас, а зняте зі стіни сьогодні не повертається. */
    @GameTest(template = "arena", timeoutTicks = 60, batch = "world2")
    public static void requestIsTakenOnce(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 8.5, 8.5);
        helper.assertTrue(QuestManager.accept(player, middle(helper), 0) == null, "Прохання не взято");
        Request request = active(player);
        double away = Wayfinder.flat(middle(helper), request.place());
        helper.assertTrue(away > 60 && away < 125, "Тихе місце на відстані " + away);
        helper.assertTrue(QuestManager.accept(player, middle(helper), 1) != null, "Два прохання водночас");
        QuestManager.drop(player, Component.empty());
        helper.assertTrue(active(player) == null && QuietZones.of(helper.getLevel()).get(request.zone()) == null, "Після відмови лишилася тиша");
        helper.assertTrue(QuestManager.accept(player, middle(helper), 0) != null, "Те саме прохання взято двічі за день");
        helper.succeed();
    }

    /** «Вгамувати»: кожен Нечутий зони рахується, потім подяка. */
    @GameTest(template = "arena", timeoutTicks = 60, batch = "world3")
    public static void hushCountsQuietedUnheard(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 8.5, 8.5);
        QuietZone zone = take(helper, player, QuestKind.HUSH, 1);
        Unheard unheard = ModEntities.UNHEARD.get(UnheardKind.MATCH).get().create(helper.getLevel());
        unheard.moveTo(player.position().add(2, 0, 0));
        QuietZones.tie(unheard, zone);
        helper.getLevel().addFreshEntity(unheard);
        unheard.hurt(player.damageSources().playerAttack(player), 999);
        helper.assertTrue(active(player).progress() == 1, "Здоланого Нечутого не пораховано");
        QuestManager.onQuieted(helper.getLevel(), zone);
        QuestManager.onQuieted(helper.getLevel(), zone);
        helper.assertTrue(active(player).done(), "Прохання мало виконатися на третьому");
        float before = WardenData.get(player).level() * 1000 + WardenData.get(player).xp();
        helper.assertTrue(QuestManager.turnIn(player), "Прохання не прийнято");
        helper.assertTrue(active(player) == null && QuestLog.get(player).done() == 1, "Лічба виконаних не зросла");
        helper.assertTrue(WardenData.get(player).level() * 1000 + WardenData.get(player).xp() > before, "Немає досвіду");
        helper.assertTrue(player.getInventory().countItem(ModItems.RAW_CHIME.get()) == 2 && player.getInventory().countItem(Items.EMERALD) == 3, "Не та подяка");
        helper.succeed();
    }

    /** «Знайти»: клунок відкриває лише той, кого просили, і без речі прохання не приймуть. */
    @GameTest(template = "arena", timeoutTicks = 60, batch = "world4")
    public static void findNeedsTheThing(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 8.5, 8.5);
        QuietZone zone = take(helper, player, QuestKind.FIND, 1);
        BundleEntity bundle = ModEntities.BUNDLE.get().create(helper.getLevel());
        bundle.moveTo(player.position().add(1, 0, 0));
        bundle.setKeepsake(true);
        QuietZones.tie(bundle, zone);
        ServerPlayer stranger = warden(helper, 5.5, 8.5);
        bundle.touch(stranger);
        helper.assertFalse(bundle.isOpen(), "Чужинець забрав річ");
        bundle.touch(player);
        helper.assertTrue(bundle.isOpen() && active(player).done(), "Клунок не зарахувався");
        ItemStack thing = new ItemStack(ModItems.KEEPSAKES.get(0).get());
        helper.assertTrue(player.getInventory().countItem(thing.getItem()) == 1, "Немає чобітка");
        player.getInventory().clearContent();
        helper.assertFalse(QuestManager.turnIn(player), "Прохання прийнято без речі");
        player.getInventory().add(thing);
        helper.assertTrue(QuestManager.turnIn(player) && player.getInventory().countItem(ModItems.KEEPSAKES.get(0).get()) == 0, "Річ не віддано");
        helper.succeed();
    }

    /** «Привести»: щойно людина біля того, хто просив, прохання виконано. */
    @GameTest(template = "arena", timeoutTicks = 100, batch = "world5")
    public static void guideLeadsHome(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 8.5, 8.5);
        QuietZone zone = take(helper, player, QuestKind.GUIDE, 1);
        StrayEntity stray = helper.spawn(ModEntities.STRAY.get(), new Vec3(3.5, FLOOR, 3.5));
        QuietZones.tie(stray, zone);
        stray.follow(player);
        helper.succeedWhen(() -> {
            helper.assertTrue(stray.isRemoved() && active(player) == null, "Людину не доведено");
            helper.assertTrue(QuestLog.get(player).done() == 1, "Подяки немає");
        });
    }

    /** Покликана людина справді йде за гравцем. */
    @GameTest(template = "arena", timeoutTicks = 200, batch = "world6")
    public static void strayFollows(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 14.5, 14.5);
        StrayEntity stray = helper.spawn(ModEntities.STRAY.get(), new Vec3(2.5, FLOOR, 2.5));
        stray.follow(player);
        helper.succeedWhen(() -> helper.assertTrue(stray.distanceTo(player) < 4, "Людина не йде слідом: " + stray.distanceTo(player)));
    }

    /** Гравець не може поранити людину, а якщо її не вберегли, прохання зникає. */
    @GameTest(template = "arena", timeoutTicks = 60, batch = "world7")
    public static void lostStrayFailsRequest(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 8.5, 8.5);
        QuietZone zone = take(helper, player, QuestKind.GUIDE, 1);
        StrayEntity stray = helper.spawn(ModEntities.STRAY.get(), new Vec3(3.5, FLOOR, 3.5));
        QuietZones.tie(stray, zone);
        stray.hurt(player.damageSources().playerAttack(player), 999);
        helper.assertTrue(stray.isAlive(), "Гравець поранив того, кого веде");
        stray.hurt(helper.getLevel().damageSources().genericKill(), 999);
        helper.assertTrue(active(player) == null && QuestLog.get(player).done() == 0, "Прохання мало зникнути");
        helper.succeed();
    }

    /** Кожен розмотаний дзвін зменшує тишу, а разом із нею зникають і всі її мешканці. */
    @GameTest(template = "arena", timeoutTicks = 60, batch = "world8")
    public static void bellsPushHushBack(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 8.5, 8.5);
        QuietZone zone = zone(helper, QuestKind.UNWRAP, 1);
        List<MuffledBellEntity> bells = mine(helper, zone, MuffledBellEntity.class);
        helper.assertTrue(bells.size() == 3, "Дзвонів " + bells.size());
        helper.assertTrue(!mine(helper, zone, Unheard.class).isEmpty(), "У тиші нікого");
        float before = zone.radius();
        free(player, bells.get(0));
        helper.assertTrue(zone.freed() == 1 && zone.radius() < before, "Тиша не відступила");
        free(player, bells.get(1));
        free(player, bells.get(2));
        helper.assertTrue(Math.abs(zone.radius() - before * 0.45f) < 0.1f, "Радіус " + zone.radius());
        QuietZones.of(helper.getLevel()).end(helper.getLevel(), zone);
        helper.assertTrue(mine(helper, zone, Entity.class).isEmpty(), "Після тиші щось лишилося");
        helper.succeed();
    }

    /** Гомін збирається, навприсядки вдвічі повільніше; на сотні хтось приходить, а пряжа все вбирає. */
    @GameTest(template = "arena", timeoutTicks = 60, batch = "world9")
    public static void noiseCallsUnheard(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 8.5, 8.5);
        QuietZone zone = zone(helper, QuestKind.UNWRAP, 1);
        player.setPos(Vec3.atBottomCenterOf(zone.center()));
        int before = mine(helper, zone, Unheard.class).size();
        QuietZones.noise(player, 40);
        helper.assertTrue(zone.noise() == 40, "Гомін " + zone.noise());
        player.setShiftKeyDown(true);
        QuietZones.noise(player, 20);
        helper.assertTrue(zone.noise() == 50, "Навприсядки гомін має бути вдвічі тихіший: " + zone.noise());
        player.setShiftKeyDown(false);
        QuietZones.noise(player, 60);
        helper.assertTrue(zone.noise() == 0 && mine(helper, zone, Unheard.class).size() == before + 1, "На гомін ніхто не прийшов");
        QuietZones.noise(player, 30);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.QUIET_YARN.get(), 2));
        player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(zone.noise() == 0 && player.getMainHandItem().getCount() == 1, "Пряжа не ввібрала гомін");
        finish(helper, zone);
    }

    /** Тиша зберігається разом зі світом, а річ лежить лише в одному клунку. */
    @GameTest(template = "arena", timeoutTicks = 60, batch = "world10")
    public static void zoneSurvivesSaving(GameTestHelper helper) {
        QuietZone zone = zone(helper, QuestKind.FIND, 2);
        helper.assertTrue(mine(helper, zone, BundleEntity.class).stream().filter(BundleEntity::hasKeepsake).count() == 1, "Річ має лежати рівно в одному клунку");
        CompoundTag saved = QuietZones.of(helper.getLevel()).save(new CompoundTag(), helper.getLevel().registryAccess());
        helper.assertTrue(saved.getList("Zones", Tag.TAG_COMPOUND).stream().anyMatch(tag -> ((CompoundTag) tag).getUUID("Id").equals(zone.id())), "Зону не збережено");
        finish(helper, zone);
    }

    /** Уві сні людина йде геть від дзвона, а дотик її будить. */
    @GameTest(template = "arena", timeoutTicks = 160, batch = "world11")
    public static void sleepwalkerWakes(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 8.5, 5.5);
        QuietZone zone = night(helper);
        ZoneSettler.settle(helper.getLevel(), zone);
        mine(helper, zone, Unheard.class).forEach(Entity::discard);
        Villager villager = helper.spawn(EntityType.VILLAGER, new Vec3(8.5, FLOOR, 7.5));
        Vec3 from = villager.position();
        zone.night().call(helper.getLevel(), villager);
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(villager.position().distanceTo(from) > 1.5, "Людина не пішла уві сні: " + villager.position().distanceTo(from));
            helper.assertTrue(zone.night().wake(player, villager), "Людина не прокинулася");
            helper.assertFalse(zone.night().isDreaming(villager), "Людина досі спить");
            helper.assertTrue(zone.night().woken() == 1, "Лічба розбуджених");
            finish(helper, zone);
        });
    }

    /** Сільський дзвін озивається лише тоді, коли розмотано всі чотири. */
    @GameTest(template = "arena", timeoutTicks = 60, batch = "world12")
    public static void nightEndsWithBell(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 8.5, 8.5);
        QuietZone zone = night(helper);
        ZoneSettler.settle(helper.getLevel(), zone);
        helper.assertFalse(BellNight.ring(player, zone), "Дзвін задзвонив без голосу");
        List<MuffledBellEntity> bells = mine(helper, zone, MuffledBellEntity.class);
        helper.assertTrue(bells.size() == 4, "Дзвонів " + bells.size());
        bells.forEach(bell -> free(player, bell));
        helper.assertTrue(BellNight.ring(player, zone), "Дзвін мав повернутися");
        helper.assertTrue(player.getInventory().countItem(ModItems.BELL_BRONZE_INGOT.get()) == 5, "Немає подяки");
        helper.assertTrue(QuietZones.of(helper.getLevel()).get(zone.id()) == null, "Ніч не скінчилася");
        helper.succeed();
    }

    /** Хто дійшов до краю, стоїть до ранку й отямлюється живим. */
    @GameTest(template = "arena", timeoutTicks = 90, batch = "world13")
    public static void frozenVillagerIsReleased(GameTestHelper helper) {
        QuietZone zone = night(helper);
        ZoneSettler.settle(helper.getLevel(), zone);
        mine(helper, zone, Unheard.class).forEach(Entity::discard);
        BlockPos edge = zone.center().offset(37, 0, 0);
        Villager villager = EntityType.VILLAGER.create(helper.getLevel());
        villager.moveTo(Vec3.atBottomCenterOf(edge));
        helper.getLevel().addFreshEntity(villager);
        zone.night().call(helper.getLevel(), villager);
        helper.runAfterDelay(45, () -> {
            helper.assertTrue(zone.night().lost() == 1 && villager.isNoAi(), "Людина на краю мала завмерти");
            zone.night().finish(helper.getLevel(), zone, false);
            helper.assertTrue(villager.isAlive() && !villager.isNoAi(), "Уранці людина мала отямитися");
            villager.discard();
            finish(helper, zone);
        });
    }

    /** Правильна відповідь розсипає соляну плівку. */
    @GameTest(template = "arena", timeoutTicks = 160, batch = "world14")
    public static void echoAnswersRightCount(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 8.5, 6.5);
        BlockPos stone = new BlockPos(8, FLOOR, 8);
        helper.setBlock(stone, ModBlocks.ECHO_STONE.get());
        helper.setBlock(new BlockPos(8, FLOOR, 12), ModBlocks.SALT_SEAL.get());
        EchoStoneBlockEntity echo = helper.getBlockEntity(stone);
        echo.knock(player);
        helper.runAfterDelay(100, () -> {
            helper.assertBlockProperty(stone, EchoStoneBlock.PHASE, EchoStoneBlock.Phase.LISTENING);
            for (int i = 0; i < echo.knocks(); i++) {
                echo.knock(player);
            }
        });
        helper.runAfterDelay(140, () -> {
            helper.assertBlockProperty(stone, EchoStoneBlock.PHASE, EchoStoneBlock.Phase.ANSWERED);
            helper.assertBlockNotPresent(ModBlocks.SALT_SEAL.get(), new BlockPos(8, FLOOR, 12));
            helper.succeed();
        });
    }

    /** Хибна відповідь лишає плівку на місці й будить Нечутого. */
    @GameTest(template = "arena", timeoutTicks = 160, batch = "world15")
    public static void echoWakesOnMistake(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 8.5, 6.5);
        BlockPos stone = new BlockPos(8, FLOOR, 8);
        helper.setBlock(stone, ModBlocks.ECHO_STONE.get());
        helper.setBlock(new BlockPos(8, FLOOR, 12), ModBlocks.SALT_SEAL.get());
        EchoStoneBlockEntity echo = helper.getBlockEntity(stone);
        echo.knock(player);
        helper.runAfterDelay(100, () -> echo.knock(player));
        helper.runAfterDelay(140, () -> {
            helper.assertBlockProperty(stone, EchoStoneBlock.PHASE, EchoStoneBlock.Phase.STILL);
            helper.assertBlockPresent(ModBlocks.SALT_SEAL.get(), new BlockPos(8, FLOOR, 12));
            helper.assertTrue(!helper.getLevel().getEntitiesOfClass(Unheard.class, new AABB(helper.absolutePos(stone)).inflate(12)).isEmpty(), "На хибу ніхто не прийшов");
            helper.succeed();
        });
    }

    /** Пів хвилини біля свічки, і хтось приходить із подякою. */
    @GameTest(template = "arena", timeoutTicks = 700, batch = "world16")
    public static void candleWaitsForGuest(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 8.5, 6.5);
        BlockPos spot = new BlockPos(8, FLOOR, 8);
        helper.setBlock(spot, ModBlocks.WINDOW_CANDLE.get());
        WindowCandleBlockEntity candle = helper.getBlockEntity(spot);
        candle.light(player);
        helper.assertBlockProperty(spot, WindowCandleBlock.PHASE, WindowCandleBlock.Phase.WAITING);
        helper.runAfterDelay(WindowCandleBlockEntity.WAIT + 10, () -> {
            helper.assertBlockProperty(spot, WindowCandleBlock.PHASE, WindowCandleBlock.Phase.MET);
            helper.assertFalse(player.getInventory().isEmpty(), "Подяки немає");
            helper.getLevel().getEntitiesOfClass(Unheard.class, new AABB(helper.absolutePos(spot)).inflate(30)).forEach(Entity::discard);
            helper.succeed();
        });
    }

    /** Свічка гасне, якщо від неї відійти. */
    @GameTest(template = "arena", timeoutTicks = 60, batch = "world17")
    public static void candleGoesOutAlone(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 8.5, 6.5);
        BlockPos spot = new BlockPos(8, FLOOR, 8);
        helper.setBlock(spot, ModBlocks.WINDOW_CANDLE.get());
        WindowCandleBlockEntity candle = helper.getBlockEntity(spot);
        candle.light(player);
        player.setPos(player.position().add(0, 0, -12));
        helper.runAfterDelay(5, () -> {
            helper.assertBlockProperty(spot, WindowCandleBlock.PHASE, WindowCandleBlock.Phase.OUT);
            helper.succeed();
        });
    }

    /** Криниця бере дзвінець і відповідає раз на день. */
    @GameTest(template = "arena", timeoutTicks = 60, batch = "world18")
    public static void wellAnswersOncePerDay(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 8.5, 6.5);
        BlockPos spot = new BlockPos(8, FLOOR, 8);
        helper.setBlock(spot, ModBlocks.WORD_BUCKET.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.RAW_CHIME.get(), 3));
        BlockPos at = helper.absolutePos(spot);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false);
        for (int i = 0; i < 2; i++) {
            helper.getLevel().getBlockState(at).useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        }
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "Криниця мала взяти один дзвінець: " + player.getMainHandItem().getCount());
        helper.succeed();
    }

    /** Обмін бере плату, перепочинок відновлює сили, а поранити людину не можна. */
    @GameTest(template = "arena", timeoutTicks = 60, batch = "world19")
    public static void folkTradeAndRest(GameTestHelper helper) {
        ServerPlayer player = warden(helper, 8.5, 6.5);
        FolkEntity folk = helper.spawn(ModEntities.FOLK.get(FolkKind.MOKRYNA).get(), new Vec3(8.5, FLOOR, 8.5));
        folk.hurt(player.damageSources().playerAttack(player), 100);
        helper.assertTrue(folk.getHealth() == folk.getMaxHealth(), "Людину поранено");
        Talk.act(player, FolkKind.MOKRYNA, folk.blockPosition(), Talk.Action.BARTER, 0);
        helper.assertTrue(player.getInventory().isEmpty(), "Обмін без плати");
        player.getInventory().add(new ItemStack(Items.WHITE_WOOL, 3));
        Talk.act(player, FolkKind.MOKRYNA, folk.blockPosition(), Talk.Action.BARTER, 0);
        helper.assertTrue(player.getInventory().countItem(ModItems.QUIET_YARN.get()) == 1 && player.getInventory().countItem(Items.WHITE_WOOL) == 1, "Обмін не вдався");
        WardenData.get(player).setEnergy(1);
        Talk.act(player, FolkKind.MOKRYNA, folk.blockPosition(), Talk.Action.REST, 0);
        helper.assertTrue(WardenData.get(player).energy() > 50, "Перепочинок не відновив відгін");
        Talk.act(player, FolkKind.SAVA, folk.blockPosition(), Talk.Action.TAKE, 0);
        helper.assertTrue(active(player) == null, "Прохання взято в того, кого немає поруч");
        helper.succeed();
    }

    /** Усі п'ять місць, їхні шаблони й здобич на місці. */
    @GameTest(template = "arena", timeoutTicks = 60, batch = "world20")
    public static void placesAreRegistered(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (String place : Wayfinder.PLACES) {
            helper.assertTrue(level.registryAccess().registryOrThrow(Registries.STRUCTURE).containsKey(Bellwardens.id(place)), "Немає споруди " + place);
            helper.assertTrue(level.registryAccess().registryOrThrow(Registries.STRUCTURE).getTag(TagKey.create(Registries.STRUCTURE, Bellwardens.id(place))).isPresent(), "Немає мітки " + place);
        }
        for (String piece : List.of("foundry", "bell_wagon", "waiting_house", "word_well", "salt_echo/hut", "salt_echo/crossroads", "salt_echo/vault", "salt_echo/gallery", "salt_echo/bunkroom", "salt_echo/brine")) {
            StructureTemplate template = level.getStructureManager().get(Bellwardens.id(piece)).orElse(null);
            helper.assertTrue(template != null && template.getSize().getX() > 8, "Немає шаблону " + piece);
        }
        for (String table : List.of("chests/foundry", "chests/hearth", "chests/wagon", "chests/waiting_house", "chests/word_well", "chests/salt_store", "chests/salt_vault", "chests/salt_treasure", "gameplay/waiting_gift")) {
            LootTable loot = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Bellwardens.id(table)));
            LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(middle(helper))).create(LootContextParamSets.CHEST);
            helper.assertFalse(loot.getRandomItems(params).isEmpty(), "Порожня здобич " + table);
        }
        helper.succeed();
    }
}
