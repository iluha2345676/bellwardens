package com.illia.bellwardens.client.gui.hud;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.client.boss.BossHud;
import com.illia.bellwardens.client.boss.BossTitle;
import com.illia.bellwardens.client.combat.CombatHud;
import com.illia.bellwardens.client.expanse.ExpanseCinematic;
import com.illia.bellwardens.client.expanse.ExpanseHud;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** Реєструє шари ігрового інтерфейсу моду. */
public final class HudLayers {
    private HudLayers() {}

    public static void register(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.HOTBAR, Bellwardens.id("resonance"), ResonanceGauge::render);
        event.registerAbove(VanillaGuiLayers.HOTBAR, Bellwardens.id("abilities"), AbilityBar::render);
        event.registerAbove(VanillaGuiLayers.HOTBAR, Bellwardens.id("vows"), VowHud::render);
        event.registerAbove(VanillaGuiLayers.HOTBAR, Bellwardens.id("weapon"), WeaponHud::render);
        event.registerAbove(VanillaGuiLayers.HOTBAR, Bellwardens.id("requests"), QuestHud::render);
        event.registerAbove(VanillaGuiLayers.CROSSHAIR, Bellwardens.id("combat"), CombatHud::render);
        event.registerAboveAll(Bellwardens.id("expanse"), ExpanseHud::render);
        event.registerAboveAll(Bellwardens.id("expanse_title"), ExpanseCinematic::renderTitle);
        event.registerAboveAll(Bellwardens.id("boss"), BossHud::render);
        event.registerAboveAll(Bellwardens.id("boss_title"), BossTitle::render);
        event.registerAboveAll(Bellwardens.id("rank_up"), RankUpOverlay::render);
    }
}
