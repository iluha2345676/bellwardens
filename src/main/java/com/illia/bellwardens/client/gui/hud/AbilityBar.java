package com.illia.bellwardens.client.gui.hud;

import com.illia.bellwardens.ability.Ability;
import com.illia.bellwardens.client.anim.HandGestures;
import com.illia.bellwardens.client.gui.Shapes;
import com.illia.bellwardens.client.gui.wheel.AbilityIcon;
import com.illia.bellwardens.config.ClientConfig;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.registry.ModAbilities;
import com.illia.bellwardens.technique.Attunement;
import com.illia.bellwardens.technique.clay.ClayAbility;
import com.illia.bellwardens.technique.clock.Spring;
import com.illia.bellwardens.technique.glass.LightSense;
import com.illia.bellwardens.technique.hive.Swarm;
import com.illia.bellwardens.technique.knot.Tension;
import com.illia.bellwardens.technique.post.Stamps;
import com.illia.bellwardens.technique.rime.Frost;
import com.illia.bellwardens.technique.rust.Scrap;
import com.illia.bellwardens.technique.tide.TideCycle;
import com.illia.bellwardens.technique.voiceless.Silence;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Швидкі здібності над шкалою, шкала ладу й смужка замаху під прицілом. */
public final class AbilityBar {
    public static final int QUICK_SLOTS = 4;
    private static final int CELL = 18;

    private AbilityBar() {}

    public static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.options.hideGui || minecraft.player.isSpectator()
                || !ClientConfig.SHOW_HUD.get()) {
            return;
        }
        WardenData data = WardenData.get(minecraft.player);
        Attunement attunement = data.attunement();
        if (attunement == null) {
            return;
        }
        int width = QUICK_SLOTS * CELL + 5;
        int x = Math.min(graphics.guiWidth() / 2 + 100, graphics.guiWidth() - width - 2) + ClientConfig.HUD_X.get();
        int y = graphics.guiHeight() - 58 + ClientConfig.HUD_Y.get();
        for (int slot = 0; slot < QUICK_SLOTS; slot++) {
            Ability ability = ModAbilities.find(attunement, slot);
            if (ability != null) {
                renderCell(graphics, minecraft, ability, Math.max(data.cooldown(ability.id()), data.burnout()), x + slot * CELL, y);
            }
        }
        float partialTick = delta.getGameTimeDeltaPartialTick(false);
        int gauge = x + QUICK_SLOTS * CELL;
        switch (attunement) {
            case TIDE -> renderTide(graphics, minecraft, gauge, y, partialTick);
            case GLASS -> renderLight(graphics, LightSense.brightness(minecraft.player), gauge, y);
            case CLAY -> renderGround(graphics, ClayAbility.standsOnClay(minecraft.player), gauge, y);
            case KNOT -> renderSteps(graphics, Tension.ropes(minecraft.player), Tension.MAX, 0xFFD0606A, gauge, y);
            case POST -> renderSteps(graphics, Stamps.count(minecraft.player), 4, 0xFF86A4D6, gauge, y);
            case CLOCK -> renderSteps(graphics, Spring.coils(minecraft.player), Spring.MAX, 0xFFE8B64A, gauge, y);
            case HIVE -> renderSteps(graphics, Swarm.count(minecraft.player), Swarm.MAX, 0xFFF6C544, gauge, y);
            case RIME -> renderSteps(graphics, Frost.steps(minecraft.player), Frost.MAX, 0xFFBFE4F4, gauge, y);
            case RUST -> renderSteps(graphics, Scrap.count(minecraft.player), Scrap.MAX, 0xFFD08048, gauge, y);
            case VOICELESS -> renderSteps(graphics, calm(minecraft.player), 3, 0xFFF2EADA, gauge, y);
            default -> {}
        }
        float progress = HandGestures.ownProgress(partialTick);
        if (progress >= 0) {
            int left = graphics.guiWidth() / 2 - 15;
            int top = graphics.guiHeight() / 2 + 12;
            graphics.fill(left, top, left + 30, top + 2, 0x90101A1C);
            graphics.fill(left, top, left + Math.round(30 * progress), top + 2, 0xFFF0B04E);
        }
    }

    private static void renderCell(GuiGraphics graphics, Minecraft minecraft, Ability ability, int cooldown, int x, int y) {
        graphics.fill(x, y, x + 16, y + 16, 0xA0142022);
        AbilityIcon.render(graphics, ability, x, y, 16, cooldown > 0 ? 0.45f : 1);
        int total = Math.max(ability.stats().cooldown(), cooldown);
        if (cooldown > 0) {
            // Темна вода сходить, поки здібність відновлюється.
            int covered = Mth.clamp(Mth.ceil(16f * cooldown / total), 0, 16);
            graphics.fill(x, y + 16 - covered, x + 16, y + 16, 0x90081214);
            graphics.drawCenteredString(minecraft.font, String.valueOf((cooldown + 19) / 20), x + 8, y + 4, 0xFFFFFF);
        }
    }

    /** Стовпчик світла: що він вищий, то сильніше скло. */
    private static void renderLight(GuiGraphics graphics, float brightness, int x, int y) {
        int level = Math.round(14 * brightness);
        graphics.fill(x, y, x + 5, y + 16, 0xD0142022);
        graphics.fill(x + 1, y + 15 - level, x + 4, y + 15, brightness > 0.5f ? 0xFFFFE9A8 : 0xFF7D8E9A);
        graphics.fill(x, y + 7, x + 5, y + 8, Shapes.alpha(0x8FD6D2, 0.9f));
    }

    /** Шар землі під ногами: рудий, коли гончар стоїть на глині, і сірий, коли матеріалу немає. */
    private static void renderGround(GuiGraphics graphics, boolean onClay, int x, int y) {
        graphics.fill(x, y, x + 5, y + 16, 0xD0142022);
        for (int row = 0; row < 3; row++) {
            int top = y + 11 - row * 4;
            graphics.fill(x + 1, top, x + 4, top + 3, onClay ? 0xFFC9784A - row * 0x101008 : 0xFF3A4646);
        }
    }

    /** Стовпчик поділок: напнуті мотузки, марки на ворогах, витки пружини або бджоли в рої. */
    private static void renderSteps(GuiGraphics graphics, int filled, int total, int color, int x, int y) {
        graphics.fill(x, y, x + 5, y + 16, 0xD0142022);
        for (int step = 0; step < total; step++) {
            int bottom = y + 15 - step * 14 / total;
            graphics.fill(x + 1, bottom - 14 / total + 1, x + 4, bottom, step < filled ? color : 0xFF3A4646);
        }
    }

    /** Наскільки тихо гравець рухається просто зараз: від цього залежить, як швидко збирається тиша. */
    private static int calm(LocalPlayer player) {
        return WardenData.get(player).energy() >= WardenData.get(player).maxEnergy() ? 3
                : Silence.calm(player, player.position().distanceTo(new Vec3(player.xo, player.yo, player.zo)));
    }

    /** Водомірна рейка: угорі приплив, унизу відплив. */
    private static void renderTide(GuiGraphics graphics, Minecraft minecraft, int x, int y, float partialTick) {
        boolean high = TideCycle.isHigh(minecraft.level);
        int level = Math.round(14 * TideCycle.height(minecraft.level, partialTick));
        graphics.fill(x, y, x + 5, y + 16, 0xD0142022);
        graphics.fill(x + 1, y + 15 - level, x + 4, y + 15, high ? 0xFF6FD0D8 : 0xFF3C7E8C);
        graphics.fill(x, y + 7, x + 5, y + 8, Shapes.alpha(0xF0B04E, 0.9f));
    }
}
