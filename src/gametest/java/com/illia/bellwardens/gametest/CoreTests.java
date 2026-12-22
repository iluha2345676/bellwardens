package com.illia.bellwardens.gametest;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.data.Rank;
import com.illia.bellwardens.data.SkillNode;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.energy.BodyReinforcement;
import com.illia.bellwardens.energy.Meditation;
import com.illia.bellwardens.energy.ResonanceManager;
import com.illia.bellwardens.registry.ModEffects;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Автоматичні перевірки ядра: відгін, виснаження, підсилення, медитація, досвід, збереження. */
@GameTestHolder(Bellwardens.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CoreTests {
    private CoreTests() {}

    /** Справжній гравець сервера в режимі виживання, під'єднаний до каналу без мережі. */
    static ServerPlayer player(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        UUID id = UUID.randomUUID();
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(
                new GameProfile(id, "t" + id.toString().substring(0, 8)), false);
        ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        NetworkRegistry.configureMockConnection(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        return player;
    }

    @GameTest(template = "empty")
    public static void newPlayerStartsFull(GameTestHelper helper) {
        WardenData data = WardenData.get(player(helper));
        helper.assertValueEqual(data.energy(), 100f, "energy");
        helper.assertValueEqual(data.rank(), Rank.APPRENTICE, "rank");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void spendingToZeroExhausts(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        WardenData data = WardenData.get(player);
        helper.assertFalse(ResonanceManager.spend(player, 101), "overspend must be refused");
        helper.assertValueEqual(data.energy(), 100f, "energy after refusal");
        helper.assertTrue(ResonanceManager.spend(player, 100), "exact spend must work");
        helper.assertValueEqual(data.exhaustedTicks(), 600, "exhaustion");
        helper.assertTrue(player.hasEffect(ModEffects.EXHAUSTION), "effect must be applied");
        BodyReinforcement.toggle(player);
        helper.assertFalse(data.isReinforcing(), "no reinforcement while exhausted");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void reinforcementChangesAttributesAndDrains(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        WardenData data = WardenData.get(player);
        double before = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        BodyReinforcement.toggle(player);
        helper.assertTrue(player.getAttributeValue(Attributes.ATTACK_DAMAGE) > before, "damage must grow");
        for (int i = 0; i < 20; i++) {
            BodyReinforcement.tick(player);
        }
        helper.assertTrue(Math.abs(data.energy() - 96f) < 0.01f, "one second costs 4, left " + data.energy());
        data.setEnergy(0.1f);
        BodyReinforcement.tick(player);
        helper.assertFalse(data.isReinforcing(), "must stop when empty");
        helper.assertTrue(data.isExhausted(), "must exhaust when empty");
        helper.assertValueEqual(player.getAttributeValue(Attributes.ATTACK_DAMAGE), before, "damage restored");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void meditationNeedsCrouchAndStopsOnMove(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        WardenData data = WardenData.get(player);
        player.setOnGround(true);
        Meditation.toggle(player);
        helper.assertFalse(data.isMeditating(), "standing player cannot meditate");
        player.setShiftKeyDown(true);
        Meditation.toggle(player);
        helper.assertTrue(data.isMeditating(), "crouching player meditates");
        for (int i = 0; i < 40; i++) {
            Meditation.tick(player);
        }
        helper.assertValueEqual(data.xp(), 1, "xp after two seconds");
        player.setPos(player.position().add(1, 0, 0));
        Meditation.tick(player);
        helper.assertFalse(data.isMeditating(), "moving breaks meditation");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void killingMonsterGivesXp(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, 1, 1, 1);
        zombie.hurt(helper.getLevel().damageSources().playerAttack(player), 1000);
        helper.assertValueEqual(WardenData.get(player).xp(), 10, "xp for zombie");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void levelsRanksAndSaveSurvive(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        WardenData data = WardenData.get(player);
        ResonanceManager.giveXp(player, 100_000);
        helper.assertTrue(data.level() > 25, "level " + data.level());
        helper.assertValueEqual(data.skills().points(), data.level() - 1, "skill points");
        Tag saved = WardenData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow();
        WardenData loaded = WardenData.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
        helper.assertValueEqual(loaded.level(), data.level(), "level after reload");
        helper.assertValueEqual(loaded.xp(), data.xp(), "xp after reload");
        helper.assertValueEqual(loaded.energy(), data.energy(), "energy after reload");
        helper.assertValueEqual(loaded.skills(), data.skills(), "skills after reload");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void energyRegeneratesOnServerTick(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        WardenData data = WardenData.get(player);
        data.setEnergy(50);
        for (int i = 0; i < 20; i++) {
            ResonanceManager.tick(player);
        }
        helper.assertTrue(Math.abs(data.energy() - 51.5f) < 0.01f, "regen gave " + data.energy());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void skillTreeChecksOrderAndPoints(GameTestHelper helper) {
        WardenData data = WardenData.get(player(helper));
        helper.assertFalse(data.unlock(SkillNode.FIRST_TOLL), "no points yet");
        data.addSkillPoints(2);
        helper.assertFalse(data.unlock(SkillNode.DEEP_BREATH), "parent is locked");
        helper.assertTrue(data.unlock(SkillNode.FIRST_TOLL), "root must unlock");
        helper.assertFalse(data.unlock(SkillNode.FIRST_TOLL), "cannot unlock twice");
        helper.assertTrue(data.unlock(SkillNode.DEEP_BREATH), "child must unlock");
        helper.assertValueEqual(data.skills().points(), 0, "points");
        helper.assertTrue(Math.abs(data.maxEnergy() - 120f) < 0.01f, "max energy " + data.maxEnergy());
        helper.succeed();
    }
}
