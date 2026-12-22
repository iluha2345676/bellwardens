package com.illia.bellwardens.client.gui;

import com.illia.bellwardens.ability.Ability;
import com.illia.bellwardens.ability.AbilityStats;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/** Рядки підказки до здібності: назва, опис і числа з балансу. */
public final class AbilityTooltip {
    private AbilityTooltip() {}

    public static Component numbers(Ability ability, Player player) {
        AbilityStats stats = ability.stats();
        return Component.translatable("codex.bellwardens.ability_numbers",
                number(stats.cost() * ability.costFactor(player)),
                number(stats.cooldown() * ability.cooldownFactor(player) / 20));
    }

    public static List<Component> lines(Ability ability, Player player) {
        AbilityStats stats = ability.stats();
        List<Component> lines = new ArrayList<>();
        lines.add(ability.displayName().copy().withStyle(style -> style.withColor(0xF0C98A)));
        lines.add(numbers(ability, player).copy().withStyle(style -> style.withColor(0x6FD0B0)));
        if (stats.damage() > 0) {
            lines.add(Component.translatable("codex.bellwardens.ability_damage", number(stats.damage() * ability.powerFactor(player))));
        }
        if (stats.radius() > 0) {
            lines.add(Component.translatable("codex.bellwardens.ability_radius", number(stats.radius() * ability.powerFactor(player))));
        }
        return lines;
    }

    private static String number(float value) {
        return value == Math.round(value) ? String.valueOf(Math.round(value)) : String.format(Locale.ROOT, "%.1f", value);
    }
}
