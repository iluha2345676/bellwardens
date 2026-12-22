package com.illia.bellwardens.technique.rime;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.projectile.FernEntity;

/** Папороть: морозний листок росте землею вперед і пускає бічні гілки. */
public final class FernAbility extends RimeAbility {
    public FernAbility(int slot) {
        super(slot, Gesture.TRACE);
    }

    @Override
    public void cast(AbilityContext context) {
        context.level().addFreshEntity(FernEntity.create(context));
    }
}
