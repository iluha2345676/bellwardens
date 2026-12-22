package com.illia.bellwardens.entity.unheard;

import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Каламар на ніжках із пер. Тримається віддалік і бризкає чорнилом, від якого темніє в очах. */
public final class InkwellEntity extends Unheard {
    public InkwellEntity(EntityType<? extends Unheard> type, Level level) {
        super(type, level, UnheardKind.INKWELL);
    }

    @Override
    protected int windup() {
        return 14;
    }

    @Override
    protected int duration() {
        return 12;
    }

    @Override
    protected int cooldown() {
        return 60;
    }

    @Override
    protected boolean canStart(LivingEntity target) {
        return distanceTo(target) < 13 && hasLineOfSight(target);
    }

    @Override
    protected void registerMovement() {
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, 4, 1, 1.25, player -> !isCalm() && player == getTarget()));
        super.registerMovement();
    }

    @Override
    protected void release(LivingEntity target) {
        blot(target, 0);
    }

    @Override
    protected void act(LivingEntity target, int tick) {
        if (target != null && (tick == 5 || tick == 10)) {
            blot(target, 0.8);
        }
    }

    private void blot(LivingEntity target, double spread) {
        Vec3 at = target.getBoundingBox().getCenter().add(random.nextGaussian() * spread, 0, random.nextGaussian() * spread);
        int flight = Mth.clamp((int) (distanceTo(target) * 1.4), 8, 20);
        UnheardShot.launch(this, Items.INK_SAC, position().add(0, 1.1, 0), at, flight, (float) kind().damage(), true);
        playSound(ModSounds.CLAY_SPLAT.get(), 0.7f, 1.5f);
    }
}
