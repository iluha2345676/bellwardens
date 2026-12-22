package com.illia.bellwardens.client.combat;

import com.illia.bellwardens.client.shader.ScreenEffects;
import com.illia.bellwardens.combat.Combo;
import com.illia.bellwardens.combat.Finisher;
import com.illia.bellwardens.network.BeatPayload;
import com.illia.bellwardens.network.BreathPayload;
import com.illia.bellwardens.network.ComboPayload;
import net.minecraft.client.Minecraft;

/** Бойовий стан власного гравця для індикаторів: комбо, хід язика дзвона, передзвін і подих. */
public final class ClientCombat {
    private static final int COMBAT_TICKS = 160;
    /** Скільки тіків видно підсумок такту чи завершального удару. */
    static final int RESULT_TICKS = 14;

    private static int ticks;
    private static int lastFight = -COMBAT_TICKS;

    private static int comboHits;
    private static int comboUntil;
    private static Finisher finished;
    private static int finishedAt;

    private static BeatPayload beat;
    private static int beatStart;
    private static BeatPayload result;
    private static int resultAt;

    private static BreathPayload breath;
    private static int breathStart;

    private ClientCombat() {}

    public static void tick(Minecraft minecraft) {
        ticks++;
        if (minecraft.player.hurtTime > 0) {
            noteFight();
        }
        if (beat != null && ticks - beatStart > beat.contact() + beat.window() + 3) {
            beat = null;
        }
    }

    public static void clear() {
        comboHits = 0;
        beat = null;
        result = null;
        breath = null;
        finished = null;
        lastFight = ticks - COMBAT_TICKS;
    }

    /** Гравець щойно бився або дістав удар. */
    static void noteFight() {
        lastFight = ticks;
    }

    static boolean isFighting() {
        return ticks - lastFight < COMBAT_TICKS;
    }

    // --- Комбо ---

    public static void onCombo(ComboPayload payload) {
        noteFight();
        if (payload.finished()) {
            finished = Finisher.forHits(payload.hits());
            finishedAt = ticks;
            comboHits = 0;
        } else {
            comboHits = payload.hits();
            comboUntil = ticks + Combo.TIMEOUT;
        }
    }

    static int comboHits() {
        return ticks < comboUntil ? comboHits : 0;
    }

    /** Частка часу, що лишилася ланцюжку. */
    static float comboTime(float partialTick) {
        return Math.max(0, (comboUntil - ticks - partialTick) / Combo.TIMEOUT);
    }

    static void dropCombo() {
        comboHits = 0;
    }

    /** Щойно виконане завершення або null. */
    static Finisher finished() {
        return ticks - finishedAt < RESULT_TICKS ? finished : null;
    }

    // --- Такт ---

    public static void onBeat(BeatPayload payload) {
        ScreenEffects.onBeat(payload);
        if (payload.kind() == BeatPayload.Kind.SWING) {
            beat = payload;
            beatStart = ticks;
        } else {
            beat = null;
            result = payload;
            resultAt = ticks;
        }
    }

    /** Дзвін, що зараз хитається, або null. */
    static BeatPayload beat() {
        return beat;
    }

    static float beatAge(float partialTick) {
        return ticks - beatStart + partialTick;
    }

    static void stopBeat() {
        beat = null;
    }

    static BeatPayload result() {
        return ticks - resultAt < RESULT_TICKS ? result : null;
    }

    static float resultAge(float partialTick) {
        return ticks - resultAt + partialTick;
    }

    // --- Друге дихання ---

    public static void onBreath(BreathPayload payload) {
        breath = payload.index() == 0 ? null : payload;
        breathStart = ticks;
    }

    static BreathPayload breath() {
        return breath;
    }

    static float breathAge(float partialTick) {
        return ticks - breathStart + partialTick;
    }
}
