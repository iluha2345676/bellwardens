package com.illia.bellwardens;

import com.illia.bellwardens.client.KeyBindings;
import com.illia.bellwardens.client.gui.hud.HudLayers;
import com.illia.bellwardens.client.render.ClientRenderers;
import com.illia.bellwardens.client.shader.ModShaders;
import com.illia.bellwardens.config.ClientConfig;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** Клієнтська точка входу: клавіші, клієнтський конфіг і екран налаштувань. */
@Mod(value = Bellwardens.MOD_ID, dist = Dist.CLIENT)
public final class BellwardensClient {
    public BellwardensClient(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener(KeyBindings::register);
        modBus.addListener(ModShaders::register);
        modBus.addListener(HudLayers::register);
        modBus.addListener(ClientRenderers::registerEntities);
        modBus.addListener(ClientRenderers::addLayers);
        modBus.addListener(ClientRenderers::registerParticles);
        modBus.addListener(ClientRenderers::registerSky);
        modBus.addListener(ClientRenderers::registerTravelScreens);
    }
}
