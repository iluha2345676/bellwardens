package com.illia.bellwardens.client.gui.wheel;

import com.illia.bellwardens.ability.Ability;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;

/** Малює іконку здібності потрібного розміру та яскравості. */
public final class AbilityIcon {
    private AbilityIcon() {}

    public static void render(GuiGraphics graphics, Ability ability, int x, int y, int size, float brightness) {
        RenderSystem.enableBlend();
        graphics.setColor(brightness, brightness, brightness, 1);
        graphics.blit(ability.icon(), x, y, size, size, 0, 0, 16, 16, 16, 16);
        graphics.setColor(1, 1, 1, 1);
    }
}
