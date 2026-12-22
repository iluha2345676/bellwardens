package com.illia.bellwardens.client.sound;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.client.ClientAuras;
import com.illia.bellwardens.client.zone.ClientZone;
import com.illia.bellwardens.entity.projectile.GreatHushEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

/** Прибирає звуки там, де панує тиша: кроки німої ходи та все всередині Великої тиші. У тихій зоні звуки лише глухнуть. */
@EventBusSubscriber(modid = Bellwardens.MOD_ID, value = Dist.CLIENT)
public final class HushedSounds {
    private HushedSounds() {}

    @SubscribeEvent
    public static void onSound(PlaySoundEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        SoundInstance sound = event.getOriginalSound();
        if (minecraft.level == null || minecraft.player == null || sound.isRelative() || sound.getSource() == SoundSource.MUSIC
                || sound.getSource() == SoundSource.MASTER || sound.getLocation().getNamespace().equals(Bellwardens.MOD_ID)) {
            return;
        }
        Vec3 place = new Vec3(sound.getX(), sound.getY(), sound.getZ());
        if (sound.getLocation().getPath().endsWith(".step") && minecraft.level.players().stream()
                .anyMatch(player -> ClientAuras.isHushed(player.getId()) && player.position().distanceToSqr(place) < 2)) {
            event.setSound(null);
            return;
        }
        if (ClientZone.isMuteBell(place)) {
            event.setSound(null);
            return;
        }
        for (GreatHushEntity hush : minecraft.level.getEntitiesOfClass(GreatHushEntity.class, minecraft.player.getBoundingBox().inflate(24))) {
            if (hush.covers(place)) {
                event.setSound(null);
                return;
            }
        }
        if (ClientZone.isInside() && !(sound instanceof TickableSoundInstance)) {
            event.setSound(new MuffledSound(sound, 1 - 0.65f * ClientZone.depth()));
        }
    }
}
