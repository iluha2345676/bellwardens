package com.illia.bellwardens.entity.projectile;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.entity.unheard.BrokenWordEntity;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Чужі кроки: самі лише сліди біжать уперед, оминаючи стіни, і ведуть за собою всіх, хто їх чує. */
public final class FootstepsEntity extends AbilityEntity {
    /** Скільки тіків видно один слід. */
    public static final int PRINT_LIFE = 60;
    private static final int STRIDE = 3;
    private static final double SPEED = 0.26;
    private static final double HEARING = 11;
    private static final String LURED = "bellwardens_lured_until";

    /** Один відбиток, відомий лише клієнту. */
    public record Print(Vec3 place, float yaw, boolean left, int bornAt) {}

    private final List<Print> prints = new ArrayList<>();
    private int life;
    private float radius;

    public FootstepsEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static FootstepsEntity create(AbilityContext context) {
        FootstepsEntity steps = new FootstepsEntity(ModEntities.FOOTSTEPS.get(), context.level());
        steps.init(context);
        steps.life = context.stats().duration();
        steps.radius = context.radius();
        ServerPlayer player = context.player();
        steps.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0);
        // Ті, хто вже гнався за господарем, першими звертають на звук.
        return steps;
    }

    /** Чи біжить істота за чужими кроками просто зараз. */
    public static boolean isLured(LivingEntity seeker) {
        return seeker.getPersistentData().getLong(LURED) > seeker.level().getGameTime();
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        if (tickCount > life) {
            discard();
            return;
        }
        if (!walk(getYRot()) && !walk(getYRot() + 50) && !walk(getYRot() - 50) && !walk(getYRot() + 110)) {
            setYRot(getYRot() + 180);
        }
        if (tickCount % 6 == 0) {
            level().playSound(null, blockPosition(), ModSounds.VOICELESS_STEP.get(), SoundSource.PLAYERS, 1, 0.9f + random.nextFloat() * 0.2f);
        }
        if (tickCount % 5 == 1) {
            lure(owner);
        }
    }

    private boolean walk(float yaw) {
        Vec3 next = position().add(Vec3.directionFromRotation(0, yaw).scale(SPEED));
        double ground = Targets.surface(level(), next.x, next.y, next.z, 1, 2);
        if (Double.isNaN(ground)) {
            return false;
        }
        setYRot(yaw);
        setPos(next.x, ground, next.z);
        return true;
    }

    private void lure(ServerPlayer owner) {
        long until = level().getGameTime() + 8;
        for (LivingEntity foe : Targets.foesAround(owner, position(), Math.min(radius, HEARING), 5)) {
            if (foe instanceof Mob mob && !(mob instanceof BrokenWordEntity)) {
                mob.setTarget(null);
                mob.getPersistentData().putLong(LURED, until);
                mob.getNavigation().moveTo(getX(), getY(), getZ(), 1.15);
                mob.getLookControl().setLookAt(getX(), getY() + 0.5, getZ());
            }
        }
    }

    @Override
    protected void clientTick() {
        if (tickCount % STRIDE == 0) {
            prints.add(new Print(position(), getYRot(), tickCount / STRIDE % 2 == 0, tickCount));
        }
        prints.removeIf(print -> tickCount - print.bornAt() > PRINT_LIFE);
    }

    public List<Print> prints() {
        return prints;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}
}
