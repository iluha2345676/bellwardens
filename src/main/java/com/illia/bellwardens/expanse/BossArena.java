package com.illia.bellwardens.expanse;

import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.entity.boss.GreatPromise;
import com.illia.bellwardens.entity.boss.PromiseKind;
import com.illia.bellwardens.entity.expanse.ExpanseShellEntity;
import com.illia.bellwardens.network.ArenaStatePayload;
import com.illia.bellwardens.network.ArenaTitlePayload;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.world.VillageDread;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Обшир боса. На відміну від обширу гравця, він триває до кінця бою й не має господаря, якого можна перетягнути. */
public final class BossArena {
    private static final int UNFOLD_TICKS = 36;
    private static final int RADIUS = 22;
    private static final int PLOT_TICKET = 5;
    private static final int ORIGIN_TICKET = 3;
    private static final int SYNC_INTERVAL = 5;
    /** Стільки тіків після перемоги гравці ще лишаються всередині. */
    private static final int FAREWELL = 90;
    /** На стільки тіків відповідь власним обширом зупиняє правила боса. */
    private static final int ANSWER_TICKS = 240;

    private final PromiseKind kind;
    private final ServerLevel level;
    private final int plot;
    private final BlockPos center;
    private final ServerLevel originLevel;
    private final Vec3 origin;
    private final ExpanseShellEntity shell;
    private final UUID bossId;

    private int unfolding = UNFOLD_TICKS;
    private int age;
    private int pause;
    private int farewell;
    /** Число, яке бачать клієнти: наприклад, якими коліями йде потяг. */
    private int data;
    private boolean won;
    private boolean closed;

    BossArena(GreatPromise boss, ServerLevel level) {
        this.kind = boss.kind();
        this.level = level;
        this.plot = ExpanseLedger.get(level).take();
        this.center = ExpanseDimension.center(plot);
        this.originLevel = (ServerLevel) boss.level();
        this.origin = boss.position();
        this.bossId = boss.getUUID();
        ExpanseDimension.hold(level, new ChunkPos(center), PLOT_TICKET);
        ExpanseDimension.hold(originLevel, new ChunkPos(BlockPos.containing(origin)), ORIGIN_TICKET);
        BossTerrains.build(kind, level, center);
        shell = ExpanseShellEntity.create(originLevel, origin, RADIUS, kind.color());
        originLevel.addFreshEntity(shell);
        originLevel.playSound(null, boss.blockPosition(), ModSounds.EXPANSE_OPEN.get(), SoundSource.HOSTILE, 2, 0.8f);
        for (ServerPlayer player : originLevel.players()) {
            if (player.distanceToSqr(boss) < 48 * 48) {
                PacketDistributor.sendToPlayer(player, new ArenaTitlePayload(kind));
            }
        }
    }

    void tick() {
        if (unfolding > 0) {
            if (--unfolding == 0) {
                capture();
            }
            return;
        }
        ExpanseTravel.keepInside(level, center);
        GreatPromise boss = boss();
        boolean alone = players().isEmpty();
        if (boss == null || boss.isDeadOrDying()) {
            won = true;
            if (++farewell > FAREWELL || alone) {
                close();
            }
        } else if (alone) {
            close();
        } else if (pause > 0) {
            pause--;
        } else {
            boss.arenaTick(this);
            age++;
        }
        if (!closed && level.getGameTime() % SYNC_INTERVAL == 0) {
            sync();
        }
    }

    private void capture() {
        if (!(originLevel.getEntity(bossId) instanceof GreatPromise boss) || !boss.isAlive()) {
            close();
            return;
        }
        AABB box = new AABB(origin, origin).inflate(RADIUS);
        List<LivingEntity> caught = originLevel.getEntitiesOfClass(LivingEntity.class, box, entity -> entity.isAlive() && !entity.isSpectator()
                && (entity == boss || entity instanceof ServerPlayer || entity instanceof OwnableEntity pet && pet.getOwner() instanceof ServerPlayer));
        for (LivingEntity entity : caught) {
            ExpanseTravel.bringIn(entity, origin, level, center);
        }
        shell.settle();
        sync();
    }

    private GreatPromise boss() {
        return level.getEntity(bossId) instanceof GreatPromise boss ? boss : null;
    }

    /** Усі живі гравці всередині. Хто вийшов із гри й повернувся, поки бій триває, знову стає учасником. */
    public List<ServerPlayer> players() {
        return level.players().stream().filter(player -> player.isAlive() && !player.isSpectator() && contains(player)).toList();
    }

    boolean contains(Entity entity) {
        return unfolding == 0 && entity.level() == level && ExpanseDimension.bounds(center).contains(entity.position());
    }

    /** Гравець відповідає власним обширом: правила боса завмирають, а сам він губиться. */
    void answer(ServerPlayer player, int burnout) {
        GreatPromise boss = boss();
        if (boss == null) {
            return;
        }
        pause = ANSWER_TICKS;
        boss.onAnswered();
        play(ModSounds.EXPANSE_CLASH.get(), 1);
        RingOptions.send(level, player.position(), WardenData.get(player).attunement().color(), 24);
        ExpanseManager.burnOut(player, burnout);
        sync();
    }

    /** Чи можна зараз відповісти: бос живий, не збирає сили, і попередня відповідь уже минула. */
    boolean canAnswer() {
        GreatPromise boss = boss();
        return boss != null && boss.isAlive() && !boss.isGathering() && pause == 0;
    }

    // --- Для правил боса ---

    public PromiseKind kind() {
        return kind;
    }

    public ServerLevel level() {
        return level;
    }

    public BlockPos center() {
        return center;
    }

    public Vec3 centerVec() {
        return Vec3.atBottomCenterOf(center);
    }

    public int age() {
        return age;
    }

    public int data() {
        return data;
    }

    public void setData(int data) {
        this.data = data;
        sync();
    }

    public void play(SoundEvent sound, float pitch) {
        for (ServerPlayer player : players()) {
            player.playNotifySound(sound, SoundSource.HOSTILE, 1, pitch);
        }
    }

    boolean isClosed() {
        return closed;
    }

    boolean belongsTo(GreatPromise boss) {
        return !closed && bossId.equals(boss.getUUID());
    }

    private void sync() {
        for (ServerPlayer player : players()) {
            PacketDistributor.sendToPlayer(player, new ArenaStatePayload(true, kind, center, age, data, pause));
        }
    }

    /** Повертає всіх додому. Бос, що лишився без суперників, відходить уже там. */
    void close() {
        if (closed) {
            return;
        }
        closed = true;
        for (ServerPlayer player : players()) {
            PacketDistributor.sendToPlayer(player, ArenaStatePayload.NONE);
        }
        ExpanseTravel.empty(level, center, originLevel, origin);
        if (originLevel.getEntity(bossId) instanceof GreatPromise boss && boss.isAlive()) {
            boss.retreat();
        }
        if (won) {
            VillageDread.of(originLevel).change(BlockPos.containing(origin), -60);
        }
        shell.fade();
        originLevel.playSound(null, BlockPos.containing(origin), ModSounds.EXPANSE_CLOSE.get(), SoundSource.HOSTILE, 1.5f, 1);
        ExpanseDimension.release(level, new ChunkPos(center), PLOT_TICKET);
        ExpanseDimension.release(originLevel, new ChunkPos(BlockPos.containing(origin)), ORIGIN_TICKET);
        ExpanseLedger.get(level).free(plot);
    }
}
