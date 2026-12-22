package com.illia.bellwardens.technique.rust;

import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.registry.ModEffects;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.Attunement;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Брухт: уламки металу, які іржавник збирає під час бою й вкладає в наступну споруду замість частини відгону. */
public final class Scrap {
    public static final int MAX = 6;
    /** Стільки уламків іде в одну здібність. */
    private static final int PER_ABILITY = 3;
    /** Яку частку витрат покриває один уламок. */
    private static final float SAVING = 0.2f;
    private static final int KEEP_TICKS = 900;

    private Scrap() {}

    /** Скільки уламків зібрано. Ефект бачить і клієнт. */
    public static int count(Player player) {
        MobEffectInstance scrap = player.getEffect(ModEffects.SCRAP);
        return scrap == null ? 0 : scrap.getAmplifier() + 1;
    }

    static float costFactor(Player player) {
        return 1 - SAVING * Math.min(PER_ABILITY, count(player));
    }

    public static void add(ServerPlayer player) {
        set(player, Math.min(MAX, count(player) + 1));
        player.playNotifySound(ModSounds.RUST_CLANK.get(), SoundSource.PLAYERS, 0.35f, 1.2f + player.getRandom().nextFloat() * 0.3f);
    }

    static void spend(ServerPlayer player) {
        set(player, Math.max(0, count(player) - PER_ABILITY));
    }

    private static void set(ServerPlayer player, int pieces) {
        player.removeEffect(ModEffects.SCRAP);
        if (pieces > 0) {
            player.addEffect(new MobEffectInstance(ModEffects.SCRAP, KEEP_TICKS, pieces - 1, false, false, true));
        }
    }

    /** Споруда розпадається: летить іржа, а господар дістає уламок назад. */
    public static void salvage(ServerPlayer owner, Vec3 spot, double spread) {
        ServerLevel level = owner.serverLevel();
        level.sendParticles(ModParticles.RUST.get(), spot.x, spot.y + 0.6, spot.z, 26, spread, 0.4, spread, 0.08);
        level.playSound(null, spot.x, spot.y, spot.z, ModSounds.RUST_CLANK.get(), SoundSource.PLAYERS, 1, 0.7f);
        if (WardenData.get(owner).attunement() == Attunement.RUST) {
            add(owner);
        }
    }
}
