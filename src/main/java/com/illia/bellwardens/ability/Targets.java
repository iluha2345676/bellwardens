package com.illia.bellwardens.ability;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.config.ServerConfig;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.technique.Attunement;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Спільні правила для здібностей: кого можна зачепити, чим завдати шкоди, де земля. */
public final class Targets {
    /** Кожен лад завдає шкоди свого виду: data/bellwardens/damage_type/&lt;лад&gt;.json. */
    private static final Map<Attunement, ResourceKey<DamageType>> BY_ATTUNEMENT = new EnumMap<>(Attunement.class);
    /** Удар у такт: шкода звуком. */
    public static final ResourceKey<DamageType> PEAL = ResourceKey.create(Registries.DAMAGE_TYPE, Bellwardens.id("peal"));

    static {
        for (Attunement attunement : Attunement.values()) {
            BY_ATTUNEMENT.put(attunement, ResourceKey.create(Registries.DAMAGE_TYPE, Bellwardens.id(attunement.getSerializedName())));
        }
    }

    private Targets() {}

    public static boolean isFriend(ServerPlayer caster, LivingEntity target) {
        return target == caster || target.isAlliedTo(caster)
                || target instanceof OwnableEntity pet && caster.getUUID().equals(pet.getOwnerUUID());
    }

    public static boolean canHurt(ServerPlayer caster, LivingEntity target) {
        if (!target.isAlive() || target instanceof ArmorStand || isFriend(caster, target)) {
            return false;
        }
        if (target instanceof Player player) {
            return ServerConfig.ABILITY_PVP.get() && !player.isSpectator() && !player.isCreative()
                    && caster.canHarmPlayer(player);
        }
        return true;
    }

    /** Вороги в циліндрі навколо точки. */
    public static List<LivingEntity> enemiesAround(ServerPlayer caster, Vec3 center, double radius, double height) {
        AABB box = new AABB(center, center).inflate(radius, height, radius);
        return caster.level().getEntitiesOfClass(LivingEntity.class, box, target -> canHurt(caster, target)
                && target.position().subtract(center).horizontalDistanceSqr() <= radius * radius);
    }

    /** Те саме, але лише ті, хто справді ворожий: монстри, гравці й істоти, що вже полюють на гравця. Село не постраждає. */
    public static List<LivingEntity> foesAround(ServerPlayer caster, Vec3 center, double radius, double height) {
        return enemiesAround(caster, center, radius, height).stream().filter(target -> target instanceof Enemy
                || target instanceof Player || target instanceof Mob mob && mob.getTarget() == caster
                || target == caster.getLastHurtMob()).toList();
    }

    /** Шкода від здібності: її вид залежить від ладу того, хто б'є. */
    public static boolean hurt(ServerPlayer caster, Entity direct, LivingEntity target, float amount) {
        return hurt(caster, damageType(WardenData.get(caster).attunement()), direct, target, amount);
    }

    private static ResourceKey<DamageType> damageType(Attunement attunement) {
        return BY_ATTUNEMENT.get(attunement == null ? Attunement.TIDE : attunement);
    }

    /** Чи завдала шкоди здібність або обшир, а не зброя. */
    public static boolean isAbility(DamageSource source) {
        return BY_ATTUNEMENT.values().stream().anyMatch(source::is);
    }

    public static boolean hurt(ServerPlayer caster, ResourceKey<DamageType> type, Entity direct, LivingEntity target, float amount) {
        DamageSource source = new DamageSource(caster.level().registryAccess()
                .registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type), direct, caster);
        return target.hurt(source, amount);
    }

    /** Штовхає ціль так, щоб рух побачив і клієнт гравця. */
    public static void push(LivingEntity target, Vec3 velocity) {
        target.setDeltaMovement(velocity);
        target.hasImpulse = true;
        target.hurtMarked = true;
    }

    /** Точка на землі, куди дивиться гравець: на ворозі, на блоці або на краю дальності. */
    public static Vec3 aimedGround(ServerPlayer player, double range) {
        Vec3 point = ProjectileUtil.getHitResultOnViewVector(player,
                e -> e instanceof LivingEntity living && canHurt(player, living), range).getLocation();
        double ground = surface(player.level(), point.x, point.y, point.z, 1, 14);
        return Double.isNaN(ground) ? player.position() : new Vec3(point.x, ground, point.z);
    }

    /** Висота поверхні в стовпчику поблизу y або NaN, якщо поверхні немає. Вода теж поверхня. */
    public static double surface(Level level, double x, double y, double z, int up, int down) {
        int top = (int) Math.floor(y) + up;
        for (int by = top; by >= top - up - down; by--) {
            BlockPos pos = BlockPos.containing(x, by, z);
            VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
            boolean free = level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty();
            if (!shape.isEmpty() && free) {
                return by + shape.max(Direction.Axis.Y);
            }
            if (shape.isEmpty() && free && !level.getFluidState(pos).isEmpty() && level.getFluidState(pos.above()).isEmpty()) {
                return by + level.getFluidState(pos).getOwnHeight();
            }
        }
        return Double.NaN;
    }
}
