package com.illia.bellwardens.entity.expanse;

import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.energy.ResonanceManager;
import com.illia.bellwardens.entity.projectile.AbilityEntity;
import com.illia.bellwardens.registry.ModEntities;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/** Мале коло: смуга насічок навколо гравця. Живе, поки господар стоїть усередині й має відгін. */
public final class SmallCircleEntity extends AbilityEntity {
    public static final float RADIUS = 2.5f;
    private static final int UPKEEP_INTERVAL = 10;
    private static final float UPKEEP = 2.5f;
    private static final int COUNTER_PAUSE = 60;

    private int lastCounter = -COUNTER_PAUSE;

    public SmallCircleEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static SmallCircleEntity create(ServerPlayer player) {
        SmallCircleEntity circle = new SmallCircleEntity(ModEntities.SMALL_CIRCLE.get(), player.level());
        circle.setOwner(player);
        double ground = Targets.surface(player.level(), player.getX(), player.getY(), player.getZ(), 0, 4);
        circle.setPos(player.getX(), Double.isNaN(ground) ? player.getY() : ground, player.getZ());
        return circle;
    }

    /** Коло, в якому гравець зараз стоїть, або null. */
    public static SmallCircleEntity of(ServerPlayer player) {
        for (SmallCircleEntity circle : player.level().getEntitiesOfClass(SmallCircleEntity.class, player.getBoundingBox().inflate(RADIUS + 3))) {
            if (circle.owner() == player) {
                return circle;
            }
        }
        return null;
    }

    /** Чи захищає істоту чиєсь коло: власне або союзника. */
    public static boolean isSheltered(LivingEntity entity) {
        for (SmallCircleEntity circle : entity.level().getEntitiesOfClass(SmallCircleEntity.class, entity.getBoundingBox().inflate(RADIUS + 3))) {
            ServerPlayer owner = circle.owner();
            if (owner != null && circle.covers(entity) && Targets.isFriend(owner, entity)) {
                return true;
            }
        }
        return false;
    }

    private boolean covers(LivingEntity entity) {
        return entity.position().subtract(position()).horizontalDistanceSqr() <= RADIUS * RADIUS
                && Math.abs(entity.getY() - getY()) < 4;
    }

    public boolean isReadyToCounter() {
        return tickCount - lastCounter >= COUNTER_PAUSE;
    }

    public void markCounter() {
        lastCounter = tickCount;
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        if (!owner.isAlive() || !covers(owner)
                || tickCount % UPKEEP_INTERVAL == 0 && !ResonanceManager.spend(owner, UPKEEP)) {
            discard();
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}
}
