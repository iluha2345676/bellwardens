package com.illia.bellwardens.client;

import com.illia.bellwardens.client.gui.codex.CodexScreen;
import com.illia.bellwardens.client.gui.hud.AbilityBar;
import com.illia.bellwardens.client.gui.wheel.AbilityWheelScreen;
import com.illia.bellwardens.network.CastAbilityPayload;
import com.illia.bellwardens.network.PlayerActionPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Клавіші моду. Їх можна перепризначити в налаштуваннях керування. */
public final class KeyBindings {
    private static final String CATEGORY = "key.categories.bellwardens";

    public static final KeyMapping REINFORCE = key("reinforce", GLFW.GLFW_KEY_V);
    public static final KeyMapping MEDITATE = key("meditate", GLFW.GLFW_KEY_G);

    public static final KeyMapping CODEX = key("codex", GLFW.GLFW_KEY_K);

    public static final KeyMapping WHEEL = key("wheel", GLFW.GLFW_KEY_R);
    /** Швидкі здібності. Alt потрібен, бо самі цифри вибирають предмет у руці. */
    public static final KeyMapping[] QUICK = new KeyMapping[AbilityBar.QUICK_SLOTS];

    static {
        for (int i = 0; i < QUICK.length; i++) {
            QUICK[i] = new KeyMapping("key.bellwardens.quick_" + (i + 1), KeyConflictContext.IN_GAME, KeyModifier.ALT,
                    InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_1 + i, CATEGORY);
        }
    }

    public static final KeyMapping EXPANSE = key("expanse", GLFW.GLFW_KEY_Z);
    public static final KeyMapping CIRCLE = key("circle", GLFW.GLFW_KEY_X);
    /** За замовчуванням та сама F, що міняє предмети в руках. Поки дзвін хитається, F належить удару в такт. */
    public static final KeyMapping BEAT = key("beat", GLFW.GLFW_KEY_F);
    public static final KeyMapping BREATHE = key("breathe", GLFW.GLFW_KEY_C);
    /** Чи тримає гравець клавішу обширу з минулого тіку. */
    private static boolean expanseHeld;

    private KeyBindings() {}

    public static void register(RegisterKeyMappingsEvent event) {
        event.register(REINFORCE);
        event.register(MEDITATE);
        event.register(CODEX);
        event.register(WHEEL);
        event.register(EXPANSE);
        event.register(CIRCLE);
        event.register(BEAT);
        event.register(BREATHE);
        for (KeyMapping quick : QUICK) {
            event.register(quick);
        }
    }

    /** Обробляє всі натискання, що накопичилися за тік. */
    static void sendPresses() {
        while (REINFORCE.consumeClick()) {
            PacketDistributor.sendToServer(new PlayerActionPayload(PlayerActionPayload.Action.REINFORCE));
        }
        while (MEDITATE.consumeClick()) {
            PacketDistributor.sendToServer(new PlayerActionPayload(PlayerActionPayload.Action.MEDITATE));
        }
        while (CODEX.consumeClick()) {
            Minecraft.getInstance().setScreen(new CodexScreen());
        }
        while (WHEEL.consumeClick()) {
            Minecraft.getInstance().setScreen(new AbilityWheelScreen());
        }
        while (CIRCLE.consumeClick()) {
            PacketDistributor.sendToServer(new PlayerActionPayload(PlayerActionPayload.Action.CIRCLE));
        }
        while (BREATHE.consumeClick()) {
            PacketDistributor.sendToServer(new PlayerActionPayload(PlayerActionPayload.Action.BREATHE));
        }
        if (EXPANSE.isDown() != expanseHeld) {
            expanseHeld = !expanseHeld;
            PacketDistributor.sendToServer(new PlayerActionPayload(expanseHeld
                    ? PlayerActionPayload.Action.EXPANSE_BEGIN : PlayerActionPayload.Action.EXPANSE_CANCEL));
        }
        for (int slot = 0; slot < QUICK.length; slot++) {
            while (QUICK[slot].consumeClick()) {
                PacketDistributor.sendToServer(new CastAbilityPayload(slot));
            }
        }
    }

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.bellwardens." + name, KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM, code, CATEGORY);
    }
}
