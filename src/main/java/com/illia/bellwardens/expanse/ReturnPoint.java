package com.illia.bellwardens.expanse;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Місце, звідки обшир забрав істоту. Записується разом з істотою, тому переживає навіть збій сервера. */
public record ReturnPoint(ResourceKey<Level> dimension, Vec3 position, float yaw, float pitch) {
    public static final Codec<ReturnPoint> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceKey.codec(Registries.DIMENSION).fieldOf("dimension").forGetter(ReturnPoint::dimension),
            Vec3.CODEC.fieldOf("position").forGetter(ReturnPoint::position),
            Codec.FLOAT.fieldOf("yaw").forGetter(ReturnPoint::yaw),
            Codec.FLOAT.fieldOf("pitch").forGetter(ReturnPoint::pitch)
    ).apply(i, ReturnPoint::new));

    public static ReturnPoint of(Entity entity) {
        return new ReturnPoint(entity.level().dimension(), entity.position(), entity.getYRot(), entity.getXRot());
    }
}
