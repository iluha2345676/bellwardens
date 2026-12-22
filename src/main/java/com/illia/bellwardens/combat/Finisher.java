package com.illia.bellwardens.combat;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.registry.ModSounds;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;

/** Завершальні удари комбо. Який саме вийде, залежить від кількості легких ударів перед правою кнопкою. */
public enum Finisher {
    /** ЛКМ, ЛКМ, ПКМ: поштовх, що відкидає ціль. */
    SWING(2, 1.4f, 4, 0, Strike.PUSH, ModSounds.COMBO_SWING),
    /** ЛКМ тричі, ПКМ: удар по колу. */
    ROUND(3, 1.2f, 6, 3.5f, Strike.ROUND, ModSounds.COMBO_ROUND),
    /** ЛКМ чотири рази, ПКМ: удар згори, що приголомшує. */
    GREAT_TOLL(4, 2f, 9, 2.5f, Strike.HAMMER, ModSounds.COMBO_TOLL);

    public final int hits;
    /** Множник шкоди зброї. */
    final float power;
    final float cost;
    /** Радіус ураження. Нуль означає лише одну ціль. */
    final float radius;
    final Strike strike;
    final Supplier<SoundEvent> sound;

    Finisher(int hits, float power, float cost, float radius, Strike strike, Supplier<SoundEvent> sound) {
        this.hits = hits;
        this.power = power;
        this.cost = cost;
        this.radius = radius;
        this.strike = strike;
        this.sound = sound;
    }

    /** Завершення для такої кількості легких ударів або null, якщо їх замало. */
    public static Finisher forHits(int hits) {
        Finisher result = null;
        for (Finisher finisher : values()) {
            if (hits >= finisher.hits) {
                result = finisher;
            }
        }
        return result;
    }

    public Component displayName() {
        return Component.translatable("combo." + Bellwardens.MOD_ID + "." + name().toLowerCase(Locale.ROOT));
    }
}
