package com.illia.bellwardens.item;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.entity.projectile.HungLanternEntity;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModArmorMaterials;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.registry.ModItems;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.registry.ModTags;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Властивості зброї, строїв і прикрас, пов'язані з подіями гри. */
@EventBusSubscriber(modid = Bellwardens.MOD_ID)
public final class GearEvents {
    private static final int BELLS_REST = 400;
    private static final int BUTTON_REST = 3600;
    private static final int HEAT_TICKS = 300;
    /** Коли потайні дзвіночки знову задзвенять і доки тримається жар. */
    private static final Map<ServerPlayer, Long> BELLS = new WeakHashMap<>();
    private static final Map<ServerPlayer, Long> HEAT = new WeakHashMap<>();

    private GearEvents() {}

    @SubscribeEvent
    public static void onIncoming(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (event.getSource().getEntity() instanceof ServerPlayer player && player != victim && !(player instanceof FakePlayer)) {
            event.setAmount(event.getAmount() * outgoing(player, victim, event.getSource()));
        }
        if (victim instanceof ServerPlayer player) {
            event.setAmount(event.getAmount() * incoming(player, event.getSource()));
        }
    }

    private static float outgoing(ServerPlayer player, LivingEntity victim, DamageSource source) {
        float factor = HungLanternEntity.lights(player, victim) ? HungLanternEntity.WEAKNESS : 1;
        if (!source.is(DamageTypes.PLAYER_ATTACK)) {
            return factor;
        }
        ItemStack stack = player.getMainHandItem();
        if (stack.getItem() instanceof WardenWeapon weapon) {
            factor *= weapon.strike(player, victim, stack);
        }
        if (stack.getItem() instanceof VoicedItem) {
            factor *= 1 + VoicedItem.DAMAGE * VoicedItem.voice(stack);
        }
        return isHot(player) ? factor * 1.2f : factor;
    }

    private static float incoming(ServerPlayer player, DamageSource source) {
        float factor = 1;
        for (ItemStack stack : player.getArmorSlots()) {
            if (stack.getItem() instanceof VoicedItem) {
                factor -= VoicedItem.DEFENSE * VoicedItem.voice(stack);
            }
        }
        boolean founder = WardenArmorItem.worn(player, ModArmorMaterials.FOUNDER) >= 2;
        return founder && source.is(DamageTypeTags.IS_FIRE) ? factor * 0.5f : factor;
    }

    /** Ґудзик ловить важкий удар: останнє слово перед тим, як шкода дістанеться здоров'ю. */
    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Pre event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getNewDamage() > player.getMaxHealth() * 0.4f
                && Trinkets.trigger(player, ModItems.STRAY_BUTTON, BUTTON_REST)) {
            event.setNewDamage(event.getNewDamage() / 2);
        }
    }

    /** Повний дзвонарський стрій: під полою дзвенять дзвіночки, і вороги поруч відсахуються. */
    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getNewDamage() < 3 || !player.isAlive()
                || !(event.getSource().getEntity() instanceof LivingEntity) || WardenArmorItem.worn(player, ModArmorMaterials.RINGER) < 4) {
            return;
        }
        long now = player.level().getGameTime();
        if (now < BELLS.getOrDefault(player, 0L)) {
            return;
        }
        BELLS.put(player, now + BELLS_REST);
        for (LivingEntity target : Targets.foesAround(player, player.position(), 4, 2)) {
            Vec3 away = target.position().subtract(player.position()).multiply(1, 0, 1).normalize();
            Targets.push(target, away.scale(0.9).add(0, 0.3, 0));
            target.addEffect(new MobEffectInstance(ModEffects.STAGGER, 20, 0, false, true, true), player);
        }
        RingOptions.send(player.serverLevel(), player.position(), RingOptions.AMBER, 4);
        player.level().playSound(null, player.blockPosition(), ModSounds.GEAR_BELLS.get(), SoundSource.PLAYERS, 1.2f, 1);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 20 == 0
                && WardenArmorItem.worn(player, ModArmorMaterials.FOUNDER) >= 4 && isNearHeat(player)) {
            HEAT.put(player, player.level().getGameTime() + HEAT_TICKS);
        }
    }

    /** Чи розігрітий повний ливарницький стрій. */
    public static boolean isHot(ServerPlayer player) {
        return player.level().getGameTime() < HEAT.getOrDefault(player, 0L) && WardenArmorItem.worn(player, ModArmorMaterials.FOUNDER) >= 4;
    }

    private static boolean isNearHeat(ServerPlayer player) {
        return player.isOnFire() || BlockPos.betweenClosedStream(player.getBoundingBox().inflate(3, 1, 3))
                .map(player.level()::getBlockState).anyMatch(state -> state.is(ModTags.HOT)
                        && state.getOptionalValue(BlockStateProperties.LIT).orElse(true));
    }
}
