package com.illia.bellwardens.client.combat;

import com.illia.bellwardens.client.shader.ModShaders;
import com.illia.bellwardens.config.ClientConfig;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** Тряска камери. Силу додають удари, далі вона швидко згасає. */
public final class CameraShake {
    private static final float DECAY = 0.82f;
    private static final float DEGREES = 2.6f;

    private static float strength;
    private static float before;

    private CameraShake() {}

    public static void add(float amount) {
        strength = Math.min(1.5f, strength + amount);
    }

    public static void tick() {
        before = strength;
        strength = strength < 0.01f ? 0 : strength * DECAY;
    }

    public static void apply(ViewportEvent.ComputeCameraAngles event) {
        float power = Mth.lerp((float) event.getPartialTick(), before, strength) * DEGREES * ClientConfig.SCREEN_SHAKE.get().floatValue();
        if (power < 0.01f) {
            return;
        }
        float time = ModShaders.seconds();
        event.setPitch(event.getPitch() + power * Mth.sin(time * 71));
        event.setYaw(event.getYaw() + power * 0.7f * Mth.sin(time * 59 + 1));
        event.setRoll(event.getRoll() + power * 0.8f * Mth.sin(time * 47 + 2));
    }
}
