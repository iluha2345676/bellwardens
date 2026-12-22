package com.illia.bellwardens.client.expanse;

import com.illia.bellwardens.config.ClientConfig;
import com.illia.bellwardens.expanse.ExpanseDimension;
import com.illia.bellwardens.network.ExpanseStatePayload;
import com.illia.bellwardens.technique.Attunement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Стан обширу, у якому зараз гравець. Між пакетами час рахується на клієнті. */
public final class ClientExpanse {
    private static ExpanseStatePayload state = ExpanseStatePayload.NONE;
    private static int elapsed;
    private static float shownBalance = 0.5f;
    private static float previousBalance = 0.5f;

    private ClientExpanse() {}

    public static void accept(ExpanseStatePayload payload) {
        if (payload.balance() >= 0 && state.balance() < 0) {
            shownBalance = previousBalance = 0.5f;
        }
        state = payload;
        elapsed = 0;
    }

    public static void clear() {
        state = ExpanseStatePayload.NONE;
    }

    /** Стан або null, якщо гравець не в обширі. */
    public static ExpanseStatePayload state() {
        Minecraft minecraft = Minecraft.getInstance();
        return state.active() && minecraft.level != null && ExpanseDimension.is(minecraft.level) ? state : null;
    }

    public static boolean isClash() {
        return state.balance() >= 0;
    }

    /** Під час зіткнення ритм обширу стоїть. */
    public static float age(float partialTick) {
        return isClash() ? state.age() : state.age() + elapsed + partialTick;
    }

    public static float timeLeft() {
        return isClash() ? state.timeLeft() : Math.max(0, state.timeLeft() - elapsed);
    }

    /** Частка господаря, згладжена між пакетами. */
    public static float balance(float partialTick) {
        return Mth.lerp(partialTick, previousBalance, shownBalance);
    }

    /** Лад обширу навколо гравця або null. */
    public static Attunement attunement() {
        ExpanseStatePayload current = state();
        return current == null ? null : current.attunement();
    }

    /** Вигляд поточного обширу. Поки пакет іде, показує «Дно без моря». */
    static ExpanseView view() {
        ArenaView arena = ClientArena.view();
        if (arena != null) {
            return arena;
        }
        return ExpanseView.of(state.attunement());
    }

    static ExpanseView rivalView() {
        return ExpanseView.of(state.rivalAttunement());
    }

    static float mood(float partialTick) {
        return ClientArena.view() != null ? ClientArena.tension(partialTick) : state() == null ? 0 : view().mood(age(partialTick));
    }

    public static void tick(Minecraft minecraft) {
        elapsed++;
        previousBalance = shownBalance;
        if (isClash()) {
            shownBalance = Mth.lerp(0.25f, shownBalance, state.balance());
        }
        ClientArena.tick();
        ExpanseAmbience.update(minecraft);
        if (state() != null || ClientArena.state() != null) {
            spawnParticles(minecraft.level, minecraft.player.position());
        }
    }

    private static void spawnParticles(ClientLevel level, Vec3 around) {
        RandomSource random = level.random;
        for (int i = 0; i < ClientConfig.QUALITY.get().particles; i++) {
            Vec3 spot = around.add((random.nextDouble() - 0.5) * 28, random.nextDouble() * 9 - 1, (random.nextDouble() - 0.5) * 28);
            view().spawnParticle(level, random, spot, ClientArena.state() != null ? ClientArena.age(0) : age(0));
        }
    }

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        if (ClientArena.state() != null) {
            view().render(event, Vec3.atBottomCenterOf(ClientArena.state().center()), ClientArena.age(partialTick), partialTick);
        } else if (state() != null) {
            view().render(event, Vec3.atBottomCenterOf(state.center()), age(partialTick), partialTick);
        }
    }
}
