package com.illia.bellwardens.client;

import com.illia.bellwardens.config.ClientConfig;
import com.illia.bellwardens.network.AuraPayload;
import com.illia.bellwardens.registry.ModParticles;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import org.joml.Vector3f;

/** Аури гравців на клієнті: бурштиновий пил при підсиленні, кільця звуку при медитації, пушинки за німою ходою. */
public final class ClientAuras {
    private static final DustParticleOptions AMBER = new DustParticleOptions(new Vector3f(1f, 0.66f, 0.2f), 0.8f);
    private static final DustParticleOptions PATINA = new DustParticleOptions(new Vector3f(0.36f, 0.78f, 0.65f), 0.9f);
    private static final int RING_PERIOD = 30;

    private static final Map<Integer, AuraPayload> ACTIVE = new HashMap<>();

    private ClientAuras() {}

    public static void update(AuraPayload aura) {
        if (aura.reinforcing() || aura.meditating() || aura.guarding()) {
            ACTIVE.put(aura.entityId(), aura);
        } else {
            ACTIVE.remove(aura.entityId());
        }
    }

    public static boolean isGuarding(int entityId) {
        AuraPayload aura = ACTIVE.get(entityId);
        return aura != null && aura.guarding();
    }

    /** Чи ступає гравець німою ходою: його кроків не чути нікому. */
    public static boolean isHushed(int entityId) {
        AuraPayload aura = ACTIVE.get(entityId);
        return aura != null && aura.voiceless() && aura.reinforcing();
    }

    static void forget(int entityId) {
        ACTIVE.remove(entityId);
    }

    static void clear() {
        ACTIVE.clear();
    }

    static void tick(Minecraft minecraft) {
        ClientLevel level = minecraft.level;
        if (level == null || ACTIVE.isEmpty()) {
            return;
        }
        int count = ClientConfig.QUALITY.get().particles;
        for (AuraPayload aura : ACTIVE.values()) {
            Entity entity = level.getEntity(aura.entityId());
            if (entity == null || entity.isInvisible()) {
                continue;
            }
            if (aura.reinforcing()) {
                // Від першої особи пил лишається біля ніг, щоб не закривати огляд.
                boolean ownView = entity == minecraft.getCameraEntity()
                        && minecraft.options.getCameraType().isFirstPerson();
                if (!aura.voiceless()) {
                    spawnBodyAura(level, entity, count, ownView ? 0.4 : 1.0);
                } else if (entity.tickCount % 4 == 0) {
                    level.addParticle(ModParticles.LINT.get(), entity.getRandomX(0.6), entity.getY() + 0.1, entity.getRandomZ(0.6), 0, 0.01, 0);
                }
            }
            if (aura.meditating()) {
                spawnRing(level, entity, count);
            }
        }
    }

    private static void spawnBodyAura(ClientLevel level, Entity entity, int count, double heightPart) {
        RandomSource random = level.random;
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Mth.TWO_PI;
            double radius = entity.getBbWidth() * 0.8;
            level.addParticle(AMBER,
                    entity.getX() + Math.cos(angle) * radius,
                    entity.getY() + random.nextDouble() * entity.getBbHeight() * heightPart,
                    entity.getZ() + Math.sin(angle) * radius,
                    0, 0.05, 0);
        }
    }

    private static void spawnRing(ClientLevel level, Entity entity, int count) {
        double radius = 0.4 + 2.0 * (entity.tickCount % RING_PERIOD) / RING_PERIOD;
        int points = 4 * count;
        double offset = entity.tickCount * 0.35;
        for (int i = 0; i < points; i++) {
            double angle = offset + Mth.TWO_PI * i / points;
            level.addParticle(PATINA,
                    entity.getX() + Math.cos(angle) * radius,
                    entity.getY() + 0.1,
                    entity.getZ() + Math.sin(angle) * radius,
                    0, 0, 0);
        }
    }
}
