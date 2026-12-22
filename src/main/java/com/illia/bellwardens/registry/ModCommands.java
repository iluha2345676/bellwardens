package com.illia.bellwardens.registry;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.energy.BodyReinforcement;
import com.illia.bellwardens.energy.Meditation;
import com.illia.bellwardens.energy.ResonanceManager;
import com.illia.bellwardens.energy.SecondBreath;
import com.illia.bellwardens.entity.boss.GreatPromise;
import com.illia.bellwardens.entity.boss.PromiseKind;
import com.illia.bellwardens.entity.unheard.UnheardKind;
import com.illia.bellwardens.expanse.Expanse;
import com.illia.bellwardens.expanse.ExpanseClash;
import com.illia.bellwardens.expanse.ExpanseManager;
import com.illia.bellwardens.network.ModNetwork;
import com.illia.bellwardens.quest.QuestKind;
import com.illia.bellwardens.quest.QuestManager;
import com.illia.bellwardens.shard.BellShard;
import com.illia.bellwardens.shard.ShardManager;
import com.illia.bellwardens.technique.Attunement;
import com.illia.bellwardens.technique.AttunementRitual;
import com.illia.bellwardens.vow.Vow;
import com.illia.bellwardens.vow.VowManager;
import com.illia.bellwardens.world.UnheardSpawner;
import com.illia.bellwardens.world.VillageDread;
import com.illia.bellwardens.world.zone.BellNight;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** Команда /bellwardens: перегляд свого стану для всіх, зміна стану для операторів. */
@EventBusSubscriber(modid = Bellwardens.MOD_ID)
public final class ModCommands {
    private ModCommands() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("bellwardens")
                .then(Commands.literal("info").executes(c -> info(c.getSource())))
                .then(Commands.literal("energy").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("amount", FloatArgumentType.floatArg(0))
                                .executes(c -> setEnergy(c.getSource(), FloatArgumentType.getFloat(c, "amount")))))
                .then(Commands.literal("spend").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("amount", FloatArgumentType.floatArg(0))
                                .executes(c -> spend(c.getSource(), FloatArgumentType.getFloat(c, "amount")))))
                .then(Commands.literal("level").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("value", IntegerArgumentType.integer(1, WardenData.MAX_LEVEL))
                                .executes(c -> setLevel(c.getSource(), IntegerArgumentType.getInteger(c, "value")))))
                .then(Commands.literal("xp").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("amount", IntegerArgumentType.integer(1, 1_000_000))
                                .executes(c -> giveXp(c.getSource(), IntegerArgumentType.getInteger(c, "amount")))))
                .then(Commands.literal("points").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("amount", IntegerArgumentType.integer(1, 1000))
                                .executes(c -> givePoints(c.getSource(), IntegerArgumentType.getInteger(c, "amount")))))
                .then(Commands.literal("attunement").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("name", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(Stream.of(Attunement.values())
                                        .filter(Attunement::isAvailable).map(Attunement::getSerializedName), b))
                                .executes(c -> setAttunement(c.getSource(), StringArgumentType.getString(c, "name")))))
                .then(Commands.literal("ready").requires(s -> s.hasPermission(2))
                        .executes(c -> ready(c.getSource())))
                .then(Commands.literal("expanse").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("open").executes(c -> openExpanse(c.getSource())))
                        .then(Commands.literal("close").executes(c -> closeExpanse(c.getSource())))
                        .then(Commands.literal("rival")
                                .then(Commands.argument("level", IntegerArgumentType.integer(1, WardenData.MAX_LEVEL))
                                        .executes(c -> rivalExpanse(c.getSource(), IntegerArgumentType.getInteger(c, "level"))))))
                .then(Commands.literal("breath").requires(s -> s.hasPermission(2))
                        .executes(c -> awakenBreath(c.getSource())))
                .then(Commands.literal("vow").requires(s -> s.hasPermission(2))
                        .then(vow("swear", (player, vow) -> VowManager.bind(player, vow, player.blockPosition())))
                        .then(vow("tear", VowManager::tear))
                        .then(Commands.literal("evening").executes(c -> evening(c.getSource())))
                        .then(Commands.literal("days")
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1, 100))
                                        .executes(c -> passDays(c.getSource(), IntegerArgumentType.getInteger(c, "amount"))))))
                .then(Commands.literal("shard").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("name", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(Stream.concat(Stream.of("all"),
                                        Stream.of(BellShard.values()).map(BellShard::getSerializedName)), b))
                                .executes(c -> findShard(c.getSource(), StringArgumentType.getString(c, "name")))))
                .then(Commands.literal("unheard").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("name", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(Stream.concat(Stream.of("night"),
                                        Stream.of(UnheardKind.values()).map(UnheardKind::getSerializedName)), b))
                                .executes(c -> callUnheard(c.getSource(), StringArgumentType.getString(c, "name")))))
                .then(Commands.literal("boss").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("name", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(Stream.concat(Stream.of("next"),
                                        Stream.of(PromiseKind.values()).map(PromiseKind::getSerializedName)), b))
                                .executes(c -> callBoss(c.getSource(), StringArgumentType.getString(c, "name")))))
                .then(Commands.literal("dread").requires(s -> s.hasPermission(2))
                        .executes(c -> dread(c.getSource(), -1))
                        .then(Commands.argument("value", IntegerArgumentType.integer(0, 100))
                                .executes(c -> dread(c.getSource(), IntegerArgumentType.getInteger(c, "value")))))
                .then(Commands.literal("quest").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("name", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(Stream.concat(Stream.of("finish", "drop"),
                                        Stream.of(QuestKind.values()).map(QuestKind::getSerializedName)), b))
                                .executes(c -> quest(c.getSource(), StringArgumentType.getString(c, "name"), 0))
                                .then(Commands.argument("tier", IntegerArgumentType.integer(1, 5))
                                        .executes(c -> quest(c.getSource(), StringArgumentType.getString(c, "name"), IntegerArgumentType.getInteger(c, "tier"))))))
                .then(Commands.literal("night").requires(s -> s.hasPermission(2))
                        .executes(c -> bellNight(c.getSource())))
                .then(Commands.literal("reset").requires(s -> s.hasPermission(2))
                        .executes(c -> reset(c.getSource()))));
    }

    private static int info(CommandSourceStack source) throws CommandSyntaxException {
        WardenData data = WardenData.get(source.getPlayerOrException());
        source.sendSuccess(() -> Component.translatable("command.bellwardens.info",
                data.rank().displayName(), data.level(), data.xp(), data.xpForNextLevel(),
                number(data.energy()), number(data.maxEnergy()), number(data.regenPerSecond()),
                Math.round(data.control() * 100), number(data.output()), data.skills().points()), false);
        return data.level();
    }

    private static int setEnergy(CommandSourceStack source, float amount) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ResonanceManager.clearExhaustion(player);
        WardenData.get(player).setEnergy(amount);
        return info(source);
    }

    private static int spend(CommandSourceStack source, float amount) throws CommandSyntaxException {
        if (!ResonanceManager.spend(source.getPlayerOrException(), amount)) {
            source.sendFailure(Component.translatable("message.bellwardens.no_energy"));
            return 0;
        }
        return info(source);
    }

    private static int setLevel(CommandSourceStack source, int level) throws CommandSyntaxException {
        WardenData.get(source.getPlayerOrException()).setLevel(level);
        ModNetwork.broadcastAura(source.getPlayerOrException());
        return info(source);
    }

    private static int giveXp(CommandSourceStack source, int amount) throws CommandSyntaxException {
        ResonanceManager.giveXp(source.getPlayerOrException(), amount);
        return info(source);
    }

    private static int givePoints(CommandSourceStack source, int amount) throws CommandSyntaxException {
        WardenData.get(source.getPlayerOrException()).addSkillPoints(amount);
        return info(source);
    }

    private static int setAttunement(CommandSourceStack source, String name) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        for (Attunement attunement : Attunement.values()) {
            if (attunement.getSerializedName().equals(name) && attunement.isAvailable()) {
                AttunementRitual.awaken(player, attunement);
                return 1;
            }
        }
        source.sendFailure(Component.translatable("command.bellwardens.unknown_attunement", name));
        return 0;
    }

    /** Повний відгін і жодних перезарядок: зручно для випробування здібностей. */
    private static int ready(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        WardenData.get(player).clearCooldowns();
        return setEnergy(source, WardenData.get(player).maxEnergy());
    }

    private static int awakenBreath(CommandSourceStack source) throws CommandSyntaxException {
        SecondBreath.awaken(source.getPlayerOrException());
        return 1;
    }

    private static int openExpanse(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (ExpanseManager.at(player) != null || ExpanseManager.open(player) == null) {
            source.sendFailure(Component.translatable("command.bellwardens.expanse_failed"));
            return 0;
        }
        return 1;
    }

    private static int closeExpanse(CommandSourceStack source) throws CommandSyntaxException {
        Expanse expanse = ExpanseManager.at(source.getPlayerOrException());
        if (expanse == null) {
            source.sendFailure(Component.translatable("command.bellwardens.not_in_expanse"));
            return 0;
        }
        expanse.close();
        return 1;
    }

    /** Зіткнення з відлунням вибраного рівня: так його можна випробувати наодинці. */
    private static int rivalExpanse(CommandSourceStack source, int level) throws CommandSyntaxException {
        Expanse expanse = ExpanseManager.at(source.getPlayerOrException());
        if (expanse == null || expanse.clash() != null) {
            source.sendFailure(Component.translatable("command.bellwardens.not_in_expanse"));
            return 0;
        }
        expanse.startClash(ExpanseClash.Rival.echo(level, expanse.type().attunement()));
        return 1;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> vow(String name, BiConsumer<ServerPlayer, Vow> action) {
        return Commands.literal(name).then(Commands.argument("name", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(Stream.of(Vow.values()).map(Vow::getSerializedName), b))
                .executes(c -> {
                    String wanted = StringArgumentType.getString(c, "name");
                    for (Vow vow : Vow.values()) {
                        if (vow.getSerializedName().equals(wanted)) {
                            action.accept(c.getSource().getPlayerOrException(), vow);
                            return 1;
                        }
                    }
                    c.getSource().sendFailure(Component.translatable("command.bellwardens.unknown_vow", wanted));
                    return 0;
                }));
    }

    private static int evening(CommandSourceStack source) throws CommandSyntaxException {
        VowManager.dusk(source.getPlayerOrException());
        return 1;
    }

    /** Прокручує час обітниць уперед, щоб побачити наступні щаблі й виконання. */
    private static int passDays(CommandSourceStack source, int days) throws CommandSyntaxException {
        VowManager.age(source.getPlayerOrException(), days);
        return 1;
    }

    private static int findShard(CommandSourceStack source, String name) throws CommandSyntaxException {
        int found = 0;
        for (BellShard shard : BellShard.values()) {
            if (name.equals("all") || name.equals(shard.getSerializedName())) {
                ShardManager.find(source.getPlayerOrException(), shard);
                found++;
            }
        }
        if (found == 0) {
            source.sendFailure(Component.translatable("command.bellwardens.unknown_shard", name));
        }
        return found;
    }

    /** Кличе істоту перед гравцем, а слово night присилає ту, яку прислала б ця ніч. */
    private static int callUnheard(CommandSourceStack source, String name) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        if (name.equals("night")) {
            float fear = VillageDread.of(level).at(player.blockPosition());
            boolean village = VillageDread.villageAt(level, player.blockPosition()) != null;
            return UnheardSpawner.appear(level, player, UnheardSpawner.pick(level.random, village, fear, WardenData.get(player).level()));
        }
        for (UnheardKind kind : UnheardKind.values()) {
            if (kind.getSerializedName().equals(name)) {
                Vec3 spot = Targets.aimedGround(player, 8);
                ModEntities.UNHEARD.get(kind).get().spawn(level, BlockPos.containing(spot), MobSpawnType.COMMAND);
                return 1;
            }
        }
        source.sendFailure(Component.translatable("command.bellwardens.unknown_unheard", name));
        return 0;
    }

    /** Кличе боса перед гравцем, а слово next доводить найближчий бій до наступного розділу. */
    private static int callBoss(CommandSourceStack source, String name) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        if (name.equals("next")) {
            List<GreatPromise> near = level.getEntitiesOfClass(GreatPromise.class, player.getBoundingBox().inflate(64), LivingEntity::isAlive);
            near.forEach(GreatPromise::finishChapter);
            return near.size();
        }
        for (PromiseKind kind : PromiseKind.values()) {
            if (kind.getSerializedName().equals(name)) {
                ModEntities.PROMISES.get(kind).get().spawn(level, BlockPos.containing(Targets.aimedGround(player, 12)), MobSpawnType.COMMAND);
                return 1;
            }
        }
        source.sendFailure(Component.translatable("command.bellwardens.unknown_boss", name));
        return 0;
    }

    private static int dread(CommandSourceStack source, int value) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        VillageDread dread = VillageDread.of(player.serverLevel());
        BlockPos village = VillageDread.villageAt(player.serverLevel(), player.blockPosition());
        if (village == null) {
            source.sendFailure(Component.translatable("command.bellwardens.no_village"));
            return 0;
        }
        float now = dread.visit(village, player.level().getDayTime() / 24000);
        if (value >= 0) {
            dread.change(village, value - now);
        }
        int shown = Math.round(dread.at(village));
        source.sendSuccess(() -> Component.translatable("command.bellwardens.dread", shown, VillageDread.mood(shown)), false);
        return shown;
    }

    /** Дає прохання без стіни, доводить поточне до кінця або знімає його. */
    private static int quest(CommandSourceStack source, String name, int tier) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (name.equals("finish")) {
            return QuestManager.complete(player) ? 1 : 0;
        }
        if (name.equals("drop")) {
            QuestManager.drop(player, Component.translatable("message.bellwardens.quest_dropped"));
            return 1;
        }
        for (QuestKind kind : QuestKind.values()) {
            if (kind.getSerializedName().equals(name)) {
                Component refusal = QuestManager.begin(player, player.blockPosition(), kind, tier == 0 ? QuestManager.trust(player) : tier,
                        player.getRandom().nextInt(QuestKind.STORIES));
                if (refusal != null) {
                    source.sendFailure(refusal);
                }
                return refusal == null ? 1 : 0;
            }
        }
        source.sendFailure(Component.translatable("command.bellwardens.unknown_quest", name));
        return 0;
    }

    private static int bellNight(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (BellNight.start(player.serverLevel(), player.blockPosition()) == null) {
            source.sendFailure(Component.translatable("command.bellwardens.no_night"));
            return 0;
        }
        return 1;
    }

    private static int reset(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        BodyReinforcement.stop(player);
        Meditation.stop(player);
        ResonanceManager.clearExhaustion(player);
        VowManager.dismiss(player);
        WardenData fresh = new WardenData();
        fresh.setEnergy(fresh.maxEnergy());
        player.setData(ModAttachments.WARDEN, fresh);
        ShardManager.refresh(player);
        ModNetwork.syncAll(player);
        return info(source);
    }

    private static String number(float value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
