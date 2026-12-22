package com.illia.bellwardens.client.gui;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.client.boss.BossMusic;
import com.illia.bellwardens.client.gui.title.WardenTitleScreen;
import com.illia.bellwardens.client.sound.TitleMusic;
import com.illia.bellwardens.config.ClientConfig;
import net.minecraft.client.gui.screens.TitleScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;

/** Підміняє головний екран, малює переходи поверх меню й керує музикою. */
@EventBusSubscriber(modid = Bellwardens.MOD_ID, value = Dist.CLIENT)
public final class ScreenEvents {
    private ScreenEvents() {}

    @SubscribeEvent
    public static void onOpening(ScreenEvent.Opening event) {
        // Лише стандартний екран: головні меню інших модів лишаються недоторканими.
        if (event.getNewScreen() != null && event.getNewScreen().getClass() == TitleScreen.class
                && ClientConfig.CUSTOM_TITLE.get()) {
            event.setNewScreen(new WardenTitleScreen());
        }
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        ScreenTransition.tick();
        TitleMusic.tick();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRender(ScreenEvent.Render.Post event) {
        ScreenTransition.render(event.getGuiGraphics());
    }

    /** Поки екран закривається, повторні натискання ігноруються. */
    @SubscribeEvent
    public static void onClick(ScreenEvent.MouseButtonPressed.Pre event) {
        if (ScreenTransition.isClosing()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onSelectMusic(SelectMusicEvent event) {
        if (TitleMusic.isWanted() || BossMusic.isWanted()) {
            event.overrideMusic(null);
        }
    }
}
