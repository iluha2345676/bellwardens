package com.illia.bellwardens.block;

import com.illia.bellwardens.energy.ResonanceManager;
import com.illia.bellwardens.entity.unheard.Unheard;
import com.illia.bellwardens.entity.unheard.UnheardKind;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModBlockEntities;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModSounds;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Пам'ять відлунника: скільки разів він стукає, скільки почув у відповідь і хто відповідав. */
public final class EchoStoneBlockEntity extends BlockEntity {
    private static final int BEAT = 10;
    /** Після кожних трьох ударів довша пауза: так їх легше порахувати. */
    private static final int GROUP = 3;
    private static final int PATIENCE = 120;
    private static final int SILENCE = 26;
    private static final int REACH = 14;
    private static final UnheardKind[] GUESTS = {UnheardKind.MATCH, UnheardKind.MITTEN, UnheardKind.KEY};

    private int knocks;
    private int given;
    private int heard;
    private int clock;
    private int lastHeard;
    private UUID answering;

    public EchoStoneBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ECHO_STONE.get(), pos, state);
    }

    /** Скільки ударів чекає камінь. */
    public int knocks() {
        return knocks;
    }

    private void turn(EchoStoneBlock.Phase phase) {
        clock = 0;
        lastHeard = 0;
        level.setBlockAndUpdate(worldPosition, getBlockState().setValue(EchoStoneBlock.PHASE, phase));
        setChanged();
    }

    public void knock(ServerPlayer player) {
        switch (getBlockState().getValue(EchoStoneBlock.PHASE)) {
            case STILL -> {
                knocks = 2 + level.random.nextInt(5);
                given = 0;
                answering = player.getUUID();
                turn(EchoStoneBlock.Phase.KNOCKING);
                tell("message.bellwardens.echo_listen");
            }
            case LISTENING -> {
                heard++;
                lastHeard = clock;
                answering = player.getUUID();
                strike(1.25f, RingOptions.AMBER);
            }
            default -> { }
        }
    }

    void tick() {
        switch (getBlockState().getValue(EchoStoneBlock.PHASE)) {
            case KNOCKING -> {
                if (++clock < (given > 0 && given % GROUP == 0 ? 2 * BEAT : BEAT)) {
                    return;
                }
                clock = 0;
                if (given < knocks) {
                    given++;
                    strike(0.9f, RingOptions.PATINA);
                } else {
                    heard = 0;
                    turn(EchoStoneBlock.Phase.LISTENING);
                    tell("message.bellwardens.echo_answer");
                }
            }
            case LISTENING -> {
                clock++;
                if (heard > 0 && clock - lastHeard > SILENCE || clock > PATIENCE) {
                    judge();
                }
            }
            default -> { }
        }
    }

    private void judge() {
        if (heard == knocks) {
            turn(EchoStoneBlock.Phase.ANSWERED);
            level.playSound(null, worldPosition, ModSounds.ECHO_OPEN.get(), SoundSource.BLOCKS, 2, 1);
            tell("message.bellwardens.echo_open");
            SaltSealBlock.dissolve((ServerLevel) level, worldPosition, REACH);
            if (player() != null) {
                ResonanceManager.giveXp(player(), 25);
            }
            return;
        }
        turn(EchoStoneBlock.Phase.STILL);
        level.playSound(null, worldPosition, ModSounds.CASTING_DULL.get(), SoundSource.BLOCKS, 1, 0.7f);
        if (heard > 0) {
            tell("message.bellwardens.echo_wrong");
            wake();
        }
    }

    /** На хибний стук озивається той, хто теж чекав відповіді. */
    private void wake() {
        ServerPlayer player = player();
        if (player == null || level.getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }
        for (int tries = 0; tries < 16; tries++) {
            BlockPos pos = worldPosition.offset(level.random.nextInt(9) - 4, 1 - level.random.nextInt(4), level.random.nextInt(9) - 4);
            if (level.isEmptyBlock(pos) && level.isEmptyBlock(pos.above()) && level.getBlockState(pos.below()).isSolid()) {
                Unheard unheard = ModEntities.UNHEARD.get(GUESTS[level.random.nextInt(GUESTS.length)]).get().spawn((ServerLevel) level, pos, MobSpawnType.EVENT);
                if (unheard != null) {
                    unheard.setTarget(player);
                }
                return;
            }
        }
    }

    private ServerPlayer player() {
        return answering != null && level.getPlayerByUUID(answering) instanceof ServerPlayer player ? player : null;
    }

    private void tell(String key) {
        if (player() != null) {
            player().displayClientMessage(Component.translatable(key), true);
        }
    }

    private void strike(float pitch, int color) {
        level.playSound(null, worldPosition, ModSounds.ECHO_KNOCK.get(), SoundSource.BLOCKS, 1.6f, pitch);
        RingOptions.send((ServerLevel) level, Vec3.atBottomCenterOf(worldPosition).add(0, 1, 0), color, 3);
    }
}
