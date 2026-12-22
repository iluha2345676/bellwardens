package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Встромлений ліхтар: 15 секунд світить колом. Вороги в ньому видимі крізь стіни й дістають на п'яту частину більше шкоди. */
public final class HungLanternEntity extends AbilityEntity {
    public static final int LIFE = 300;
    public static final float RADIUS = 6;
    public static final float WEAKNESS = 1.2f;

    public HungLanternEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static HungLanternEntity create(ServerPlayer player, Vec3 spot) {
        HungLanternEntity lantern = new HungLanternEntity(ModEntities.HUNG_LANTERN.get(), player.level());
        lantern.setOwner(player);
        lantern.moveTo(spot.x, spot.y, spot.z, player.getYRot(), 0);
        player.level().playSound(null, BlockPos.containing(spot), ModSounds.LANTERN_PLANT.get(), SoundSource.PLAYERS, 1, 1);
        return lantern;
    }

    /** Чи стоїть ціль у світлі ліхтаря, який належить гравцеві або його другові. */
    public static boolean lights(ServerPlayer player, LivingEntity target) {
        return !target.level().getEntitiesOfClass(HungLanternEntity.class, target.getBoundingBox().inflate(RADIUS), lantern -> {
            ServerPlayer owner = lantern.owner();
            return owner != null && (owner == player || Targets.isFriend(owner, player)) && lantern.distanceToSqr(target) < RADIUS * RADIUS;
        }).isEmpty();
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        if (tickCount > LIFE) {
            discard();
        } else if (tickCount % 10 == 1) {
            for (LivingEntity target : Targets.foesAround(owner, position(), RADIUS, 4)) {
                target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 25, 0, false, false, false), owner);
            }
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}
}
