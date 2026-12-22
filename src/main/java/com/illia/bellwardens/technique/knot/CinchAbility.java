package com.illia.bellwardens.technique.knot;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.entity.projectile.KnotEntity;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModSounds;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/** Вузол: усіх заплутаних ворогів поруч стягує докупи й тримає разом. */
public final class CinchAbility extends KnotAbility {
    private static final int COLOR = 0xD0606A;

    public CinchAbility(int slot) {
        super(slot, Gesture.CINCH);
    }

    @Override
    public void cast(AbilityContext context) {
        ServerPlayer player = context.player();
        float radius = context.stats().radius();
        List<LivingEntity> tangled = Targets.enemiesAround(player, player.position(), radius, radius).stream()
                .filter(target -> Tangle.loops(target) > 0).toList();
        if (!tangled.isEmpty()) {
            context.level().addFreshEntity(KnotEntity.create(context, tangled));
        }
        RingOptions.send(context.level(), player.position().add(0, 0.2, 0), COLOR, radius * 0.5f);
        context.level().playSound(null, player.blockPosition(), ModSounds.KNOT_CINCH.get(), SoundSource.PLAYERS, 1.2f, 1);
    }
}
