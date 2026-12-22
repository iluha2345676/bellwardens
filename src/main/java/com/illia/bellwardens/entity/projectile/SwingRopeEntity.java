package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.knot.Rope;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Линва гойдалки. Сама сутність висить на блоці, а вузляр летить до неї й не розбивається під час приземлення. */
public final class SwingRopeEntity extends AbilityEntity implements Rope {
    /** Скільки тіків линву видно. */
    public static final int VISIBLE_TICKS = 16;
    private static final EntityDataAccessor<Integer> HOLDER =
            SynchedEntityData.defineId(SwingRopeEntity.class, EntityDataSerializers.INT);
    private static final int MAX_TICKS = 80;
    // Повітря гасить горизонтальний рух на 9% за тік, тому весь шлях удвічі-втричі довший за перший крок.
    private static final double DRAG_SUM = 11;
    private static final double GRAVITY = 0.08;

    public SwingRopeEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static SwingRopeEntity create(AbilityContext context, Vec3 hold) {
        SwingRopeEntity rope = new SwingRopeEntity(ModEntities.SWING_ROPE.get(), context.level());
        rope.init(context);
        ServerPlayer player = context.player();
        rope.entityData.set(HOLDER, player.getId());
        rope.setPos(hold);
        Vec3 way = hold.subtract(player.position());
        double rise = Math.max(0, way.y);
        double up = Math.min(1.9, Math.sqrt(2 * GRAVITY * rise) * 1.12 + 0.35);
        Vec3 flat = new Vec3(way.x, 0, way.z).scale(1 / DRAG_SUM);
        double speed = flat.length();
        Targets.push(player, (speed > 2.2 ? flat.scale(2.2 / speed) : flat).add(0, up, 0));
        player.fallDistance = 0;
        context.level().playSound(null, player.blockPosition(), ModSounds.KNOT_SWING.get(), SoundSource.PLAYERS, 1, 1);
        return rope;
    }

    @Override
    public int holderId() {
        return entityData.get(HOLDER);
    }

    public Entity holder() {
        return level().getEntity(holderId());
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        owner.fallDistance = 0;
        if (tickCount > MAX_TICKS || tickCount > VISIBLE_TICKS && owner.onGround()) {
            discard();
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(30);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(HOLDER, -1);
    }

    /** Гак сидить у блоці, де завжди темно, тому світло беремо там, де висить вузляр. */
    @Override
    public Vec3 getLightProbePosition(float partialTick) {
        Entity holder = holder();
        return holder == null ? super.getLightProbePosition(partialTick) : holder.getLightProbePosition(partialTick);
    }
}
