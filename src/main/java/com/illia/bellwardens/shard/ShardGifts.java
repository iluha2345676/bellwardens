package com.illia.bellwardens.shard;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.data.WardenData;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Дари й ціна уламків: атрибути раз на секунду, решта через події гри. */
@EventBusSubscriber(modid = Bellwardens.MOD_ID)
public final class ShardGifts {
    private static final ResourceLocation ID = Bellwardens.id("shards");
    private static final double LAMP_RADIUS = 12;

    private ShardGifts() {}

    private static ShardBook book(Player player) {
        return WardenData.get(player).shards();
    }

    // --- Атрибути ---

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer || player.tickCount % 20 != 0) {
            return;
        }
        ShardBook book = book(player);
        if (book.worn().size() > ShardManager.slots(player)) {
            ShardManager.refresh(player);
        } else {
            apply(player, book);
        }
        float lamp = book.gift(BellShard.LAMP);
        if (lamp > 0) {
            for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(LAMP_RADIUS * lamp), mob -> mob.getTarget() == player)) {
                mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 30, 0, false, false, false));
            }
        }
    }

    static void apply(ServerPlayer player, ShardBook book) {
        double dawn = player.level().isDay() ? 0.1 * book.gift(BellShard.DAWN) : 0;
        double road = 0.07 * book.gift(BellShard.ROAD);
        double fence = book.wears(BellShard.FENCE) ? -0.08 : 0;
        set(player, Attributes.MOVEMENT_SPEED, dawn + road + fence, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        set(player, Attributes.STEP_HEIGHT, 0.4 * book.gift(BellShard.ROAD), AttributeModifier.Operation.ADD_VALUE);
        set(player, Attributes.ARMOR, 4 * book.gift(BellShard.FENCE), AttributeModifier.Operation.ADD_VALUE);
        set(player, Attributes.MAX_HEALTH, book.wears(BellShard.COAT) ? -4 : 0, AttributeModifier.Operation.ADD_VALUE);
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    private static void set(ServerPlayer player, Holder<Attribute> attribute, double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        AttributeModifier current = instance.getModifier(ID);
        if (current == null ? amount == 0 : current.amount() == amount) {
            return;
        }
        instance.removeModifier(ID);
        if (amount != 0) {
            instance.addPermanentModifier(new AttributeModifier(ID, amount, operation));
        }
    }

    // --- Множники, які питають інші системи ---

    public static float regen(Player player) {
        return player.isInWaterRainOrBubble() ? 1 + 0.5f * book(player).gift(BellShard.WELL) : 1;
    }

    public static float cooldown(Player player) {
        return 1 - 0.1f * book(player).gift(BellShard.LETTER);
    }

    public static float cost(Player player) {
        return book(player).wears(BellShard.LETTER) ? 1.1f : 1;
    }

    public static float xp(Player player) {
        return 1 + 0.25f * book(player).gift(BellShard.GAME);
    }

    // --- Події ---

    @SubscribeEvent
    public static void onIncoming(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        if (source.getEntity() instanceof ServerPlayer player && player != event.getEntity()) {
            event.setAmount(event.getAmount() * outgoing(player, source));
        }
        if (event.getEntity() instanceof ServerPlayer player) {
            event.setAmount(event.getAmount() * incoming(player, source));
        }
    }

    private static float outgoing(ServerPlayer player, DamageSource source) {
        ShardBook book = book(player);
        if (!Targets.isAbility(source)) {
            return source.is(DamageTypes.PLAYER_ATTACK) ? 1 + 0.1f * book.gift(BellShard.NAME) : 1;
        }
        if (!book.wears(BellShard.SONG)) {
            return 1;
        }
        float health = player.getHealth() / player.getMaxHealth();
        return health >= 0.8f ? 1 + 0.12f * book.gift(BellShard.SONG) : health < 0.5f ? 0.9f : 1;
    }

    private static float incoming(ServerPlayer player, DamageSource source) {
        ShardBook book = book(player);
        float factor = 1;
        if (source.is(DamageTypeTags.IS_FIRE) && book.wears(BellShard.WELL)) {
            factor *= 1.5f;
        }
        if (source.is(DamageTypeTags.IS_FREEZING) || source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC)) {
            factor *= 1 - 0.25f * book.gift(BellShard.COAT);
        }
        if (source.getEntity() instanceof LivingEntity attacker) {
            if (attacker == source.getDirectEntity()) {
                factor *= 1 - 0.12f * book.gift(BellShard.TOOTH);
            }
            Vec3 way = attacker.position().subtract(player.position()).multiply(1, 0, 1).normalize();
            if (book.wears(BellShard.NAME) && way.dot(Vec3.directionFromRotation(0, player.getYRot())) < -0.25) {
                factor *= 1.25f;
            }
        }
        return factor;
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && book(player).wears(BellShard.ROAD)) {
            event.setDamageMultiplier(event.getDamageMultiplier() * 1.5f);
        }
    }

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && book(player).wears(BellShard.TOOTH)) {
            event.setAmount(event.getAmount() * 0.75f);
        }
    }

    @SubscribeEvent
    public static void onSleep(CanPlayerSleepEvent event) {
        if (book(event.getEntity()).wears(BellShard.DAWN)) {
            event.setProblem(Player.BedSleepingProblem.OTHER_PROBLEM);
            event.getEntity().displayClientMessage(Component.translatable("message.bellwardens.shard_no_sleep"), true);
        }
    }

    /** Хліб їсться вдвічі довше на обох сторонах, щоб рухи рук збігалися. */
    @SubscribeEvent
    public static void onEatStart(LivingEntityUseItemEvent.Start event) {
        if (event.getEntity() instanceof Player player && event.getItem().has(DataComponents.FOOD) && book(player).wears(BellShard.BREAD)) {
            event.setDuration(event.getDuration() * 2);
        }
    }

    @SubscribeEvent
    public static void onEat(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getItem().has(DataComponents.FOOD)) {
            float gift = book(player).gift(BellShard.BREAD);
            if (gift > 0) {
                player.heal(3 * gift);
            }
        }
    }

    /** Лампу видно здалеку: вороги помічають гравця раніше. */
    @SubscribeEvent
    public static void onVisibility(LivingEvent.LivingVisibilityEvent event) {
        if (event.getEntity() instanceof Player player && book(player).wears(BellShard.LAMP)) {
            event.modifyVisibility(1.4);
        }
    }
}
