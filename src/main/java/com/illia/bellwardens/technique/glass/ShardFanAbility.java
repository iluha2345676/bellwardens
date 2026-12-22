package com.illia.bellwardens.technique.glass;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.projectile.ShardEntity;
import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.sounds.SoundSource;

/** Віяло скалок: сім скалок розлітаються перед гравцем. Ті, що влучили, застрягають у ворогах. */
public final class ShardFanAbility extends GlassAbility {
    private static final int COUNT = 7;
    private static final float STEP = 6;

    public ShardFanAbility(int slot) {
        super(slot, Gesture.FLICK);
    }

    @Override
    public void cast(AbilityContext context) {
        for (int i = 0; i < COUNT; i++) {
            context.level().addFreshEntity(ShardEntity.create(context, (i - COUNT / 2) * STEP));
        }
        context.level().playSound(null, context.player().blockPosition(), ModSounds.GLASS_SHARDS.get(), SoundSource.PLAYERS, 1, 1);
    }
}
