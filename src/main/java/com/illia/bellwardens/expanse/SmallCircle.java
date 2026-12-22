package com.illia.bellwardens.expanse;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.energy.ResonanceManager;
import com.illia.bellwardens.entity.expanse.SmallCircleEntity;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** Захист від обширів: мале коло ховає від гарантованого удару, а натискання в останню мить відбиває його контрхвилею. */
public final class SmallCircle {
    /** За скільки тіків до удару контрхвиля ще встигає. */
    public static final int COUNTER_WINDOW = 14;

    private static final ResourceLocation COOLDOWN = Bellwardens.id("small_circle");
    private static final int COOLDOWN_TICKS = 30;
    private static final float OPEN_COST = 8;
    private static final float COUNTER_COST = 12;
    private static final float COUNTER_STRENGTH = 25;

    private SmallCircle() {}

    public static void press(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || ExpanseManager.isCharging(player)) {
            return;
        }
        SmallCircleEntity circle = SmallCircleEntity.of(player);
        if (circle == null) {
            open(player);
        } else if (!tryCounter(player, circle)) {
            circle.discard();
            WardenData.get(player).setCooldown(COOLDOWN, COOLDOWN_TICKS);
        }
    }

    private static void open(ServerPlayer player) {
        WardenData data = WardenData.get(player);
        if (data.cooldown(COOLDOWN) > 0) {
            return;
        }
        if (!ResonanceManager.spend(player, OPEN_COST)) {
            player.displayClientMessage(ResonanceManager.lacking(WardenData.get(player)), true);
            return;
        }
        player.level().addFreshEntity(SmallCircleEntity.create(player));
        player.level().playSound(null, player.blockPosition(), ModSounds.CIRCLE_OPEN.get(), SoundSource.PLAYERS, 1, 1);
    }

    /** Повертає true, якщо удар обширу відбито назад у його межу й господаря. */
    private static boolean tryCounter(ServerPlayer player, SmallCircleEntity circle) {
        Expanse expanse = ExpanseManager.at(player);
        if (expanse == null || expanse.isOwner(player) || expanse.clash() != null
                || expanse.type().ticksToStrike(expanse.age()) > COUNTER_WINDOW || !circle.isReadyToCounter()) {
            return false;
        }
        if (!ResonanceManager.spend(player, COUNTER_COST)) {
            return false;
        }
        circle.markCounter();
        expanse.weaken(COUNTER_STRENGTH);
        ServerPlayer owner = expanse.owner();
        if (owner != null && Targets.canHurt(player, owner)) {
            Targets.hurt(player, null, owner, expanse.type().stats().damage() * WardenData.get(player).output());
        }
        RingOptions.send(player.serverLevel(), circle.position(), RingOptions.AMBER, 10);
        expanse.play(ModSounds.CIRCLE_COUNTER.get(), 1);
        player.displayClientMessage(Component.translatable("message.bellwardens.counterwave"), true);
        return true;
    }
}
