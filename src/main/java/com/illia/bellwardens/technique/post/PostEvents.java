package com.illia.bellwardens.technique.post;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.entity.construct.CapsuleEntity;
import com.illia.bellwardens.entity.projectile.LetterEntity;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Реакції пошти на удари: переадресація ділить шкоду, а капсула захищає пасажира від стін. */
@EventBusSubscriber(modid = Bellwardens.MOD_ID)
public final class PostEvents {
    private static final float SHARE = 0.4f;
    private static final double RANGE = 24;

    private PostEvents() {}

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHit(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getAmount() <= 0) {
            return;
        }
        if (player.getVehicle() instanceof CapsuleEntity && event.getSource().is(DamageTypes.IN_WALL)) {
            event.setCanceled(true);
            return;
        }
        if (!player.hasEffect(ModEffects.FORWARDING) || !(event.getSource().getEntity() instanceof LivingEntity attacker)
                || attacker == player) {
            return;
        }
        LivingEntity addressee = Stamps.nearestStamped(player, player.position(), RANGE);
        if (addressee == null) {
            // Без позначених адресатів лист повертається до нападника.
            addressee = Targets.canHurt(player, attacker) ? attacker : null;
        }
        if (addressee == null) {
            return;
        }
        float share = event.getAmount() * SHARE;
        event.setAmount(event.getAmount() - share);
        Vec3 start = player.position().add(0, player.getBbHeight() * 0.7, 0);
        Vec3 up = new Vec3(player.getRandom().nextGaussian() * 0.5, 1, player.getRandom().nextGaussian() * 0.5).normalize();
        player.level().addFreshEntity(LetterEntity.create(player, start, up, addressee, share));
        player.level().playSound(null, player.blockPosition(), ModSounds.POST_LETTER.get(), SoundSource.PLAYERS, 0.8f, 1.3f);
    }
}
