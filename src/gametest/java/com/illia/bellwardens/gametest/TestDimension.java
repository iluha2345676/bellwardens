package com.illia.bellwardens.gametest;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.expanse.ExpanseDimension;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;
import net.minecraft.Util;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.progress.LoggerChunkProgressListener;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/** Сервер перевірок створює лише стандартні виміри й не читає dimension/*.json, тому вимір обширів додається тут. */
@EventBusSubscriber(modid = Bellwardens.MOD_ID)
public final class TestDimension {
    private TestDimension() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onStarted(ServerStartedEvent event) throws ReflectiveOperationException {
        MinecraftServer server = event.getServer();
        if (server.getLevel(ExpanseDimension.KEY) != null) {
            return;
        }
        var registries = server.registryAccess();
        var biome = registries.registryOrThrow(Registries.BIOME)
                .getHolderOrThrow(ResourceKey.create(Registries.BIOME, Bellwardens.id("expanse")));
        var type = registries.registryOrThrow(Registries.DIMENSION_TYPE)
                .getHolderOrThrow(ResourceKey.create(Registries.DIMENSION_TYPE, Bellwardens.id("expanse")));
        var settings = new FlatLevelGeneratorSettings(Optional.empty(), biome, List.of());
        Field storage = MinecraftServer.class.getDeclaredField("storageSource");
        storage.setAccessible(true);
        ServerLevel level = new ServerLevel(server, Util.backgroundExecutor(),
                (LevelStorageSource.LevelStorageAccess) storage.get(server),
                new DerivedLevelData(server.getWorldData(), server.getWorldData().overworldData()), ExpanseDimension.KEY,
                new LevelStem(type, new FlatLevelSource(settings)), LoggerChunkProgressListener.createFromGameruleRadius(0),
                false, 0, List.of(), false, server.overworld().getRandomSequences());
        server.forgeGetWorldMap().put(ExpanseDimension.KEY, level);
        server.markWorldsDirty();
    }
}
