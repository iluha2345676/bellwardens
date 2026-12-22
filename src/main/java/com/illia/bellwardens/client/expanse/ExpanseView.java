package com.illia.bellwardens.client.expanse;

import com.illia.bellwardens.technique.Attunement;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Як обшир виглядає на клієнті: туман, підказки, частинки й те, що рухається. Небо малює expanse_sky за номером kind. */
public interface ExpanseView {
    /** Номер неба в шейдері. */
    int kind();

    /** Напруга ритму від 0 до 1: рівень моря, сила променя або жар печі. */
    float mood(float age);

    /** Туман: колір і дві відстані, де він починається й де ховає все. */
    Fog fog(float mood);

    /** Підказка вгорі екрана або null, коли попереджати ні про що. */
    Hint hint(float age, boolean own);

    SoundEvent ambience();

    void spawnParticle(ClientLevel level, RandomSource random, Vec3 spot, float age);

    default void render(RenderLevelStageEvent event, Vec3 center, float age, float partialTick) {}

    record Fog(float red, float green, float blue, float near, float far) {}

    record Hint(Component text, int color) {
        static Hint of(String key, int color) {
            return new Hint(Component.translatable("expanse.bellwardens." + key), color);
        }
    }

    static ExpanseView of(Attunement attunement) {
        return switch (attunement) {
            case GLASS -> WindowView.INSTANCE;
            case CLAY -> WorkshopView.INSTANCE;
            case KNOT -> LoomView.INSTANCE;
            case POST -> PostView.INSTANCE;
            case CLOCK -> DialView.INSTANCE;
            case HIVE -> CombView.INSTANCE;
            case RIME -> NightView.INSTANCE;
            case RUST -> YardView.INSTANCE;
            default -> SeaView.INSTANCE;
        };
    }
}
