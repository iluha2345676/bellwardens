package com.illia.bellwardens.expanse;

import com.illia.bellwardens.ability.AbilityStats;
import com.illia.bellwardens.ability.Targets;
import com.illia.bellwardens.config.ServerConfig;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.entity.expanse.ExpanseShellEntity;
import com.illia.bellwardens.entity.expanse.SmallCircleEntity;
import com.illia.bellwardens.entity.projectile.AbilityEntity;
import com.illia.bellwardens.network.ExpanseOpenPayload;
import com.illia.bellwardens.network.ExpanseStatePayload;
import com.illia.bellwardens.registry.ModAttachments;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.Attunement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.network.PacketDistributor;

/** Один відкритий обшир: хто всередині, скільки лишилося часу, наскільки міцна межа й чи триває зіткнення. */
public final class Expanse {
    /** Скільки тіків купол росте навколо господаря, перш ніж забрати всіх. За цей час можна втекти. */
    public static final int UNFOLD_TICKS = 34;
    public static final float FULL_STRENGTH = 100;
    private static final int PLOT_TICKET = 5;
    private static final int ORIGIN_TICKET = 3;
    private static final int SYNC_INTERVAL = 5;

    private ExpanseType type;
    private final ServerLevel level;
    private final int plot;
    private final BlockPos center;
    private final ServerLevel originLevel;
    private final Vec3 origin;
    private final ExpanseShellEntity shell;
    private final Set<UUID> members = new HashSet<>();

    private UUID ownerId;
    private Component ownerName;
    private ExpanseClash clash;
    /** Той, хто відповів своїм обширом ще до того, як цей відкрився. */
    private UUID waitingRival;
    private int unfolding = UNFOLD_TICKS;
    private int age;
    private int duration;
    private float strength = FULL_STRENGTH;
    private boolean closed;

    Expanse(ServerPlayer owner, ExpanseType type, ServerLevel level) {
        this.type = type;
        this.level = level;
        this.plot = ExpanseLedger.get(level).take();
        this.center = ExpanseDimension.center(plot);
        this.originLevel = owner.serverLevel();
        this.origin = owner.position();
        setOwner(owner);
        this.duration = fullDuration();
        ExpanseDimension.hold(level, new ChunkPos(center), PLOT_TICKET);
        ExpanseDimension.hold(originLevel, new ChunkPos(BlockPos.containing(origin)), ORIGIN_TICKET);
        type.build(level, center);
        shell = ExpanseShellEntity.create(originLevel, origin, type.stats().radius(), type.attunement().color());
        originLevel.addFreshEntity(shell);
        announce(owner);
    }

    /** Показує назву й камеру всім, кого зачепить купол. */
    private void announce(ServerPlayer opener) {
        ExpanseOpenPayload payload = new ExpanseOpenPayload(opener.getId(), WardenData.get(opener).attunement());
        for (ServerPlayer player : opener.serverLevel().players()) {
            if (player.distanceToSqr(opener) < 48 * 48) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        }
        opener.level().playSound(null, opener.blockPosition(), ModSounds.EXPANSE_OPEN.get(), SoundSource.PLAYERS, 2, 1);
    }

    void tick() {
        ServerPlayer owner = member(ownerId);
        if (unfolding > 0) {
            owner = server().getPlayerList().getPlayer(ownerId);
            if (owner == null || !owner.isAlive() || owner.level() != originLevel || shell.isRemoved()) {
                close();
            } else if (--unfolding == 0) {
                capture(owner);
            }
            return;
        }
        members.removeIf(id -> member(id) == null);
        ServerPlayer rival = clash == null ? null : member(clash.rival().playerId());
        if (owner == null && rival != null) {
            // Господар загинув або зник: простір дістається супернику.
            changeOwner(rival, null, clash.rival().attunement());
            owner = rival;
            rival = null;
        }
        if (owner == null || strength <= 0 || shell.isRemoved()) {
            shatter();
            return;
        }
        ExpanseTravel.keepInside(level, center);
        if (clash != null) {
            tickClash(owner, rival);
        } else {
            type.tick(this);
            age++;
            if (--duration <= 0) {
                close();
            }
        }
        if (!closed && level.getGameTime() % SYNC_INTERVAL == 0) {
            shell.setStrength(strength / FULL_STRENGTH);
            sync();
        }
    }

    // --- Учасники ---

    private void capture(ServerPlayer owner) {
        double radius = type.stats().radius();
        AABB box = new AABB(origin, origin).inflate(radius);
        List<LivingEntity> caught = originLevel.getEntitiesOfClass(LivingEntity.class, box, entity -> entity == owner
                || entity.position().distanceToSqr(origin) <= radius * radius && isDrawnIn(owner, entity));
        for (LivingEntity entity : caught) {
            admit(entity);
        }
        shell.settle();
        type.begin(this);
        ServerPlayer rival = waitingRival == null ? null : member(waitingRival);
        if (rival != null) {
            startClash(ExpanseClash.Rival.of(rival));
        }
        sync();
    }

