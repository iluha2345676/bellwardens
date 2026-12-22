package com.illia.bellwardens.registry;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.ability.Ability;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.neoforged.neoforge.registries.NewRegistryEvent;
import net.neoforged.neoforge.registries.RegistryBuilder;

/** Власні реєстри моду. Інші моди теж можуть додавати сюди здібності. */
public final class ModRegistries {
    public static final ResourceKey<Registry<Ability>> ABILITY_KEY =
            ResourceKey.createRegistryKey(Bellwardens.id("ability"));
    public static final Registry<Ability> ABILITIES = new RegistryBuilder<>(ABILITY_KEY).sync(true).create();

    private ModRegistries() {}

    public static void register(NewRegistryEvent event) {
        event.register(ABILITIES);
    }
}
