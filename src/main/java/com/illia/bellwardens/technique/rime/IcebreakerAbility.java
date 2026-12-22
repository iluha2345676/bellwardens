package com.illia.bellwardens.technique.rime;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.entity.projectile.FrostPatchEntity;
import com.illia.bellwardens.registry.ModSounds;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Криголам: увесь візерунок поруч здіймається льодяними шпилями. Хто стоїть на перетині листків, того б'є сильніше. */
public final class IcebreakerAbility extends RimeAbility {
    private static final float PER_CROSSING = 0.25f;
    private static final int MOST_CROSSINGS = 4;
    private static final double LIFT = 0.55;

    public IcebreakerAbility(int slot) {
        super(slot, Gesture.CLEAVE);
    }

    @Override
    public void cast(AbilityContext context) {
        ServerPlayer player = context.player();
        if (Frost.patches(player).isEmpty()) {
            Frost.draw(player, Targets.aimedGround(player, 8), player.getYRot());
        }
        List<FrostPatchEntity> pattern = Frost.patches(player);
        Map<LivingEntity, Integer> crossings = new HashMap<>();
        for (FrostPatchEntity patch : pattern) {
            for (LivingEntity target : Targets.enemiesAround(player, patch.position(), FrostPatchEntity.RADIUS + 0.3, 2.5)) {
                crossings.merge(target, 1, Integer::sum);
            }
            patch.shatter();
        }
        crossings.forEach((target, count) -> {
            Targets.hurt(player, player, target, context.damage() * (1 + PER_CROSSING * Math.min(MOST_CROSSINGS, count - 1)));
            Targets.push(target, new Vec3(0, LIFT, 0));
            Frost.chill(player, target);
        });
        context.level().playSound(null, player.blockPosition(), ModSounds.RIME_SHATTER.get(), SoundSource.PLAYERS, 1.3f, 1);
    }
}
