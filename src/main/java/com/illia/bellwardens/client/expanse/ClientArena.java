package com.illia.bellwardens.client.expanse;

import com.illia.bellwardens.client.boss.BossTitle;
import com.illia.bellwardens.client.boss.ClientBoss;
import com.illia.bellwardens.entity.boss.GreatPromise;
import com.illia.bellwardens.entity.boss.PromiseKind;
import com.illia.bellwardens.expanse.ExpanseDimension;
import com.illia.bellwardens.network.ArenaStatePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

/** Обшир боса на клієнті: чий він, скільки триває і чи завмер після відповіді гравця. */
public final class ClientArena {
    private static ArenaStatePayload state = ArenaStatePayload.NONE;
    /** Бос, чий обшир щойно відкрився: його небо потрібне ще до першого пакета зсередини. */
    private static PromiseKind expected;
    private static int elapsed;
    private static float tension;
    private static float previousTension;

    private ClientArena() {}

    public static void accept(ArenaStatePayload payload) {
        state = payload;
        elapsed = 0;
        if (payload.active()) {
            expected = null;
        }
    }

    public static void showTitle(PromiseKind kind) {
        expected = kind;
        BossTitle.showExpanse(kind);
    }

    public static void clear() {
        state = ArenaStatePayload.NONE;
        expected = null;
    }

    /** Стан або null, якщо гравець не в обширі боса. */
    public static ArenaStatePayload state() {
        Minecraft minecraft = Minecraft.getInstance();
        return state.active() && minecraft.level != null && ExpanseDimension.is(minecraft.level) ? state : null;
    }

    public static float age(float partialTick) {
        return state.pause() > 0 ? state.age() : state.age() + elapsed + partialTick;
    }

    /** Скільки секунд правила обширу ще стоятимуть. */
    public static int pauseSeconds() {
        return state() == null ? 0 : (Math.max(0, state.pause() - elapsed) + 19) / 20;
    }

    /** Вигляд обширу боса або null, якщо довкола щось інше. */
    static ArenaView view() {
        ArenaStatePayload current = state();
        if (current != null) {
            return ArenaView.of(current.kind());
        }
        return expected != null && ClientExpanse.state() == null ? ArenaView.of(expected) : null;
    }

    static float tension(float partialTick) {
        return Mth.lerp(partialTick, previousTension, tension);
    }

    static void tick() {
        elapsed++;
        previousTension = tension;
        GreatPromise boss = ClientBoss.nearest();
        tension = Mth.lerp(0.12f, tension, boss != null && boss.isTense() ? 1 : 0);
    }
}
