package com.illia.bellwardens.ability;

import com.illia.bellwardens.registry.ModRegistries;
import com.illia.bellwardens.technique.Attunement;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/** Здібність ладу. Перевірки, витрати й перезарядку виконує AbilityExecutor, а клас описує лише дію. */
public abstract class Ability {
    private final Attunement attunement;
    private final int slot;
    private final Gesture gesture;

    protected Ability(Attunement attunement, int slot, Gesture gesture) {
        this.attunement = attunement;
        this.slot = slot;
        this.gesture = gesture;
    }

    /** Виконується на сервері після завершення жесту. */
    public abstract void cast(AbilityContext context);

    /** Множник витрат залежно від світу навколо гравця. */
    public float costFactor(Player player) {
        return 1;
    }

    /** Множник перезарядки залежно від світу навколо гравця. */
    public float cooldownFactor(Player player) {
        return 1;
    }

    /** Множник сили залежно від світу навколо гравця. */
    public float powerFactor(Player player) {
        return 1;
    }

    public final Attunement attunement() {
        return attunement;
    }

    /** Місце на колесі, від 0 до 7. */
    public final int slot() {
        return slot;
    }

    public final Gesture gesture() {
        return gesture;
    }

    public final ResourceLocation id() {
        return ModRegistries.ABILITIES.getKey(this);
    }

    public final AbilityStats stats() {
        return AbilityStatsLoader.get(id());
    }

    public final Component displayName() {
        return Component.translatable("ability." + id().toLanguageKey());
    }

    public final Component description() {
        return Component.translatable("ability." + id().toLanguageKey() + ".desc");
    }

    public final ResourceLocation icon() {
        return id().withPath(path -> "textures/gui/ability/" + path + ".png");
    }
}
