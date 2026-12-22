package com.illia.bellwardens.entity.expanse;

import com.illia.bellwardens.entity.construct.MailboxEntity;
import com.illia.bellwardens.expanse.ExpanseFixture;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Сортувальна скринька «Останньої адреси». Ковтає одного листа й довго не відчиняється. */
public final class SortingBoxEntity extends MailboxEntity implements ExpanseFixture {
    private static final int SHUT_TICKS = 320;

    private int opensAt;

    public SortingBoxEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static SortingBoxEntity create(ServerPlayer owner, Vec3 position, float yaw) {
        SortingBoxEntity box = new SortingBoxEntity(ModEntities.SORTING_BOX.get(), owner.level());
        box.setOwner(owner);
        box.moveTo(position.x, position.y, position.z, yaw, 0);
        return box;
    }

    /** Приймає листа. Повна скринька його не бере. */
    public boolean swallow() {
        if (isFull()) {
            return false;
        }
        setFull(true);
        opensAt = tickCount + SHUT_TICKS;
        ((ServerLevel) level()).sendParticles(ModParticles.PAPER.get(), getX(), getY() + 2, getZ(), 20, 0.4, 0.4, 0.4, 0.1);
        playSound(ModSounds.POST_BOX.get(), 1.2f, 0.7f);
        return true;
    }

    @Override
    protected void serverTick(ServerPlayer owner) {
        if (isFull() && tickCount >= opensAt) {
            setFull(false);
            playSound(ModSounds.POST_BOX.get(), 0.8f, 1.2f);
        }
    }
}
