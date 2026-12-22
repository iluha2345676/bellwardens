package com.illia.bellwardens.world.zone;

import com.illia.bellwardens.quest.QuestKind;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Місце, з якого пішов звук. Тишу тримають дзвони, обмотані вовною: з кожним розмотаним вона відступає ближче до середини.
 * Кожен гучний крок усередині збирається в гомін, а коли його забагато, на нього приходить Нечутий.
 */
public final class QuietZone {
    /** Звідки взялася тиша: з чийогось прохання чи з ночі, коли замовк сільський дзвін. */
    public enum Origin { REQUEST, NIGHT }

    public static final float LOUD = 100;
    /** Коли всі дзвони розмотано, від тиші лишається така частка. */
    private static final float LAST = 0.45f;

    private final UUID id;
    private final Origin origin;
    private final int radius;
    private final int bells;
    private final int tier;
    private final long ends;
    private final QuestKind quest;
    private final BellNight night;
    private BlockPos center;
    private boolean populated;
    private int freed;
    private float noise;

    private QuietZone(UUID id, Origin origin, BlockPos center, int radius, int bells, int tier, long ends, QuestKind quest, BellNight night) {
        this.id = id;
        this.origin = origin;
        this.center = center;
        this.radius = radius;
        this.bells = bells;
        this.tier = tier;
        this.ends = ends;
        this.quest = quest;
        this.night = night;
    }

    public static QuietZone request(BlockPos center, QuestKind quest, int tier, long ends) {
        return new QuietZone(UUID.randomUUID(), Origin.REQUEST, center, 22 + 2 * tier, 3, tier, ends, quest, null);
    }

    public static QuietZone night(BlockPos bell, int tier, long ends) {
        return new QuietZone(UUID.randomUUID(), Origin.NIGHT, bell, 40, 4, tier, ends, null, new BellNight());
    }

    public UUID id() {
        return id;
    }

    public Origin origin() {
        return origin;
    }

    /** Заради якого прохання постала ця тиша. Для ночі без дзвонів null. */
    public QuestKind quest() {
        return quest;
    }

    /** Перебіг ночі без дзвонів або null, якщо це звичайна тиша. */
    public BellNight night() {
        return night;
    }

    public BlockPos center() {
        return center;
    }

    public int tier() {
        return tier;
    }

    public long ends() {
        return ends;
    }

    public int bells() {
        return bells;
    }

    public int freed() {
        return freed;
    }

    public float noise() {
        return noise;
    }

    public int fullRadius() {
        return radius;
    }

    /** Радіус зараз. */
    public float radius() {
        return radius * Mth.lerp((float) freed / bells, 1, LAST);
    }

    public boolean isPopulated() {
        return populated;
    }

    /** Тишу заселено: тепер її середина стоїть на справжній землі. */
    void settle(BlockPos ground) {
        center = ground;
        populated = true;
    }

    /** Повертає true, коли розмотано останній дзвін. */
    boolean free() {
        freed = Math.min(bells, freed + 1);
        return freed == bells;
    }

    /** Додає гомону. Повертає true, коли його вже забагато, і починає лік знову. */
    boolean addNoise(float amount) {
        noise = Mth.clamp(noise + amount, 0, LOUD);
        if (noise < LOUD) {
            return false;
        }
        noise = 0;
        return true;
    }

    public void hush() {
        noise = 0;
    }

    /** Чи накриває тиша цю точку. Глибоко під землею й високо в небі звук лишається. */
    public boolean covers(Vec3 point) {
        double dx = point.x - center.getX() - 0.5;
        double dz = point.z - center.getZ() - 0.5;
        return populated && dx * dx + dz * dz <= radius() * radius() && Math.abs(point.y - center.getY()) < 40;
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Id", id);
        tag.putInt("Origin", origin.ordinal());
        tag.putLong("Center", center.asLong());
        tag.putInt("Radius", radius);
        tag.putInt("Bells", bells);
        tag.putInt("Tier", tier);
        tag.putLong("Ends", ends);
        tag.putInt("Quest", quest == null ? -1 : quest.ordinal());
        tag.putBoolean("Populated", populated);
        tag.putInt("Freed", freed);
        tag.putFloat("Noise", noise);
        if (night != null) {
            tag.put("Night", night.save());
        }
        return tag;
    }

    static QuietZone load(CompoundTag tag) {
        int quest = tag.getInt("Quest");
        QuietZone zone = new QuietZone(tag.getUUID("Id"), Origin.values()[tag.getInt("Origin")], BlockPos.of(tag.getLong("Center")), tag.getInt("Radius"),
                tag.getInt("Bells"), tag.getInt("Tier"), tag.getLong("Ends"), quest < 0 ? null : QuestKind.values()[quest],
                tag.contains("Night") ? BellNight.load(tag.getCompound("Night")) : null);
        zone.populated = tag.getBoolean("Populated");
        zone.freed = tag.getInt("Freed");
        zone.noise = tag.getFloat("Noise");
        return zone;
    }
}