    /** Мирних тварин обшир не чіпає. */
    private static boolean isDrawnIn(ServerPlayer owner, LivingEntity entity) {
        if (!entity.isAlive() || entity.isSpectator() || entity.getType().is(Tags.EntityTypes.TELEPORTING_NOT_SUPPORTED)) {
            return false;
        }
        if (entity instanceof ServerPlayer || Targets.isFriend(owner, entity)) {
            return Targets.isFriend(owner, entity) || Targets.canHurt(owner, entity);
        }
        return entity instanceof Enemy || entity instanceof Mob mob && mob.getTarget() != null;
    }

    private void admit(LivingEntity entity) {
        Entity moved = ExpanseTravel.bringIn(entity, origin, level, center);
        if (moved instanceof ServerPlayer player) {
            members.add(player.getUUID());
        }
    }

    /** Учасник, який живий і досі всередині, або null. */
    private ServerPlayer member(UUID id) {
        ServerPlayer player = id == null ? null : server().getPlayerList().getPlayer(id);
        return player != null && player.isAlive() && player.level() == level && members.contains(id) ? player : null;
    }

    // --- Зіткнення ---

    /** Суперник відповідає власним обширом: зсередини, зовні або ще під час розгортання. */
    void challenge(ServerPlayer rival) {
        announce(rival);
        if (unfolding > 0) {
            waitingRival = rival.getUUID();
            return;
        }
        if (rival.level() != level) {
            admit(rival);
        }
        if (member(rival.getUUID()) != null) {
            startClash(ExpanseClash.Rival.of(rival));
        }
    }

    public void startClash(ExpanseClash.Rival rival) {
        clash = new ExpanseClash(rival);
        play(ModSounds.EXPANSE_CLASH.get(), 1);
        sync();
    }

    private void tickClash(ServerPlayer owner, ServerPlayer rival) {
        switch (clash.tick(owner, rival)) {
            case OWNER -> {
                clash = null;
                if (rival != null) {
                    burnOut(rival);
                }
                play(ModSounds.EXPANSE_TOLL.get(), 1.3f);
            }
            case RIVAL -> {
                if (rival == null) {
                    shatter();
                } else {
                    changeOwner(rival, owner, clash.rival().attunement());
                }
            }
            case NONE -> {}
        }
    }

    private void changeOwner(ServerPlayer winner, ServerPlayer loser, Attunement attunement) {
        if (loser != null) {
            burnOut(loser);
        }
        clash = null;
        setOwner(winner);
        strength = FULL_STRENGTH;
        age = 0;
        reshape(ExpanseTypes.of(attunement));
        duration = Math.max(duration, fullDuration() / 2);
        play(ModSounds.EXPANSE_TOLL.get(), 0.8f);
    }

