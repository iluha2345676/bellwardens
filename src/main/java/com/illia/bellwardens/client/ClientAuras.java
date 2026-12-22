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

/** Аури гравців на клієнті: хто зараз підсилений, медитує чи тримає блок, і пил та пушинки навколо них. Форми аури малює AuraView. */
public final class ClientAuras {
    private static final Vector3f AMBER = new Vector3f(1f, 0.66f, 0.2f);
    private static final float APPEAR = 0.12f;

    /** Аура одного гравця. Проступає й тане поволі, тому живе трохи довше за саме підсилення. */
    public static final class Aura {
        private AuraPayload state;
        private float shown;
        private float before;
        private float calm;
        private float calmBefore;

        private Aura(AuraPayload state) {
            this.state = state;
        }

        public AuraPayload state() {
            return state;
        }

        public float shown(float partialTick) {
            return Mth.lerp(partialTick, before, shown);
        }

        /** Те саме для медитації. */
        public float calm(float partialTick) {
            return Mth.lerp(partialTick, calmBefore, calm);
        }

        private boolean isOver() {
            return shown <= 0 && calm <= 0 && !state.reinforcing() && !state.meditating() && !state.guarding();
        }
    }

    private static final Map<Integer, Aura> ACTIVE = new HashMap<>();

    private ClientAuras() {}

    public static void update(AuraPayload next) {
        ACTIVE.computeIfAbsent(next.entityId(), id -> new Aura(next)).state = next;
    }

    public static Map<Integer, Aura> active() {
        return ACTIVE;
    }

    public static boolean isGuarding(int entityId) {
        Aura aura = ACTIVE.get(entityId);
        return aura != null && aura.state.guarding();
    }

    /** Чи ступає гравець німою ходою: його кроків не чути нікому. */
    public static boolean isHushed(int entityId) {
        Aura aura = ACTIVE.get(entityId);
        return aura != null && aura.state.voiceless() && aura.state.reinforcing();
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
        ACTIVE.values().removeIf(Aura::isOver);
        for (Aura aura : ACTIVE.values()) {
            aura.before = aura.shown;
            aura.shown = Mth.approach(aura.shown, aura.state.reinforcing() ? 1 : 0, APPEAR);
            aura.calmBefore = aura.calm;
            aura.calm = Mth.approach(aura.calm, aura.state.meditating() ? 1 : 0, APPEAR / 2);
            Entity entity = level.getEntity(aura.state.entityId());
            if (entity == null || entity.isInvisible() || !aura.state.reinforcing()) {
                continue;
            }
            if (!aura.state.voiceless()) {
                // Від першої особи пил лишається біля ніг, щоб не закривати огляд.
                boolean ownView = entity == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson();
                spawnDust(level, entity, count, ownView ? 0.3 : 1.0);
            } else if (entity.tickCount % 4 == 0) {
                level.addParticle(ModParticles.LINT.get(), entity.getRandomX(0.6), entity.getY() + 0.1, entity.getRandomZ(0.6), 0, 0.01, 0);
            }
        }
    }

    private static void spawnDust(ClientLevel level, Entity entity, int count, double heightPart) {
        RandomSource random = level.random;
        for (int i = 0; i < count; i++) {
            if (random.nextBoolean()) {
                continue;
            }
            double angle = random.nextDouble() * Mth.TWO_PI;
            double radius = entity.getBbWidth() * 0.9;
            level.addParticle(new DustParticleOptions(AMBER, 0.6f),
                    entity.getX() + Math.cos(angle) * radius,
                    entity.getY() + random.nextDouble() * entity.getBbHeight() * heightPart,
                    entity.getZ() + Math.sin(angle) * radius,
                    0, 0.05, 0);
        }
    }
}
