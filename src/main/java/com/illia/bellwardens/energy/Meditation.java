package com.illia.bellwardens.energy;

import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.network.ModNetwork;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Медитація: присівши й не рухаючись, гравець швидше відновлює відгін і отримує досвід. */
public final class Meditation {
    private static final int XP_INTERVAL = 40;
    private static final double MAX_DRIFT_SQR = 0.01;
    private static final long TICKS_PER_DAY = 24000L;

    private Meditation() {}

    public static void toggle(ServerPlayer player) {
        WardenData data = WardenData.get(player);
        if (data.isMeditating()) {
            stop(player);
        } else if (!canMeditate(player)) {
            player.displayClientMessage(Component.translatable("message.bellwardens.meditate_crouch"), true);
        } else {
            BodyReinforcement.stop(player);
            SecondBreath.stop(player);
            data.setMeditationSpot(player.position());
            player.displayClientMessage(Component.translatable("message.bellwardens.meditate_start"), true);
            ModNetwork.broadcastAura(player);
        }
    }

    public static void stop(ServerPlayer player) {
        WardenData data = WardenData.get(player);
        if (data.isMeditating()) {
            data.setMeditationSpot(null);
            player.displayClientMessage(Component.translatable("message.bellwardens.meditate_stop"), true);
            ModNetwork.broadcastAura(player);
        }
    }

    public static void tick(ServerPlayer player) {
        WardenData data = WardenData.get(player);
        if (!data.isMeditating()) {
            return;
        }
        boolean moved = player.position().distanceToSqr(data.meditationSpot()) > MAX_DRIFT_SQR;
        if (moved || player.hurtTime > 0 || !canMeditate(player)) {
            stop(player);
            return;
        }
        if (data.nextMeditationTick() % XP_INTERVAL == 0) {
            long day = player.level().getGameTime() / TICKS_PER_DAY;
            int xp = data.takeMeditationXp(day, 1);
            if (xp > 0) {
                ResonanceManager.giveXp(player, xp);
            }
        }
    }

    private static boolean canMeditate(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && player.isShiftKeyDown()
                && player.onGround() && !player.isPassenger();
    }
}
