package com.illia.bellwardens.mixin;

import com.illia.bellwardens.client.anim.HandGestures;
import com.illia.bellwardens.client.anim.StrikeAnimations;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Додає жест здібності та бойовий рух поверх стандартної пози. NeoForge не має події між позою та малюванням моделі. */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin<T extends LivingEntity> {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void bellwardens$poseGesture(T entity, float limbSwing, float limbSwingAmount, float age,
                                         float headYaw, float headPitch, CallbackInfo info) {
        HandGestures.poseModel(entity, (HumanoidModel<?>) (Object) this);
        StrikeAnimations.poseModel(entity, (HumanoidModel<?>) (Object) this);
    }
}
