package com.illia.bellwardens.client;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.client.anim.HandGestures;
import com.illia.bellwardens.client.anim.StrikeAnimations;
import com.illia.bellwardens.client.aura.AuraView;
import com.illia.bellwardens.client.boss.ClientBoss;
import com.illia.bellwardens.client.combat.CameraFocus;
import com.illia.bellwardens.client.combat.CameraShake;
import com.illia.bellwardens.client.combat.ClientCombat;
import com.illia.bellwardens.client.combat.CombatInput;
import com.illia.bellwardens.client.combat.DamageNumbers;
import com.illia.bellwardens.client.combat.EchoTrail;
import com.illia.bellwardens.client.expanse.ClientArena;
import com.illia.bellwardens.client.expanse.ClientExpanse;
import com.illia.bellwardens.client.expanse.ExpanseCinematic;
import com.illia.bellwardens.client.expanse.ExpanseSky;
import com.illia.bellwardens.client.gui.wheel.AbilityWheelScreen;
import com.illia.bellwardens.client.shader.ScreenEffects;
import com.illia.bellwardens.client.zone.ClientZone;
import com.illia.bellwardens.client.zone.ZoneView;
import com.illia.bellwardens.config.ClientConfig;
import com.illia.bellwardens.data.WardenData;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;

/** Клієнтські події: клавіші, аури, камера й туман обширу, розмиття при виснаженні, рядок на екрані F3. */
@EventBusSubscriber(modid = Bellwardens.MOD_ID, value = Dist.CLIENT)
public final class ClientEvents {
    private ClientEvents() {}

    /** До того, як гра обробить свої клавіші: удар у такт може забрати натискання F собі. */
    @SubscribeEvent
    public static void onTickStart(ClientTickEvent.Pre event) {
        if (Minecraft.getInstance().player != null) {
            CombatInput.tick(Minecraft.getInstance());
        }
    }

    @SubscribeEvent
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        CombatInput.onClick(event);
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        KeyBindings.sendPresses();
        ExpanseCinematic.tick(minecraft);
        if (!minecraft.isPaused()) {
            ClientAuras.tick(minecraft);
            HandGestures.tick();
            StrikeAnimations.tick(minecraft);
            ClientCombat.tick(minecraft);
            CameraShake.tick();
            CameraFocus.tick();
            ScreenEffects.tick(minecraft);
            EchoTrail.tick(minecraft);
            ClientBoss.tick(minecraft);
            ClientExpanse.tick(minecraft);
            ClientZone.tick(minecraft);
            WardenData.get(minecraft.player).tickCooldowns();
        }
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        HandGestures.renderFirstPerson(event);
        if (!event.isCanceled()) {
            StrikeAnimations.renderFirstPerson(event);
        }
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (Minecraft.getInstance().screen instanceof AbilityWheelScreen) {
            AbilityWheelScreen.keepMoving(event.getInput());
        }
        if (HandGestures.isListening()) {
            // Поки триває жест обширу, гравець ледве переставляє ноги.
            event.getInput().leftImpulse *= 0.2f;
            event.getInput().forwardImpulse *= 0.2f;
            event.getInput().jumping = false;
        }
        float pace = CombatInput.pace();
        event.getInput().leftImpulse *= pace;
        event.getInput().forwardImpulse *= pace;
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        ExpanseCinematic.turnCamera(event);
        CameraShake.apply(event);
    }

    @SubscribeEvent
    public static void onCameraDistance(CalculateDetachedCameraDistanceEvent event) {
        ExpanseCinematic.moveCamera(event);
    }

    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        // Руки малюються з власним полем зору, його не чіпаємо.
        if (event.usedConfiguredFov()) {
            CameraFocus.apply(event);
        }
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        ExpanseSky.setupFog(event);
        ClientZone.setupFog(event);
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        ExpanseSky.tintFog(event);
        ClientZone.tintFog(event);
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        ClientExpanse.render(event);
        ZoneView.render(event);
        AuraView.render(event);
        EchoTrail.render(event);
        DamageNumbers.render(event);
    }

    @SubscribeEvent
    public static void onLeaveLevel(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            ClientAuras.forget(event.getEntity().getId());
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientAuras.clear();
        ClientExpanse.clear();
        ClientArena.clear();
        ClientBoss.clear();
        ClientZone.clear();
        ClientCombat.clear();
        CameraFocus.clear();
        ScreenEffects.clear();
        StrikeAnimations.clear();
        EchoTrail.clear();
        DamageNumbers.clear();
    }

    /** Ефекти екрана й розмиття лягають на світ до малювання інтерфейсу, тому сам HUD лишається чітким. */
    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            ScreenEffects.render(event.getGuiGraphics(), event.getPartialTick().getGameTimeDeltaPartialTick(false));
        }
        if (minecraft.player == null || minecraft.screen != null || !ClientConfig.EXHAUSTION_BLUR.get()
                || !WardenData.get(minecraft.player).isExhausted()) {
            return;
        }
        minecraft.gameRenderer.processBlurEffect(event.getPartialTick().getGameTimeDeltaPartialTick(false));
        minecraft.getMainRenderTarget().bindWrite(false);
    }

    @SubscribeEvent
    public static void onDebugText(CustomizeGuiOverlayEvent.DebugText event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || !minecraft.getDebugOverlay().showDebugScreen()
                || !ClientConfig.DEBUG_LINE.get()) {
            return;
        }
        WardenData data = WardenData.get(minecraft.player);
        event.getLeft().add("");
        event.getLeft().add(String.format(Locale.ROOT, "[Bellwardens] %.1f/%.0f  L%d %d/%d XP  %s  exhausted %ds",
                data.energy(), data.maxEnergy(), data.level(), data.xp(), data.xpForNextLevel(),
                data.rank(), (data.exhaustedTicks() + 19) / 20));
    }
}
