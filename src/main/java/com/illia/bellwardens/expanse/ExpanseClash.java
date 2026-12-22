package com.illia.bellwardens.expanse;

import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.energy.ResonanceManager;
import com.illia.bellwardens.technique.Attunement;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

/** Зіткнення двох обширів: перетягування, у якому важать вихід, запас відгону й влучні удари. */
public final class ExpanseClash {
    public static final int MAX_TICKS = 500;
    private static final float SPEED = 0.02f;
    private static final float HIT_WEIGHT = 0.008f;
    private static final float UPKEEP = 3;

    /** Суперник: гравець або відлуння без тіла з постійною силою. */
    public record Rival(UUID playerId, Component name, Attunement attunement, float echoPower) {
        public static Rival of(ServerPlayer player) {
            return new Rival(player.getUUID(), player.getDisplayName(), WardenData.get(player).attunement(), 0);
        }

        /** Відлуння завжди має інший лад, ніж господар, тому два простори добре видно. */
        public static Rival echo(int level, Attunement owner) {
            return new Rival(null, Component.translatable("expanse.bellwardens.echo"), ExpanseTypes.next(owner), (1 + 0.03f * (level - 1)) * 0.8f);
        }
    }

    public enum Result { NONE, OWNER, RIVAL }

    private final Rival rival;
    private float balance = 0.5f;
    private int age;

    ExpanseClash(Rival rival) {
        this.rival = rival;
    }

    public Rival rival() {
        return rival;
    }

    /** Частка простору, яку тримає господар: від 0 до 1. */
    public float balance() {
        return balance;
    }

    /** Сила волі в зіткненні: вихід гравця й те, скільки відгону він зберіг. */
    static float power(ServerPlayer player) {
        WardenData data = WardenData.get(player);
        return data.isExhausted() ? 0.1f : data.output() * (0.5f + 0.5f * data.energy() / data.maxEnergy());
    }

    Result tick(ServerPlayer owner, ServerPlayer rivalPlayer) {
        if (rival.playerId != null && rivalPlayer == null) {
            return Result.OWNER;
        }
        float own = power(owner);
        float other = rivalPlayer == null ? rival.echoPower : power(rivalPlayer);
        shift((own - other) / (own + other) * SPEED);
        if (age++ % 20 == 0) {
            ResonanceManager.spend(owner, UPKEEP);
            if (rivalPlayer != null) {
                ResonanceManager.spend(rivalPlayer, UPKEEP);
            }
        }
        if (balance >= 1 || age >= MAX_TICKS && balance >= 0.5f) {
            return Result.OWNER;
        }
        return balance <= 0 || age >= MAX_TICKS ? Result.RIVAL : Result.NONE;
    }

    /** Влучний удар одного із суперників посуває межу на його користь. */
    void onHit(boolean byOwner, float damage) {
        shift((byOwner ? 1 : -1) * Math.min(damage, 12) * HIT_WEIGHT);
    }

    private void shift(float amount) {
        balance = Mth.clamp(balance + amount, 0, 1);
    }
}