    /** Простір переможця витісняє чужий разом із місцевістю та її сутностями. */
    private void reshape(ExpanseType winning) {
        for (AbilityEntity entity : level.getEntitiesOfClass(AbilityEntity.class, ExpanseDimension.bounds(center))) {
            if (entity instanceof ExpanseFixture) {
                entity.discard();
            }
        }
        if (winning != null && winning != type) {
            type = winning;
            type.build(level, center);
            shell.setColor(type.attunement().color());
            // Нова підлога могла вирости просто крізь когось.
            for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, ExpanseDimension.bounds(center))) {
                double ground = Targets.surface(level, entity.getX(), ExpanseDimension.FLOOR + 6, entity.getZ(), 0, 14);
                if (!Double.isNaN(ground) && (entity.getY() < ground || !level.noCollision(entity))) {
                    entity.teleportTo(entity.getX(), ground, entity.getZ());
                }
                entity.fallDistance = 0;
            }
        }
        type.begin(this);
    }

    private void setOwner(ServerPlayer player) {
        ownerId = player.getUUID();
        ownerName = player.getDisplayName();
    }

    // --- Міцність межі ---

    /** Удари по дзвону ззовні та контрхвилі зсередини розхитують межу. */
    public void weaken(float amount) {
        if (unfolding == 0 && !closed) {
            strength -= amount;
            shell.setStrength(strength / FULL_STRENGTH);
            play(ModSounds.EXPANSE_CRACK.get(), 0.8f + level.random.nextFloat() * 0.4f);
        }
    }

    void onHit(LivingEntity attacker, LivingEntity victim, float damage) {
        if (clash == null) {
            return;
        }
        UUID rivalId = clash.rival().playerId();
        boolean byOwner = attacker.getUUID().equals(ownerId);
        // Відлуння не має тіла, тому господар послаблює його, коли б'є будь-якого ворога.
        if (byOwner && (rivalId == null || victim.getUUID().equals(rivalId))
                || victim.getUUID().equals(ownerId) && (rivalId == null || attacker.getUUID().equals(rivalId))) {
            clash.onHit(byOwner, damage);
        }
    }

    // --- Для правил обширу ---

    public ServerLevel level() {
        return level;
    }

    public BlockPos center() {
        return center;
    }

    public Vec3 centerVec() {
        return Vec3.atBottomCenterOf(center);
    }

    public ExpanseType type() {
        return type;
    }

    public int age() {
        return age;
    }

    public int duration() {
        return duration;
    }

    public float strength() {
        return strength;
    }

    public ExpanseClash clash() {
        return clash;
    }

    public boolean isClosed() {
        return closed;
    }

    public ServerPlayer owner() {
        return server().getPlayerList().getPlayer(ownerId);
    }

    public boolean isOwner(Entity entity) {
        return entity.getUUID().equals(ownerId);
    }

    public ExpanseShellEntity shell() {
        return shell;
    }

    boolean isUnfolding() {
        return unfolding > 0;
    }

    boolean contains(Entity entity) {
        return unfolding == 0 && entity.level() == level && ExpanseDimension.bounds(center).contains(entity.position());
    }

    /** Чи може суперник поза обширом дотягнутися до нього своїм. */
    boolean isReachableFrom(ServerPlayer player) {
        double reach = unfolding > 0 ? type.stats().radius() : 8;
        return player.level() == originLevel && player.distanceToSqr(origin) <= reach * reach;
    }

    /** Усі, кого обшир вважає ворогами господаря. */
    public List<LivingEntity> enemies() {
        ServerPlayer owner = owner();
        return level.getEntitiesOfClass(LivingEntity.class, ExpanseDimension.bounds(center), e -> Targets.canHurt(owner, e));
    }

    /** Гарантований удар: дістає всюди, але мале коло захищає повністю, а підсилення тіла частково. Повертає true, якщо удар дістав ціль. */
    public boolean strike(LivingEntity target) {
        if (SmallCircleEntity.isSheltered(target)) {
            return false;
        }
        float damage = type.stats().damage() * WardenData.get(owner()).output() * ServerConfig.DAMAGE_MULTIPLIER.get().floatValue();
        if (target instanceof ServerPlayer player && WardenData.get(player).isReinforcing()) {
            damage *= 0.6f;
        }
        target.invulnerableTime = 0;
        return Targets.hurt(owner(), null, target, damage);
    }

    public void play(SoundEvent sound, float pitch) {
        for (ServerPlayer player : players()) {
            player.playNotifySound(sound, SoundSource.PLAYERS, 1, pitch);
        }
    }

    public List<ServerPlayer> players() {
        List<ServerPlayer> players = new ArrayList<>();
        members.forEach(id -> {
            ServerPlayer player = member(id);
            if (player != null) {
                players.add(player);
            }
        });
        return players;
    }

    // --- Кінець ---

    /** Межа не витримала. */
    private void shatter() {
        play(ModSounds.EXPANSE_CRACK.get(), 0.6f);
        close();
    }

    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        ServerPlayer owner = owner();
        if (owner != null) {
            burnOut(owner);
        }
        ServerPlayer rival = clash == null ? null : member(clash.rival().playerId());
        if (rival != null) {
            burnOut(rival);
        }
        for (ServerPlayer player : players()) {
            PacketDistributor.sendToPlayer(player, ExpanseStatePayload.NONE);
        }
        ExpanseTravel.empty(level, center, originLevel, origin);
        shell.fade();
        originLevel.playSound(null, BlockPos.containing(origin), ModSounds.EXPANSE_CLOSE.get(), SoundSource.PLAYERS, 1.5f, 1);
        ExpanseDimension.release(level, new ChunkPos(center), PLOT_TICKET);
        ExpanseDimension.release(originLevel, new ChunkPos(BlockPos.containing(origin)), ORIGIN_TICKET);
        ExpanseLedger.get(level).free(plot);
    }

    /** Після обширу лад мовчить: здібності недоступні, підсилення гасне. */
    private void burnOut(ServerPlayer player) {
        ExpanseManager.burnOut(player, type.stats().cooldown());
        player.displayClientMessage(Component.translatable("message.bellwardens.burnout_start"), true);
    }

    private int fullDuration() {
        return (int) Math.max(100, type.stats().duration() * ServerConfig.EXPANSE_DURATION.get());
    }

    private void sync() {
        AbilityStats stats = type.stats();
        for (ServerPlayer player : players()) {
            boolean rivalSelf = clash != null && player.getUUID().equals(clash.rival().playerId());
            PacketDistributor.sendToPlayer(player, new ExpanseStatePayload(true, type.attunement(), center, ownerName,
                    isOwner(player), age, duration, Math.max(duration, stats.duration()), strength / FULL_STRENGTH,
                    clash == null ? -1 : clash.balance(), clash == null ? Component.empty() : clash.rival().name(), rivalSelf,
                    clash == null ? type.attunement() : clash.rival().attunement()));
        }
    }

    private MinecraftServer server() {
        return level.getServer();
    }

    /** Чи пам'ятає істота місце, куди її треба повернути. */
    static boolean hasReturnPoint(Entity entity) {
        return entity.hasData(ModAttachments.RETURN_POINT);
    }
}
