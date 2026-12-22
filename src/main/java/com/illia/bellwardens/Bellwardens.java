package com.illia.bellwardens;

import com.illia.bellwardens.config.ServerConfig;
import com.illia.bellwardens.network.ModNetwork;
import com.illia.bellwardens.registry.ModAbilities;
import com.illia.bellwardens.registry.ModArmorMaterials;
import com.illia.bellwardens.registry.ModAttachments;
import com.illia.bellwardens.registry.ModBlockEntities;
import com.illia.bellwardens.registry.ModBlocks;
import com.illia.bellwardens.registry.ModComponents;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModItems;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModRecipes;
import com.illia.bellwardens.registry.ModRegistries;
import com.illia.bellwardens.registry.ModSounds;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

/** Точка входу моду: підключає реєстри, мережу й серверний конфіг. */
@Mod(Bellwardens.MOD_ID)
public final class Bellwardens {
    public static final String MOD_ID = "bellwardens";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Bellwardens(IEventBus modBus, ModContainer container) {
        ModAttachments.TYPES.register(modBus);
        ModEffects.EFFECTS.register(modBus);
        ModSounds.SOUNDS.register(modBus);
        ModParticles.PARTICLES.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModBlocks.BLOCKS.register(modBus);
        ModBlockEntities.TYPES.register(modBus);
        ModComponents.COMPONENTS.register(modBus);
        ModArmorMaterials.MATERIALS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModItems.TABS.register(modBus);
        ModRecipes.TYPES.register(modBus);
        ModRecipes.SERIALIZERS.register(modBus);
        ModAbilities.ABILITIES.register(modBus);
        modBus.addListener(ModRegistries::register);
        modBus.addListener(ModNetwork::register);
        modBus.addListener(ModEntities::registerAttributes);
        container.registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC);
    }

    /** Повертає ідентифікатор ресурсу в просторі імен моду. */
    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
