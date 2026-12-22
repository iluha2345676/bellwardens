package com.illia.bellwardens.item;

import com.illia.bellwardens.registry.ModComponents;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Виливок із голосом: що влучніше зупинено метал, то чистіше звучить річ. */
public interface VoicedItem {
    /** Скільки шкоди додає зброї кожен щабель голосу. */
    float DAMAGE = 0.05f;
    /** Скільки шкоди спиняє кожен щабель голосу одного предмета броні. */
    float DEFENSE = 0.01f;

    static int voice(ItemStack stack) {
        return stack.getOrDefault(ModComponents.VOICE, 0);
    }

    static Component voiceName(int voice) {
        return Component.translatable("voice.bellwardens." + voice);
    }

    static void describe(ItemStack stack, List<Component> lines) {
        if (stack.has(ModComponents.VOICE)) {
            lines.add(Component.translatable("tooltip.bellwardens.voice", voiceName(voice(stack))).withColor(0xF0C98A));
        }
    }
}
