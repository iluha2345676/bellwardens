package com.illia.bellwardens.client.gui.wheel;

import com.illia.bellwardens.ability.Ability;
import com.illia.bellwardens.client.KeyBindings;
import com.illia.bellwardens.client.gui.AbilityTooltip;
import com.illia.bellwardens.client.gui.Shapes;
import com.illia.bellwardens.client.shader.ModShaders;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.network.CastAbilityPayload;
import com.illia.bellwardens.registry.ModAbilities;
import com.illia.bellwardens.technique.Attunement;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.Input;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Колесо здібностей: тримати R, навести на місце, відпустити. Рух персонажа при цьому не зупиняється. */
public final class AbilityWheelScreen extends Screen {
    private static final int RADIUS = 74;
    private static final int DEAD_ZONE = 22;
    private static final int PLATE = 19;

    private int hovered = -1;
    private float open;

    public AbilityWheelScreen() {
        super(Component.translatable("key.bellwardens.wheel"));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        open = Mth.lerp(Math.min(1, minecraft.getTimer().getRealtimeDeltaTicks() * 0.45f), open, 1);
        Attunement attunement = WardenData.get(minecraft.player).attunement();
        float cx = width / 2f;
        float cy = height / 2f;
        if (attunement == null) {
            graphics.drawCenteredString(font, Component.translatable("message.bellwardens.no_attunement"), width / 2, height / 2 - 4, 0xF0C98A);
            return;
        }
        double dx = mouseX - cx;
        double dy = mouseY - cy;
        hovered = dx * dx + dy * dy < DEAD_ZONE * DEAD_ZONE ? -1
                : Math.floorMod(Math.round((float) (Mth.atan2(dy, dx) / Mth.TWO_PI * ModAbilities.SLOTS)) + 2, ModAbilities.SLOTS);

        float radius = RADIUS * open;
        int tint = attunement.color();
        Shapes.ring(graphics, cx, cy, radius - 1, radius + 1, Shapes.alpha(tint, 0.5f));
        // Хвиля біжить колесом, поки воно відкрите.
        float pulse = Mth.frac(ModShaders.seconds() * 0.7f);
        Shapes.ring(graphics, cx, cy, radius * pulse, radius * pulse + 1.5f, Shapes.alpha(0xF0B04E, (1 - pulse) * 0.4f));
        for (int slot = 0; slot < ModAbilities.SLOTS; slot++) {
            renderSlot(graphics, attunement, slot, cx, cy, radius, tint);
        }
        Ability ability = hovered < 0 ? null : ModAbilities.find(attunement, hovered);
        if (ability != null) {
            graphics.drawCenteredString(font, ability.displayName(), width / 2, height / 2 - 10, 0xF0C98A);
            graphics.drawCenteredString(font, AbilityTooltip.numbers(ability, minecraft.player), width / 2, height / 2 + 2, 0x9FD8C6);
        }
    }

    private void renderSlot(GuiGraphics graphics, Attunement attunement, int slot, float cx, float cy, float radius, int tint) {
        float angle = Mth.TWO_PI * (slot - 2) / ModAbilities.SLOTS;
        float x = cx + Mth.cos(angle) * radius;
        float y = cy + Mth.sin(angle) * radius;
        Ability ability = ModAbilities.find(attunement, slot);
        if (ability == null) {
            Shapes.ring(graphics, x, y, 3, 4.5f, Shapes.alpha(tint, 0.35f));
            return;
        }
        boolean active = slot == hovered;
        int cooldown = WardenData.get(minecraft.player).cooldown(ability.id());
        float plate = (active ? PLATE + 3 : PLATE) * open;
        Shapes.ring(graphics, x, y, 0, plate, 0xE0142022);
        Shapes.ring(graphics, x, y, plate - 2, plate, active ? 0xFFF0B04E : Shapes.alpha(tint, 0.9f));
        AbilityIcon.render(graphics, ability, (int) x - 8, (int) y - 8, 16, cooldown > 0 ? 0.35f : 1);
        if (cooldown > 0) {
            graphics.drawCenteredString(font, String.valueOf((cooldown + 19) / 20), (int) x, (int) y - 4, 0xFFFFFF);
        }
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (KeyBindings.WHEEL.matches(keyCode, scanCode)) {
            confirm();
            return true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        confirm();
        return true;
    }

    private void confirm() {
        if (hovered >= 0) {
            PacketDistributor.sendToServer(new CastAbilityPayload(hovered));
        }
        onClose();
    }

    /** Поки колесо відкрите, гра не читає клавіші руху, тому читаємо їх самі. */
    public static void keepMoving(Input input) {
        Options options = Minecraft.getInstance().options;
        input.up = isDown(options.keyUp);
        input.down = isDown(options.keyDown);
        input.left = isDown(options.keyLeft);
        input.right = isDown(options.keyRight);
        input.jumping = isDown(options.keyJump);
        input.forwardImpulse = input.up == input.down ? 0 : input.up ? 1 : -1;
        input.leftImpulse = input.left == input.right ? 0 : input.left ? 1 : -1;
    }

    private static boolean isDown(KeyMapping key) {
        long window = Minecraft.getInstance().getWindow().getWindow();
        InputConstants.Key bound = key.getKey();
        if (bound.getType() == InputConstants.Type.MOUSE) {
            return GLFW.glfwGetMouseButton(window, bound.getValue()) == GLFW.GLFW_PRESS;
        }
        return bound.getValue() >= 0 && InputConstants.isKeyDown(window, bound.getValue());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
