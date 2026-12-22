package com.illia.bellwardens.technique.voiceless;

import com.illia.bellwardens.combat.Awareness;
import com.illia.bellwardens.data.SkillNode;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.energy.BodyReinforcement;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.Attunement;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Тиша Безголосого. Замість відгону він збирає спокій: завмерши чи крадучись, швидко, на бігу зовсім ні. Хто захоплює
 * ворогів зненацька, той опановує п'ять ступенів тиші.
 */
public final class Silence {
    /** Скільки тиші збирається за секунду, поки гравець стоїть, крадеться або йде. */
    public static final float STILL = 9;
    public static final float SNEAK = 6;
    public static final float WALK = 2.5f;
    /** Скільки сили додає кожен ступінь. */
    public static final float POWER = 0.06f;
    /** Скільки разів треба вдарити зненацька для кожного ступеня. */
    private static final int[] DEGREES = {5, 20, 50, 100, 200};
    private static final float BASE = 100;
    private static final float PER_DEGREE = 12;
    private static final float SPILL = 10;
    private static final float UNAWARE_BONUS = 1.6f;
    private static final float CAUGHT = 12;
    private static final float LANDED = 3;
    private static final String MARK = "bellwardens_caught";

    private Silence() {}

    public static float capacity(int hushes) {
        return BASE + PER_DEGREE * degree(hushes);
    }

    /** Ступінь тиші, від 0 до 5. */
    public static int degree(int hushes) {
        int degree = 0;
        while (degree < DEGREES.length && hushes >= DEGREES[degree]) {
            degree++;
        }
        return degree;
    }

    public static int degrees() {
        return DEGREES.length;
    }

    /** Скільки ударів зненацька відкриває вказаний ступінь, рахуючи від 1. */
    public static int needed(int degree) {
        return DEGREES[degree - 1];
    }

    public static Component degreeName(int degree) {
        return Component.translatable("voiceless.bellwardens.degree." + degree);
    }

    /** Наскільки тихо рухається гравець: 0 біжить, 1 іде, 2 крадеться, 3 завмер. */
    public static int calm(Player player, double moved) {
        if (moved < 0.02) {
            return 3;
        }
        return player.isSprinting() || !player.onGround() && !player.isInWater() ? 0 : player.isShiftKeyDown() ? 2 : 1;
    }

    /** Щотикове збирання тиші. */
    public static void tick(ServerPlayer player, WardenData data) {
        Vec3 last = data.lastSpot();
        data.setLastSpot(player.position());
        if (data.isReinforcing() || last == null) {
            return;
        }
        float gain = switch (calm(player, last.distanceTo(player.position()))) {
            case 3 -> data.isMeditating() ? STILL * 2 : STILL;
            case 2 -> SNEAK;
            case 1 -> WALK;
            default -> 0;
        };
        data.setEnergy(data.energy() + gain / 20 * (1 + data.bonus(SkillNode.Bonus.REGEN)));
    }

    /** Біль і гуркіт розхлюпують зібране. */
    static void spill(ServerPlayer player) {
        WardenData data = WardenData.get(player);
        data.setEnergy(data.energy() - SPILL);
    }

    /** Множник удару зброєю. Удар зненацька сильніший, повертає тишу й веде до наступного ступеня. */
    static float strike(ServerPlayer player, LivingEntity target) {
        WardenData data = WardenData.get(player);
        boolean hushed = data.isReinforcing();
        BodyReinforcement.stop(player);
        if (!hushed && !Awareness.isUnaware(player, target)) {
            data.setEnergy(data.energy() + LANDED);
            return 1;
        }
        data.setEnergy(data.energy() + CAUGHT);
        ServerLevel level = player.serverLevel();
        Vec3 middle = target.getBoundingBox().getCenter();
        level.sendParticles(ModParticles.LINT.get(), middle.x, middle.y, middle.z, 14, 0.25, 0.35, 0.25, 0.06);
        level.playSound(null, target.blockPosition(), ModSounds.VOICELESS_CATCH.get(), SoundSource.PLAYERS, 1, 1);
        // Кожен ворог рахується лише раз, тож ступінь не набити на одному опудалі.
        if (target instanceof Enemy && !target.getPersistentData().getBoolean(MARK)) {
            target.getPersistentData().putBoolean(MARK, true);
            advance(player, data);
        }
        return UNAWARE_BONUS;
    }

    private static void advance(ServerPlayer player, WardenData data) {
        int before = degree(data.hushes());
        data.setHushes(data.hushes() + 1);
        int now = degree(data.hushes());
        if (now > before) {
            player.sendSystemMessage(Component.translatable("message.bellwardens.degree", degreeName(now)));
            player.playNotifySound(ModSounds.VOICELESS_VOW.get(), SoundSource.PLAYERS, 1, 1);
            RingOptions.send(player.serverLevel(), player.position(), Attunement.VOICELESS.color(), 6);
        }
    }
}
