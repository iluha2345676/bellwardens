package com.illia.bellwardens.technique.knot;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.entity.projectile.SwingRopeEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Гойдалка: линва чіпляється за блок і переносить вузляра до нього. Без опори здібність не спрацьовує й нічого не коштує. */
public final class SwingAbility extends KnotAbility {
    public SwingAbility(int slot) {
        super(slot, Gesture.REEL);
    }

    @Override
    public void cast(AbilityContext context) {
        ServerPlayer player = context.player();
        Vec3 eye = player.getEyePosition();
        BlockHitResult hit = context.level().clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(context.stats().radius())),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() == HitResult.Type.MISS) {
            WardenData data = WardenData.get(player);
            data.setCooldown(id(), 10);
            data.setEnergy(data.energy() + context.stats().cost());
            player.displayClientMessage(Component.translatable("message.bellwardens.no_hold"), true);
            return;
        }
        context.level().addFreshEntity(SwingRopeEntity.create(context, hit.getLocation()));
    }
}
